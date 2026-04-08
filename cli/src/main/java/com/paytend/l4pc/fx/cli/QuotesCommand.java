package com.paytend.l4pc.fx.cli;

import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.ParentCommand;

import java.util.Map;

import com.fasterxml.jackson.core.type.TypeReference;

@Command(name = "quotes", description = "Query FX quotes",
        subcommands = {QuotesCommand.ListCmd.class, QuotesCommand.GetCmd.class})
public class QuotesCommand implements Runnable {

    @ParentCommand PcFxCli parent;

    @Override
    public void run() {
        picocli.CommandLine.usage(this, System.out);
    }

    @Command(name = "list", description = "List FX quotes (paginated)")
    static class ListCmd implements Runnable {
        @ParentCommand QuotesCommand quotesCmd;

        @Option(names = {"--product-line"}, description = "Filter by product line")
        String productLine;

        @Option(names = {"--page"}, defaultValue = "0", description = "Page number (0-based)")
        int page;

        @Option(names = {"--size"}, defaultValue = "20", description = "Page size")
        int size;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(quotesCmd.parent.baseUrl, quotesCmd.parent.apiKey);
                String path = "/admin/quotes?page=" + page + "&size=" + size;
                if (productLine != null) path += "&productLine=" + productLine;
                String body = client.get(path);
                Map<String, Object> result = client.json()
                        .readValue(body, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter()
                        .writeValueAsString(result));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }

    @Command(name = "get", description = "Get a specific quote by ID")
    static class GetCmd implements Runnable {
        @ParentCommand QuotesCommand quotesCmd;

        @Option(names = {"--id"}, required = true, description = "Quote ID")
        String quoteId;

        @Override
        public void run() {
            try {
                FxApiClient client = new FxApiClient(quotesCmd.parent.baseUrl, quotesCmd.parent.apiKey);
                String body = client.get("/quotes/" + quoteId);
                Map<String, Object> result = client.json()
                        .readValue(body, new TypeReference<>() {});
                System.out.println(client.json().writerWithDefaultPrettyPrinter()
                        .writeValueAsString(result));
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
                System.exit(1);
            }
        }
    }
}
