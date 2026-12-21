package com.catalog.adapter.persistence.adapter;

import com.grab.framework.domain.Event;
import com.grab.framework.id.Id;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.catalog.domain.aggregate.Product;
import com.catalog.domain.port.outbound.ProductRepository;
import com.catalog.adapter.persistence.entity.ProductEntity;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.support.PersistenceExecutor;
import com.catalog.adapter.persistence.mapper.ProductJpaAssembler;
import com.catalog.adapter.persistence.repository.ProductJpaRepo;
import lombok.AllArgsConstructor;

import java.util.*;

@AllArgsConstructor
public class ProductRepositoryAdapter implements ProductRepository {
    private static final Logger log = Loggers.getLogger(ProductRepositoryAdapter.class);

    private final ProductJpaAssembler productJpaAssembler;
    private final ProductJpaRepo productJpaRepo;
    private final DomainEventProducer domainEventProducer;
    private final PersistenceExecutor executor;

    @Override
    public void save(Product product) {
        executor.command("Product", () -> {
            log.info("Persisting product id={}, slug={}", product.getId().getValue(), product.getSlug());
            Optional<ProductEntity> productEntity = productJpaRepo.findByUuid(product.getId().getValue());
            ProductEntity entity;

            if (productEntity.isPresent()) {
                entity = productJpaAssembler.buildFullEntityGraph(product, productEntity.get());
            } else {
                entity = productJpaAssembler.buildFullEntityGraph(product, null);
            }

            productJpaRepo.save(entity);

            List<Event> events = product.pullEvents();
            domainEventProducer.produce(product.getClass().getSimpleName(), product.getId().getValue(), events);
            log.info("Persisted product id={}, publishedEvents={}", product.getId().getValue(), events.size());
        });
    }

    @Override
    public void delete(Product product) {
        executor.command("Product", () -> {
            log.info("Deleting product id={}", product.getId().getValue());
            Optional<ProductEntity> productEntity = productJpaRepo.findByUuid(product.getId().getValue());

            if (productEntity.isPresent()) {
                productJpaRepo.delete(productEntity.get());
                List<Event> events = product.pullEvents();
                domainEventProducer.produce(product.getClass().getSimpleName(), product.getId().getValue(), events);
                log.info("Deleted product id={}, publishedEvents={}", product.getId().getValue(), events.size());
            }
        });
    }

    @Override
    public Optional<Product> find(Id productId) {
        log.debug("Loading product by id={}", productId.getValue());
        return executor.query("Product", () -> productJpaRepo.findByUuid(productId.getValue())
                .map(productJpaAssembler::toFullDomainGraph));
    }

    @Override
    public Optional<Product> find(Id productId, Id merchantId) {
        log.debug("Loading product by id={} for merchantId={}", productId.getValue(), merchantId.getValue());
        return executor.query("Product", () -> productJpaRepo
                .findByUuidAndMerchantId(productId.getValue(), merchantId.getValue())
                .map(productJpaAssembler::toFullDomainGraph));
    }

    @Override
    public Optional<Product> findByMerchantIdAndSlug(Id merchantId, String slug) {
        log.debug("Loading product by merchantId={}, slug={}", merchantId.getValue(), slug);
        return executor.query("Product", () -> productJpaRepo
                .findByMerchantIdAndSlug(merchantId.getValue(), slug)
                .map(productJpaAssembler::toFullDomainGraph));
    }

    @Override
    public boolean isSlugTaken(Id merchantId, String slug, String excludeProductUuid) {
        log.debug("Checking product slug availability for merchantId={}, slug={}, excludeProductUuid={}", merchantId.getValue(), slug, excludeProductUuid);
        return executor.query("Product", () -> productJpaRepo.isSlugTaken(merchantId.getValue(), slug, excludeProductUuid));
    }

    @Override
    public boolean isSkuTaken(Id merchantId, String sku, String excludeVariantUuid) {
        log.debug("Checking product sku availability for merchantId={}, sku={}, excludeVariantUuid={}", merchantId.getValue(), sku, excludeVariantUuid);
        return executor.query("Product", () -> productJpaRepo.isSkuTaken(merchantId.getValue(), sku, excludeVariantUuid));
    }

    @Override
    public boolean existsByCategoryIds(Collection<Id> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return false;
        }

        List<String> categoryUuids = categoryIds.stream()
                .filter(Objects::nonNull)
                .map(Id::getValue)
                .toList();

        if (categoryUuids.isEmpty()) {
            return false;
        }

        log.debug("Checking product existence for categoryIds={}", categoryUuids);
        return executor.query("Product", () -> productJpaRepo.existsByCategoryIds(categoryUuids));
    }

    @Override
    public Optional<Integer> findMaxSlugSuffix(Id merchantId, String baseSlug) {
        log.debug("Loading max slug suffix for merchantId={}, baseSlug={}", merchantId.getValue(), baseSlug);
        return executor.query("Product", () -> productJpaRepo.findMaxSlugSuffix(merchantId.getValue(), baseSlug));
    }
}
