package com.inventory.adapter.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Entity
@Table(name = "inventory_merchant_website_channel")
public class MerchantWebsiteChannelEntity {

    @Id
    @Column(name = "merchant_id", nullable = false)
    private String merchantId;

    @Column(name = "sales_channel_id", nullable = false)
    private String salesChannelId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
