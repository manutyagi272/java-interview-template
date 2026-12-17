
package com.company.promoengine.engine;

import com.company.promoengine.domain.Cart;
import com.company.promoengine.domain.Money;
import com.company.promoengine.domain.PromotionRule;

import java.math.BigDecimal;

final class CouponPaymentApplier {

    private CouponPaymentApplier() {
    }

    static boolean matches(Cart cart, PromotionRule rule) {
        String requiredCoupon = rule.conditions().couponCode();

        if (cart.couponCode() == null
                || !requiredCoupon.equalsIgnoreCase(cart.couponCode())) {
            return false;
        }

        String requiredPayment = rule.conditions().paymentMethod();

        if (requiredPayment != null) {
            return cart.paymentMethod() != null
                    && requiredPayment.equalsIgnoreCase(cart.paymentMethod());
        }

        return true;
    }

    static BigDecimal calculateDiscount(
            BigDecimal eligibleSubtotal,
            PromotionRule rule
    ) {
        if (eligibleSubtotal.signum() <= 0) {
            return Money.ZERO;
        }

        BigDecimal discount;

        if (rule.discountConfig().percentage() != null) {
            discount = eligibleSubtotal
                    .multiply(rule.discountConfig().percentage())
                    .divide(Money.ONE_HUNDRED, 2, Money.ROUNDING);
        } else {
            discount = rule.discountConfig().amount();
        }

        return Money.of(discount.min(eligibleSubtotal));
    }
}
