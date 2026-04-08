package com.paytend.l4pc.fx.api;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class FxPolicyResolveResponse {

    private boolean resolved;
    private String resolutionId;
    private OffsetDateTime resolvedAt;
    private Match match;
    private String notFoundReason;
    private String inputsHash;

    public boolean isResolved() { return resolved; }
    public void setResolved(boolean resolved) { this.resolved = resolved; }

    public String getResolutionId() { return resolutionId; }
    public void setResolutionId(String resolutionId) { this.resolutionId = resolutionId; }

    public OffsetDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(OffsetDateTime resolvedAt) { this.resolvedAt = resolvedAt; }

    public Match getMatch() { return match; }
    public void setMatch(Match match) { this.match = match; }

    public String getNotFoundReason() { return notFoundReason; }
    public void setNotFoundReason(String notFoundReason) { this.notFoundReason = notFoundReason; }

    public String getInputsHash() { return inputsHash; }
    public void setInputsHash(String inputsHash) { this.inputsHash = inputsHash; }

    public static class Match {
        private String policyId;
        private int version;
        private String productLine;
        private String scenario;
        private Pair pair;
        private String tierId;
        private Applied applied;
        private Guardrails guardrails;
        private String matchStrategy;
        private BigDecimal amountInBase;

        public String getPolicyId() { return policyId; }
        public void setPolicyId(String policyId) { this.policyId = policyId; }

        public int getVersion() { return version; }
        public void setVersion(int version) { this.version = version; }

        public String getProductLine() { return productLine; }
        public void setProductLine(String productLine) { this.productLine = productLine; }

        public String getScenario() { return scenario; }
        public void setScenario(String scenario) { this.scenario = scenario; }

        public Pair getPair() { return pair; }
        public void setPair(Pair pair) { this.pair = pair; }

        public String getTierId() { return tierId; }
        public void setTierId(String tierId) { this.tierId = tierId; }

        public Applied getApplied() { return applied; }
        public void setApplied(Applied applied) { this.applied = applied; }

        public Guardrails getGuardrails() { return guardrails; }
        public void setGuardrails(Guardrails guardrails) { this.guardrails = guardrails; }

        public String getMatchStrategy() { return matchStrategy; }
        public void setMatchStrategy(String matchStrategy) { this.matchStrategy = matchStrategy; }

        public BigDecimal getAmountInBase() { return amountInBase; }
        public void setAmountInBase(BigDecimal amountInBase) { this.amountInBase = amountInBase; }
    }

    public static class Pair {
        private String base;
        private String quote;

        public static Pair of(String base, String quote) {
            Pair p = new Pair();
            p.base = base;
            p.quote = quote;
            return p;
        }

        public String getBase() { return base; }
        public void setBase(String base) { this.base = base; }

        public String getQuote() { return quote; }
        public void setQuote(String quote) { this.quote = quote; }
    }

    public static class Applied {
        private int buyMarkupBps;
        private int sellMarkupBps;
        private int slippageBps;
        private Rounding rounding;

        public int getBuyMarkupBps() { return buyMarkupBps; }
        public void setBuyMarkupBps(int buyMarkupBps) { this.buyMarkupBps = buyMarkupBps; }

        public int getSellMarkupBps() { return sellMarkupBps; }
        public void setSellMarkupBps(int sellMarkupBps) { this.sellMarkupBps = sellMarkupBps; }

        public int getSlippageBps() { return slippageBps; }
        public void setSlippageBps(int slippageBps) { this.slippageBps = slippageBps; }

        public Rounding getRounding() { return rounding; }
        public void setRounding(Rounding rounding) { this.rounding = rounding; }
    }

    public static class Rounding {
        private int scale;
        private String mode;

        public static Rounding of(int scale, String mode) {
            Rounding r = new Rounding();
            r.scale = scale;
            r.mode = mode;
            return r;
        }

        public int getScale() { return scale; }
        public void setScale(int scale) { this.scale = scale; }

        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
    }

    public static class Guardrails {
        private Integer maxDeviationBpsVsReference;
        private boolean killSwitch;

        public Integer getMaxDeviationBpsVsReference() { return maxDeviationBpsVsReference; }
        public void setMaxDeviationBpsVsReference(Integer maxDeviationBpsVsReference) { this.maxDeviationBpsVsReference = maxDeviationBpsVsReference; }

        public boolean isKillSwitch() { return killSwitch; }
        public void setKillSwitch(boolean killSwitch) { this.killSwitch = killSwitch; }
    }
}
