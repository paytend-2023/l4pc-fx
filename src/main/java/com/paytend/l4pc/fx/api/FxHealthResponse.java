package com.paytend.l4pc.fx.api;

import java.time.OffsetDateTime;
import java.util.List;

public class FxHealthResponse {

    private String status;
    private OffsetDateTime timestamp;
    private List<String> providers;

    public static FxHealthResponse of(String status, List<String> providers) {
        FxHealthResponse r = new FxHealthResponse();
        r.status = status;
        r.timestamp = OffsetDateTime.now();
        r.providers = providers;
        return r;
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public OffsetDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(OffsetDateTime timestamp) { this.timestamp = timestamp; }

    public List<String> getProviders() { return providers; }
    public void setProviders(List<String> providers) { this.providers = providers; }
}
