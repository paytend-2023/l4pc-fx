package com.paytend.l4pc.fx.web;

import com.paytend.l4pc.fx.api.FxPolicyResolveRequest;
import com.paytend.l4pc.fx.api.FxPolicyResolveResponse;
import com.paytend.l4pc.fx.api.FxQuoteRequest;
import com.paytend.l4pc.fx.api.FxQuoteResponse;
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
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/l4pc/fx/v1")
public class FxQuoteController {

    private final FxQuoteService quoteService;
    private final FxPolicyService policyService;
    private final FxRateEvidenceRepository evidenceRepository;
    private final FxRateProviderRegistry rateProviderRegistry;

    public FxQuoteController(FxQuoteService quoteService,
                             FxPolicyService policyService,
                             FxRateEvidenceRepository evidenceRepository,
                             FxRateProviderRegistry rateProviderRegistry) {
        this.quoteService = quoteService;
        this.policyService = policyService;
        this.evidenceRepository = evidenceRepository;
        this.rateProviderRegistry = rateProviderRegistry;
    }

    @PostMapping("/quote")
    public ResponseEntity<FxQuoteResponse> quote(@Valid @RequestBody FxQuoteRequest req) {
        FxQuoteEntity entity = quoteService.quote(
                req.getProductLine(), req.getScenario(),
                req.getBaseCurrency(), req.getQuoteCurrency(),
                req.getAmount(), req.getAmountCurrency(),
                req.getSide(), req.getEntityId(),
                req.getTraceId(), req.getRequestId(), req.getQuoteTtlMs());
        return ResponseEntity.ok(FxQuoteResponse.from(entity,
                evidenceRepository.findByQuoteIdOrderByProviderAsc(entity.getId())));
    }

    @GetMapping("/quotes/{quoteId}")
    public ResponseEntity<FxQuoteResponse> getQuote(@PathVariable String quoteId) {
        FxQuoteEntity entity = quoteService.getById(quoteId);
        return ResponseEntity.ok(FxQuoteResponse.from(entity,
                evidenceRepository.findByQuoteIdOrderByProviderAsc(entity.getId())));
    }

    @GetMapping("/quote/{id}")
    public ResponseEntity<FxQuoteResponse> getQuoteLegacy(@PathVariable String id) {
        return getQuote(id);
    }

    @PostMapping("/quote:validate")
    public ResponseEntity<FxQuoteValidateResponse> validateQuote(
            @Valid @RequestBody FxQuoteValidateRequest request) {
        FxQuoteService.ValidateResult result = quoteService.validate(
                request.getQuoteId(),
                request.getExpectedAmount(),
                request.getExpectedAmountCurrency(),
                request.getTrace() != null ? request.getTrace().getTraceId() : null);
        FxQuoteValidateResponse response = new FxQuoteValidateResponse();
        response.setValid(result.isValid());
        response.setReasonCode(result.getReasonCode());
        if (result.currentQuote() != null) {
            response.setCurrentQuote(FxQuoteResponse.from(result.currentQuote(),
                    evidenceRepository.findByQuoteIdOrderByProviderAsc(result.currentQuote().getId())));
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/policy:resolve")
    public ResponseEntity<FxPolicyResolveResponse> resolvePolicy(
            @Valid @RequestBody FxPolicyResolveRequest request) {
        return ResponseEntity.ok(quoteService.resolvePolicy(
                request.getProductLine(),
                request.getScenario(),
                request.getBaseCurrency(),
                request.getQuoteCurrency(),
                request.getAmount(),
                request.getAmountCurrency(),
                request.getSide()));
    }

    @GetMapping("/health")
    public ResponseEntity<FxHealthResponse> health() {
        return ResponseEntity.ok(FxHealthResponse.of("UP", rateProviderRegistry.getRegisteredProviders()));
    }

    @GetMapping("/metadata/pairs")
    public ResponseEntity<FxMetadataPairsResponse> metadataPairs() {
        List<FxPricingPolicyEntity> policies = policyService.listAll();
        List<FxMetadataPairsResponse.PairInfo> pairs = new ArrayList<>();
        for (FxPricingPolicyEntity p : policies) {
            if (!"ACTIVE".equals(p.getStatus())) continue;
            String scope = p.getPairScope();
            if ("*".equals(scope)) {
                pairs.add(FxMetadataPairsResponse.PairInfo.of(
                        "*", p.getProductLine(), p.getScenario(), p.getId()));
            } else {
                for (String pair : scope.split(",")) {
                    pairs.add(FxMetadataPairsResponse.PairInfo.of(
                            pair.trim(), p.getProductLine(), p.getScenario(), p.getId()));
                }
            }
        }
        return ResponseEntity.ok(FxMetadataPairsResponse.of(
                rateProviderRegistry.getRegisteredProviders(), pairs));
    }
}
