package com.inventory.adapter.persistence.adapter;

import com.grab.framework.support.PersistenceExecutor;
import com.inventory.domain.enums.LocationType;
import com.inventory.adapter.persistence.repository.jpa.ChannelFulfillmentRouteJpaRepository;
import com.inventory.adapter.persistence.repository.jpa.LocationJpaRepository;
import com.inventory.application.model.read.LocationSearchCriteria;
import com.inventory.adapter.persistence.specification.jpa.LocationSearchSpecification;
import com.inventory.application.model.read.LocationView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class LocationQueryAdapterTest {

    private static final String LOCATION_RESOURCE = "Location";

    private LocationJpaRepository jpaRepository;
    private ChannelFulfillmentRouteJpaRepository routeJpaRepository;
    private LocationSearchSpecification searchSpecification;
    private PersistenceExecutor executor;
    private LocationQueryAdapter repository;

    @BeforeEach
    void setUp() {
        jpaRepository = mock(LocationJpaRepository.class);
        routeJpaRepository = mock(ChannelFulfillmentRouteJpaRepository.class);
        searchSpecification = mock(LocationSearchSpecification.class);
        executor = mock(PersistenceExecutor.class);
        repository = new LocationQueryAdapter(jpaRepository, routeJpaRepository, searchSpecification, executor);

        when(executor.query(eq(LOCATION_RESOURCE), any(Supplier.class))).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(1);
            return supplier.get();
        });
    }

    @Test
    void queryAll_returnsPagedResults() {
        Pageable pageable = PageRequest.of(0, 10);
        LocationView view = locationView("loc-1", "WH-001");
        Page<LocationView> expectedPage = new PageImpl<>(List.of(view));
        when(jpaRepository.findAllByMerchantId("seller-1", pageable)).thenReturn(expectedPage);

        Page<LocationView> result = repository.queryAll("seller-1", pageable);

        assertSame(expectedPage, result);
        assertEquals(1, result.getContent().size());
        verify(jpaRepository).findAllByMerchantId("seller-1", pageable);
        verify(executor).query(eq(LOCATION_RESOURCE), any(Supplier.class));
    }

    @Test
    void queryByActive_returnsOnlyActiveLocations() {
        Pageable pageable = PageRequest.of(0, 10);
        LocationView view = locationView("loc-1", "WH-001");
        Page<LocationView> expectedPage = new PageImpl<>(List.of(view));
        when(jpaRepository.findAllByMerchantIdAndActiveTrue("seller-1", pageable)).thenReturn(expectedPage);

        Page<LocationView> result = repository.queryByActive("seller-1", pageable);

        assertSame(expectedPage, result);
        verify(jpaRepository).findAllByMerchantIdAndActiveTrue("seller-1", pageable);
        verify(executor).query(eq(LOCATION_RESOURCE), any(Supplier.class));
    }

    @Test
    void queryByType_returnsLocationsByType() {
        Pageable pageable = PageRequest.of(0, 10);
        LocationView view = locationView("loc-1", "WH-001");
        Page<LocationView> expectedPage = new PageImpl<>(List.of(view));
        when(jpaRepository.findAllByMerchantIdAndType("seller-1", LocationType.WAREHOUSE, pageable)).thenReturn(expectedPage);

        Page<LocationView> result = repository.queryByType("seller-1", LocationType.WAREHOUSE, pageable);

        assertSame(expectedPage, result);
        verify(jpaRepository).findAllByMerchantIdAndType("seller-1", LocationType.WAREHOUSE, pageable);
        verify(executor).query(eq(LOCATION_RESOURCE), any(Supplier.class));
    }

    @Test
    void search_withCriteria_shouldDelegateToSpecification() {
        Pageable pageable = PageRequest.of(0, 10);
        LocationSearchCriteria criteria = new LocationSearchCriteria("seller-1", "WH", LocationType.WAREHOUSE, true);
        LocationView view = locationView("loc-1", "WH-001");
        Page<LocationView> expectedPage = new PageImpl<>(List.of(view));
        when(searchSpecification.search(criteria, pageable)).thenReturn(expectedPage);

        Page<LocationView> result = repository.search(criteria, pageable);

        assertSame(expectedPage, result);
        verify(searchSpecification).search(criteria, pageable);
        verify(executor).query(eq(LOCATION_RESOURCE), any(Supplier.class));
    }

    private static LocationView locationView(String uuid, String code) {
        return new LocationView(uuid, "merchant-1", code, code + " Name", LocationType.WAREHOUSE,
                "123 Main St", null, "Springfield", "IL", "62701", "US", true);
    }
}
