
package com.company.promoengine.engine;

import com.company.promoengine.domain.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PromotionValidatorTest {

    @Test
    void acceptsCouponWithPercentageDiscount() {
        PromotionRule rule = couponRule(
                new BigDecimal("10"), null
        );

        assertNull(PromotionValidator.validate(rule));
    }

    @Test
    void rejectsCouponWithBothPercentageAndAmount() {
        PromotionRule rule = couponRule(
                new BigDecimal("10"), new BigDecimal("50")
        );

        assertEquals(
                "Exactly one of percentage or amount must be configured",
                PromotionValidator.validate(rule)
        );
    }

    private PromotionRule couponRule(BigDecimal percentage, BigDecimal amount) {
        RuleConditions conditions = new RuleConditions(
                null, null, "SAVE10", null, null
        );

        DiscountConfig config = new DiscountConfig(
                percentage, amount, null, null, null, null, null
        );

        return new PromotionRule(
                "coupon-1",
                "Test coupon",
                RuleType.COUPON_PAYMENT_OFF,
                1,
                null,
                null,
                null,
                null,
                conditions,
                config
        );
    }
}
