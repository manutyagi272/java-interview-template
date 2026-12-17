
package com.company.promoengine.engine;

import com.company.promoengine.domain.PromotionRule;
import com.company.promoengine.domain.RuleType;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PromotionEligibilityTest {

    private final Instant start = Instant.parse("2026-01-01T00:00:00Z");
    private final Instant end = Instant.parse("2026-12-31T23:59:59Z");

    @Test
    void acceptsTimestampAtStartBoundary() {
        assertNull(PromotionEligibility.checkValidityWindow(
                rule(start, end), start));
    }

    @Test
    void acceptsTimestampAtEndBoundary() {
        assertNull(PromotionEligibility.checkValidityWindow(
                rule(start, end), end));
    }

    @Test
    void rejectsTimestampBeforeStart() {
        String reason = PromotionEligibility.checkValidityWindow(
                rule(start, end),
                start.minusSeconds(1));

        assertEquals("Promotion is not yet valid", reason);
    }

    @Test
    void rejectsTimestampAfterEnd() {
        String reason = PromotionEligibility.checkValidityWindow(
                rule(start, end),
                end.plusSeconds(1));

        assertEquals("Promotion has expired", reason);
    }

    @Test
    void rejectsInvertedValidityWindow() {
        String reason = PromotionEligibility.checkValidityWindow(
                rule(end, start), start);

        assertEquals("Promotion validity window is inverted", reason);
    }

    private PromotionRule rule(Instant validFrom, Instant validTo) {
        return new PromotionRule(
                "test-rule",
                "Test rule",
                RuleType.CART_PERCENTAGE_OFF,
                1,
                null,
                null,
                validFrom,
                validTo,
                null,
                null
        );
    }



    @Test
    void allowsPromotionWhenExclusiveGroupIsNotClaimed() {
        PromotionRule rule = ruleWithGroup("SUMMER");

        String reason = PromotionEligibility.checkExclusiveGroup(
                rule, Set.of()
        );

        assertNull(reason);
    }

    @Test
    void skipsPromotionWhenExclusiveGroupIsAlreadyClaimed() {
        PromotionRule rule = ruleWithGroup("SUMMER");

        String reason = PromotionEligibility.checkExclusiveGroup(
                rule, Set.of("SUMMER")
        );

        assertEquals(
                "Another promotion in this exclusive group has already been applied",
                reason
        );
    }

    @Test
    void allowsPromotionWhenExclusiveGroupIsNull() {
        PromotionRule rule = ruleWithGroup(null);

        String reason = PromotionEligibility.checkExclusiveGroup(
                rule, Set.of("SUMMER")
        );

        assertNull(reason);
    }

    private PromotionRule ruleWithGroup(String group) {
        return new PromotionRule(
                "test-rule",
                "Test rule",
                RuleType.CART_PERCENTAGE_OFF,
                1,
                group,
                null,
                null,
                null,
                null,
                null
        );
    }



    @Test
    void validityFailureTakesPrecedenceOverOtherFailures() {
        PromotionRule rule = rule(start, end);

        String reason = PromotionEligibility.checkPreconditions(
                rule,
                start.minusSeconds(1),
                Set.of("SUMMER")
        );

        assertEquals("Promotion is not yet valid", reason);
    }

    @Test
    void exclusiveGroupFailureTakesPrecedenceOverConfigurationFailure() {
        PromotionRule rule = ruleWithGroup("SUMMER");

        String reason = PromotionEligibility.checkPreconditions(
                rule,
                start,
                Set.of("SUMMER")
        );

        assertEquals(
                "Another promotion in this exclusive group has already been applied",
                reason
        );
    }

    @Test
    void configurationValidationRunsAfterEarlierChecksPass() {
        PromotionRule rule = ruleWithGroup(null);

        String reason = PromotionEligibility.checkPreconditions(
                rule,
                start,
                Set.of()
        );

        assertEquals("Discount configuration is missing", reason);
    }
}
