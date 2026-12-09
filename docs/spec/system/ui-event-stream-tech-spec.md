# Tech Specification: UI Event Stream & Notifications

> **Summary:** Real-time UI notification streams published asynchronously after commit by core services (`workflow-service`) over Redpanda (`grab.notifications.v1` via `framework.messaging` ports + `redpanda-adapter`) and fanned out in `BROADCAST` mode to `seller-bff`'s local `SseHub` (`GET /api/v1/events/stream`).
> **Classification:** Cross-Cutting Concern / Platform Infrastructure
> **Supporting Modules:** `framework` (`com.grab.framework.messaging`), `redpanda-adapter`, `service/workflow/workflow-service`, `service/seller-bff`
> **Related Architecture ADRs:** [ADR-008](../../dev/system/ADR_008-Seller_ui_event_stream.md), [ADR-009](../../dev/system/ADR_009-Workflow_terminal_ui_notifications.md)

---

## 1. Why We Need It

### The Problem

Many domain operations (like `create-sellable-product`) are orchestrated asynchronously via the Transactional Outbox. When the initial HTTP request returns a `202 Accepted`, the frontend does not know when the downstream operations actually finish. Without a push mechanism, the frontend must aggressively poll REST APIs, wasting server resources and introducing UI latency.

### Technology Decision & Alternatives

| Technology Option | Decision | Evaluation Rationale |
| :--- | :--- | :--- |
| **Server-Sent Events (SSE) via Spring MVC** | **Adopted** | Lightweight, unidirectional (Server → Browser) text stream over HTTP. Perfect for pushing status updates. Reuses the existing cookie authentication filter. |
| WebSockets | Rejected | Unnecessary complexity. We do not need bidirectional real-time communication; the client always initiates actions via standard REST POSTs. |
| Spring WebFlux | Rejected | The store API is a standard Spring MVC servlet application. Introducing a reactive stack for a single SSE endpoint adds too much complexity. |
| Per-Module EventSource connections | Rejected | If each frontend Micro-Frontend (MFE) opens its own connection, it wastes resources and causes authentication/proxy bottlenecks. |

### Key Benefits & Trade-offs

**Core Benefits:**
- True real-time UI updates when sagas or long-running processes complete.
- Radically reduces REST polling load on the database.
- A single, centralized hub (`SseHub`) manages the connection; individual domain modules don't worry about connection state.

**Known Trade-offs:**
- Best-effort delivery. If the browser disconnects during an event emission, the event is lost (no server-side replay buffer yet). Clients must refetch state via REST upon reconnection.
- Requires proxy configurations (Nginx/Vite) to disable response buffering and idle timeouts.

---

## 2. What It Is

### Core Concept

The `SseHub` maintains an active list of `SseEmitter`s tied to authenticated users. When a user connects to `/api/v1/events/stream`, they are registered in the hub. When a background process (like a Workflow Saga) completes, a `@TransactionalEventListener(AFTER_COMMIT)` intercepts the completion event and calls `SseHub.publish()`. The hub serializes a small JSON envelope and pushes it down the active SSE connection to the browser.

```mermaid
flowchart LR
    subgraph CorePattern ["Core Mechanism"]
        Source["Domain Event / Workflow Terminal State"]
        Adapter["UI Event Adapter"]
        Hub["SseHub (Registry)"]
        Browser["Seller Browser"]

        Source -->|"1. Fires inside App Context"| Adapter
        Adapter -->|"2. Transform to Envelope"| Hub
        Hub -->|"3. Find User Emitter"| Hub
        Hub -->|"4. Flush to Network"| Browser
    end
```

### Internal Mechanics & Lifecycle

> Visual lifecycle for the SSE connection and emitter.

```mermaid
stateDiagram-v2
    [*] --> CONNECTING : GET /api/v1/events/stream
    CONNECTING --> ACTIVE : Auth passes, Hub Registers Emitter
    ACTIVE --> ACTIVE : Heartbeat (Ping) sent every 15s
    ACTIVE --> ACTIVE : Business Event Published
    ACTIVE --> TIMEOUT : Emitter reaches 5min max lifespan
    TIMEOUT --> [*] : Client auto-reconnects
    ACTIVE --> ERROR : Network disconnect
    ERROR --> [*] : Client auto-reconnects
```

---

## 3. How We Use It in This System

### Architecture & Layer Stacking

```mermaid
flowchart TB
    subgraph Browser ["Frontend Browser"]
        SseClient["Host EventSource Client"]
    end

    subgraph SharedSSE ["Shared Infrastructure (store/shared/sse)"]
        EventStreamCtrl["EventStreamController"]
        HubRegistry["SseHub (ConcurrentHashMap)"]
        Heartbeat["HeartbeatScheduler"]
    end

    subgraph ModuleAdapter ["Domain Adapters (e.g., store/workflows)"]
        TerminalListener["WorkflowTerminalUiEventListener"]
    end

    subgraph Engine ["Workflow / Domain Logic"]
        TxCommit["Transaction Commit"]
    end

    SseClient -->|"1. Connects"| EventStreamCtrl
    EventStreamCtrl -->|"2. Registers"| HubRegistry
    Heartbeat -->|"3. Pings"| HubRegistry
    TxCommit -->|"4. @TransactionalEventListener"| TerminalListener
    TerminalListener -->|"5. hub.publish()"| HubRegistry
    HubRegistry -->|"6. Flush named event"| SseClient
```

### Component Responsibilities

| Architectural Role | Layer Location | Responsibility |
| :--- | :--- | :--- |
| `SseHub` | `store/shared/sse` | Manages the thread-safe registry of active emitters, keyed by user/scope. Handles network flush and error removal. |
| `EventStreamController` | `store/shared/sse` | The REST entrypoint. Handles the initial handshake, sets the 5-minute timeout, and emits the `ready` signal. |
| `HeartbeatScheduler` | `store/shared/sse` | Prevents load balancers from dropping the connection by sending an empty SSE comment (`: ping`) every 15 seconds. |
| `WorkflowTerminalUiEventListener` | `store/shared/sse` | Adapts committed terminal workflow events into the UI envelope and publishes them to active subscribers. |

### Runtime Flow

```mermaid
sequenceDiagram
    participant UI as Browser (EventSource)
    participant Ctrl as EventStreamController
    participant Hub as SseHub
    participant W as WorkflowRuntime
    participant Tx as Spring Transaction
    participant L as WorkflowTerminalUiEventListener

    UI->>Ctrl: GET /events/stream (Cookie Auth)
    Ctrl->>Hub: register(platformUserId, scopeId)
    Ctrl-->>UI: emit "ready" event

    Note over W,Tx: Workflow Saga processes async steps

    W->>Tx: Complete Workflow Instance
    Tx-->>L: AFTER_COMMIT event fired
    L->>L: Build UI Envelope (COMPLETED)
    L->>Hub: publish(platformUserId, "workflow", envelope)
    Hub->>Hub: Lookup active emitters
    Hub-->>UI: Server-Sent Event (event: workflow, data: JSON)
```

---

## 4. Technical Specification & Contracts

Normative specification. An implementation is compliant only when all MUST / MUST NOT statements are satisfied.

### Normative Rules

- **R-01:** The `SseHub` **MUST NOT** be used as a durable event bus. It is strictly a best-effort transport layer. The Transactional Outbox remains the mechanism for durable inter-module delivery attempts; successful delivery still depends on consumers recovering.
- **R-02:** Event adapters publishing to the hub **MUST** use `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`. Publishing an event to the browser before the database transaction commits causes race conditions if the UI immediately requests the resource.
- **R-03:** The SSE stream **MUST** be protected by the standard platform cookie-JWT authentication filter. No `permitAll` exceptions are allowed.
- **R-04:** The server **MUST** send periodic heartbeat comments (e.g., `: ping`) to prevent intermediary proxies from terminating the idle connection.
- **R-05:** The server **MUST** enforce a finite emitter timeout (e.g., 5 minutes) and forcefully close the connection to prevent memory leaks from zombied clients. The browser's native `EventSource` will automatically reconnect.
- **R-06:** The published UI envelope **MUST** remain small and only contain routing/status metadata. The UI MUST perform a standard REST `GET` to retrieve large domain payloads.

### Storage & Data Contract

> SSE Envelope Structure (JSON serialized in the `data:` field)

```json
{
  "producerId": "backend",
  "workflowId": "uuid-1234",
  "workflowName": "create-sellable-product",
  "status": "FAILED",
  "idempotencyKey": "request-key-123",
  "errorMessage": "Inventory step failed",
  "partiallyApplied": true
}
```

These are the `WorkflowUiEnvelope` record fields. The envelope contains no `productId`; clients use the workflow id and status to decide when to refresh workflow or domain resources. SSE event IDs are generated separately for transport framing. The controller accepts `Last-Event-ID` but does not replay missed events, so reconnecting clients must refetch state.

### Configuration Knobs

| Setting | Value | Unit / format | Description |
| :--- | :--- | :--- | :--- |
| `SseHub.EMITTER_TIMEOUT_MS` | `300000` | Milliseconds | Fixed emitter lifetime before server termination. |
| `SseHeartbeatScheduler` fixed rate | `15000` | Milliseconds | Fixed heartbeat cadence. |
| SSE event name | `workflow` | String | Fixed name used for terminal workflow UI events. |

Implementation references: `store/src/main/java/com/grab/store/shared/sse/WorkflowUiEnvelope.java`, `WorkflowTerminalUiEventListener.java`, `SseHub.java`, and `SseHeartbeatScheduler.java`.
