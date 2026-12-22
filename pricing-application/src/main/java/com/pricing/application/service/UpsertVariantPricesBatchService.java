package com.pricing.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.pricing.application.model.write.PriceRuleInput;
import com.pricing.application.model.write.UpsertVariantPricesBatchCommand;
import com.pricing.application.model.write.UpsertVariantPricesBatchResult;
import com.pricing.application.port.inbound.UpsertVariantPricesBatchUseCase;
import com.pricing.application.util.PricingResultMapper;
import com.pricing.domain.aggregate.PriceSet;
import com.pricing.domain.entity.Price;
import com.pricing.domain.entity.PriceRule;
import com.pricing.domain.policy.C2cPricingPolicy;
import com.pricing.domain.port.outbound.PriceSetRepository;
import com.pricing.domain.port.outbound.VariantPriceSetLinkRepository;
import com.pricing.domain.valueobject.CurrencyCode;
import com.pricing.domain.valueobject.MoneyAmount;
import com.pricing.domain.valueobject.VariantPriceSetLink;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class UpsertVariantPricesBatchService implements UpsertVariantPricesBatchUseCase {

    private final PriceSetRepository priceSetRepository;
    private final VariantPriceSetLinkRepository variantPriceSetLinkRepository;
    private final IdGenerator idGenerator;

    public UpsertVariantPricesBatchService(
            PriceSetRepository priceSetRepository,
            VariantPriceSetLinkRepository variantPriceSetLinkRepository,
            IdGenerator idGenerator
    ) {
        this.priceSetRepository = Objects.requireNonNull(priceSetRepository, "priceSetRepository");
        this.variantPriceSetLinkRepository = Objects.requireNonNull(
                variantPriceSetLinkRepository,
                "variantPriceSetLinkRepository"
        );
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator");
    }

    @Override
    public UpsertVariantPricesBatchResult execute(UpsertVariantPricesBatchCommand command) {
        String merchantId = command.merchantId();
        String productId = command.productId();
        List<UpsertVariantPricesBatchCommand.Line> lines = command.lines();
        List<UpsertVariantPricesBatchResult.AssignedPair> pairs = new ArrayList<>();
        List<UpsertVariantPricesBatchResult.CompensationEntry> compensationEntries = new ArrayList<>();
        Instant now = Instant.now();

        if (lines != null) {
            for (UpsertVariantPricesBatchCommand.Line line : lines) {
                Optional<VariantPriceSetLink> existingLinkOpt =
                        variantPriceSetLinkRepository.findByVariantId(line.variantId());
                Optional<PriceSet> existingPriceSetOpt = resolveExistingPriceSet(existingLinkOpt);
                if (existingPriceSetOpt.isEmpty()) {
                    UpsertOutcome created = createAssignment(merchantId, productId, line, now);
                    pairs.add(created.pair());
                    compensationEntries.add(created.entry());
                } else {
                    VariantPriceSetLink existingLink = existingLinkOpt.orElseThrow();
                    PriceSet existingPriceSet = existingPriceSetOpt.orElseThrow();
                    UpsertOutcome updated = updateAssignment(
                            merchantId,
                            productId,
                            line,
                            existingPriceSet,
                            existingLink,
                            now
                    );
                    pairs.add(updated.pair());
                    compensationEntries.add(updated.entry());
                }
            }
        }

        return new UpsertVariantPricesBatchResult(List.copyOf(pairs), List.copyOf(compensationEntries));
    }

    private Optional<PriceSet> resolveExistingPriceSet(Optional<VariantPriceSetLink> existingLinkOpt) {
        if (existingLinkOpt.isEmpty()) {
            return Optional.empty();
        }
        VariantPriceSetLink link = existingLinkOpt.get();
        Id priceSetId = idGenerator.convertIdFrom(link.priceSetId());
        return priceSetRepository.findById(priceSetId);
    }

    private UpsertOutcome createAssignment(
            String merchantId,
            String productId,
            UpsertVariantPricesBatchCommand.Line line,
            Instant now
    ) {
        Id newPriceSetId = idGenerator.generateId();
        PriceSet priceSet = PriceSet.create(newPriceSetId, now);
        Price basePrice = toBasePrice(line, priceSet.getId());
        priceSet.addPrice(basePrice, now);
        PriceSet saved = priceSetRepository.save(priceSet);
        String priceSetIdValue = saved.getId().getValue();
        VariantPriceSetLink link = new VariantPriceSetLink(
                line.variantId(),
                priceSetIdValue,
                productId,
                line.sku(),
                merchantId,
                now,
                now
        );
        variantPriceSetLinkRepository.save(link);
        String appliedPriceId = basePrice.getId().getValue();
        UpsertVariantPricesBatchResult.AssignedPair pair = new UpsertVariantPricesBatchResult.AssignedPair(
                line.variantId(),
                line.sku(),
                priceSetIdValue
        );
        UpsertVariantPricesBatchResult.CompensationEntry entry =
                new UpsertVariantPricesBatchResult.CompensationEntry(
                        line.variantId(),
                        line.sku(),
                        priceSetIdValue,
                        true,
                        true,
                        appliedPriceId,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        List.of()
                );
        return new UpsertOutcome(pair, entry);
    }

    private UpsertOutcome updateAssignment(
            String merchantId,
            String productId,
            UpsertVariantPricesBatchCommand.Line line,
            PriceSet priceSet,
            VariantPriceSetLink existingLink,
            Instant now
    ) {
        CurrencyCode currency = CurrencyCode.of(line.currencyCode());
        Optional<Price> previousOpt = priceSet.findMatchingBasePrice(
                currency,
                line.minQuantity(),
                line.maxQuantity()
        );
        UpsertVariantPricesBatchResult.CompensationEntry entry;
        Price candidate = toBasePrice(line, priceSet.getId());
        if (previousOpt.isPresent()) {
            Price prev = previousOpt.get();
            List<PriceRuleInput> previousRules = toRuleInputs(prev.getRules());
            String prevPriceId = prev.getId().getValue();
            String prevTitle = prev.getTitle();
            String prevCurrency = prev.getCurrencyCode().value();
            BigDecimal prevAmount = prev.getAmount().value();
            Integer prevMinQuantity = prev.getMinQuantity();
            Integer prevMaxQuantity = prev.getMaxQuantity();
            Price applied = priceSet.applyBasePrice(candidate, now);
            PriceSet saved = priceSetRepository.save(priceSet);
            String priceSetIdValue = saved.getId().getValue();
            saveLink(merchantId, productId, line, priceSetIdValue, existingLink.createdAt(), now);
            entry = new UpsertVariantPricesBatchResult.CompensationEntry(
                    line.variantId(),
                    line.sku(),
                    priceSetIdValue,
                    false,
                    false,
                    applied.getId().getValue(),
                    prevPriceId,
                    prevTitle,
                    prevCurrency,
                    prevAmount,
                    prevMinQuantity,
                    prevMaxQuantity,
                    previousRules
            );
            UpsertVariantPricesBatchResult.AssignedPair pair = new UpsertVariantPricesBatchResult.AssignedPair(
                    line.variantId(),
                    line.sku(),
                    priceSetIdValue
            );
            return new UpsertOutcome(pair, entry);
        }

        Price applied = priceSet.applyBasePrice(candidate, now);
        PriceSet saved = priceSetRepository.save(priceSet);
        String priceSetIdValue = saved.getId().getValue();
        saveLink(merchantId, productId, line, priceSetIdValue, existingLink.createdAt(), now);
        entry = new UpsertVariantPricesBatchResult.CompensationEntry(
                line.variantId(),
                line.sku(),
                priceSetIdValue,
                false,
                true,
                applied.getId().getValue(),
                null,
                null,
                null,
                null,
                null,
                null,
                List.of()
        );
        UpsertVariantPricesBatchResult.AssignedPair pair = new UpsertVariantPricesBatchResult.AssignedPair(
                line.variantId(),
                line.sku(),
                priceSetIdValue
        );
        return new UpsertOutcome(pair, entry);
    }

    private void saveLink(
            String merchantId,
            String productId,
            UpsertVariantPricesBatchCommand.Line line,
            String priceSetId,
            Instant createdAt,
            Instant updatedAt
    ) {
        Instant effectiveCreatedAt = createdAt == null ? updatedAt : createdAt;
        VariantPriceSetLink link = new VariantPriceSetLink(
                line.variantId(),
                priceSetId,
                productId,
                line.sku(),
                merchantId,
                effectiveCreatedAt,
                updatedAt
        );
        variantPriceSetLinkRepository.save(link);
    }

    private Price toBasePrice(UpsertVariantPricesBatchCommand.Line line, Id priceSetId) {
        MoneyAmount amount = MoneyAmount.of(line.amount());
        C2cPricingPolicy.validatePositiveConsumerPrice(amount);
        return Price.createBase(
                idGenerator.generateId(),
                priceSetId,
                line.title(),
                CurrencyCode.of(line.currencyCode()),
                amount,
                line.minQuantity(),
                line.maxQuantity(),
                PricingResultMapper.toRules(idGenerator, line.rules())
        );
    }

    private static List<PriceRuleInput> toRuleInputs(List<PriceRule> rules) {
        if (rules == null || rules.isEmpty()) {
            return List.of();
        }
        List<PriceRuleInput> mapped = new ArrayList<>(rules.size());
        for (PriceRule rule : rules) {
            PriceRuleInput item = new PriceRuleInput(
                    rule.getAttribute(),
                    rule.getValue(),
                    rule.getOperator().name(),
                    rule.getPriority()
            );
            mapped.add(item);
        }
        return List.copyOf(mapped);
    }

    private record UpsertOutcome(
            UpsertVariantPricesBatchResult.AssignedPair pair,
            UpsertVariantPricesBatchResult.CompensationEntry entry
    ) {}
}
