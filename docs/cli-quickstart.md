# FX CLI Quickstart

Build the CLI:

```bash
cd /Users/antoine/Documents/Paytend_code/genesis-pc/FX/cli
mvn package -DskipTests
```

List policies:

```bash
/Users/antoine/Documents/Paytend_code/genesis-pc/FX/cli/bin/pc-fx policies list
```

Create a policy from JSON:

```bash
/Users/antoine/Documents/Paytend_code/genesis-pc/FX/cli/bin/pc-fx \
  policies create \
  --file /Users/antoine/Documents/Paytend_code/genesis-pc/FX/docs/policy-template.json
```

Update a DRAFT policy:

```bash
/Users/antoine/Documents/Paytend_code/genesis-pc/FX/cli/bin/pc-fx \
  policies update \
  --id <policy-id> \
  --file /Users/antoine/Documents/Paytend_code/genesis-pc/FX/docs/policy-template.json
```

Run the policy lifecycle:

```bash
/Users/antoine/Documents/Paytend_code/genesis-pc/FX/cli/bin/pc-fx policies submit --id <policy-id>
/Users/antoine/Documents/Paytend_code/genesis-pc/FX/cli/bin/pc-fx policies approve --id <policy-id>
/Users/antoine/Documents/Paytend_code/genesis-pc/FX/cli/bin/pc-fx policies retire --id <policy-id>
```

Resolve policy without creating a quote:

```bash
/Users/antoine/Documents/Paytend_code/genesis-pc/FX/cli/bin/pc-fx \
  quote resolve-policy \
  --product-line BANK \
  --scenario FX_CONVERT \
  --base EUR \
  --quote USD \
  --amount 100 \
  --amount-currency EUR \
  --side BUY
```

Use API key auth when needed:

```bash
PC_API_KEY=your-key /Users/antoine/Documents/Paytend_code/genesis-pc/FX/cli/bin/pc-fx policies list
```
