package com.paytend.l4pc.fx.web;

import com.paytend.l4pc.fx.api.FxPolicyResolveResponse;
import com.paytend.l4pc.fx.api.FxQuoteRequest;
import com.paytend.l4pc.fx.api.FxQuoteValidateRequest;
import com.paytend.l4pc.fx.api.FxQuoteValidateResponse;
import com.paytend.l4pc.fx.api.FxHealthResponse;
import com.paytend.l4pc.fx.api.FxMetadataPairsResponse;
import com.paytend.l4pc.fx.domain.FxPricingPolicyEntity;
import com.paytend.l4pc.fx.domain.FxQuoteEntity;
import com.paytend.l4pc.fx.domain.FxRateEvidenceRepository;
import com.paytend.l4pc.fx.service.FxPolicyService;
import com.paytend.l4pc.fx.service.FxQuoteService;
import com.paytend.l4pc.fx.service.FxRateProviderRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FxQuoteControllerTest {

    private FxQuoteService quoteService;
    private FxPolicyService policyService;
    private FxRateEvidenceRepository evidenceRepository;
    private FxRateProviderRegistry rateProviderRegistry;
    private FxQuoteController controller;

    @BeforeEach
    void setUp() {
        quoteService = mock(FxQuoteService.class);
        policyService = mock(FxPolicyService.class);
        evidenceRepository = mock(FxRateEvidenceRepository.class);
        rateProviderRegistry = mock(FxRateProviderRegistry.class);
        controller = new FxQuoteController(quoteService, policyService, evidenceRepository, rateProviderRegistry);
    }

    @Test
    void resolvePolicy_returnsServicePayload() {
        FxPolicyResolveResponse response = new FxPolicyResolveResponse();
        response.setResolved(true);
        response.setResolutionId("res-1");

        FxPolicyResolveResponse.Match match = new FxPolicyResolveResponse.Match();
        match.setPolicyId("pol-1");
        match.setTierId("tier-1");
        match.setAmountInBase(new BigDecimal("100.00"));
        response.setMatch(match);

        when(quoteService.resolvePolicy(
                eq("BANK"), eq("FX_CONVERT"), eq("EUR"), eq("USD"),
                eq(new BigDecimal("100.00")), eq("EUR"), eq("BUY")))
                .thenReturn(response);

        com.paytend.l4pc.fx.api.FxPolicyResolveRequest request = new com.paytend.l4pc.fx.api.FxPolicyResolveRequest();
        request.setProductLine("BANK");
        request.setScenario("FX_CONVERT");
        request.setBaseCurrency("EUR");
        request.setQuoteCurrency("USD");
        request.setAmount(new BigDecimal("100.00"));
        request.setAmountCurrency("EUR");
        request.setSide("BUY");

        FxPolicyResolveResponse actual = controller.resolvePolicy(request).getBody();

        assertThat(actual).isNotNull();
        assertThat(actual.isResolved()).isTrue();
        assertThat(actual.getResolutionId()).isEqualTo("res-1");
        assertThat(actual.getMatch().getPolicyId()).isEqualTo("pol-1");
        assertThat(actual.getMatch().getTierId()).isEqualTo("tier-1");
    }

    @Test
    void validateQuote_returnsStructuredReasonCode() {
        FxQuoteEntity currentQuote = new FxQuoteEntity();
        currentQuote.setId("quote-1");
        currentQuote.setBaseCurrency("EUR");
        currentQuote.setQuoteCurrency("USD");
        currentQuote.setSide("BUY");
        currentQuote.setAmount(new BigDecimal("100.00"));
        currentQuote.setAmountCurrency("EUR");
        currentQuote.setCreatedAt(OffsetDateTime.now());
        currentQuote.setTtlExpiresAt(OffsetDateTime.now().plusSeconds(30));
        currentQuote.setBuyRate(new BigDecimal("1.100000"));
        currentQuote.setSellRate(new BigDecimal("1.090000"));
        currentQuote.setAppliedRate(new BigDecimal("1.100000"));
        currentQuote.setMidRate(new BigDecimal("1.095000"));
        currentQuote.setPolicyId("pol-1");
        currentQuote.setPolicyVersion(1);
        currentQuote.setTierId("tier-1");
        currentQuote.setBuyMarkupBps(30);
        currentQuote.setSellMarkupBps(30);
        currentQuote.setSlippageBps(5);

        when(quoteService.validate(eq("quote-1"), eq(new BigDecimal("101.00")), eq("EUR"), eq("trace-1")))
                .thenReturn(new FxQuoteService.ValidateResult(false, "FX_QUOTE_AMOUNT_MISMATCH", currentQuote));
        when(evidenceRepository.findByQuoteIdOrderByProviderAsc("quote-1")).thenReturn(List.of());

        FxQuoteValidateRequest request = new FxQuoteValidateRequest();
        request.setQuoteId("quote-1");
        request.setExpectedAmount(new BigDecimal("101.00"));
        request.setExpectedAmountCurrency("EUR");
        FxQuoteRequest.Trace trace = new FxQuoteRequest.Trace();
        trace.setTraceId("trace-1");
        request.setTrace(trace);

        FxQuoteValidateResponse response = controller.validateQuote(request).getBody();

        assertThat(response).isNotNull();
        assertThat(response.isValid()).isFalse();
        assertThat(response.getReasonCode()).isEqualTo("FX_QUOTE_AMOUNT_MISMATCH");
        assertThat(response.getCurrentQuote()).isNotNull();
        assertThat(response.getCurrentQuote().getQuoteId()).isEqualTo("quote-1");
    }

    @Test
    void health_returnsProviderRegistrySnapshot() {
        when(rateProviderRegistry.getRegisteredProviders()).thenReturn(List.of("ECB", "BOC"));

        FxHealthResponse body = controller.health().getBody();

        assertThat(body).isNotNull();
        assertThat(body.getStatus()).isEqualTo("UP");
        assertThat(body.getProviders()).isEqualTo(List.of("ECB", "BOC"));
        assertThat(body.getTimestamp()).isNotNull();
    }

    @Test
    void metadataPairs_returnsPairsFromActivePolicies() {
        when(rateProviderRegistry.getRegisteredProviders()).thenReturn(List.of("ECB", "BOC"));

        FxPricingPolicyEntity active = new FxPricingPolicyEntity();
        active.setId("pol-1");
        active.setStatus("ACTIVE");
        active.setProductLine("XPAY");
        active.setScenario("CARD_AUTH");
        active.setPairScope("EUR/USD,EUR/GBP");

        FxPricingPolicyEntity draft = new FxPricingPolicyEntity();
        draft.setId("pol-2");
        draft.setStatus("DRAFT");
        draft.setProductLine("BANK");
        draft.setScenario("FX_CONVERT");
        draft.setPairScope("*");

        when(policyService.listAll()).thenReturn(List.of(active, draft));

        FxMetadataPairsResponse body = controller.metadataPairs().getBody();

        assertThat(body).isNotNull();
        assertThat(body.getProviders()).isEqualTo(List.of("ECB", "BOC"));
        // Only ACTIVE policy pairs should appear
        assertThat(body.getPairs()).hasSize(2);
        assertThat(body.getPairs().get(0).getPair()).isEqualTo("EUR/USD");
        assertThat(body.getPairs().get(0).getPolicyId()).isEqualTo("pol-1");
        assertThat(body.getPairs().get(1).getPair()).isEqualTo("EUR/GBP");
    }
}
