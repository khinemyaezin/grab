package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.scim.ScimEmail;
import com.grab.service.contract.http.account.scim.ScimName;
import com.grab.service.contract.http.account.scim.ScimUser;
import com.identity.application.model.write.ExternalUserProvisionResult;
import com.identity.application.model.write.ProvisionExternalUserCommand;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ProvisionExternalUserHttpMapper {

    public ProvisionExternalUserCommand toCommand(ScimUser request) {
        String email = resolveEmail(request);
        ScimName name = request.name();
        String givenName = name == null ? null : name.givenName();
        String familyName = name == null ? null : name.familyName();
        return new ProvisionExternalUserCommand(request.externalId(), email, givenName, familyName);
    }

    public ScimUser toResponse(ExternalUserProvisionResult result) {
        String userId = result.userId().getValue();
        String email = result.email();
        ScimName name = new ScimName(result.givenName(), result.familyName());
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

    private static String resolveEmail(ScimUser request) {
        String userName = request.userName();
        if (userName != null && !userName.isBlank()) {
            return userName;
        }
        List<ScimEmail> emails = request.emails();
        if (emails != null && !emails.isEmpty()) {
            ScimEmail first = emails.getFirst();
            return first.value();
        }
        return userName;
    }
}
