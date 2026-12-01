package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.AccessAssignmentHttpResponse;
import com.grab.service.contract.http.account.identity.ChangeAssignmentStatusHttpRequest;
import com.identity.application.model.write.AccessAssignmentResult;
import com.identity.application.model.write.ChangeAccessStatusCommand;
import com.identity.domain.enums.AccessAssignmentStatus;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ChangeAccessStatusHttpMapper {

    public abstract ChangeAccessStatusCommand toCommand(ChangeAssignmentStatusHttpRequest request);

    public abstract AccessAssignmentHttpResponse toResponse(AccessAssignmentResult result);

    protected AccessAssignmentStatus mapStatus(String requestedStatus) {
        return AccessAssignmentStatus.valueOf(requestedStatus);
    }
}
