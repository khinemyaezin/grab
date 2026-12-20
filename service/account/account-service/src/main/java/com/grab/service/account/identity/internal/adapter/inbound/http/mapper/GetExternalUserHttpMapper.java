package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.scim.ScimAccessContextExtension;
import com.grab.service.contract.http.account.scim.ScimEmail;
import com.grab.service.contract.http.account.scim.ScimName;
import com.grab.service.contract.http.account.scim.ScimUser;
import com.identity.application.model.read.ExternalUserView;
import com.identity.application.model.read.GetExternalUserQuery;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetExternalUserHttpMapper {

    public abstract GetExternalUserQuery toQuery(String idOrExternalId);

    public ScimUser toResponse(ExternalUserView userView, ScimAccessContextExtension extension) {
        String userId = userView.userId().getValue();
        String email = userView.email();
        ScimName name = new ScimName(null, null);
        ScimEmail primaryEmail = new ScimEmail(email, "work", true);
        boolean active = "ACTIVE".equalsIgnoreCase(userView.status());
        return new ScimUser(
                List.of(ScimUser.SCHEMA_URI, ScimAccessContextExtension.SCHEMA_URI),
                userId,
                userView.externalId(),
                email,
                name,
                List.of(primaryEmail),
                active,
                extension
        );
    }
}
