package com.inventory.adapter.persistence.repository.jpa;

import com.inventory.domain.enums.LocationType;
import com.inventory.adapter.persistence.entity.LocationEntity;
import com.inventory.application.model.read.LocationView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LocationJpaRepository extends JpaRepository<LocationEntity, Long> {

    Optional<LocationEntity> findByUuid(String uuid);

    Optional<LocationEntity> findByCode(String code);

    boolean existsByCode(String code);

    List<LocationEntity> findByMerchantId(String merchantId);

    Optional<LocationEntity> findFirstByMerchantIdAndType(String merchantId, LocationType type);

    Page<LocationView> findAllByMerchantId(@Param("merchantId") String merchantId, Pageable pageable);

    Page<LocationView> findAllByMerchantIdAndActiveTrue(@Param("merchantId") String merchantId, Pageable pageable);

    Page<LocationView> findAllByMerchantIdAndType(@Param("merchantId") String merchantId, @Param("type") LocationType type, Pageable pageable);
}
