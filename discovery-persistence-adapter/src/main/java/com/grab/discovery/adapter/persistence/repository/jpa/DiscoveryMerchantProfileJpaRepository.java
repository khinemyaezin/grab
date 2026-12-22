package com.grab.discovery.adapter.persistence.repository.jpa;

import com.grab.discovery.adapter.persistence.entity.DiscoveryMerchantProfileEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiscoveryMerchantProfileJpaRepository extends JpaRepository<DiscoveryMerchantProfileEntity, String> {
}
