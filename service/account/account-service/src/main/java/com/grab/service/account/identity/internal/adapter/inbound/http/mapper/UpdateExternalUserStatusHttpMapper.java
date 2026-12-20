package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.UpdateScimStatusHttpRequest;
import com.grab.service.contract.http.account.scim.ScimEmail;
import com.grab.service.contract.http.account.scim.ScimName;
import com.grab.service.contract.http.account.scim.ScimUser;
import com.identity.application.model.write.ExternalUserProvisionResult;
import com.identity.application.model.write.UpdateExternalUserStatusCommand;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class UpdateExternalUserStatusHttpMapper {

    public abstract UpdateExternalUserStatusCommand toCommand(
            String idOrExternalId,
            UpdateScimStatusHttpRequest request
    );

    public ScimUser toResponse(ExternalUserProvisionResult result) {
        String userId = result.userId().getValue();
        String email = result.email();
        ScimName name = new ScimName(null, null);
        ScimEmail primaryEmail = new ScimEmail(email, "work", true);
        boolean active = "ACTIVE".equalsIgnoreCase(result.status());
        return new ScimUser(
                List.of(ScimUser.SCHEMA_URI),
                userId,
                result.externalId(),
                email,
                name,
                List.of(primaryEmail),
                active,
                null
        );
    }
}
