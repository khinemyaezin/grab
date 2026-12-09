package com.pricing.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.pricing.application.model.write.RevertVariantPricesBatchCommand;
import com.pricing.application.port.inbound.RevertVariantPricesBatchUseCase;
import com.pricing.application.util.PricingResultMapper;
import com.pricing.domain.aggregate.PriceSet;
import com.pricing.domain.entity.Price;
import com.pricing.domain.entity.PriceRule;
import com.pricing.domain.port.outbound.PriceSetRepository;
import com.pricing.domain.port.outbound.VariantPriceSetLinkRepository;
import com.pricing.domain.valueobject.CurrencyCode;
import com.pricing.domain.valueobject.MoneyAmount;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class RevertVariantPricesBatchService implements RevertVariantPricesBatchUseCase {

    private final PriceSetRepository priceSetRepository;
    private final VariantPriceSetLinkRepository variantPriceSetLinkRepository;
    private final IdGenerator idGenerator;

    public RevertVariantPricesBatchService(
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
    public void execute(RevertVariantPricesBatchCommand command) {
        List<RevertVariantPricesBatchCommand.Entry> entries = command.entries();
        if (entries == null || entries.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (RevertVariantPricesBatchCommand.Entry entry : entries) {
            if (entry.priceSetId() == null || entry.priceSetId().isBlank()) {
                continue;
            }
            Id priceSetId = idGenerator.convertIdFrom(entry.priceSetId());
            if (entry.createdPriceSet()) {
                variantPriceSetLinkRepository.deleteByPriceSetId(entry.priceSetId());
                Optional<PriceSet> existing = priceSetRepository.findById(priceSetId);
                if (existing.isPresent()) {
                    priceSetRepository.delete(priceSetId);
                }
                continue;
            }
            Optional<PriceSet> priceSetOpt = priceSetRepository.findById(priceSetId);
            if (priceSetOpt.isEmpty()) {
                continue;
            }
            PriceSet priceSet = priceSetOpt.get();
            if (entry.createdBasePrice()) {
                if (entry.appliedPriceId() != null && !entry.appliedPriceId().isBlank()) {
                    Id appliedId = idGenerator.convertIdFrom(entry.appliedPriceId());
                    if (priceSet.findPrice(appliedId).isPresent()) {
                        priceSet.removePrice(appliedId, now);
                        priceSetRepository.save(priceSet);
                    }
                }
                continue;
            }
            restorePreviousBasePrice(priceSet, entry, now);
        }
    }

    private void restorePreviousBasePrice(
            PriceSet priceSet,
            RevertVariantPricesBatchCommand.Entry entry,
            Instant now
    ) {
        Id priceSetId = priceSet.getId();
        Id targetPriceId = entry.previousPriceId() != null && !entry.previousPriceId().isBlank()
                ? idGenerator.convertIdFrom(entry.previousPriceId())
                : idGenerator.generateId();
        CurrencyCode currency = CurrencyCode.of(entry.previousCurrencyCode());
        MoneyAmount amount = MoneyAmount.of(entry.previousAmount());
        List<PriceRule> rules = PricingResultMapper.toRules(idGenerator, entry.previousRules());
        Price restored = Price.createBase(
                targetPriceId,
                priceSetId,
                entry.previousTitle(),
                currency,
                amount,
                entry.previousMinQuantity(),
                entry.previousMaxQuantity(),
                rules
        );
        if (priceSet.findPrice(targetPriceId).isPresent()) {
            priceSet.replacePrice(restored, now);
        } else {
            priceSet.applyBasePrice(restored, now);
        }
        priceSetRepository.save(priceSet);
    }
}
