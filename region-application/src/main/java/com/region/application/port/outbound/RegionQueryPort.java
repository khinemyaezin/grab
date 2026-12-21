package com.region.application.port.outbound;

import com.region.application.model.read.RegionView;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RegionQueryPort {
    Optional<RegionView> findById(String regionId);

    default List<RegionView> findByIds(Collection<String> regionIds) {
        if (regionIds == null || regionIds.isEmpty()) {
            return List.of();
        }
        List<RegionView> results = new ArrayList<>();
        for (String regionId : regionIds) {
            if (regionId != null) {
                findById(regionId).ifPresent(results::add);
            }
        }
        return results;
    }

    boolean countryAllowed(String regionId, String countryCode);

    Optional<RegionView> findByCountry(String countryCode);

    List<String> findActiveCountryCodes();
}
