package com.merchant.application.port.inbound;

import com.merchant.application.model.write.LinkDefaultStorefrontChannelCommand;
import com.merchant.application.model.write.LinkDefaultStorefrontChannelResult;

public interface LinkDefaultStorefrontChannelUseCase {
    LinkDefaultStorefrontChannelResult execute(LinkDefaultStorefrontChannelCommand command);
}

