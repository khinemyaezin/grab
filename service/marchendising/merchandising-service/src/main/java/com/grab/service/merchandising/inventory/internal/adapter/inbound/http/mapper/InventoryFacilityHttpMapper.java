package com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.contract.http.merchandising.inventory.CreateFacilityBinHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.CreateFacilityLocationHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.CreateFacilityZoneHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.FacilityBinHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityLocationHttpResponse;
import com.grab.service.contract.http.merchandising.inventory.FacilityZoneHttpResponse;
import com.grab.service.merchandising.internal.config.CentralMapperConfig;
import com.inventory.application.model.read.GetBinQuery;
import com.inventory.application.model.read.GetBinResult;
import com.inventory.application.model.read.GetLocationQuery;
import com.inventory.application.model.read.GetLocationResult;
import com.inventory.application.model.read.GetZoneQuery;
import com.inventory.application.model.read.GetZoneResult;
import com.inventory.application.model.write.ActivateBinCommand;
import com.inventory.application.model.write.ActivateLocationCommand;
import com.inventory.application.model.write.ActivateZoneCommand;
import com.inventory.application.model.write.BinResult;
import com.inventory.application.model.write.CreateBinCommand;
import com.inventory.application.model.write.CreateLocationCommand;
import com.inventory.application.model.write.CreateZoneCommand;
import com.inventory.application.model.write.DeactivateBinCommand;
import com.inventory.application.model.write.DeactivateLocationCommand;
import com.inventory.application.model.write.DeactivateZoneCommand;
import com.inventory.application.model.write.DeleteBinCommand;
import com.inventory.application.model.write.DeleteLocationCommand;
import com.inventory.application.model.write.DeleteZoneCommand;
import com.inventory.application.model.write.LocationResult;
import com.inventory.application.model.write.ZoneResult;
import com.inventory.domain.enums.LocationType;
import com.inventory.domain.enums.ZoneType;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class InventoryFacilityHttpMapper {

    public abstract CreateLocationCommand toCreateLocationCommand(CreateFacilityLocationHttpRequest request);

    @Mapping(target = "initiatedBy", expression = "java(null)")
    @Mapping(target = "scopeKey", expression = "java(null)")
    @Mapping(target = "scopeId", expression = "java(null)")
    public abstract ActivateLocationCommand toActivateLocationCommand(String locationId);

    @Mapping(target = "initiatedBy", expression = "java(null)")
    @Mapping(target = "scopeKey", expression = "java(null)")
    @Mapping(target = "scopeId", expression = "java(null)")
    public abstract DeactivateLocationCommand toDeactivateLocationCommand(String locationId);

    @Mapping(target = "actorId", expression = "java(null)")
    @Mapping(target = "scopeKey", expression = "java(null)")
    @Mapping(target = "scopeId", expression = "java(null)")
    public abstract DeleteLocationCommand toDeleteLocationCommand(String locationId);

    public abstract GetLocationQuery toLocationQuery(String locationId);

    public abstract FacilityLocationHttpResponse toLocationResponse(LocationResult result);

    public abstract FacilityLocationHttpResponse toLocationResponse(GetLocationResult result);

    public abstract CreateZoneCommand toCreateZoneCommand(String locationId, CreateFacilityZoneHttpRequest request);

    @Mapping(target = "actorId", expression = "java(null)")
    @Mapping(target = "scopeKey", expression = "java(null)")
    @Mapping(target = "scopeId", expression = "java(null)")
    public abstract ActivateZoneCommand toActivateZoneCommand(String zoneId);

    @Mapping(target = "actorId", expression = "java(null)")
    @Mapping(target = "scopeKey", expression = "java(null)")
    @Mapping(target = "scopeId", expression = "java(null)")
    public abstract DeactivateZoneCommand toDeactivateZoneCommand(String zoneId);

    @Mapping(target = "actorId", expression = "java(null)")
    @Mapping(target = "scopeKey", expression = "java(null)")
    @Mapping(target = "scopeId", expression = "java(null)")
    public abstract DeleteZoneCommand toDeleteZoneCommand(String zoneId);

    public abstract GetZoneQuery toZoneQuery(String zoneId);

    public abstract FacilityZoneHttpResponse toZoneResponse(ZoneResult result);

    public abstract FacilityZoneHttpResponse toZoneResponse(GetZoneResult result);

    public abstract CreateBinCommand toCreateBinCommand(String zoneId, CreateFacilityBinHttpRequest request);

    @Mapping(target = "actorId", expression = "java(null)")
    @Mapping(target = "scopeKey", expression = "java(null)")
    @Mapping(target = "scopeId", expression = "java(null)")
    public abstract ActivateBinCommand toActivateBinCommand(String binId);

    @Mapping(target = "actorId", expression = "java(null)")
    @Mapping(target = "scopeKey", expression = "java(null)")
    @Mapping(target = "scopeId", expression = "java(null)")
    public abstract DeactivateBinCommand toDeactivateBinCommand(String binId);

    @Mapping(target = "actorId", expression = "java(null)")
    @Mapping(target = "scopeKey", expression = "java(null)")
    @Mapping(target = "scopeId", expression = "java(null)")
    public abstract DeleteBinCommand toDeleteBinCommand(String binId);

    public abstract GetBinQuery toBinQuery(String binId);

    public abstract FacilityBinHttpResponse toBinResponse(BinResult result);

    public abstract FacilityBinHttpResponse toBinResponse(GetBinResult result);

    protected LocationType mapLocationType(String type) {
        return type != null ? LocationType.valueOf(type) : LocationType.WAREHOUSE;
    }

    protected ZoneType mapZoneType(String type) {
        return type != null ? ZoneType.valueOf(type) : ZoneType.STORAGE;
    }
}
