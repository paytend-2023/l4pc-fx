package com.paytend.l4pc.fx.web;

import com.paytend.l4pc.fx.api.FxKillSwitchResponse;
import com.paytend.l4pc.fx.api.FxPolicyRequest;
import com.paytend.l4pc.fx.api.FxPolicyResponse;
import com.paytend.l4pc.fx.api.FxRateSourceRequest;
import com.paytend.l4pc.fx.api.FxTierRequest;
import com.paytend.l4pc.fx.domain.FxKillSwitchEntity;
import com.paytend.l4pc.fx.domain.FxMockRateRepository;
import com.paytend.l4pc.fx.domain.FxPolicyRateSourceEntity;
import com.paytend.l4pc.fx.domain.FxPricingPolicyEntity;
import com.paytend.l4pc.fx.domain.FxPricingTierEntity;
import com.paytend.l4pc.fx.domain.FxQuoteRepository;
import com.paytend.l4pc.fx.domain.FxRateEvidenceRepository;
import com.paytend.l4pc.fx.service.FxKillSwitchService;
import com.paytend.l4pc.fx.service.FxPolicyService;
import com.paytend.l4pc.fx.service.FxQuoteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FxAdminControllerTest {

    private FxPolicyService policyService;
    private FxKillSwitchService killSwitchService;
    private FxQuoteService quoteService;
    private FxRateEvidenceRepository evidenceRepository;
    private FxMockRateRepository mockRateRepository;
    private FxQuoteRepository quoteRepository;
    private FxAdminController controller;

    @BeforeEach
    void setUp() {
        policyService = mock(FxPolicyService.class);
        killSwitchService = mock(FxKillSwitchService.class);
        quoteService = mock(FxQuoteService.class);
        evidenceRepository = mock(FxRateEvidenceRepository.class);
        mockRateRepository = mock(FxMockRateRepository.class);
        quoteRepository = mock(FxQuoteRepository.class);
        controller = new FxAdminController(
                policyService, killSwitchService, quoteService, evidenceRepository, mockRateRepository, quoteRepository);
    }

    @Test
    void restoreKillSwitch_forwardsScopedBodyToService() {
        FxKillSwitchEntity ks = new FxKillSwitchEntity();
        ks.setId("ks-1");
        ks.setProductLine("XPAY");
        ks.setScopeType("PAIR");
        ks.setScenario("CARD_AUTH");
        ks.setPair("EUR/USD");
        ks.setActive(false);
        ks.setRestoredBy("unknown");
        ks.setRestoredAt(OffsetDateTime.now());
        ks.setUpdatedAt(OffsetDateTime.now());

        when(killSwitchService.restore(
                eq("XPAY"), eq("PAIR"), eq("CARD_AUTH"), eq("EUR/USD"), eq("unknown")))
                .thenReturn(ks);

        FxKillSwitchResponse response = controller.restoreKillSwitch(
                "XPAY",
                Map.of("scopeType", "PAIR", "scenario", "CARD_AUTH", "pair", "EUR/USD"),
                null
        ).getBody();

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo("ks-1");
        assertThat(response.getScopeType()).isEqualTo("PAIR");
        assertThat(response.getScenario()).isEqualTo("CARD_AUTH");
        assertThat(response.getPair()).isEqualTo("EUR/USD");
    }

    @Test
    void createPolicy_mapsRequestIntoServicePayload() {
        FxPolicyRequest request = policyRequest("Initial rollout", 30, 35, 5);

        FxPricingPolicyEntity saved = new FxPricingPolicyEntity();
        saved.setId("pol-1");
        saved.setProductLine("BANK");
        saved.setName("BANK-FX_CONVERT-standard");
        saved.setScenario("FX_CONVERT");
        saved.setPairScope("*");
        saved.setStatus("DRAFT");
        saved.setVersion(1);
        saved.setTieringBasis("AMOUNT_IN_BASE");
        saved.setGuardrailReferenceProvider("ECB");
        saved.setGuardrailMaxDeviationBps(100);
        saved.setGuardrailAction("BLOCK");
        saved.setCreatedAt(OffsetDateTime.now());
        saved.setChangeReason("Initial rollout");

        when(policyService.create(any(), any(), any(), eq("unknown"))).thenReturn(saved);
        when(policyService.getSourcesByPolicyId("pol-1")).thenReturn(List.of(sourceEntity()));
        when(policyService.getTiersByPolicyId("pol-1")).thenReturn(List.of(tierEntity("tier-1", 30, 35, 5)));

        FxPolicyResponse response = controller.createPolicy(request, null).getBody();

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo("pol-1");
        assertThat(response.getChangeReason()).isEqualTo("Initial rollout");
        assertThat(response.getRateSources()).hasSize(1);
        assertThat(response.getTiers()).hasSize(1);
        assertThat(response.getTiers().get(0).buyMarkupBps).isEqualTo(30);
        assertThat(response.getTiers().get(0).sellMarkupBps).isEqualTo(35);
    }

    @Test
    void updatePolicy_returnsUpdatedTierConfiguration() {
        FxPolicyRequest request = policyRequest("Tighten spread", 12, 18, 2);

        FxPricingPolicyEntity updated = new FxPricingPolicyEntity();
        updated.setId("pol-2");
        updated.setProductLine("BANK");
        updated.setName("BANK-FX_CONVERT-standard");
        updated.setScenario("FX_CONVERT");
        updated.setPairScope("*");
        updated.setStatus("DRAFT");
        updated.setVersion(2);
        updated.setTieringBasis("AMOUNT_IN_BASE");
        updated.setGuardrailReferenceProvider("ECB");
        updated.setGuardrailMaxDeviationBps(80);
        updated.setGuardrailAction("ALLOW_WITH_FLAG");
        updated.setCreatedAt(OffsetDateTime.now());
        updated.setChangeReason("Tighten spread");

        when(policyService.update(eq("pol-2"), any(), any(), any())).thenReturn(updated);
        when(policyService.getSourcesByPolicyId("pol-2")).thenReturn(List.of(sourceEntity()));
        when(policyService.getTiersByPolicyId("pol-2")).thenReturn(List.of(tierEntity("tier-2", 12, 18, 2)));

        FxPolicyResponse response = controller.updatePolicy("pol-2", request).getBody();

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo("pol-2");
        assertThat(response.getChangeReason()).isEqualTo("Tighten spread");
        assertThat(response.getGuardrailAction()).isEqualTo("ALLOW_WITH_FLAG");
        assertThat(response.getTiers().get(0).slippageBps).isEqualTo(2);
    }

    private FxPolicyRequest policyRequest(String changeReason, int buyMarkupBps, int sellMarkupBps, int slippageBps) {
        FxPolicyRequest request = new FxPolicyRequest();
        request.setProductLine("BANK");
        request.setName("BANK-FX_CONVERT-standard");
        request.setScenario("FX_CONVERT");
        request.setPairScope("*");
        request.setTieringBasis("AMOUNT_IN_BASE");
        request.setGuardrailReferenceProvider("ECB");
        request.setGuardrailMaxDeviationBps(100);
        request.setGuardrailAction("BLOCK");
        request.setChangeReason(changeReason);
        request.setDefaultRoundingScale(6);
        request.setDefaultRoundingMode("HALF_UP");

        FxRateSourceRequest source = new FxRateSourceRequest();
        source.setProvider("ECB");
        source.setWeight(new BigDecimal("1.0"));
        source.setMaxAgeMs(30000);
        source.setPriority(1);
        request.setRateSources(List.of(source));

        FxTierRequest tier = new FxTierRequest();
        tier.setTierOrder(1);
        tier.setMinAmount(BigDecimal.ZERO);
        tier.setMaxAmount(new BigDecimal("10000"));
        tier.setBuyMarkupBps(buyMarkupBps);
        tier.setSellMarkupBps(sellMarkupBps);
        tier.setSlippageBps(slippageBps);
        tier.setEnabled(true);
        request.setTiers(List.of(tier));
        return request;
    }

    private FxPolicyRateSourceEntity sourceEntity() {
        FxPolicyRateSourceEntity source = new FxPolicyRateSourceEntity();
        source.setId("src-1");
        source.setPolicyId("pol");
        source.setProvider("ECB");
        source.setWeight(new BigDecimal("1.0"));
        source.setMaxAgeMs(30000);
        source.setPriority(1);
        return source;
    }

    private FxPricingTierEntity tierEntity(String id, int buyMarkupBps, int sellMarkupBps, int slippageBps) {
        FxPricingTierEntity tier = new FxPricingTierEntity();
        tier.setId(id);
        tier.setPolicyId("pol");
        tier.setTierOrder(1);
        tier.setMinAmount(BigDecimal.ZERO);
        tier.setMaxAmount(new BigDecimal("10000"));
        tier.setBuyMarkupBps(buyMarkupBps);
        tier.setSellMarkupBps(sellMarkupBps);
        tier.setSlippageBps(slippageBps);
        tier.setEnabled(true);
        return tier;
    }
}
