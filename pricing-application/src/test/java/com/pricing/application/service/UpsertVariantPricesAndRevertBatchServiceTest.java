package com.pricing.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.pricing.application.model.write.PriceRuleInput;
import com.pricing.application.model.write.RevertVariantPricesBatchCommand;
import com.pricing.application.model.write.UpsertVariantPricesBatchCommand;
import com.pricing.application.model.write.UpsertVariantPricesBatchResult;
import com.pricing.domain.aggregate.PriceSet;
import com.pricing.domain.entity.Price;
import com.pricing.domain.entity.PriceRule;
import com.pricing.domain.enums.PriceRuleOperator;
import com.pricing.domain.port.outbound.PriceSetRepository;
import com.pricing.domain.port.outbound.VariantPriceSetLinkRepository;
import com.pricing.domain.valueobject.CurrencyCode;
import com.pricing.domain.valueobject.MoneyAmount;
import com.pricing.domain.valueobject.VariantPriceSetLink;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpsertVariantPricesAndRevertBatchServiceTest {

    private static final String MERCHANT_ID = "merch-1";
    private static final String PRODUCT_ID = "prod-1";
    private static final String VARIANT_ID = "var-1";
    private static final String SKU = "SKU-1";

    @Mock
    private PriceSetRepository priceSetRepository;

    @Mock
    private VariantPriceSetLinkRepository variantPriceSetLinkRepository;

    @Captor
    private ArgumentCaptor<PriceSet> priceSetCaptor;

    private UpsertVariantPricesBatchService upsertService;
    private RevertVariantPricesBatchService revertService;

    @BeforeEach
    void setUp() {
        AtomicInteger counter = new AtomicInteger(1);
        IdGenerator idGenerator = new IdGenerator() {
            @Override
            public Id generateId() {
                return new CommonId("gen-" + counter.getAndIncrement());
            }

            @Override
            public Id convertIdFrom(String value) {
                return new CommonId(value);
            }
        };
        this.upsertService = new UpsertVariantPricesBatchService(
                priceSetRepository,
                variantPriceSetLinkRepository,
                idGenerator
        );
        this.revertService = new RevertVariantPricesBatchService(
                priceSetRepository,
                variantPriceSetLinkRepository,
                idGenerator
        );
    }

    @Test
    void upsertAndRevert_whenPriceSetNewlyCreated_deletesLinkAndPriceSet() {
        when(variantPriceSetLinkRepository.findByVariantId(VARIANT_ID)).thenReturn(Optional.empty());
        when(priceSetRepository.save(any(PriceSet.class))).thenAnswer(inv -> inv.getArgument(0));

        UpsertVariantPricesBatchCommand.Line line = new UpsertVariantPricesBatchCommand.Line(
                VARIANT_ID,
                SKU,
                "Retail",
                "SGD",
                new BigDecimal("19.90"),
                1,
                null,
                List.of()
        );
        UpsertVariantPricesBatchResult upsertResult = upsertService.execute(
                new UpsertVariantPricesBatchCommand(MERCHANT_ID, PRODUCT_ID, List.of(line))
        );

        assertThat(upsertResult.pairs()).hasSize(1);
        UpsertVariantPricesBatchResult.CompensationEntry entry = upsertResult.compensationEntries().getFirst();
        assertThat(entry.createdPriceSet()).isTrue();
        assertThat(entry.createdBasePrice()).isTrue();

        Id createdSetId = new CommonId(entry.priceSetId());
        PriceSet savedSet = PriceSet.create(createdSetId, Instant.now());
        when(priceSetRepository.findById(createdSetId)).thenReturn(Optional.of(savedSet));

        revertService.execute(new RevertVariantPricesBatchCommand(MERCHANT_ID, List.of(toRevertEntry(entry))));

        verify(variantPriceSetLinkRepository).deleteByPriceSetId(entry.priceSetId());
        verify(priceSetRepository).delete(createdSetId);
    }

    @Test
    void upsertAndRevert_whenNewBasePriceAddedToExistingSet_removesOnlyAddedBasePrice() {
        Instant now = Instant.now();
        Id priceSetId = new CommonId("ps-existing");
        PriceSet existingSet = PriceSet.create(priceSetId, now);
        Price otherCurrencyPrice = Price.createBase(
                new CommonId("price-usd"),
                priceSetId,
                "USD Retail",
                CurrencyCode.of("USD"),
                MoneyAmount.of(new BigDecimal("10.00")),
                1,
                null,
                List.of()
        );
        existingSet.addPrice(otherCurrencyPrice, now);

        VariantPriceSetLink existingLink = new VariantPriceSetLink(
                VARIANT_ID,
                "ps-existing",
                PRODUCT_ID,
                SKU,
                MERCHANT_ID,
                now,
                now
        );
        when(variantPriceSetLinkRepository.findByVariantId(VARIANT_ID)).thenReturn(Optional.of(existingLink));
        when(priceSetRepository.findById(priceSetId)).thenReturn(Optional.of(existingSet));
        when(priceSetRepository.save(any(PriceSet.class))).thenAnswer(inv -> inv.getArgument(0));

        UpsertVariantPricesBatchCommand.Line line = new UpsertVariantPricesBatchCommand.Line(
                VARIANT_ID,
                SKU,
                "SGD Retail",
                "SGD",
                new BigDecimal("14.00"),
                1,
                null,
                List.of()
        );
        UpsertVariantPricesBatchResult upsertResult = upsertService.execute(
                new UpsertVariantPricesBatchCommand(MERCHANT_ID, PRODUCT_ID, List.of(line))
        );

        UpsertVariantPricesBatchResult.CompensationEntry entry = upsertResult.compensationEntries().getFirst();
        assertThat(entry.createdPriceSet()).isFalse();
        assertThat(entry.createdBasePrice()).isTrue();
        assertThat(entry.appliedPriceId()).isNotBlank();

        revertService.execute(new RevertVariantPricesBatchCommand(MERCHANT_ID, List.of(toRevertEntry(entry))));

        verify(priceSetRepository, org.mockito.Mockito.times(2)).save(priceSetCaptor.capture());
        PriceSet revertedSet = priceSetCaptor.getValue();
        assertThat(revertedSet.getPrices())
                .extracting(Price::getId)
                .containsExactly(new CommonId("price-usd"));
    }

    @Test
    void upsertAndRevert_whenExistingBasePriceOverwritten_restoresPreviousAmountAndRules() {
        Instant now = Instant.now();
        Id priceSetId = new CommonId("ps-1");
        PriceSet existingSet = PriceSet.create(priceSetId, now);
        PriceRule oldRule = new PriceRule(new CommonId("rule-1"), "customer_group", "VIP", PriceRuleOperator.EQ, 1);
        Price previousPrice = Price.createBase(
                new CommonId("price-old"),
                priceSetId,
                "Old Retail",
                CurrencyCode.of("SGD"),
                MoneyAmount.of(new BigDecimal("25.00")),
                1,
                10,
                List.of(oldRule)
        );
        existingSet.addPrice(previousPrice, now);

        VariantPriceSetLink existingLink = new VariantPriceSetLink(
                VARIANT_ID,
                "ps-1",
                PRODUCT_ID,
                SKU,
                MERCHANT_ID,
                now,
                now
        );
        when(variantPriceSetLinkRepository.findByVariantId(VARIANT_ID)).thenReturn(Optional.of(existingLink));
        when(priceSetRepository.findById(priceSetId)).thenReturn(Optional.of(existingSet));
        when(priceSetRepository.save(any(PriceSet.class))).thenAnswer(inv -> inv.getArgument(0));

        UpsertVariantPricesBatchCommand.Line line = new UpsertVariantPricesBatchCommand.Line(
                VARIANT_ID,
                SKU,
                "New Promo",
                "SGD",
                new BigDecimal("18.00"),
                1,
                10,
                List.of(new PriceRuleInput("channel", "ONLINE", "EQ", 2))
        );
        UpsertVariantPricesBatchResult upsertResult = upsertService.execute(
                new UpsertVariantPricesBatchCommand(MERCHANT_ID, PRODUCT_ID, List.of(line))
        );

        UpsertVariantPricesBatchResult.CompensationEntry entry = upsertResult.compensationEntries().getFirst();
        assertThat(entry.createdPriceSet()).isFalse();
        assertThat(entry.createdBasePrice()).isFalse();
        assertThat(entry.previousPriceId()).isEqualTo("price-old");
        assertThat(entry.previousAmount()).isEqualByComparingTo("25.00");
        assertThat(entry.previousRules()).hasSize(1);

        revertService.execute(new RevertVariantPricesBatchCommand(MERCHANT_ID, List.of(toRevertEntry(entry))));

        verify(priceSetRepository, org.mockito.Mockito.times(2)).save(priceSetCaptor.capture());
        PriceSet revertedSet = priceSetCaptor.getValue();
        Price restoredPrice = revertedSet.findMatchingBasePrice(CurrencyCode.of("SGD"), 1, 10).orElseThrow();
        assertThat(restoredPrice.getId()).isEqualTo(new CommonId("price-old"));
        assertThat(restoredPrice.getTitle()).isEqualTo("Old Retail");
        assertThat(restoredPrice.getAmount().value()).isEqualByComparingTo("25.00");
        assertThat(restoredPrice.getRules())
                .singleElement()
                .satisfies(rule -> {
                    assertThat(rule.getAttribute()).isEqualTo("customer_group");
                    assertThat(rule.getValue()).isEqualTo("VIP");
                });
    }

    private static RevertVariantPricesBatchCommand.Entry toRevertEntry(
            UpsertVariantPricesBatchResult.CompensationEntry entry
    ) {
        return new RevertVariantPricesBatchCommand.Entry(
                entry.variantId(),
                entry.sku(),
                entry.priceSetId(),
                entry.createdPriceSet(),
                entry.createdBasePrice(),
                entry.appliedPriceId(),
                entry.previousPriceId(),
                entry.previousTitle(),
                entry.previousCurrencyCode(),
                entry.previousAmount(),
                entry.previousMinQuantity(),
                entry.previousMaxQuantity(),
                entry.previousRules()
        );
    }
}
