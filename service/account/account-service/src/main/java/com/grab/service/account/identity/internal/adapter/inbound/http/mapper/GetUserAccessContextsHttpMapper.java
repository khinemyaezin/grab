package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.id.Id;
import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.scim.ScimAccessContext;
import com.grab.service.contract.http.account.scim.ScimAccessContextExtension;
import com.identity.application.model.read.GetUserAccessContextsQuery;
import com.identity.application.model.read.UserAccessContextsResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetUserAccessContextsHttpMapper {

    public abstract GetUserAccessContextsQuery toQuery(Id userId);

    public ScimAccessContextExtension toResponse(UserAccessContextsResult contextsResult) {
        if (contextsResult == null || contextsResult.contexts() == null) {
            return new ScimAccessContextExtension(List.of());
        }
        List<ScimAccessContext> contexts = contextsResult.contexts().stream()
                .map(c -> new ScimAccessContext(
                        c.assignmentId(),
                        c.scopeKey(),
                        c.scopeId(),
                        c.role(),
                        c.displayName(),
                        c.authorities()
                ))
                .toList();
        return new ScimAccessContextExtension(contexts);
    }
}
