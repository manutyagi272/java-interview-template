package com.company.promoengine.engine;

import com.company.promoengine.domain.Money;
import com.company.promoengine.domain.PromotionRule;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

final class CategoryPercentageApplier {

    private CategoryPercentageApplier() {
    }

    static List<PricingUnit> eligibleUnits(
            List<PricingUnit> units,
            PromotionRule rule
    ) {
        String category = rule.conditions().category();

        return units.stream()
                .filter(unit -> category.equals(unit.category()))
                .filter(unit -> !unit.bundled())
                .toList();
    }

    static Map<Integer, BigDecimal> calculateLineDiscounts(
            List<PricingUnit> eligibleUnits,
            PromotionRule rule
    ) {
        Map<Integer, BigDecimal> lineValues = new java.util.LinkedHashMap<>();

        for (PricingUnit unit : eligibleUnits) {
            lineValues.merge(
                    unit.lineIndex(),
                    unit.currentPrice(),
                    BigDecimal::add
            );
        }

        Map<Integer, BigDecimal> lineDiscounts = new java.util.LinkedHashMap<>();

        BigDecimal percentage = rule.discountConfig().percentage();

        for (Map.Entry<Integer, BigDecimal> entry : lineValues.entrySet()) {
            BigDecimal discount = entry.getValue()
                    .multiply(percentage)
                    .divide(Money.ONE_HUNDRED, 2, Money.ROUNDING)
                    .min(entry.getValue());

            lineDiscounts.put(entry.getKey(), Money.of(discount));
        }

        BigDecimal total = lineDiscounts.values().stream()
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal cap = rule.discountConfig().maxDiscountAmount();

        if (cap != null && total.compareTo(cap) > 0) {
            List<BigDecimal> cappedAllocations = DiscountAllocator.allocate(
                    new java.util.ArrayList<>(lineDiscounts.values()),
                    Money.of(cap)
            );

            int index = 0;
            for (Integer lineIndex : lineDiscounts.keySet()) {
                lineDiscounts.put(lineIndex, cappedAllocations.get(index++));
            }
        }

        return lineDiscounts;
    }

    static void applyDiscount(
            List<PricingUnit> eligibleUnits,
            Map<Integer, BigDecimal> discountsByLine
    ) {
        CartPercentageApplier.applyDiscounts(
                eligibleUnits,
                discountsByLine
        );

        for (Map.Entry<Integer, BigDecimal> entry : discountsByLine.entrySet()) {
            if (entry.getValue().signum() > 0) {
                int lineIndex = entry.getKey();

                eligibleUnits.stream()
                        .filter(unit -> unit.lineIndex() == lineIndex)
                        .forEach(unit -> unit.itemDiscounted(true));
            }
        }
    }
}
