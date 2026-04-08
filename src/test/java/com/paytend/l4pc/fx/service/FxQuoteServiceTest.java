package com.paytend.l4pc.fx.service;

import com.paytend.l4pc.fx.domain.FxPolicyRateSourceEntity;
import com.paytend.l4pc.fx.domain.FxPricingPolicyEntity;
import com.paytend.l4pc.fx.domain.FxPricingTierEntity;
import com.paytend.l4pc.fx.domain.FxQuoteEntity;
import com.paytend.l4pc.fx.domain.FxQuoteRepository;
import com.paytend.l4pc.fx.domain.FxRateEvidenceRepository;
import com.paytend.l4pc.fx.service.event.FxEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FxQuoteServiceTest {

    @Mock
    private FxPolicyService policyService;
    @Mock
    private FxAggregationEngine aggregationEngine;
    @Mock
    private FxKillSwitchService killSwitchService;
    @Mock
    private FxRateProviderRegistry rateProviderRegistry;
    @Mock
    private FxQuoteRepository quoteRepository;
    @Mock
    private FxRateEvidenceRepository evidenceRepository;
    @Mock
    private FxEventPublisher eventPublisher;
    @Mock
    private FxMetrics metrics;

    private FxQuoteService service;

    @BeforeEach
    void setUp() {
        service = new FxQuoteService(
                policyService,
                aggregationEngine,
                killSwitchService,
                rateProviderRegistry,
                quoteRepository,
                evidenceRepository,
                eventPublisher,
                metrics);
    }

    @Test
    void quote_usesAmountInBaseTieringAndSpecFormula() {
        FxPricingPolicyEntity policy = new FxPricingPolicyEntity();
        policy.setId("policy-1");
        policy.setProductLine("BANK");
        policy.setScenario("FX_CONVERT");
        policy.setVersion(3);
        policy.setGuardrailReferenceProvider("ECB");
        policy.setGuardrailMaxDeviationBps(100);
        policy.setGuardrailAction("BLOCK");
        policy.setDefaultRoundingScale(6);
        policy.setDefaultRoundingMode("HALF_UP");

        FxPricingTierEntity tier1 = tier("tier-1", 1, "0", "1000", 30, 30, 5);
        FxPricingTierEntity tier2 = tier("tier-2", 2, "1000", null, 12, 18, 2);
        List<FxPricingTierEntity> tiers = List.of(tier1, tier2);

        FxPolicyRateSourceEntity source = new FxPolicyRateSourceEntity();
        source.setProvider("ECB");
        source.setWeight(new BigDecimal("1.0"));
        source.setMaxAgeMs(30_000);
        source.setPriority(1);

        OffsetDateTime providerTs = OffsetDateTime.now().minusSeconds(1);
        FxRateEvidenceRecord evidence = new FxRateEvidenceRecord(
                "ECB", new BigDecimal("2.00000000"), providerTs, true, null, false, BigDecimal.ZERO, new BigDecimal("1.0"));
        FxAggregationResult aggregation = new FxAggregationResult(
                new BigDecimal("2.00000000"),
                new BigDecimal("5.0"),
                FxMarketState.NORMAL,
                List.of(evidence));

        when(killSwitchService.isActive("BANK", "FX_CONVERT", "EUR", "USD")).thenReturn(false);
        when(policyService.resolvePolicyMatch("BANK", "FX_CONVERT", "EUR", "USD"))
                .thenReturn(new FxPolicyService.ResolvedPolicyMatch(policy, "EXACT"));
        when(policyService.getSourcesByPolicyId("policy-1")).thenReturn(List.of(source));
        when(policyService.getTiersByPolicyId("policy-1")).thenReturn(tiers);
        when(aggregationEngine.aggregate(List.of(source), policy, "EUR", "USD")).thenReturn(aggregation);
        when(rateProviderRegistry.fetchRate("ECB", "EUR", "USD"))
                .thenReturn(Optional.of(new FxRawRateQuote("ECB", new BigDecimal("2.00000000"), providerTs)));
        when(quoteRepository.save(any(FxQuoteEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FxQuoteEntity quote = service.quote(
                "BANK", "FX_CONVERT", "EUR", "USD",
                new BigDecimal("4000.00"), "USD", "BUY",
                "entity-1", "trace-12345678", "req-1", 10000);

        assertThat(quote.getTierId()).isEqualTo("tier-2");
        assertThat(quote.getBuyMarkupBps()).isEqualTo(12);
        assertThat(quote.getSellMarkupBps()).isEqualTo(18);
        assertThat(quote.getSlippageBps()).isEqualTo(2);
        assertThat(quote.getBuyRate()).isEqualByComparingTo("2.002800");
        assertThat(quote.getSellRate()).isEqualByComparingTo("1.996000");
        assertThat(quote.getAppliedRate()).isEqualByComparingTo("2.002800");
        assertThat(quote.getProviderTimestamp()).isEqualTo(providerTs);
    }

    @Test
    void validate_returnsAmountMismatchWhenExpectedPayloadChanged() {
        FxQuoteEntity quote = new FxQuoteEntity();
        quote.setId("quote-1");
        quote.setAmount(new BigDecimal("100.00"));
        quote.setAmountCurrency("EUR");
        quote.setTtlExpiresAt(OffsetDateTime.now().plusSeconds(10));
        quote.setPolicyId("policy-1");

        FxPricingPolicyEntity activePolicy = new FxPricingPolicyEntity();
        activePolicy.setId("policy-1");
        activePolicy.setStatus("ACTIVE");

        when(quoteRepository.findById("quote-1")).thenReturn(Optional.of(quote));
        when(policyService.getById("policy-1")).thenReturn(activePolicy);

        FxQuoteService.ValidateResult result = service.validate(
                "quote-1",
                new BigDecimal("101.00"),
                "EUR",
                "trace-12345678");

        assertThat(result.isValid()).isFalse();
        assertThat(result.getReasonCode()).isEqualTo("FX_QUOTE_AMOUNT_MISMATCH");
        verify(eventPublisher).publish(any());
        verify(evidenceRepository, never()).save(any());
    }

    @Test
    void validate_returnsExpiredWhenQuoteTtlElapsed() {
        FxQuoteEntity quote = new FxQuoteEntity();
        quote.setId("quote-expired");
        quote.setAmount(new BigDecimal("100.00"));
        quote.setAmountCurrency("EUR");
        quote.setTtlExpiresAt(OffsetDateTime.now().minusSeconds(1));

        when(quoteRepository.findById("quote-expired")).thenReturn(Optional.of(quote));

        FxQuoteService.ValidateResult result = service.validate(
                "quote-expired", new BigDecimal("100.00"), "EUR", "trace-expired");

        assertThat(result.isValid()).isFalse();
        assertThat(result.getReasonCode()).isEqualTo("FX_QUOTE_EXPIRED");
    }

    @Test
    void validate_returnsRevokedWhenPolicyRetired() {
        FxQuoteEntity quote = new FxQuoteEntity();
        quote.setId("quote-revoked");
        quote.setAmount(new BigDecimal("100.00"));
        quote.setAmountCurrency("EUR");
        quote.setTtlExpiresAt(OffsetDateTime.now().plusSeconds(10));
        quote.setPolicyId("policy-retired");

        FxPricingPolicyEntity retiredPolicy = new FxPricingPolicyEntity();
        retiredPolicy.setId("policy-retired");
        retiredPolicy.setStatus("RETIRED");

        when(quoteRepository.findById("quote-revoked")).thenReturn(Optional.of(quote));
        when(policyService.getById("policy-retired")).thenReturn(retiredPolicy);

        FxQuoteService.ValidateResult result = service.validate(
                "quote-revoked", new BigDecimal("100.00"), "EUR", "trace-revoked");

        assertThat(result.isValid()).isFalse();
        assertThat(result.getReasonCode()).isEqualTo("FX_QUOTE_REVOKED");
    }

    @Test
    void quote_throwsWhenKillSwitchActive() {
        when(killSwitchService.isActive("BANK", "FX_CONVERT", "EUR", "USD")).thenReturn(true);

        assertThatThrownBy(() -> service.quote(
                "BANK", "FX_CONVERT", "EUR", "USD",
                new BigDecimal("100.00"), "EUR", "BUY",
                "entity-1", "trace-1", "req-1", 10000))
                .isInstanceOf(com.paytend.l4pc.fx.domain.ApiException.class)
                .hasMessageContaining("FX quoting is disabled");
    }

    private FxPricingTierEntity tier(String id, int order, String min, String max,
                                     int buyMarkupBps, int sellMarkupBps, int slippageBps) {
        FxPricingTierEntity tier = new FxPricingTierEntity();
        tier.setId(id);
        tier.setTierOrder(order);
        tier.setMinAmount(new BigDecimal(min));
        tier.setMaxAmount(max != null ? new BigDecimal(max) : null);
        tier.setBuyMarkupBps(buyMarkupBps);
        tier.setSellMarkupBps(sellMarkupBps);
        tier.setSlippageBps(slippageBps);
        tier.setEnabled(true);
        return tier;
    }
}
