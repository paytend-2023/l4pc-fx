package com.paytend.l4pc.fx.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.core.type.TypeReference;

@Command(name = "quote", description = "Generate or validate FX quotes",
        subcommands = {QuoteCommand.GenerateCmd.class, QuoteCommand.ValidateCmd.class, QuoteCommand.ResolvePolicyCmd.class})
public class QuoteCommand implements Runnable {

    @ParentCommand PcFxCli parent;

    @Override
    public void run() {
        picocli.CommandLine.usage(this, System.out);
    }

    @Command(name = "generate", description = "Generate a new FX quote")
    static class GenerateCmd implements Runnable {
        @ParentCommand QuoteCommand quoteCmd;

        @Option(names = {"--product-line"}, required = true, description = "Product line (e.g. XPAY)")
        String productLine;

        @Option(names = {"--scenario"}, required = true, description = "Scenario (e.g. CARD_AUTH)")
        String scenario;

        @Option(names = {"--base"}, required = true, description = "Base currency (e.g. EUR)")
        String baseCurrency;

        @Option(names = {"--quote"}, required = true, description = "Quote currency (e.g. USD)")
        String quoteCurrency;

        @Option(names = {"--amount"}, required = true, description = "Transaction amount")
        BigDecimal amount;

        @Option(names = {"--amount-currency"}, description = "Amount currency (defaults to base)")
        String amountCurrency;

        @Option(names = {"--side"}, defaultValue = "BUY", description = "Side: BUY | SELL")
        String side;

        @Option(names = {"--entity-id"}, description = "Entity ID")
        String entityId;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(quoteCmd.parent.baseUrl, quoteCmd.parent.apiKey);
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("productLine", productLine);
                body.put("scenario", scenario);
                body.put("baseCurrency", baseCurrency);
                body.put("quoteCurrency", quoteCurrency);
                body.put("amount", amount);
                body.put("amountCurrency", amountCurrency != null ? amountCurrency : baseCurrency);
                body.put("side", side.toUpperCase());
                body.put("entityId", entityId);
                body.put("traceId", "cli_" + UUID.randomUUID());
                body.put("requestId", "cli_" + UUID.randomUUID());

                String resp = client.post("/quote", body);
                Map<String, Object> result = client.json()
                        .readValue(resp, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter()
                        .writeValueAsString(result));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }

    @Command(name = "validate", description = "Validate an existing FX quote")
    static class ValidateCmd implements Runnable {
        @ParentCommand QuoteCommand quoteCmd;

        @Option(names = {"--id"}, required = true, description = "Quote ID to validate")
        String quoteId;

        @Option(names = {"--expected-amount"}, description = "Expected amount for consistency check")
        BigDecimal expectedAmount;

        @Option(names = {"--expected-currency"}, description = "Expected amount currency")
        String expectedCurrency;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(quoteCmd.parent.baseUrl, quoteCmd.parent.apiKey);
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("quoteId", quoteId);
                body.put("traceId", "cli_" + UUID.randomUUID());
                if (expectedAmount != null) body.put("expectedAmount", expectedAmount);
                if (expectedCurrency != null) body.put("expectedAmountCurrency", expectedCurrency);

                String resp = client.post("/quote:validate", body);
                Map<String, Object> result = client.json()
                        .readValue(resp, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter()
                        .writeValueAsString(result));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }

    @Command(name = "resolve-policy", description = "Resolve policy and tier without creating a quote")
    static class ResolvePolicyCmd implements Runnable {
        @ParentCommand QuoteCommand quoteCmd;

        @Option(names = {"--product-line"}, required = true, description = "Product line (e.g. XPAY)")
        String productLine;

        @Option(names = {"--scenario"}, required = true, description = "Scenario (e.g. CARD_AUTH)")
        String scenario;

        @Option(names = {"--base"}, required = true, description = "Base currency (e.g. EUR)")
        String baseCurrency;

        @Option(names = {"--quote"}, required = true, description = "Quote currency (e.g. USD)")
        String quoteCurrency;

        @Option(names = {"--amount"}, required = true, description = "Transaction amount")
        BigDecimal amount;

        @Option(names = {"--amount-currency"}, description = "Amount currency (defaults to base)")
        String amountCurrency;

        @Option(names = {"--side"}, defaultValue = "BUY", description = "Side: BUY | SELL")
        String side;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(quoteCmd.parent.baseUrl, quoteCmd.parent.apiKey);
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("productLine", productLine);
                body.put("scenario", scenario);
                body.put("baseCurrency", baseCurrency);
                body.put("quoteCurrency", quoteCurrency);
                body.put("amount", amount);
                body.put("amountCurrency", amountCurrency != null ? amountCurrency : baseCurrency);
                body.put("side", side.toUpperCase());

                String resp = client.post("/policy:resolve", body);
                Map<String, Object> result = client.json()
                        .readValue(resp, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter()
                        .writeValueAsString(result));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }
}
