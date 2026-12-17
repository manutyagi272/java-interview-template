
package com.company.promoengine.engine;

import com.company.promoengine.domain.PromotionRule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class PromotionSorter {

    private PromotionSorter() {
    }

    static List<PromotionRule> sort(List<PromotionRule> promotions) {
        List<PromotionRule> sorted = new ArrayList<>(promotions);

        sorted.sort(
                Comparator.comparingInt(PromotionRule::priority)
                        .thenComparing(PromotionRule::id)
        );

        return sorted;
    }
}
