package com.merchant.application.model.write;

import com.grab.framework.id.Id;

public record LinkDefaultStorefrontChannelResult(
        Id storefrontId,
        Id salesChannelId,
        boolean linked,
        boolean waitingForCounterpart
) {
    public static LinkDefaultStorefrontChannelResult asWaiting(Id storefrontId, Id salesChannelId) {
        return new LinkDefaultStorefrontChannelResult(storefrontId, salesChannelId, false, true);
    }

    public static LinkDefaultStorefrontChannelResult asLinked(Id storefrontId, Id salesChannelId) {
        return new LinkDefaultStorefrontChannelResult(storefrontId, salesChannelId, true, false);
    }
}
