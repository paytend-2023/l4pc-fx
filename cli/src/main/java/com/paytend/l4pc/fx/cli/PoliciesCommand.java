package com.paytend.l4pc.fx.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;

@Command(name = "policies", description = "Manage FX pricing policies",
        subcommands = {
                PoliciesCommand.ListCmd.class,
                PoliciesCommand.GetCmd.class,
                PoliciesCommand.CreateCmd.class,
                PoliciesCommand.UpdateCmd.class,
                PoliciesCommand.SubmitCmd.class,
                PoliciesCommand.ApproveCmd.class,
                PoliciesCommand.ActivateCmd.class,
                PoliciesCommand.RetireCmd.class
        })
public class PoliciesCommand implements Runnable {

    @ParentCommand PcFxCli parent;

    @Override
    public void run() {
        picocli.CommandLine.usage(this, System.out);
    }

    @Command(name = "list", description = "List all FX pricing policies")
    static class ListCmd implements Runnable {
        @ParentCommand PoliciesCommand policiesCmd;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(policiesCmd.parent.baseUrl, policiesCmd.parent.apiKey);
                String body = client.get("/admin/policies");
                List<Map<String, Object>> policies = client.json()
                        .readValue(body, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter()
                        .writeValueAsString(policies));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }

    @Command(name = "get", description = "Get a specific FX pricing policy by ID")
    static class GetCmd implements Runnable {
        @ParentCommand PoliciesCommand policiesCmd;

        @Option(names = {"--id"}, required = true, description = "Policy ID")
        String policyId;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(policiesCmd.parent.baseUrl, policiesCmd.parent.apiKey);
                String body = client.get("/admin/policies/" + policyId);
                Map<String, Object> policy = client.json()
                        .readValue(body, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter()
                        .writeValueAsString(policy));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }

    @Command(name = "create", description = "Create a new policy from a JSON file")
    static class CreateCmd implements Runnable {
        @ParentCommand PoliciesCommand policiesCmd;

        @Option(names = {"--file"}, required = true, description = "Path to policy JSON payload")
        Path file;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(policiesCmd.parent.baseUrl, policiesCmd.parent.apiKey);
                String payload = Files.readString(file);
                String body = client.post("/admin/policies", payload);
                Map<String, Object> policy = client.json().readValue(body, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter().writeValueAsString(policy));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }

    @Command(name = "update", description = "Update an existing DRAFT policy from a JSON file")
    static class UpdateCmd implements Runnable {
        @ParentCommand PoliciesCommand policiesCmd;

        @Option(names = {"--id"}, required = true, description = "Policy ID")
        String policyId;

        @Option(names = {"--file"}, required = true, description = "Path to policy JSON payload")
        Path file;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(policiesCmd.parent.baseUrl, policiesCmd.parent.apiKey);
                String payload = Files.readString(file);
                String body = client.put("/admin/policies/" + policyId, payload);
                Map<String, Object> policy = client.json().readValue(body, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter().writeValueAsString(policy));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }

    @Command(name = "submit", description = "Submit a DRAFT policy for approval")
    static class SubmitCmd implements Runnable {
        @ParentCommand PoliciesCommand policiesCmd;

        @Option(names = {"--id"}, required = true, description = "Policy ID")
        String policyId;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(policiesCmd.parent.baseUrl, policiesCmd.parent.apiKey);
                String body = client.post("/admin/policies/" + policyId + ":submit", Map.of());
                Map<String, Object> policy = client.json().readValue(body, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter().writeValueAsString(policy));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }

    @Command(name = "approve", description = "Approve a SUBMITTED policy immediately")
    static class ApproveCmd implements Runnable {
        @ParentCommand PoliciesCommand policiesCmd;

        @Option(names = {"--id"}, required = true, description = "Policy ID")
        String policyId;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(policiesCmd.parent.baseUrl, policiesCmd.parent.apiKey);
                String body = client.post("/admin/policies/" + policyId + ":approve", Map.of());
                Map<String, Object> policy = client.json().readValue(body, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter().writeValueAsString(policy));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }

    @Command(name = "activate", description = "Approve a SUBMITTED policy with an optional effective_at")
    static class ActivateCmd implements Runnable {
        @ParentCommand PoliciesCommand policiesCmd;

        @Option(names = {"--id"}, required = true, description = "Policy ID")
        String policyId;

        @Option(names = {"--effective-at"}, description = "ISO-8601 effective time for scheduled activation")
        OffsetDateTime effectiveAt;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(policiesCmd.parent.baseUrl, policiesCmd.parent.apiKey);
                Map<String, Object> body = new LinkedHashMap<>();
                if (effectiveAt != null) {
                    body.put("effectiveAt", effectiveAt.toString());
                }
                String resp = client.post("/admin/policies/" + policyId + ":activate", body);
                Map<String, Object> policy = client.json().readValue(resp, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter().writeValueAsString(policy));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }

    @Command(name = "retire", description = "Retire an ACTIVE or APPROVED policy")
    static class RetireCmd implements Runnable {
        @ParentCommand PoliciesCommand policiesCmd;

        @Option(names = {"--id"}, required = true, description = "Policy ID")
        String policyId;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(policiesCmd.parent.baseUrl, policiesCmd.parent.apiKey);
                String body = client.post("/admin/policies/" + policyId + ":retire", Map.of());
                Map<String, Object> policy = client.json().readValue(body, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter().writeValueAsString(policy));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }
}
