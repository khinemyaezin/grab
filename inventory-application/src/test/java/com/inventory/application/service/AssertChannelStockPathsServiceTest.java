package com.inventory.application.service;

import com.inventory.application.exception.InventoryServiceException;
import com.inventory.application.model.read.AssertChannelStockPathsQuery;
import com.inventory.application.model.read.CheckChannelStockPathResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AssertChannelStockPathsServiceTest {

    @Test
    void execute_missingRouteWithTrackedSkus_throwsSealedInventoryServiceException() {
        AssertChannelStockPathsService service = new AssertChannelStockPathsService(
                query -> new CheckChannelStockPathResult("ch-ok".equals(query.salesChannelId()))
        );
        AssertChannelStockPathsQuery okQuery = new AssertChannelStockPathsQuery(
                "merchant-1", List.of("ch-ok"), List.of("SKU-1")
        );
        assertThatCode(() -> service.execute(okQuery)).doesNotThrowAnyException();

        AssertChannelStockPathsQuery untrackedQuery = new AssertChannelStockPathsQuery(
                "merchant-1", List.of("ch-missing"), List.of()
        );
        assertThatCode(() -> service.execute(untrackedQuery)).doesNotThrowAnyException();

        AssertChannelStockPathsQuery failingQuery = new AssertChannelStockPathsQuery(
                "merchant-1", List.of("ch-missing"), List.of("SKU-1")
        );
        assertThatThrownBy(() -> service.execute(failingQuery))
                .isInstanceOf(InventoryServiceException.class)
                .satisfies(ex -> {
                    InventoryServiceException invEx = (InventoryServiceException) ex;
                    assertThat(invEx.getMessageSource().code()).isEqualTo("inv.service.channel_stock_path.missing");
                });
    }
}
