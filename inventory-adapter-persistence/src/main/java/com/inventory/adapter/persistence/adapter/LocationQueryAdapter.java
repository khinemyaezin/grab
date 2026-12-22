package com.inventory.adapter.persistence.adapter;

import com.grab.framework.support.PersistenceExecutor;
import com.inventory.adapter.persistence.entity.LocationEntity;
import com.inventory.adapter.persistence.repository.jpa.ChannelFulfillmentRouteJpaRepository;
import com.inventory.adapter.persistence.repository.jpa.LocationJpaRepository;
import com.inventory.adapter.persistence.specification.jpa.LocationSearchSpecification;
import com.inventory.application.model.read.LocationSearchCriteria;
import com.inventory.application.model.read.LocationView;
import com.inventory.application.port.outbound.LocationQueryPort;
import com.inventory.domain.enums.LocationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Objects;
import java.util.Optional;

public class LocationQueryAdapter implements LocationQueryPort {

    private final LocationJpaRepository jpaRepository;
    private final ChannelFulfillmentRouteJpaRepository routeJpaRepository;
    private final LocationSearchSpecification searchSpecification;
    private final PersistenceExecutor executor;

    public LocationQueryAdapter(
            LocationJpaRepository jpaRepository,
            ChannelFulfillmentRouteJpaRepository routeJpaRepository,
            LocationSearchSpecification searchSpecification,
            PersistenceExecutor executor
    ) {
        this.jpaRepository = Objects.requireNonNull(jpaRepository, "jpaRepository");
        this.routeJpaRepository = Objects.requireNonNull(routeJpaRepository, "routeJpaRepository");
        this.searchSpecification = Objects.requireNonNull(searchSpecification, "searchSpecification");
        this.executor = Objects.requireNonNull(executor, "executor");
    }

    @Override
    public Page<LocationView> queryAll(String merchantId, Pageable pageable) {
        return executor.query("Location", () -> jpaRepository.findAllByMerchantId(merchantId, pageable));
    }

    @Override
    public Page<LocationView> queryByActive(String merchantId, Pageable pageable) {
        return executor.query("Location", () ->
                jpaRepository.findAllByMerchantIdAndActiveTrue(merchantId, pageable));
    }

    @Override
    public Page<LocationView> queryByType(String merchantId, LocationType type, Pageable pageable) {
        return executor.query("Location", () -> jpaRepository.findAllByMerchantIdAndType(merchantId, type, pageable));
    }

    @Override
    public Page<LocationView> search(LocationSearchCriteria criteria, Pageable pageable) {
        return executor.query("Location", () -> searchSpecification.search(criteria, pageable));
    }

    @Override
    public Optional<LocationView> findById(String locationId) {
        return executor.query("Location", () -> jpaRepository.findByUuid(locationId).map(this::toView));
    }

    @Override
    public Optional<LocationView> findByCode(String code) {
        return executor.query("Location", () -> jpaRepository.findByCode(code).map(this::toView));
    }

    @Override
    public Optional<LocationView> findByMerchantIdAndType(String merchantId, LocationType type) {
        return executor.query("Location", () ->
                jpaRepository.findFirstByMerchantIdAndType(merchantId, type).map(this::toView));
    }

    @Override
    public boolean isRoutedToChannel(String locationId, String salesChannelId) {
        if (routeJpaRepository == null || locationId == null || salesChannelId == null) {
            return false;
        }
        return executor.query("Location", () -> {
            Optional<LocationEntity> locationOpt = jpaRepository.findByUuid(locationId);
            if (locationOpt.isEmpty()) {
                return false;
            }
            Long databaseId = locationOpt.get().getId();
            return routeJpaRepository.existsByLocationIdAndSalesChannelId(databaseId, salesChannelId);
        });
    }

    private LocationView toView(LocationEntity entity) {
        String uuid = entity.getUuid();
        String merchantId = entity.getMerchantId();
        String code = entity.getCode();
        String name = entity.getName();
        LocationType type = entity.getType();
        String street = entity.getStreet();
        String street2 = entity.getStreet2();
        String city = entity.getCity();
        String state = entity.getState();
        String postalCode = entity.getPostalCode();
        String country = entity.getCountry();
        boolean active = entity.isActive();
        return new LocationView(
                uuid,
                merchantId,
                code,
                name,
                type,
                street,
                street2,
                city,
                state,
                postalCode,
                country,
                active
        );
    }
}
