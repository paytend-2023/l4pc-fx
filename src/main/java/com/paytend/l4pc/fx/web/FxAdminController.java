package com.paytend.l4pc.fx.web;

import com.paytend.l4pc.fx.api.FxKillSwitchResponse;
import com.paytend.l4pc.fx.api.FxMockRateResponse;
import com.paytend.l4pc.fx.api.FxPolicyRequest;
import com.paytend.l4pc.fx.api.FxPolicyResponse;
import com.paytend.l4pc.fx.api.FxQuoteResponse;
import com.paytend.l4pc.fx.domain.FxKillSwitchEntity;
import com.paytend.l4pc.fx.domain.FxMockRateRepository;
import com.paytend.l4pc.fx.domain.FxPolicyRateSourceEntity;
import com.paytend.l4pc.fx.domain.FxPricingPolicyEntity;
import com.paytend.l4pc.fx.domain.FxPricingTierEntity;
import com.paytend.l4pc.fx.domain.FxQuoteEntity;
import com.paytend.l4pc.fx.domain.FxQuoteRepository;
import com.paytend.l4pc.fx.domain.FxRateEvidenceEntity;
import com.paytend.l4pc.fx.domain.FxRateEvidenceRepository;
import com.paytend.l4pc.fx.service.FxKillSwitchService;
import com.paytend.l4pc.fx.service.FxPolicyService;
import com.paytend.l4pc.fx.service.FxQuoteService;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/l4pc/fx/v1/admin")
public class FxAdminController {

    private final FxPolicyService policyService;
    private final FxKillSwitchService killSwitchService;
    private final FxQuoteService quoteService;
    private final FxRateEvidenceRepository evidenceRepository;
    private final FxMockRateRepository mockRateRepository;
    private final FxQuoteRepository quoteRepository;

    public FxAdminController(FxPolicyService policyService,
                             FxKillSwitchService killSwitchService,
                             FxQuoteService quoteService,
                             FxRateEvidenceRepository evidenceRepository,
                             FxMockRateRepository mockRateRepository,
                             FxQuoteRepository quoteRepository) {
        this.policyService = policyService;
        this.killSwitchService = killSwitchService;
        this.quoteService = quoteService;
        this.evidenceRepository = evidenceRepository;
        this.mockRateRepository = mockRateRepository;
        this.quoteRepository = quoteRepository;
    }

    // ── Policy Management ─────────────────────────────────────────────────────

    @GetMapping("/policies")
    public ResponseEntity<List<FxPolicyResponse>> listPolicies() {
        List<FxPricingPolicyEntity> policies = policyService.listAll();
        List<String> policyIds = policies.stream().map(FxPricingPolicyEntity::getId).collect(Collectors.toList());
        var sourcesMap = policyService.getSourcesByPolicyIds(policyIds);
        var tiersMap = policyService.getTiersByPolicyIds(policyIds);
        List<FxPolicyResponse> responses = policies.stream()
                .map(p -> FxPolicyResponse.from(p,
                        sourcesMap.getOrDefault(p.getId(), List.of()),
                        tiersMap.getOrDefault(p.getId(), List.of())))
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @PostMapping("/policies")
    public ResponseEntity<FxPolicyResponse> createPolicy(
            @Valid @RequestBody FxPolicyRequest req,
            @AuthenticationPrincipal OidcUser user) {

        FxPricingPolicyEntity policy = mapToEntity(req);
        List<FxPolicyRateSourceEntity> sources = mapSources(req);
        List<FxPricingTierEntity> tiers = mapTiers(req);

        String createdBy = user != null ? user.getEmail() : "unknown";
        FxPricingPolicyEntity saved = policyService.create(policy, sources, tiers, createdBy);
        return ResponseEntity.ok(FxPolicyResponse.from(saved,
                policyService.getSourcesByPolicyId(saved.getId()),
                policyService.getTiersByPolicyId(saved.getId())));
    }

    @GetMapping("/policies/{id}")
    public ResponseEntity<FxPolicyResponse> getPolicy(@PathVariable String id) {
        FxPricingPolicyEntity policy = policyService.getById(id);
        return ResponseEntity.ok(FxPolicyResponse.from(policy,
                policyService.getSourcesByPolicyId(id),
                policyService.getTiersByPolicyId(id)));
    }

    @PutMapping("/policies/{id}")
    public ResponseEntity<FxPolicyResponse> updatePolicy(
            @PathVariable String id,
            @Valid @RequestBody FxPolicyRequest req) {
        FxPricingPolicyEntity updated = policyService.update(id, mapToEntity(req), mapSources(req), mapTiers(req));
        return ResponseEntity.ok(FxPolicyResponse.from(updated,
                policyService.getSourcesByPolicyId(id),
                policyService.getTiersByPolicyId(id)));
    }

    /** DRAFT → SUBMITTED (Finding #7 state machine) */
    @PostMapping("/policies/{id}:submit")
    public ResponseEntity<FxPolicyResponse> submitPolicy(
            @PathVariable String id,
            @AuthenticationPrincipal OidcUser user) {
        String submitter = user != null ? user.getEmail() : "unknown";
        FxPricingPolicyEntity policy = policyService.submit(id, submitter);
        return ResponseEntity.ok(FxPolicyResponse.from(policy,
                policyService.getSourcesByPolicyId(id),
                policyService.getTiersByPolicyId(id)));
    }

    /** Legacy path — redirect */
    @PostMapping("/policies/{id}/submit")
    public ResponseEntity<FxPolicyResponse> submitPolicyLegacy(
            @PathVariable String id,
            @AuthenticationPrincipal OidcUser user) {
        return submitPolicy(id, user);
    }

    /** SUBMITTED → ACTIVE (Finding #7) */
    @PostMapping("/policies/{id}:approve")
    public ResponseEntity<FxPolicyResponse> approvePolicy(
            @PathVariable String id,
            @AuthenticationPrincipal OidcUser user) {
        String approver = user != null ? user.getEmail() : "mock-approver";
        FxPricingPolicyEntity policy = policyService.approve(id, approver);
        return ResponseEntity.ok(FxPolicyResponse.from(policy,
                policyService.getSourcesByPolicyId(id),
                policyService.getTiersByPolicyId(id)));
    }

    /** Legacy path */
    @PostMapping("/policies/{id}/approve")
    public ResponseEntity<FxPolicyResponse> approvePolicyLegacy(
            @PathVariable String id,
            @AuthenticationPrincipal OidcUser user) {
        return approvePolicy(id, user);
    }

    /** SUBMITTED → ACTIVE with scheduled effective_at (Finding #7) */
    @PostMapping("/policies/{id}:activate")
    public ResponseEntity<FxPolicyResponse> activatePolicy(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, String> body,
            @AuthenticationPrincipal OidcUser user) {
        String approver = user != null ? user.getEmail() : "mock-approver";
        // effectiveAt can be passed in body
        java.time.OffsetDateTime effectiveAt = null;
        if (body != null && body.containsKey("effectiveAt")) {
            effectiveAt = java.time.OffsetDateTime.parse(body.get("effectiveAt"));
        }
        FxPricingPolicyEntity policy = policyService.approve(id, approver, effectiveAt);
        return ResponseEntity.ok(FxPolicyResponse.from(policy,
                policyService.getSourcesByPolicyId(id),
                policyService.getTiersByPolicyId(id)));
    }

    /** SUBMITTED → RETIRED */
    @PostMapping("/policies/{id}:reject")
    public ResponseEntity<FxPolicyResponse> rejectPolicy(@PathVariable String id) {
        FxPricingPolicyEntity policy = policyService.reject(id);
        return ResponseEntity.ok(FxPolicyResponse.from(policy,
                policyService.getSourcesByPolicyId(id),
                policyService.getTiersByPolicyId(id)));
    }

    /** Legacy path */
    @PostMapping("/policies/{id}/reject")
    public ResponseEntity<FxPolicyResponse> rejectPolicyLegacy(@PathVariable String id) {
        return rejectPolicy(id);
    }

    /** ACTIVE → RETIRED (Finding #7) */
    @PostMapping("/policies/{id}:retire")
    public ResponseEntity<FxPolicyResponse> retirePolicy(@PathVariable String id) {
        FxPricingPolicyEntity policy = policyService.retire(id);
        return ResponseEntity.ok(FxPolicyResponse.from(policy,
                policyService.getSourcesByPolicyId(id),
                policyService.getTiersByPolicyId(id)));
    }

    /** Tier management — read tiers for a policy (Finding #12) */
    @GetMapping("/policies/{policyId}/tiers")
    public ResponseEntity<List<FxPolicyResponse.TierItem>> listTiers(@PathVariable String policyId) {
        List<FxPricingTierEntity> tiers = policyService.getTiersByPolicyId(policyId);
        return ResponseEntity.ok(tiers.stream().map(FxPolicyResponse.TierItem::from).collect(Collectors.toList()));
    }

    // ── Kill-Switch ───────────────────────────────────────────────────────────

    @GetMapping("/kill-switch")
    public ResponseEntity<List<FxKillSwitchResponse>> listKillSwitches() {
        return ResponseEntity.ok(killSwitchService.listAll().stream()
                .map(FxKillSwitchResponse::from).collect(Collectors.toList()));
    }

    @PostMapping("/kill-switch/{productLine}/activate")
    public ResponseEntity<FxKillSwitchResponse> activateKillSwitch(
            @PathVariable String productLine,
            @RequestBody Map<String, String> body,
            @AuthenticationPrincipal OidcUser user) {
        String operator = user != null ? user.getEmail() : "unknown";
        String reason = body.getOrDefault("reason", "manual activation");
        String scopeType = body.getOrDefault("scopeType", "PRODUCT_LINE");
        String scenario = body.get("scenario");
        String pair = body.get("pair");
        FxKillSwitchEntity ks = killSwitchService.activate(productLine, scopeType, scenario, pair, operator, reason);
        return ResponseEntity.ok(FxKillSwitchResponse.from(ks));
    }

    @PostMapping("/kill-switch/{productLine}/restore")
    public ResponseEntity<FxKillSwitchResponse> restoreKillSwitch(
            @PathVariable String productLine,
            @RequestBody(required = false) Map<String, String> body,
            @AuthenticationPrincipal OidcUser user) {
        String operator = user != null ? user.getEmail() : "unknown";
        String scopeType = body != null ? body.getOrDefault("scopeType", "PRODUCT_LINE") : "PRODUCT_LINE";
        String scenario = body != null ? body.get("scenario") : null;
        String pair = body != null ? body.get("pair") : null;
        FxKillSwitchEntity ks = killSwitchService.restore(productLine, scopeType, scenario, pair, operator);
        return ResponseEntity.ok(FxKillSwitchResponse.from(ks));
    }

    // ── Quote Audit ───────────────────────────────────────────────────────────

    @GetMapping("/quotes")
    public ResponseEntity<Map<String, Object>> listQuotes(
            @RequestParam(required = false) String productLine,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<FxQuoteEntity> result = quoteService.listQuotes(productLine, PageRequest.of(page, size));
        List<FxQuoteResponse> items = buildQuoteResponses(result.getContent());
        return ResponseEntity.ok(Map.of(
                "items", items,
                "totalElements", result.getTotalElements(),
                "totalPages", result.getTotalPages(),
                "page", result.getNumber()));
    }

    // ── Audit Query ─────────────────────────────────────────────────────────

    @GetMapping("/audit")
    public ResponseEntity<Map<String, Object>> auditQuotes(
            @RequestParam(required = false) String entityId,
            @RequestParam(required = false) String quoteId,
            @RequestParam(required = false) String policyId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) OffsetDateTime to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Specification<FxQuoteEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (entityId != null && !entityId.isBlank()) {
                predicates.add(cb.equal(root.get("entityId"), entityId));
            }
            if (quoteId != null && !quoteId.isBlank()) {
                predicates.add(cb.equal(root.get("id"), quoteId));
            }
            if (policyId != null && !policyId.isBlank()) {
                predicates.add(cb.equal(root.get("policyId"), policyId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<FxQuoteEntity> result = quoteRepository.findAll(spec,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        List<FxQuoteResponse> items = buildQuoteResponses(result.getContent());
        return ResponseEntity.ok(Map.of(
                "items", items,
                "totalElements", result.getTotalElements(),
                "totalPages", result.getTotalPages(),
                "page", result.getNumber()));
    }

    // ── Mock Rate Management ──────────────────────────────────────────────────

    @GetMapping("/mock-rates")
    public ResponseEntity<List<FxMockRateResponse>> listMockRates() {
        return ResponseEntity.ok(mockRateRepository.findAll().stream()
                .map(r -> FxMockRateResponse.from(
                        r.getProvider(), r.getBaseCurrency(), r.getQuoteCurrency(),
                        r.getMidRate(), r.getUpdatedAt()))
                .collect(Collectors.toList()));
    }

    @PutMapping("/mock-rates/{provider}/{base}/{quote}")
    public ResponseEntity<FxMockRateResponse> updateMockRate(
            @PathVariable String provider,
            @PathVariable String base,
            @PathVariable String quote,
            @RequestBody Map<String, Object> body) {
        return mockRateRepository.findByProviderAndBaseCurrencyAndQuoteCurrency(
                provider.toUpperCase(), base.toUpperCase(), quote.toUpperCase())
                .map(entity -> {
                    entity.setMidRate(new java.math.BigDecimal(body.get("midRate").toString()));
                    entity.setUpdatedAt(java.time.OffsetDateTime.now());
                    mockRateRepository.save(entity);
                    return ResponseEntity.ok(FxMockRateResponse.from(
                            entity.getProvider(), entity.getBaseCurrency(),
                            entity.getQuoteCurrency(), entity.getMidRate(), entity.getUpdatedAt()));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // ── Batch helpers (avoid N+1) ───────────────────────────────────────────

    private List<FxQuoteResponse> buildQuoteResponses(List<FxQuoteEntity> quotes) {
        if (quotes.isEmpty()) return List.of();
        List<String> quoteIds = quotes.stream().map(FxQuoteEntity::getId).collect(Collectors.toList());
        Map<String, List<FxRateEvidenceEntity>> evidenceMap = evidenceRepository
                .findByQuoteIdInOrderByQuoteIdAscProviderAsc(quoteIds).stream()
                .collect(Collectors.groupingBy(FxRateEvidenceEntity::getQuoteId));
        return quotes.stream()
                .map(q -> FxQuoteResponse.from(q, evidenceMap.getOrDefault(q.getId(), List.of())))
                .collect(Collectors.toList());
    }

    // ── Mappers ───────────────────────────────────────────────────────────────

    private FxPricingPolicyEntity mapToEntity(FxPolicyRequest req) {
        FxPricingPolicyEntity e = new FxPricingPolicyEntity();
        e.setProductLine(req.getProductLine());
        e.setName(req.getName());
        e.setScenario(req.getScenario());
        e.setPairScope(req.getPairScope() != null ? req.getPairScope() : "*");
        e.setTieringBasis(req.getTieringBasis() != null ? req.getTieringBasis() : "AMOUNT_IN_BASE");
        e.setGuardrailReferenceProvider(req.getGuardrailReferenceProvider());
        e.setGuardrailMaxDeviationBps(req.getGuardrailMaxDeviationBps());
        e.setGuardrailAction(req.getGuardrailAction());
        e.setEffectiveAt(req.getEffectiveAt());
        e.setExpiresAt(req.getExpiresAt());
        e.setChangeReason(req.getChangeReason());
        e.setChangeRequestId(req.getChangeRequestId());
        e.setDefaultRoundingScale(req.getDefaultRoundingScale());
        e.setDefaultRoundingMode(req.getDefaultRoundingMode());
        return e;
    }

    private List<FxPolicyRateSourceEntity> mapSources(FxPolicyRequest req) {
        return req.getRateSources().stream().map(s -> {
            FxPolicyRateSourceEntity e = new FxPolicyRateSourceEntity();
            e.setProvider(s.getProvider());
            e.setWeight(s.getWeight());
            e.setMaxAgeMs(s.getMaxAgeMs());
            e.setPriority(s.getPriority());
            return e;
        }).collect(Collectors.toList());
    }

    private List<FxPricingTierEntity> mapTiers(FxPolicyRequest req) {
        return req.getTiers().stream().map(t -> {
            FxPricingTierEntity e = new FxPricingTierEntity();
            e.setTierOrder(t.getTierOrder());
            e.setMinAmount(t.getMinAmount());
            e.setMaxAmount(t.getMaxAmount());
            e.setBuyMarkupBps(t.getBuyMarkupBps());
            e.setSellMarkupBps(t.getSellMarkupBps());
            e.setSlippageBps(t.getSlippageBps());
            e.setRoundingScale(t.getRoundingScale());
            e.setRoundingMode(t.getRoundingMode());
            e.setEnabled(t.isEnabled());
            return e;
        }).collect(Collectors.toList());
    }
}
