
package com.company.promoengine.engine;

import com.company.promoengine.domain.Money;
import com.company.promoengine.domain.PromotionRule;
import com.company.promoengine.domain.SpendTier;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

final class TieredSpendApplier {

    private TieredSpendApplier() {
    }

    static SpendTier selectTier(
            BigDecimal eligibleSubtotal,
            PromotionRule rule
    ) {
        return rule.discountConfig().tiers().stream()
                .filter(tier ->
                        tier.minSubtotal().compareTo(eligibleSubtotal) <= 0)
                .max(Comparator.comparing(SpendTier::minSubtotal))
                .orElse(null);
    }

    static BigDecimal calculateDiscount(
            BigDecimal eligibleSubtotal,
            SpendTier tier
    ) {
        if (tier == null || eligibleSubtotal.signum() <= 0) {
            return Money.ZERO;
        }

        BigDecimal discount;

        if (tier.percentage() != null) {
            discount = eligibleSubtotal
                    .multiply(tier.percentage())
                    .divide(Money.ONE_HUNDRED, 2, Money.ROUNDING);
        } else {
            discount = tier.amount();
        }

        return Money.of(discount.min(eligibleSubtotal));
    }
}
