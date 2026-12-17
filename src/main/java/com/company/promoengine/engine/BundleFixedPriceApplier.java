
package com.company.promoengine.engine;

import com.company.promoengine.domain.BundleComponent;
import com.company.promoengine.domain.Money;
import com.company.promoengine.domain.PromotionRule;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class BundleFixedPriceApplier {

    private BundleFixedPriceApplier() {
    }

    private record BundlePlan(
            List<PricingUnit> units,
            BigDecimal savings
    ) {
    }

    static BigDecimal apply(
            List<PricingUnit> units,
            PromotionRule rule
    ) {
        List<BundleComponent> components =
                rule.conditions().components();

        BigDecimal bundlePrice =
                rule.discountConfig().bundlePrice();

        Map<String, List<PricingUnit>> unitsBySku =
                new LinkedHashMap<>();

        for (BundleComponent component : components) {
            unitsBySku.put(component.sku(), new ArrayList<>());
        }

        for (PricingUnit unit : units) {
            if (!unit.bundled()
                    && unitsBySku.containsKey(unit.sku())) {
                unitsBySku.get(unit.sku()).add(unit);
            }
        }

        int completeBundles = Integer.MAX_VALUE;

        for (BundleComponent component : components) {
            int available =
                    unitsBySku.get(component.sku()).size();

            int possibleBundles =
                    available / component.quantity();

            completeBundles =
                    Math.min(completeBundles, possibleBundles);
        }

        if (completeBundles == 0) {
            return Money.ZERO;
        }

        // First pass: prepare every complete bundle.
        List<BundlePlan> plans = new ArrayList<>();
        BigDecimal totalDiscount = BigDecimal.ZERO;

        for (int bundleIndex = 0;
             bundleIndex < completeBundles;
             bundleIndex++) {

            List<PricingUnit> bundleUnits = new ArrayList<>();

            for (BundleComponent component : components) {
                List<PricingUnit> availableUnits =
                        unitsBySku.get(component.sku());

                int start =
                        bundleIndex * component.quantity();

                int end = start + component.quantity();

                bundleUnits.addAll(
                        availableUnits.subList(start, end)
                );
            }

            List<BigDecimal> prices = bundleUnits.stream()
                    .map(PricingUnit::currentPrice)
                    .toList();

            BigDecimal bundleValue = prices.stream()
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal savings = Money.of(
                    bundleValue.subtract(bundlePrice)
            );

            if (savings.signum() < 0) {
                savings = Money.ZERO;
            }

            plans.add(new BundlePlan(
                    List.copyOf(bundleUnits),
                    savings
            ));

            totalDiscount = totalDiscount.add(savings);
        }

        // Do not mutate units if the entire promotion has no savings.
        if (totalDiscount.signum() <= 0) {
            return Money.ZERO;
        }

        // Second pass: apply savings and consume all complete bundles.
        for (BundlePlan plan : plans) {
            List<PricingUnit> bundleUnits = plan.units();

            List<BigDecimal> prices = bundleUnits.stream()
                    .map(PricingUnit::currentPrice)
                    .toList();

            List<BigDecimal> discounts =
                    plan.savings().signum() > 0
                            ? DiscountAllocator.allocate(
                            prices, plan.savings())
                            : prices.stream()
                            .map(price -> Money.ZERO)
                            .toList();

            for (int i = 0; i < bundleUnits.size(); i++) {
                PricingUnit unit = bundleUnits.get(i);

                BigDecimal unitDiscount = discounts.get(i);

                unit.currentPrice(Money.of(
                        unit.currentPrice().subtract(unitDiscount)
                ));

                unit.bundled(true);

                if (unitDiscount.signum() > 0) {
                    unit.itemDiscounted(true);
                }
            }
        }

        return Money.of(totalDiscount);
    }
}
