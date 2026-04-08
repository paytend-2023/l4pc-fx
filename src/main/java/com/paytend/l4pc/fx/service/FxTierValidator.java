package com.paytend.l4pc.fx.service;

import com.paytend.l4pc.fx.domain.ApiException;
import com.paytend.l4pc.fx.domain.FxPricingTierEntity;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

/**
 * Validates tier configuration for an FX pricing policy.
 *
 * Rules enforced (per spec v2.0 §4):
 *  1. Tiers must cover all amounts — no gaps between consecutive tiers
 *  2. Tiers must not overlap
 *  3. BPS values must not be negative
 *  4. Last tier must have max_amount = null (unbounded)
 */
public final class FxTierValidator {

    private FxTierValidator() {}

    public static void validate(List<FxPricingTierEntity> tiers) {
        if (tiers == null || tiers.isEmpty()) {
            throw new ApiException("FX_INVALID_TIER_CONFIG", "at least one tier is required");
        }

        List<FxPricingTierEntity> sorted = tiers.stream()
                .sorted(Comparator.comparing(FxPricingTierEntity::getMinAmount))
                .toList();

        for (int i = 0; i < sorted.size(); i++) {
            FxPricingTierEntity tier = sorted.get(i);

            // Rule 3: BPS non-negative
            if (tier.getBuyMarkupBps() < 0) {
                throw new ApiException("FX_INVALID_TIER_CONFIG",
                        "buyMarkupBps must not be negative in tier " + tier.getId());
            }
            if (tier.getSellMarkupBps() < 0) {
                throw new ApiException("FX_INVALID_TIER_CONFIG",
                        "sellMarkupBps must not be negative in tier " + tier.getId());
            }
            if (tier.getSlippageBps() < 0) {
                throw new ApiException("FX_INVALID_TIER_CONFIG",
                        "slippageBps must not be negative in tier " + tier.getId());
            }

            // Rule 1 & 2: no gaps, no overlaps between consecutive tiers
            if (i > 0) {
                FxPricingTierEntity prev = sorted.get(i - 1);
                BigDecimal prevMax = prev.getMaxAmount();
                if (prevMax == null) {
                    throw new ApiException("FX_INVALID_TIER_CONFIG",
                            "only the last tier may have unbounded max_amount; tier "
                                    + prev.getId() + " has null max but is not last");
                }
                if (prevMax.compareTo(tier.getMinAmount()) != 0) {
                    throw new ApiException("FX_INVALID_TIER_CONFIG",
                            "gap or overlap between tier " + prev.getId()
                                    + " (max=" + prevMax + ") and tier " + tier.getId()
                                    + " (min=" + tier.getMinAmount() + ")");
                }
            }

            // Rule 4: last tier must be unbounded
            if (i == sorted.size() - 1 && tier.getMaxAmount() != null) {
                throw new ApiException("FX_INVALID_TIER_CONFIG",
                        "last tier " + tier.getId() + " must have max_amount = null (unbounded)");
            }
        }
    }
}
