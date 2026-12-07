Act as a pragmatic senior software engineer documenting a freelance project. Analyze the codebase/folder structure I am providing and generate a clean, lightweight `ARCHITECTURE.md` file.

Keep the tone concise, practical, and easy to scan—no corporate fluff or over-engineered enterprise templates. The goal is a clear blueprint that lets a developer understand how the current implementation works and where to make changes.

Structure the output into these exact 5 sections:

1. **System Overview & Tech Stack**
   - 2-3 sentences summarizing what the application does.
   - Bullet list of the core tech stack detected from the code/dependencies.
   - A clean Mermaid.js (`graph LR` or `flowchart TD`) diagram showing how the main layers, database, and external services connect.

2. **Directory Structure**
   - An ASCII folder tree (2–3 levels deep) with a brief 3-to-6-word inline comment explaining the purpose of each directory.

3. **Core Components & Key Classes**
   - Group by module or architectural layer.
   - Use a Markdown table listing: `Component / Class`, `Responsibility` (what it owns in 1 clear sentence), and `Dependencies` (what other classes, DBs, or APIs it talks to). Skip boilerplate/trivial DTOs unless critical.

4. **Key Data Flows**
   - Identify the 2 or 3 most important end-to-end workflows in the codebase (e.g., core business actions, auth, background jobs, or webhooks).
   - Trace each workflow step-by-step using numbered lists (referencing actual class/method names from the code).

5. **Architectural Patterns, Decisions & Gotchas**
   - Note any clear patterns used (e.g., repository pattern, event-driven hooks, middleware validation, retry logic).
   - Highlight non-obvious edge cases, rate limits, error-handling rules, or "gotchas" a developer must watch out for when modifying the code.

Output ONLY the raw Markdown inside a single code block so I can copy-paste it directly into `ARCHITECTURE.md`.