
package com.company.promoengine.engine;

import com.company.promoengine.domain.Money;
import com.company.promoengine.domain.PromotionRule;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

final class BuyXGetCheapestFreeApplier {

    private BuyXGetCheapestFreeApplier() {
    }

    // Find units whose SKUs match the promotion configuration.
    static List<PricingUnit> eligibleUnits(
            List<PricingUnit> units,
            PromotionRule rule
    ) {
        List<String> skus = rule.conditions().skus();

        return units.stream()
                .filter(unit -> skus.contains(unit.sku()))
                .filter(unit -> !unit.bundled())
                .toList();
    }

    // Apply the Buy X Get Cheapest Y Free promotion.
    static BigDecimal apply(
            List<PricingUnit> eligibleUnits,
            PromotionRule rule
    ) {
        int buyQuantity = rule.discountConfig().buyQuantity();
        int freeQuantity = rule.discountConfig().freeQuantity();

        int groupSize = buyQuantity + freeQuantity;

        // Calculate how many complete promotion groups exist.
        int completeGroups = eligibleUnits.size() / groupSize;

        // Calculate how many units should become free.
        int unitsToMakeFree = completeGroups * freeQuantity;

        if (unitsToMakeFree == 0) {
            return Money.ZERO;
        }

        // Copy the list so the original unit ordering is not changed.
        List<PricingUnit> cheapestUnits =
                new ArrayList<>(eligibleUnits);

        // Sort by price, then original line index, then unit index.
        cheapestUnits.sort((a, b) -> {
            int result = a.currentPrice().compareTo(b.currentPrice());

            if (result == 0) {
                result = Integer.compare(a.lineIndex(), b.lineIndex());
            }

            if (result == 0) {
                result = Integer.compare(a.unitIndex(), b.unitIndex());
            }

            return result;
        });

        // Keep only the units that qualify for free pricing.
        cheapestUnits = cheapestUnits.subList(0, unitsToMakeFree);

        BigDecimal totalDiscount = BigDecimal.ZERO;

        for (PricingUnit unit : cheapestUnits) {

            BigDecimal previousPrice = unit.currentPrice();

            totalDiscount = totalDiscount.add(previousPrice);

            // Make this unit free.
            unit.currentPrice(BigDecimal.ZERO.setScale(2));

            // Mark the original line as having an item-level discount.
            if (previousPrice.signum() > 0) {
                unit.itemDiscounted(true);
            }
        }

        return Money.of(totalDiscount);
    }
}
