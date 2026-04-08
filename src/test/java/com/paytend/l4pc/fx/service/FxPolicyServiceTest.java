package com.paytend.l4pc.fx.service;

import com.paytend.l4pc.fx.domain.FxPolicyRateSourceRepository;
import com.paytend.l4pc.fx.domain.FxPricingPolicyEntity;
import com.paytend.l4pc.fx.domain.FxPricingPolicyRepository;
import com.paytend.l4pc.fx.domain.FxPricingTierEntity;
import com.paytend.l4pc.fx.domain.FxPricingTierRepository;
import java.math.BigDecimal;
import com.paytend.l4pc.fx.service.event.FxEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FxPolicyServiceTest {

    @Mock
    private FxPricingPolicyRepository policyRepository;
    @Mock
    private FxPolicyRateSourceRepository sourceRepository;
    @Mock
    private FxPricingTierRepository tierRepository;
    @Mock
    private FxEventPublisher eventPublisher;

    private FxPolicyService service;

    @BeforeEach
    void setUp() {
        service = new FxPolicyService(policyRepository, sourceRepository, tierRepository, eventPublisher);
    }

    @Test
    void resolvePolicyMatch_fallsBackToGlobalDefaultWildcard() {
        FxPricingPolicyEntity globalDefault = new FxPricingPolicyEntity();
        globalDefault.setId("pol-global-default");
        globalDefault.setProductLine("GLOBAL");
        globalDefault.setScenario("DEFAULT");
        globalDefault.setPairScope("*");
        globalDefault.setStatus("ACTIVE");
        globalDefault.setVersion(1);

        when(policyRepository.findByProductLineAndScenarioAndStatus("BANK", "FX_CONVERT", "ACTIVE"))
                .thenReturn(List.of());
        when(policyRepository.findByProductLineAndScenarioAndStatus("BANK", "FX_CONVERT", "APPROVED"))
                .thenReturn(List.of());
        when(policyRepository.findByProductLineAndScenarioAndStatus("BANK", "DEFAULT", "ACTIVE"))
                .thenReturn(List.of());
        when(policyRepository.findByProductLineAndScenarioAndStatus("BANK", "DEFAULT", "APPROVED"))
                .thenReturn(List.of());
        when(policyRepository.findByProductLineAndScenarioAndStatus("GLOBAL", "DEFAULT", "ACTIVE"))
                .thenReturn(List.of(globalDefault));
        when(policyRepository.findByProductLineAndScenarioAndStatus("GLOBAL", "DEFAULT", "APPROVED"))
                .thenReturn(List.of());

        FxPolicyService.ResolvedPolicyMatch match = service.resolvePolicyMatch("BANK", "FX_CONVERT", "EUR", "USD");

        assertThat(match.policy().getId()).isEqualTo("pol-global-default");
        assertThat(match.matchStrategy()).isEqualTo("GLOBAL_DEFAULT_ALL_PAIRS");
    }

    @Test
    void create_setsDefaultNameTieringBasisAndChangeReason() {
        FxPricingPolicyEntity incoming = new FxPricingPolicyEntity();
        incoming.setProductLine("BANK");
        incoming.setScenario("FX_CONVERT");
        incoming.setPairScope("*");
        incoming.setGuardrailReferenceProvider("ECB");
        incoming.setGuardrailMaxDeviationBps(100);
        incoming.setGuardrailAction("BLOCK");

        FxPricingTierEntity tier = new FxPricingTierEntity();
        tier.setTierOrder(1);
        tier.setMinAmount(java.math.BigDecimal.ZERO);
        tier.setMaxAmount(null); // unbounded last tier
        tier.setBuyMarkupBps(10);
        tier.setSellMarkupBps(10);
        tier.setSlippageBps(5);
        tier.setEnabled(true);

        when(policyRepository.findMaxVersion("BANK", "FX_CONVERT")).thenReturn(0);
        when(policyRepository.save(any(FxPricingPolicyEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FxPricingPolicyEntity saved = service.create(incoming, List.of(), List.of(tier), "maker@paytend");

        assertThat(saved.getTieringBasis()).isEqualTo("AMOUNT_IN_BASE");
        assertThat(saved.getChangeReason()).isEqualTo("Initial policy creation");
        assertThat(saved.getName()).isEqualTo("BANK-FX_CONVERT-v1");
        assertThat(saved.getCreatedBy()).isEqualTo("maker@paytend");
    }

    @Test
    void resolvePolicyMatch_includesTimeEligibleApprovedPolicyWithoutMutation() {
        FxPricingPolicyEntity approved = new FxPricingPolicyEntity();
        approved.setId("pol-approved");
        approved.setProductLine("BANK");
        approved.setScenario("DEFAULT");
        approved.setPairScope("*");
        approved.setStatus("APPROVED");
        approved.setVersion(2);
        approved.setEffectiveAt(java.time.OffsetDateTime.now().minusMinutes(5));

        when(policyRepository.findByProductLineAndScenarioAndStatus("BANK", "FX_CONVERT", "ACTIVE"))
                .thenReturn(List.of());
        when(policyRepository.findByProductLineAndScenarioAndStatus("BANK", "FX_CONVERT", "APPROVED"))
                .thenReturn(List.of());
        when(policyRepository.findByProductLineAndScenarioAndStatus("BANK", "DEFAULT", "ACTIVE"))
                .thenReturn(List.of());
        when(policyRepository.findByProductLineAndScenarioAndStatus("BANK", "DEFAULT", "APPROVED"))
                .thenReturn(List.of(approved));

        FxPolicyService.ResolvedPolicyMatch match = service.resolvePolicyMatch("BANK", "FX_CONVERT", "EUR", "USD");

        assertThat(match.policy().getId()).isEqualTo("pol-approved");
        // Status stays APPROVED — read path does NOT mutate state
        assertThat(match.policy().getStatus()).isEqualTo("APPROVED");
        assertThat(match.matchStrategy()).isEqualTo("PRODUCT_DEFAULT_ALL_PAIRS");
        // Verify no writes happened
        verify(policyRepository, never()).save(any(FxPricingPolicyEntity.class));
    }

    @Test
    void update_copiesGovernanceAndRoundingFields() {
        FxPricingPolicyEntity existing = new FxPricingPolicyEntity();
        existing.setId("policy-1");
        existing.setProductLine("BANK");
        existing.setScenario("FX_CONVERT");
        existing.setStatus("DRAFT");

        FxPricingPolicyEntity incoming = new FxPricingPolicyEntity();
        incoming.setName("Bank convert v2");
        incoming.setPairScope("*");
        incoming.setTieringBasis("AMOUNT_IN_BASE");
        incoming.setGuardrailReferenceProvider("ECB");
        incoming.setGuardrailMaxDeviationBps(120);
        incoming.setGuardrailAction("ALLOW_WITH_FLAG");
        incoming.setChangeReason("Raise guardrail");
        incoming.setChangeRequestId("OPS-123");
        incoming.setDefaultRoundingScale(6);
        incoming.setDefaultRoundingMode("HALF_UP");
        incoming.setEffectiveAt(java.time.OffsetDateTime.parse("2026-04-03T10:15:30Z"));
        incoming.setExpiresAt(java.time.OffsetDateTime.parse("2026-12-31T23:59:59Z"));

        when(policyRepository.findById("policy-1")).thenReturn(java.util.Optional.of(existing));
        when(policyRepository.save(any(FxPricingPolicyEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FxPricingPolicyEntity updated = service.update("policy-1", incoming, List.of(), List.of(new FxPricingTierEntity()));

        assertThat(updated.getName()).isEqualTo("Bank convert v2");
        assertThat(updated.getTieringBasis()).isEqualTo("AMOUNT_IN_BASE");
        assertThat(updated.getGuardrailAction()).isEqualTo("ALLOW_WITH_FLAG");
        assertThat(updated.getChangeReason()).isEqualTo("Raise guardrail");
        assertThat(updated.getChangeRequestId()).isEqualTo("OPS-123");
        assertThat(updated.getDefaultRoundingScale()).isEqualTo(6);
        assertThat(updated.getDefaultRoundingMode()).isEqualTo("HALF_UP");
        assertThat(updated.getEffectiveAt()).isEqualTo(java.time.OffsetDateTime.parse("2026-04-03T10:15:30Z"));
        assertThat(updated.getExpiresAt()).isEqualTo(java.time.OffsetDateTime.parse("2026-12-31T23:59:59Z"));
    }

    @Test
    void submit_movesDraftToSubmitted() {
        FxPricingPolicyEntity draft = new FxPricingPolicyEntity();
        draft.setId("policy-submit");
        draft.setProductLine("BANK");
        draft.setScenario("FX_CONVERT");
        draft.setStatus("DRAFT");
        draft.setVersion(1);

        when(policyRepository.findById("policy-submit")).thenReturn(java.util.Optional.of(draft));
        when(policyRepository.save(any(FxPricingPolicyEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FxPricingPolicyEntity submitted = service.submit("policy-submit", "maker@paytend");

        assertThat(submitted.getStatus()).isEqualTo("SUBMITTED");
        assertThat(submitted.getSubmittedBy()).isEqualTo("maker@paytend");
        assertThat(submitted.getSubmittedAt()).isNotNull();
    }

    @Test
    void approve_futureEffectiveAt_movesSubmittedToApproved() {
        FxPricingPolicyEntity submitted = new FxPricingPolicyEntity();
        submitted.setId("policy-approve");
        submitted.setProductLine("BANK");
        submitted.setScenario("FX_CONVERT");
        submitted.setStatus("SUBMITTED");
        submitted.setVersion(2);

        java.time.OffsetDateTime future = java.time.OffsetDateTime.now().plusHours(2);

        when(policyRepository.findById("policy-approve")).thenReturn(java.util.Optional.of(submitted));
        // Future effectiveAt: no retirement of current ACTIVE — so no findByStatus("ACTIVE") call
        when(policyRepository.save(any(FxPricingPolicyEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FxPricingPolicyEntity approved = service.approve("policy-approve", "checker@paytend", future);

        assertThat(approved.getStatus()).isEqualTo("APPROVED");
        assertThat(approved.getApprovedBy()).isEqualTo("checker@paytend");
        assertThat(approved.getEffectiveAt()).isEqualTo(future);
    }

    @Test
    void retire_movesApprovedToRetired() {
        FxPricingPolicyEntity approved = new FxPricingPolicyEntity();
        approved.setId("policy-retire");
        approved.setProductLine("BANK");
        approved.setScenario("FX_CONVERT");
        approved.setStatus("APPROVED");
        approved.setVersion(3);

        when(policyRepository.findById("policy-retire")).thenReturn(java.util.Optional.of(approved));
        when(policyRepository.save(any(FxPricingPolicyEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FxPricingPolicyEntity retired = service.retire("policy-retire");

        assertThat(retired.getStatus()).isEqualTo("RETIRED");
        assertThat(retired.getExpiresAt()).isNotNull();
    }

    @Test
    void update_rejectsNonDraftPolicy() {
        FxPricingPolicyEntity submitted = new FxPricingPolicyEntity();
        submitted.setId("policy-locked");
        submitted.setProductLine("BANK");
        submitted.setScenario("FX_CONVERT");
        submitted.setStatus("SUBMITTED");

        when(policyRepository.findById("policy-locked")).thenReturn(java.util.Optional.of(submitted));

        assertThatThrownBy(() -> service.update("policy-locked", new FxPricingPolicyEntity(), List.of(), List.of()))
                .isInstanceOf(com.paytend.l4pc.fx.domain.ApiException.class)
                .hasMessageContaining("only DRAFT policies can be updated");
        verify(policyRepository, never()).save(any(FxPricingPolicyEntity.class));
    }
}
