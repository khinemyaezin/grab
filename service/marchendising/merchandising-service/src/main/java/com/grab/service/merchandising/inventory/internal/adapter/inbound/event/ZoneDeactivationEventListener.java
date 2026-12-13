package com.grab.service.merchandising.inventory.internal.adapter.inbound.event;

import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.merchandising.inventory.internal.security.ZoneScopeTargetResolver;
import com.inventory.application.model.write.DeactivateBinCommand;
import com.inventory.application.security.InventoryScopeManifest;
import com.inventory.domain.aggregate.Bin;
import com.inventory.domain.event.ZoneDeactivatedEvent;
import com.inventory.domain.port.outbound.BinRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ZoneDeactivationEventListener {

    private static final Logger log = Loggers.getLogger(ZoneDeactivationEventListener.class);

    private final BinRepository binRepository;
    private final CommandBus commandBus;

    public ZoneDeactivationEventListener(
            BinRepository binRepository,
            @Qualifier("merchandisingCommandBus") CommandBus commandBus
    ) {
        this.binRepository = binRepository;
        this.commandBus = commandBus;
    }

    @EventListener
    @RequireScope(
            allowedScopes = InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
            resourceType = ZoneScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "event.zoneId"
    )
    public void handleZoneDeactivated(ZoneDeactivatedEvent event) {
        log.info("Handling ZoneDeactivatedEvent for zoneId={}", event.zoneId().getValue());

        List<Bin> activeBins = binRepository.findAllActiveByZoneId(event.zoneId());

        if (activeBins.isEmpty()) {
            log.info("No active bins found for zoneId={}", event.zoneId().getValue());
            return;
        }

        log.info("Found {} active bins to deactivate for zoneId={}", activeBins.size(), event.zoneId().getValue());

        for (Bin bin : activeBins) {
            try {
                String locationId = event.locationId().getValue();
                DeactivateBinCommand command = new DeactivateBinCommand(
                        bin.getId(),
                        "system-cascade-deactivation",
                        InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
                        locationId
                );
                commandBus.dispatch(command);
                log.info("Dispatched DeactivateBinCommand for binId={}", bin.getId().getValue());
            } catch (Exception e) {
                log.error("Failed to deactivate binId={} during zone deactivation cascade",
                        bin.getId().getValue(), e);
            }
        }
    }
}

