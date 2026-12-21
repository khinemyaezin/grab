package com.grab.service.sellerbff.internal.query.handler;

import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListSellerStorefrontsQuery;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.StorefrontOverviewResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerSalesChannelOutboundPort.ChannelOutboundResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListSellerStorefrontsQueryHandlerTest {

    @Mock
    private SellerMerchantOutboundPort merchantOutboundPort;

    @Mock
    private SellerSalesChannelOutboundPort salesChannelOutboundPort;

    @Test
    void handle_batchesSalesChannelLookupInsteadOfNPlusOneCalls() {
        ListSellerStorefrontsQueryHandler handler =
                new ListSellerStorefrontsQueryHandler(merchantOutboundPort, salesChannelOutboundPort);
        Instant now = Instant.parse("2026-12-21T00:00:00Z");
        StorefrontOutboundResult sf1 = new StorefrontOutboundResult(
                "sf-1", "mer-1", "ch-1", "Main Shop", "main-shop",
                null, null, null, null, null, "ACTIVE", true, null, now, now, 1L
        );
        StorefrontOutboundResult sf2 = new StorefrontOutboundResult(
                "sf-2", "mer-1", "ch-2", "Outlet Shop", "outlet-shop",
                null, null, null, null, null, "ACTIVE", false, null, now, now, 1L
        );
        when(merchantOutboundPort.listStorefronts("mer-1")).thenReturn(List.of(sf1, sf2));
        when(merchantOutboundPort.findMerchantById("mer-1", null)).thenReturn(Optional.of(
                new MerchantOutboundResult(
                        "mer-1", "THIRD_PARTY", "ACTIVE", "Legal", "Display", now, now
                )
        ));
        when(salesChannelOutboundPort.listChannels(eq("mer-1"), eq(0), anyInt())).thenReturn(List.of(
                new ChannelOutboundResult("ch-1", "Main Web", "WEBSITE", "SELLER", "mer-1", "ENABLED", "Singapore", "SGD"),
                new ChannelOutboundResult("ch-2", "Outlet Web", "WEBSITE", "SELLER", "mer-1", "ENABLED", "Malaysia", "MYR")
        ));

        List<StorefrontOverviewResult> results = handler.handle(new ListSellerStorefrontsQuery("mer-1"));

        assertThat(results).hasSize(2);
        assertThat(results.get(0).salesChannelName()).isEqualTo("Main Web");
        assertThat(results.get(0).currencyCode()).isEqualTo("SGD");
        assertThat(results.get(1).salesChannelName()).isEqualTo("Outlet Web");
        assertThat(results.get(1).currencyCode()).isEqualTo("MYR");
        verify(salesChannelOutboundPort).listChannels(eq("mer-1"), eq(0), anyInt());
        verify(salesChannelOutboundPort, never()).findChannelById(anyString(), anyString());
    }
}
