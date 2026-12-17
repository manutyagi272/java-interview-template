package com.company.promoengine.engine;

import com.company.promoengine.domain.Money;
import com.company.promoengine.domain.PromotionRule;

import java.math.BigDecimal;
import java.util.*;

final class CartPercentageApplier {

    private CartPercentageApplier() {
    }

    static BigDecimal calculateDiscount(
            BigDecimal eligibleSubtotal,
            PromotionRule rule
    ) {
        BigDecimal percentage = rule.discountConfig().percentage();

        BigDecimal discount = eligibleSubtotal
                .multiply(percentage)
                .divide(Money.ONE_HUNDRED, 2, Money.ROUNDING);

        return Money.of(discount.min(eligibleSubtotal));
    }


    static List<PricingUnit> eligibleUnits(
            List<PricingUnit> units,
            PromotionRule rule
    ) {
        if (!Boolean.FALSE.equals(rule.stackableWithItemPromos())) {
            return List.copyOf(units);
        }

        Set<Integer> discountedLineIndexes = new HashSet<>();

        for (PricingUnit unit : units) {
            if (unit.itemDiscounted()) {
                discountedLineIndexes.add(unit.lineIndex());
            }
        }

        return units.stream()
                .filter(unit -> !discountedLineIndexes.contains(unit.lineIndex()))
                .toList();
    }

    static BigDecimal eligibleSubtotal(List<PricingUnit> eligibleUnits) {
        return eligibleUnits.stream()
                .map(PricingUnit::currentPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }


    static Map<Integer, BigDecimal> allocateDiscount(
            List<PricingUnit> eligibleUnits,
            BigDecimal totalDiscount
    ) {
        Map<Integer, BigDecimal> lineValues = new LinkedHashMap<>();

        for (PricingUnit unit : eligibleUnits) {
            lineValues.merge(
                    unit.lineIndex(),
                    unit.currentPrice(),
                    BigDecimal::add
            );
        }

        List<Integer> lineIndexes = new ArrayList<>(lineValues.keySet());

        List<BigDecimal> allocations = DiscountAllocator.allocate(
                new ArrayList<>(lineValues.values()),
                totalDiscount
        );

        Map<Integer, BigDecimal> discountsByLine = new LinkedHashMap<>();

        for (int i = 0; i < lineIndexes.size(); i++) {
            discountsByLine.put(lineIndexes.get(i), allocations.get(i));
        }

        return discountsByLine;
    }

    static void applyDiscounts(
            List<PricingUnit> eligibleUnits,
            Map<Integer, BigDecimal> discountsByLine
    ) {
        for (Map.Entry<Integer, BigDecimal> entry : discountsByLine.entrySet()) {
            int lineIndex = entry.getKey();
            BigDecimal lineDiscount = entry.getValue();

            List<PricingUnit> lineUnits = eligibleUnits.stream()
                    .filter(unit -> unit.lineIndex() == lineIndex)
                    .toList();

            List<BigDecimal> unitPrices = lineUnits.stream()
                    .map(PricingUnit::currentPrice)
                    .toList();

            List<BigDecimal> unitDiscounts =
                    DiscountAllocator.allocate(unitPrices, lineDiscount);

            for (int i = 0; i < lineUnits.size(); i++) {
                PricingUnit unit = lineUnits.get(i);
                BigDecimal newPrice = unit.currentPrice()
                        .subtract(unitDiscounts.get(i));

                unit.currentPrice(Money.of(newPrice));
            }
        }
    }
}
