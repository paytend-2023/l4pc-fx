package com.paytend.l4pc.fx.api;

import java.time.OffsetDateTime;
import java.util.List;

public class FxMetadataPairsResponse {

    private OffsetDateTime timestamp;
    private List<String> providers;
    private List<PairInfo> pairs;

    public static FxMetadataPairsResponse of(List<String> providers, List<PairInfo> pairs) {
        FxMetadataPairsResponse r = new FxMetadataPairsResponse();
        r.timestamp = OffsetDateTime.now();
        r.providers = providers;
        r.pairs = pairs;
        return r;
    }

    public OffsetDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(OffsetDateTime timestamp) { this.timestamp = timestamp; }

    public List<String> getProviders() { return providers; }
    public void setProviders(List<String> providers) { this.providers = providers; }

    public List<PairInfo> getPairs() { return pairs; }
    public void setPairs(List<PairInfo> pairs) { this.pairs = pairs; }

    public static class PairInfo {
        private String pair;
        private String productLine;
        private String scenario;
        private String policyId;

        public static PairInfo of(String pair, String productLine, String scenario, String policyId) {
            PairInfo p = new PairInfo();
            p.pair = pair;
            p.productLine = productLine;
            p.scenario = scenario;
            p.policyId = policyId;
            return p;
        }

        public String getPair() { return pair; }
        public void setPair(String pair) { this.pair = pair; }

        public String getProductLine() { return productLine; }
        public void setProductLine(String productLine) { this.productLine = productLine; }

        public String getScenario() { return scenario; }
        public void setScenario(String scenario) { this.scenario = scenario; }

        public String getPolicyId() { return policyId; }
        public void setPolicyId(String policyId) { this.policyId = policyId; }
    }
}
