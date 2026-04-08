package com.paytend.l4pc.fx.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;

@Command(name = "kill-switch", description = "Manage FX kill switches",
        subcommands = {KillSwitchCommand.ListCmd.class, KillSwitchCommand.ActivateCmd.class,
                KillSwitchCommand.RestoreCmd.class})
public class KillSwitchCommand implements Runnable {

    @ParentCommand PcFxCli parent;

    @Override
    public void run() {
        picocli.CommandLine.usage(this, System.out);
    }

    @Command(name = "list", description = "List all kill switches")
    static class ListCmd implements Runnable {
        @ParentCommand KillSwitchCommand ksCmd;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(ksCmd.parent.baseUrl, ksCmd.parent.apiKey);
                String body = client.get("/admin/kill-switch");
                List<Map<String, Object>> switches = client.json()
                        .readValue(body, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter()
                        .writeValueAsString(switches));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }

    @Command(name = "activate", description = "Activate a kill switch")
    static class ActivateCmd implements Runnable {
        @ParentCommand KillSwitchCommand ksCmd;

        @Option(names = {"--product-line"}, required = true, description = "Product line")
        String productLine;

        @Option(names = {"--reason"}, required = true, description = "Reason for activation")
        String reason;

        @Option(names = {"--scope-type"}, defaultValue = "PRODUCT_LINE",
                description = "Scope: GLOBAL | PRODUCT_LINE | SCENARIO | PAIR")
        String scopeType;

        @Option(names = {"--scenario"}, description = "Scenario (for SCENARIO scope)")
        String scenario;

        @Option(names = {"--pair"}, description = "Pair e.g. EUR/USD (for PAIR scope)")
        String pair;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(ksCmd.parent.baseUrl, ksCmd.parent.apiKey);
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("productLine", productLine);
                body.put("scopeType", scopeType);
                body.put("reason", reason);
                body.put("triggeredBy", "cli");
                if (scenario != null) body.put("scenario", scenario);
                if (pair != null) body.put("pair", pair);
                String resp = client.post("/admin/kill-switch/" + productLine + "/activate", body);
                System.out.println(client.json().writerWithDefaultPrettyPrinter()
                        .writeValueAsString(client.json().readValue(resp, Map.class)));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }

    @Command(name = "restore", description = "Restore (deactivate) a kill switch")
    static class RestoreCmd implements Runnable {
        @ParentCommand KillSwitchCommand ksCmd;

        @Option(names = {"--product-line"}, required = true, description = "Product line")
        String productLine;

        @Option(names = {"--scope-type"}, defaultValue = "PRODUCT_LINE",
                description = "Scope: GLOBAL | PRODUCT_LINE | SCENARIO | PAIR")
        String scopeType;

        @Option(names = {"--scenario"}, description = "Scenario for scoped restore")
        String scenario;

        @Option(names = {"--pair"}, description = "Pair e.g. EUR/USD for scoped restore")
        String pair;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(ksCmd.parent.baseUrl, ksCmd.parent.apiKey);
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("restoredBy", "cli");
                body.put("scopeType", scopeType);
                if (scenario != null) body.put("scenario", scenario);
                if (pair != null) body.put("pair", pair);
                String resp = client.post("/admin/kill-switch/" + productLine + "/restore", body);
                System.out.println(client.json().writerWithDefaultPrettyPrinter()
                        .writeValueAsString(client.json().readValue(resp, Map.class)));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }
}
