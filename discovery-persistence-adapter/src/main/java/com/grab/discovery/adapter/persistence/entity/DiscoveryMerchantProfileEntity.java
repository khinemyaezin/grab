package com.grab.discovery.adapter.persistence.entity;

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
@Table(name = "discovery_merchant_profile")
public class DiscoveryMerchantProfileEntity {

    @Id
    @Column(name = "merchant_id", nullable = false, length = 255)
    private String merchantId;

    @Column(name = "seller_type", nullable = false, length = 64)
    private String sellerType;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
