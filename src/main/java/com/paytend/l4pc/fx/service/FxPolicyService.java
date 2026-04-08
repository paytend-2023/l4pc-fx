package com.paytend.l4pc.fx.service;

import com.paytend.l4pc.fx.domain.ApiException;
import com.paytend.l4pc.fx.domain.FxPolicyRateSourceEntity;
import com.paytend.l4pc.fx.domain.FxPolicyRateSourceRepository;
import com.paytend.l4pc.fx.domain.FxPricingPolicyEntity;
import com.paytend.l4pc.fx.domain.FxPricingPolicyRepository;
import com.paytend.l4pc.fx.domain.FxPricingTierEntity;
import com.paytend.l4pc.fx.domain.FxPricingTierRepository;
import com.paytend.l4pc.fx.service.event.FxEventPublisher;
import com.paytend.l4pc.fx.service.event.FxPolicyChangedEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class FxPolicyService {

    private final FxPricingPolicyRepository policyRepository;
    private final FxPolicyRateSourceRepository sourceRepository;
    private final FxPricingTierRepository tierRepository;
    private final FxEventPublisher eventPublisher;

    public FxPolicyService(FxPricingPolicyRepository policyRepository,
                           FxPolicyRateSourceRepository sourceRepository,
                           FxPricingTierRepository tierRepository,
                           FxEventPublisher eventPublisher) {
        this.policyRepository = policyRepository;
        this.sourceRepository = sourceRepository;
        this.tierRepository = tierRepository;
        this.eventPublisher = eventPublisher;
    }

    public List<FxPricingPolicyEntity> listAll() {
        return policyRepository.findAllByOrderByProductLineAscScenarioAscVersionDesc();
    }

    public FxPricingPolicyEntity getById(String id) {
        return policyRepository.findById(id)
                .orElseThrow(() -> new ApiException("FX_POLICY_NOT_FOUND",
                        "fx policy not found: " + id));
    }

    public List<FxPolicyRateSourceEntity> getSourcesByPolicyId(String policyId) {
        return sourceRepository.findByPolicyIdOrderByPriorityAscProviderAsc(policyId);
    }

    public List<FxPricingTierEntity> getTiersByPolicyId(String policyId) {
        return tierRepository.findByPolicyIdOrderByTierOrderAsc(policyId);
    }

    /** Batch-fetch sources grouped by policyId — avoids N+1 in admin list endpoints. */
    public Map<String, List<FxPolicyRateSourceEntity>> getSourcesByPolicyIds(Collection<String> policyIds) {
        if (policyIds.isEmpty()) return Map.of();
        return sourceRepository.findByPolicyIdInOrderByPolicyIdAscPriorityAscProviderAsc(policyIds)
                .stream().collect(Collectors.groupingBy(FxPolicyRateSourceEntity::getPolicyId));
    }

    /** Batch-fetch tiers grouped by policyId — avoids N+1 in admin list endpoints. */
    public Map<String, List<FxPricingTierEntity>> getTiersByPolicyIds(Collection<String> policyIds) {
        if (policyIds.isEmpty()) return Map.of();
        return tierRepository.findByPolicyIdInOrderByPolicyIdAscTierOrderAsc(policyIds)
                .stream().collect(Collectors.groupingBy(FxPricingTierEntity::getPolicyId));
    }

    @Transactional
    public FxPricingPolicyEntity create(FxPricingPolicyEntity policy,
                                        List<FxPolicyRateSourceEntity> sources,
                                        List<FxPricingTierEntity> tiers,
                                        String createdBy) {
        policy.setId(UUID.randomUUID().toString());
        policy.setStatus("DRAFT");
        policy.setVersion(nextVersion(policy.getProductLine(), policy.getScenario()));
        policy.setCreatedBy(createdBy);
        policy.setCreatedAt(OffsetDateTime.now());
        if (policy.getTieringBasis() == null || policy.getTieringBasis().isBlank()) {
            policy.setTieringBasis("AMOUNT_IN_BASE");
        }
        if (policy.getChangeReason() == null || policy.getChangeReason().isBlank()) {
            policy.setChangeReason("Initial policy creation");
        }
        if (policy.getName() == null || policy.getName().isBlank()) {
            policy.setName(policy.getProductLine() + "-" + policy.getScenario() + "-v" + policy.getVersion());
        }
        FxPricingPolicyEntity saved = policyRepository.save(policy);

        FxTierValidator.validate(tiers);
        saveSourcesAndTiers(saved.getId(), sources, tiers);
        return saved;
    }

    @Transactional
    public FxPricingPolicyEntity update(String id,
                                        FxPricingPolicyEntity incoming,
                                        List<FxPolicyRateSourceEntity> sources,
                                        List<FxPricingTierEntity> tiers) {
        FxPricingPolicyEntity existing = getById(id);
        if (!"DRAFT".equals(existing.getStatus())) {
            throw new ApiException("FX_APPROVAL_REQUIRED",
                    "only DRAFT policies can be updated; current status: " + existing.getStatus());
        }
        existing.setName(incoming.getName());
        existing.setPairScope(incoming.getPairScope());
        existing.setTieringBasis(incoming.getTieringBasis());
        existing.setGuardrailReferenceProvider(incoming.getGuardrailReferenceProvider());
        existing.setGuardrailMaxDeviationBps(incoming.getGuardrailMaxDeviationBps());
        existing.setGuardrailAction(incoming.getGuardrailAction());
        existing.setChangeReason(incoming.getChangeReason());
        existing.setChangeRequestId(incoming.getChangeRequestId());
        existing.setDefaultRoundingScale(incoming.getDefaultRoundingScale());
        existing.setDefaultRoundingMode(incoming.getDefaultRoundingMode());
        existing.setEffectiveAt(incoming.getEffectiveAt());
        existing.setExpiresAt(incoming.getExpiresAt());

        FxTierValidator.validate(tiers);
        FxPricingPolicyEntity saved = policyRepository.save(existing);
        sourceRepository.deleteByPolicyId(id);
        tierRepository.deleteByPolicyId(id);
        saveSourcesAndTiers(id, sources, tiers);
        return saved;
    }

    /** Submit for approval: DRAFT → SUBMITTED */
    @Transactional
    public FxPricingPolicyEntity submit(String id, String submittedBy) {
        FxPricingPolicyEntity policy = getById(id);
        if (!"DRAFT".equals(policy.getStatus())) {
            throw new ApiException("FX_APPROVAL_REQUIRED",
                    "only DRAFT policies can be submitted; current status: " + policy.getStatus());
        }
        policy.setStatus("SUBMITTED");
        policy.setSubmittedBy(submittedBy);
        policy.setSubmittedAt(OffsetDateTime.now());
        FxPricingPolicyEntity saved = policyRepository.save(policy);
        eventPublisher.publish(new FxPolicyChangedEvent("FxPolicySubmitted",
                saved.getId(), saved.getVersion(), saved.getProductLine(), saved.getScenario(),
                "DRAFT", "SUBMITTED", submittedBy, null));
        return saved;
    }

    /** Legacy overload */
    @Transactional
    public FxPricingPolicyEntity submit(String id) {
        return submit(id, null);
    }

    /**
     * Approve: SUBMITTED → ACTIVE (or APPROVED if effectiveAt is in the future).
     * Supersedes any previous ACTIVE policy for the same product_line + scenario.
     */
    @Transactional
    public FxPricingPolicyEntity approve(String id, String approvedBy) {
        return approve(id, approvedBy, null);
    }

    @Transactional
    public FxPricingPolicyEntity approve(String id, String approvedBy, OffsetDateTime effectiveAt) {
        FxPricingPolicyEntity policy = getById(id);
        String status = policy.getStatus();
        if (!"SUBMITTED".equals(status)) {
            throw new ApiException("FX_APPROVAL_REQUIRED",
                    "only SUBMITTED policies can be approved; current status: " + status);
        }
        if (approvedBy != null && policy.getSubmittedBy() != null
                && approvedBy.equals(policy.getSubmittedBy())) {
            throw new ApiException("FX_FORBIDDEN",
                    "maker-checker violated: submitter and approver must be different users");
        }
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime activationTime = effectiveAt != null ? effectiveAt : now;
        boolean activateNow = !activationTime.isAfter(now);

        policy.setApprovedBy(approvedBy);
        policy.setApprovedAt(now);
        policy.setEffectiveAt(activationTime);

        if (activateNow) {
            // Immediate activation: retire current ACTIVE, set new to ACTIVE
            retireActivePolicies(policy.getProductLine(), policy.getScenario(), activationTime);
            policy.setStatus("ACTIVE");
        } else {
            // Future activation: keep current ACTIVE alive, new policy stays APPROVED
            policy.setStatus("APPROVED");
        }

        String previousStatus = status;
        FxPricingPolicyEntity saved = policyRepository.save(policy);
        eventPublisher.publish(new FxPolicyChangedEvent(
                activateNow ? "FxPolicyActivated" : "FxPolicyApproved",
                saved.getId(), saved.getVersion(), saved.getProductLine(), saved.getScenario(),
                previousStatus, saved.getStatus(), approvedBy, null));
        return saved;
    }

    /**
     * Promote a single pending APPROVED policy to ACTIVE.
     * Called by scheduler or admin action — NOT from the read path.
     * Selects the highest-version APPROVED policy whose effectiveAt has arrived,
     * retires the current ACTIVE, and activates the selected one.
     *
     * @return the activated policy, or empty if nothing to promote
     */
    @Transactional
    public Optional<FxPricingPolicyEntity> activatePendingPolicy(String productLine, String scenario) {
        OffsetDateTime now = OffsetDateTime.now();
        Optional<FxPricingPolicyEntity> candidate = policyRepository
                .findByProductLineAndScenarioAndStatus(productLine, scenario, "APPROVED").stream()
                .filter(p -> p.getEffectiveAt() != null && !p.getEffectiveAt().isAfter(now))
                .filter(p -> p.getExpiresAt() == null || p.getExpiresAt().isAfter(now))
                .max(Comparator.comparingInt(FxPricingPolicyEntity::getVersion));

        if (candidate.isEmpty()) return Optional.empty();

        FxPricingPolicyEntity policy = candidate.get();
        retireActivePolicies(productLine, scenario, now);
        policy.setStatus("ACTIVE");
        FxPricingPolicyEntity saved = policyRepository.save(policy);
        eventPublisher.publish(new FxPolicyChangedEvent("FxPolicyActivated",
                saved.getId(), saved.getVersion(), productLine, scenario,
                "APPROVED", "ACTIVE", policy.getApprovedBy(), null));
        return Optional.of(saved);
    }

    private void retireActivePolicies(String productLine, String scenario, OffsetDateTime expiresAt) {
        policyRepository.findByProductLineAndScenarioAndStatus(productLine, scenario, "ACTIVE")
                .forEach(active -> {
                    active.setStatus("RETIRED");
                    active.setExpiresAt(expiresAt);
                    policyRepository.save(active);
                    eventPublisher.publish(new FxPolicyChangedEvent("FxPolicyRetired",
                            active.getId(), active.getVersion(), productLine, scenario,
                            "ACTIVE", "RETIRED", null, null));
                });
    }

    /** Withdraw: SUBMITTED → RETIRED */
    @Transactional
    public FxPricingPolicyEntity reject(String id) {
        FxPricingPolicyEntity policy = getById(id);
        String status = policy.getStatus();
        if (!"SUBMITTED".equals(status)) {
            throw new ApiException("FX_APPROVAL_REQUIRED",
                    "only SUBMITTED policies can be rejected; current status: " + status);
        }
        policy.setStatus("RETIRED");
        policy.setExpiresAt(OffsetDateTime.now());
        return policyRepository.save(policy);
    }

    /** Retire: ACTIVE | APPROVED → RETIRED */
    @Transactional
    public FxPricingPolicyEntity retire(String id) {
        FxPricingPolicyEntity policy = getById(id);
        String previousStatus = policy.getStatus();
        if (!"ACTIVE".equals(policy.getStatus()) && !"APPROVED".equals(policy.getStatus())) {
            throw new ApiException("FX_APPROVAL_REQUIRED",
                    "only ACTIVE or APPROVED policies can be retired; current status: " + policy.getStatus());
        }
        policy.setStatus("RETIRED");
        policy.setExpiresAt(OffsetDateTime.now());
        FxPricingPolicyEntity saved = policyRepository.save(policy);
        eventPublisher.publish(new FxPolicyChangedEvent("FxPolicyRetired",
                saved.getId(), saved.getVersion(), saved.getProductLine(), saved.getScenario(),
                previousStatus, "RETIRED", null, null));
        return saved;
    }

    /**
     * Resolve the best matching ACTIVE policy for a given context.
     *
     * 4-level fallback (Finding #4):
     *   1. product_line + scenario + specific pair
     *   2. product_line + scenario + ALL_PAIRS (pair_scope = '*')
     *   3. product_line + DEFAULT scenario + specific pair
     *   4. product_line + DEFAULT scenario + ALL_PAIRS
     *   5. GLOBAL + DEFAULT + ALL_PAIRS
     */
    public FxPricingPolicyEntity resolvePolicy(String productLine, String scenario,
                                               String baseCurrency, String quoteCurrency) {
        return resolvePolicyMatch(productLine, scenario, baseCurrency, quoteCurrency).policy();
    }

    public ResolvedPolicyMatch resolvePolicyMatch(String productLine, String scenario,
                                                  String baseCurrency, String quoteCurrency) {
        String pair = baseCurrency + "/" + quoteCurrency;

        // Try each fallback level
        String[][] fallbacks = {
                {productLine, scenario},
                {productLine, "DEFAULT"},
                {"GLOBAL", "DEFAULT"},
        };

        for (String[] fb : fallbacks) {
            List<FxPricingPolicyEntity> activePolicies = getEligiblePolicies(fb[0], fb[1]);

            if (activePolicies.isEmpty()) continue;

            // Within active policies, prefer exact pair match over wildcard
            Optional<FxPricingPolicyEntity> exactPair = activePolicies.stream()
                    .filter(p -> !"*".equals(p.getPairScope()) && matchesPair(p.getPairScope(), pair))
                    .findFirst();
            if (exactPair.isPresent()) {
                return new ResolvedPolicyMatch(exactPair.get(), resolveMatchStrategy(fb[0], fb[1], false));
            }

            Optional<FxPricingPolicyEntity> wildcard = activePolicies.stream()
                    .filter(p -> "*".equals(p.getPairScope()))
                    .findFirst();
            if (wildcard.isPresent()) {
                return new ResolvedPolicyMatch(wildcard.get(), resolveMatchStrategy(fb[0], fb[1], true));
            }
        }

        throw new ApiException("FX_POLICY_NOT_FOUND",
                "no active FX policy for " + productLine + "/" + scenario + "/" + pair);
    }

    /**
     * Pure read — returns ACTIVE policies plus APPROVED policies whose effectiveAt has arrived.
     * No state mutation. Sorted by version DESC for deterministic selection.
     */
    private List<FxPricingPolicyEntity> getEligiblePolicies(String productLine, String scenario) {
        OffsetDateTime now = OffsetDateTime.now();
        List<FxPricingPolicyEntity> eligible = new java.util.ArrayList<>(
                policyRepository.findByProductLineAndScenarioAndStatus(productLine, scenario, "ACTIVE"));

        policyRepository.findByProductLineAndScenarioAndStatus(productLine, scenario, "APPROVED").stream()
                .filter(policy -> policy.getEffectiveAt() != null && !policy.getEffectiveAt().isAfter(now))
                .filter(policy -> policy.getExpiresAt() == null || policy.getExpiresAt().isAfter(now))
                .forEach(eligible::add);

        eligible.sort(Comparator.comparingInt(FxPricingPolicyEntity::getVersion).reversed());
        return eligible;
    }

    private boolean matchesPair(String pairScope, String pair) {
        if ("*".equals(pairScope)) return true;
        for (String p : pairScope.split(",")) {
            if (p.trim().equalsIgnoreCase(pair)) return true;
        }
        return false;
    }

    private String resolveMatchStrategy(String productLine, String scenario, boolean wildcard) {
        if ("GLOBAL".equals(productLine) && "DEFAULT".equals(scenario)) {
            return "GLOBAL_DEFAULT_ALL_PAIRS";
        }
        if ("DEFAULT".equals(scenario)) {
            return wildcard ? "PRODUCT_DEFAULT_ALL_PAIRS" : "PRODUCT_DEFAULT_EXACT";
        }
        return wildcard ? "SCENARIO_ALL_PAIRS" : "EXACT";
    }

    private int nextVersion(String productLine, String scenario) {
        return policyRepository.findMaxVersion(productLine, scenario) + 1;
    }

    private void saveSourcesAndTiers(String policyId,
                                     List<FxPolicyRateSourceEntity> sources,
                                     List<FxPricingTierEntity> tiers) {
        sources.forEach(s -> {
            s.setId(UUID.randomUUID().toString());
            s.setPolicyId(policyId);
        });
        sourceRepository.saveAll(sources);

        tiers.forEach(t -> {
            t.setId(UUID.randomUUID().toString());
            t.setPolicyId(policyId);
        });
        tierRepository.saveAll(tiers);
    }

    public record ResolvedPolicyMatch(FxPricingPolicyEntity policy, String matchStrategy) {
    }
}
