package com.merchant.domain.aggregate;

import com.grab.framework.domain.AggregateRoot;
import com.grab.framework.id.Id;
import lombok.Getter;

import java.util.Objects;

@Getter
public class StorefrontChannelBrand extends AggregateRoot<Id> {
    private final Id storefrontId;
    private final Id salesChannelId;

    public StorefrontChannelBrand(Id id, Id storefrontId, Id salesChannelId) {
        super(id);
        this.storefrontId = Objects.requireNonNull(storefrontId, "storefrontId is required");
        this.salesChannelId = Objects.requireNonNull(salesChannelId, "salesChannelId is required");
    }

    public static StorefrontChannelBrand attach(Id id, Id storefrontId, Id salesChannelId) {
        return new StorefrontChannelBrand(id, storefrontId, salesChannelId);
    }

    public static String compositeKey(Id storefrontId, Id salesChannelId) {
        Id requiredStorefrontId = Objects.requireNonNull(storefrontId, "storefrontId is required");
        Id requiredChannelId = Objects.requireNonNull(salesChannelId, "salesChannelId is required");
        String storefrontIdValue = requiredStorefrontId.getValue();
        String channelIdValue = requiredChannelId.getValue();
        return storefrontIdValue + ":" + channelIdValue;
    }
}
