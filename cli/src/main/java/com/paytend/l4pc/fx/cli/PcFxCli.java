package com.paytend.l4pc.fx.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

/**
 * pc-fx — CLI interface for the FX Rate Service.
 *
 * Usage:
 *   pc-fx policies list
 *   pc-fx policies get --id <id>
 *   pc-fx kill-switch list
 *   pc-fx kill-switch activate --product-line XPAY --reason "..."
 *   pc-fx quotes list --product-line XPAY
 *   pc-fx quote generate --product-line XPAY --scenario CARD_AUTH --base EUR --quote USD --amount 1000
 */
@Command(name = "pc-fx",
        mixinStandardHelpOptions = true,
        version = "pc-fx 1.0.0",
        description = "CLI for FX Rate Service (L4PC-FX)",
        subcommands = {
                PoliciesCommand.class,
                KillSwitchCommand.class,
                QuotesCommand.class,
                QuoteCommand.class,
        })
public class PcFxCli implements Runnable {

    static final String DEFAULT_BASE_URL = "http://localhost:8081/pc/fx/v1";

    @Option(names = {"--base-url"}, description = "FX API base URL (default: ${DEFAULT-VALUE})",
            defaultValue = DEFAULT_BASE_URL, scope = CommandLine.ScopeType.INHERIT)
    String baseUrl;

    @Option(names = {"--api-key"}, description = "API key for CLI auth. Falls back to PC_API_KEY.",
            defaultValue = "${env:PC_API_KEY}", scope = CommandLine.ScopeType.INHERIT)
    String apiKey;

    @Override
    public void run() {
        CommandLine.usage(this, System.out);
    }

    public static void main(String[] args) {
        int exitCode = new CommandLine(new PcFxCli()).execute(args);
        System.exit(exitCode);
    }
}
