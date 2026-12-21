package com.merchant.application.port.inbound;

import com.merchant.application.model.write.PurgeExpiredStorefrontSlugCooldownsCommand;

public interface PurgeExpiredStorefrontSlugCooldownsUseCase {
    int execute(PurgeExpiredStorefrontSlugCooldownsCommand command);
}
