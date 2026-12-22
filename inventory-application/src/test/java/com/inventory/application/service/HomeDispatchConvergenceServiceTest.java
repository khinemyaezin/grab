package com.inventory.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.inventory.application.model.write.EnsureHomeDispatchChannelRouteCommand;
import com.inventory.application.model.write.HomeDispatchResult;
import com.inventory.application.model.write.ProvisionHomeDispatchLocationCommand;
import com.inventory.application.port.outbound.MerchantWebsiteChannelPort;
import com.inventory.domain.aggregate.ChannelFulfillmentRoute;
import com.inventory.domain.aggregate.Location;
import com.inventory.domain.enums.LocationType;
import com.inventory.domain.port.outbound.ChannelFulfillmentRouteRepository;
import com.inventory.domain.port.outbound.LocationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HomeDispatchConvergenceServiceTest {

    @Mock
    private LocationRepository locationRepository;
    @Mock
    private ChannelFulfillmentRouteRepository routeRepository;
    @Mock
    private IdGenerator idGenerator;

    private Map<String, String> recordedChannels;
    private Map<String, Location> storedLocations;
    private Set<String> storedRoutes;

    private ProvisionHomeDispatchLocationService provisionService;
    private EnsureHomeDispatchChannelRouteService routeService;

    @BeforeEach
    void setUp() {
        recordedChannels = new HashMap<>();
        storedLocations = new HashMap<>();
        storedRoutes = new HashSet<>();

        MerchantWebsiteChannelPort websiteChannelPort = new MerchantWebsiteChannelPort() {
            @Override
            public void recordWebsiteChannel(String merchantId, String salesChannelId) {
                recordedChannels.put(merchantId, salesChannelId);
            }

            @Override
            public Optional<String> findWebsiteChannelId(String merchantId) {
                return Optional.ofNullable(recordedChannels.get(merchantId));
            }
        };

        lenient().when(idGenerator.convertIdFrom(anyString())).thenAnswer(inv -> new CommonId(inv.getArgument(0)));
        lenient().when(idGenerator.generateId()).thenReturn(new CommonId("loc-home-1"));
        lenient().when(locationRepository.existsByCode(anyString())).thenReturn(false);
        lenient().when(locationRepository.findByMerchantIdAndType(any(Id.class), any(LocationType.class)))
                .thenAnswer(inv -> Optional.ofNullable(storedLocations.get(inv.getArgument(0, Id.class).getValue())));
        lenient().when(locationRepository.save(any(Location.class))).thenAnswer(inv -> {
            Location loc = inv.getArgument(0);
            storedLocations.put(loc.getMerchantId().getValue(), loc);
            return loc;
        });
        lenient().when(routeRepository.exists(any(Id.class), any(Id.class))).thenAnswer(inv -> {
            String key = inv.getArgument(0, Id.class).getValue() + "::" + inv.getArgument(1, Id.class).getValue();
            return storedRoutes.contains(key);
        });
        lenient().doAnswer(inv -> {
            ChannelFulfillmentRoute route = inv.getArgument(0);
            storedRoutes.add(route.getLocationId().getValue() + "::" + route.getSalesChannelId().getValue());
            return null;
        }).when(routeRepository).save(any(ChannelFulfillmentRoute.class));

        provisionService = new ProvisionHomeDispatchLocationService(
                locationRepository,
                routeRepository,
                websiteChannelPort,
                idGenerator
        );
        routeService = new EnsureHomeDispatchChannelRouteService(
                locationRepository,
                routeRepository,
                websiteChannelPort,
                idGenerator
        );
    }

    @Test
    void convergesWhenSalesChannelArrivesBeforeMerchantApproved() {
        HomeDispatchResult routeFirst = routeService.execute(
                new EnsureHomeDispatchChannelRouteCommand("merchant-1", "channel-web-1")
        );
        assertThat(routeFirst).isNull();
        assertThat(recordedChannels).containsEntry("merchant-1", "channel-web-1");

        HomeDispatchResult provisioned = provisionService.execute(
                new ProvisionHomeDispatchLocationCommand(
                        "merchant-1", "123 Main St", null, "Bangkok", "BKK", "10110", "TH", null
                )
        );
        assertThat(provisioned.locationId()).isEqualTo("loc-home-1");
        assertThat(provisioned.active()).isTrue();
        assertThat(provisioned.routedToChannel()).isTrue();
        assertThat(storedRoutes).contains("loc-home-1::channel-web-1");
    }

    @Test
    void convergesWhenMerchantApprovedArrivesBeforeSalesChannel() {
        HomeDispatchResult provisioned = provisionService.execute(
                new ProvisionHomeDispatchLocationCommand(
                        "merchant-1", "123 Main St", null, "Bangkok", "BKK", "10110", "TH", null
                )
        );
        assertThat(provisioned.routedToChannel()).isFalse();

        HomeDispatchResult routed = routeService.execute(
                new EnsureHomeDispatchChannelRouteCommand("merchant-1", "channel-web-1")
        );
        assertThat(routed).isNotNull();
        assertThat(routed.routedToChannel()).isTrue();
        assertThat(storedRoutes).contains("loc-home-1::channel-web-1");
    }
}
