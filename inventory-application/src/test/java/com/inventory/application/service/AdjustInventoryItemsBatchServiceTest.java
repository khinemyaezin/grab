package com.inventory.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.inventory.application.model.write.AdjustInventoryItemsBatchCommand;
import com.inventory.application.model.write.AdjustInventoryItemsBatchResult;
import com.inventory.application.model.write.AdjustStockCommand;
import com.inventory.application.model.write.CreateInventoryCommand;
import com.inventory.application.model.write.InventoryItemResult;
import com.inventory.application.port.inbound.AdjustStockUseCase;
import com.inventory.application.port.inbound.CreateInventoryUseCase;
import com.inventory.domain.aggregate.InventoryItem;
import com.inventory.domain.enums.AdjustmentReason;
import com.inventory.domain.port.outbound.InventoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdjustInventoryItemsBatchServiceTest {

    @Mock
    private AdjustStockUseCase adjustStockUseCase;
    @Mock
    private CreateInventoryUseCase createInventoryUseCase;
    @Mock
    private InventoryRepository inventoryRepository;

    @Captor
    private ArgumentCaptor<AdjustStockCommand> commandCaptor;
    @Captor
    private ArgumentCaptor<CreateInventoryCommand> createCaptor;

    private AdjustInventoryItemsBatchService service;

    @BeforeEach
    void setUp() {
        this.service = new AdjustInventoryItemsBatchService(
                adjustStockUseCase,
                createInventoryUseCase,
                inventoryRepository
        );
    }

    @Test
    void execute_dispatchesAdjustStockPerLineAndReturnsAdjustedIds() {
        Id merchantId = new CommonId("merch-1");
        Id actorId = new CommonId("actor-1");
        Id itemOne = new CommonId("inv-1");
        Id itemTwo = new CommonId("inv-2");

        when(adjustStockUseCase.execute(any(AdjustStockCommand.class)))
                .thenReturn(itemResult("inv-1"), itemResult("inv-2"));

        AdjustInventoryItemsBatchCommand command = new AdjustInventoryItemsBatchCommand(
                merchantId,
                actorId,
                "merchantId",
                "merch-1",
                List.of(
                        new AdjustInventoryItemsBatchCommand.Line(itemOne, null, null, null, 12, AdjustmentReason.FOUND),
                        new AdjustInventoryItemsBatchCommand.Line(itemTwo, null, null, null, 4, AdjustmentReason.CYCLE_COUNT)
                )
        );
        AdjustInventoryItemsBatchResult result = service.execute(command);

        assertThat(result.inventoryItemIds()).containsExactly("inv-1", "inv-2");
        verify(adjustStockUseCase, org.mockito.Mockito.times(2)).execute(commandCaptor.capture());
        List<AdjustStockCommand> dispatched = commandCaptor.getAllValues();
        assertThat(dispatched.get(0).inventoryItemId()).isEqualTo(itemOne);
        assertThat(dispatched.get(0).newOnHandQuantity()).isEqualTo(12);
        assertThat(dispatched.get(0).reason()).isEqualTo(AdjustmentReason.FOUND);
        assertThat(dispatched.get(0).scopeKey()).isEqualTo("merchantId");
        assertThat(dispatched.get(0).scopeId()).isEqualTo("merch-1");
        assertThat(dispatched.get(1).inventoryItemId()).isEqualTo(itemTwo);
        assertThat(dispatched.get(1).newOnHandQuantity()).isEqualTo(4);
        assertThat(dispatched.get(1).reason()).isEqualTo(AdjustmentReason.CYCLE_COUNT);
    }

    @Test
    void execute_whenLineFails_propagatesException() {
        Id merchantId = new CommonId("merch-1");
        Id actorId = new CommonId("actor-1");
        Id itemOne = new CommonId("inv-1");

        when(adjustStockUseCase.execute(any(AdjustStockCommand.class)))
                .thenThrow(new IllegalStateException("insufficient stock"));

        AdjustInventoryItemsBatchCommand command = new AdjustInventoryItemsBatchCommand(
                merchantId,
                actorId,
                "merchantId",
                "merch-1",
                List.of(new AdjustInventoryItemsBatchCommand.Line(itemOne, null, null, null, 0, AdjustmentReason.CORRECTION))
        );

        assertThatThrownBy(() -> service.execute(command))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("insufficient stock");
    }

    @Test
    void execute_upsertWhenMissing_createsInventoryItemAtomically() {
        Id merchantId = new CommonId("merch-1");
        Id actorId = new CommonId("actor-1");
        Id locationId = new CommonId("loc-home");

        when(inventoryRepository.findBySkuAndLocation("SKU-1", locationId)).thenReturn(Optional.empty());
        when(createInventoryUseCase.execute(any(CreateInventoryCommand.class))).thenReturn(itemResult("inv-new"));

        AdjustInventoryItemsBatchCommand command = new AdjustInventoryItemsBatchCommand(
                merchantId,
                actorId,
                "merchantId",
                "merch-1",
                List.of(new AdjustInventoryItemsBatchCommand.Line(null, "var-1", "SKU-1", locationId, 3, AdjustmentReason.CORRECTION))
        );
        AdjustInventoryItemsBatchResult result = service.execute(command);

        assertThat(result.inventoryItemIds()).containsExactly("inv-new");
        verify(createInventoryUseCase).execute(createCaptor.capture());
        assertThat(createCaptor.getValue().sku()).isEqualTo("SKU-1");
        assertThat(createCaptor.getValue().variantId()).isEqualTo("var-1");
        assertThat(createCaptor.getValue().locationId()).isEqualTo(locationId);
        assertThat(createCaptor.getValue().initialQuantity()).isEqualTo(3);
    }

    @Test
    void execute_upsertWhenPresent_adjustsExistingInventoryItem() {
        Id merchantId = new CommonId("merch-1");
        Id actorId = new CommonId("actor-1");
        Id locationId = new CommonId("loc-home");
        Id existingId = new CommonId("inv-existing");
        InventoryItem existing = org.mockito.Mockito.mock(InventoryItem.class);
        when(existing.getId()).thenReturn(existingId);
        when(inventoryRepository.findBySkuAndLocation("SKU-1", locationId)).thenReturn(Optional.of(existing));
        when(adjustStockUseCase.execute(any(AdjustStockCommand.class))).thenReturn(itemResult("inv-existing"));

        AdjustInventoryItemsBatchCommand command = new AdjustInventoryItemsBatchCommand(
                merchantId,
                actorId,
                "merchantId",
                "merch-1",
                List.of(new AdjustInventoryItemsBatchCommand.Line(null, "var-1", "SKU-1", locationId, 5, AdjustmentReason.CORRECTION))
        );
        AdjustInventoryItemsBatchResult result = service.execute(command);

        assertThat(result.inventoryItemIds()).containsExactly("inv-existing");
        verify(adjustStockUseCase).execute(commandCaptor.capture());
        assertThat(commandCaptor.getValue().inventoryItemId()).isEqualTo(existingId);
        assertThat(commandCaptor.getValue().newOnHandQuantity()).isEqualTo(5);
    }

    private static InventoryItemResult itemResult(String id) {
        return new InventoryItemResult(
                id,
                "SKU-1",
                "merch-1",
                "var-1",
                "loc-1",
                10,
                0,
                0,
                0,
                10,
                false,
                "ACTIVE",
                0,
                0,
                0,
                null
        );
    }
}
