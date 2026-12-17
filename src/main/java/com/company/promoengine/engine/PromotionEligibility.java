
package com.company.promoengine.engine;

import com.company.promoengine.domain.PromotionRule;
import java.time.Instant;
import java.util.Set;

final class PromotionEligibility {

    private PromotionEligibility() {}

    static String checkValidityWindow(
            PromotionRule rule,
            Instant evaluationTimestamp
    ) {

        if (evaluationTimestamp == null) {
            return "Evaluation timestamp is missing";
        }

        if (rule.validFrom() != null
                && rule.validTo() != null
                && rule.validFrom().isAfter(rule.validTo())) {
            return "Promotion validity window is inverted";
        }

        if (rule.validFrom() != null
                && evaluationTimestamp.isBefore(rule.validFrom())) {
            return "Promotion is not yet valid";
        }

        if (rule.validTo() != null
                && evaluationTimestamp.isAfter(rule.validTo())) {
            return "Promotion has expired";
        }

        return null;
    }

    static String checkExclusiveGroup(
            PromotionRule rule,
            Set<String> claimedGroups
    ) {
        String group = rule.exclusiveGroup();

        if (group == null || group.isBlank()) {
            return null;
        }

        if (claimedGroups.contains(group)) {
            return "Another promotion in this exclusive group has already been applied";
        }

        return null;
    }

    static String checkPreconditions(
            PromotionRule rule,
            Instant evaluationTimestamp,
            Set<String> claimedGroups
    ) {
        // 1. Check validity window.
        String reason = checkValidityWindow(rule, evaluationTimestamp);
        if (reason != null) {
            return reason;
        }

        // 2. Check exclusive group.
        reason = checkExclusiveGroup(rule, claimedGroups);
        if (reason != null) {
            return reason;
        }

        // 3. Validate promotion configuration.
        return PromotionValidator.validate(rule);
    }

}
