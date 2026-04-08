# CLAUDE.md — l4pc-fx

独立的 FX 汇率服务，位于 `genesis-pc/FX/`。独立构建、独立部署、独立数据库。

## 0. 命名对照表（统一规范）

| 类型 | 命名 |
|------|------|
| Layer | L4PC (Platform Capabilities) |
| Repo / Service | `l4pc-fx` |
| Artifact (Maven) | `l4pc-fx` |
| Database / Schema | `l4pc_fx` |
| Java Package | `com.paytend.l4pc.fx` |
| API Path | `/l4pc/fx/v1/...` |
| Docker Image | `l4pc-fx` |
| Infra (prod) | `prod-l4pc-fx-svc`, `prod-l4pc-fx-db` |
| Kafka Topic (预留) | `platform.l4pc.fx.quote_created.v1` |
| SDK (预留) | `sdk-l4pc-fx` |

## 1. 项目定位

本服务是 Paytend 架构中的 **PC (Platform Capabilities)** 层组件，提供多源 FX 汇率聚合能力。

- 为 L3 业务域提供实时 FX 报价
- 不参与资金路径（不调 L2，不写 L1）
- 不做业务决策（不持有状态机、不执行结算）
- 输出报价、定价证据、策略决策支持

**硬性边界**：

- L3 Domain 禁止自行加点/滑点，只能选择 side（BUY/SELL）与场景
- 所有报价必须返回 `policy_id/version/tier_id`（审计可追溯）
- 策略变更必须版本化 + maker-checker，旧版本保留可回放
- 必须有 DEFAULT 兜底策略（`GLOBAL/DEFAULT/ALL_PAIRS`）
- 若命中不到策略：报价失败，不能"用 0 点差先跑"

## 2. 技术栈

| 项 | 值 |
|---|---|
| 语言 | Java 21 |
| 框架 | Spring Boot 3.5.7 |
| 数据库 | MySQL 8.4 (独立库 `l4pc_fx`) |
| ORM | Spring Data JPA / Hibernate |
| 迁移 | Flyway (V1-V16) |
| 指标 | Micrometer + Prometheus |
| 容器 | Docker (multi-stage, Corretto 21, ZGC) |
| 测试 | JUnit 5 + Mockito + H2 |

## 3. 目录结构

```
FX/
├── pom.xml                     # 独立 pom，parent = spring-boot-starter-parent
├── Dockerfile                  # 多阶段构建
├── docker-compose.yml          # MySQL + FX 服务一键启动
├── .dockerignore
├── mvnw / .mvn/                # Maven Wrapper
├── src/main/java/com/paytend/l4pc/fx/
│   ├── FxApplication.java      # Spring Boot 入口
│   ├── api/                    # 请求/响应 DTO
│   ├── config/                 # Security, Provider, SSO 配置
│   ├── domain/                 # JPA Entity + Repository
│   ├── service/                # 核心业务逻辑
│   │   ├── provider/           # Provider HTTP 客户端 (ECB, CMC, XC, BOC)
│   │   └── event/              # 领域事件
│   └── web/                    # Controller
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/           # Flyway V1-V16
├── src/test/java/              # 单元测试
├── cli/                        # CLI 命令行工具 (独立 jar)
└── docs/                       # 补充文档
```

## 4. 本地启动

```bash
# 1. 启动 MySQL（独立实例，端口 3307，库名 l4pc_fx）
cd genesis-pc/FX
docker compose up -d mysql

# 2. 等待 MySQL 健康
docker compose exec mysql mysqladmin ping -h 127.0.0.1 -uroot -proot

# 3. 启动 FX 服务
source ~/.profile   # 加载 JAVA_HOME (Java 21)
./mvnw spring-boot:run
# 服务监听 http://localhost:8081
```

### 全容器模式

```bash
docker compose up -d --build
# MySQL: localhost:3307, FX: localhost:8081
```

## 5. 构建和测试

```bash
# 编译
./mvnw compile

# 运行测试 (27 tests)
./mvnw test

# 打包 (跳过测试)
./mvnw package -DskipTests

# Docker 镜像
docker build -t l4pc-fx:latest .
```

## 6. 核心流程：报价 Pipeline

```
Kill-Switch → Resolve Policy → Multi-Source Aggregate → Tier Selection
→ Stress Multiplier → BLACK_SWAN Check → BUY/SELL Calc → Guardrail
→ Persist (短事务) → Events → Return Quote
```

关键设计：
- **两阶段 quote**：Phase 1 (无事务: 外部 I/O + 计算) → Phase 2 (短事务: 持久化 + 事件)
- **纯读 resolve**：`resolvePolicyMatch()` 不写状态，`APPROVED→ACTIVE` 由调度器驱动
- **策略可配阈值**：聚合引擎从 policy 读 outlier/stress/black-swan 阈值，无值时用 fallback
- **ACTIVE 唯一约束**：同一 product_line + scenario 只允许一个 ACTIVE policy（DB 级保证）

## 7. API 路径

### 报价（公共 API）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/l4pc/fx/v1/quote` | 生成报价 |
| GET | `/l4pc/fx/v1/quotes/{quoteId}` | 查询报价 |
| POST | `/l4pc/fx/v1/quote:validate` | 报价校验 (TTL + 金额 + policy) |
| POST | `/l4pc/fx/v1/policy:resolve` | 策略解析预览（不生成 quote_id） |
| GET | `/l4pc/fx/v1/health` | 健康检查 |
| GET | `/l4pc/fx/v1/metadata/pairs` | 支持币对元数据 |

### 管理（Admin API）

| 方法 | 路径 | 说明 |
|------|------|------|
| GET/POST | `/l4pc/fx/v1/admin/policies` | 策略 CRUD |
| POST | `/l4pc/fx/v1/admin/policies/{id}:submit` | DRAFT → SUBMITTED |
| POST | `/l4pc/fx/v1/admin/policies/{id}:approve` | SUBMITTED → ACTIVE |
| POST | `/l4pc/fx/v1/admin/policies/{id}:activate` | 带 effectiveAt 审批 |
| POST | `/l4pc/fx/v1/admin/policies/{id}:reject` | SUBMITTED → RETIRED |
| POST | `/l4pc/fx/v1/admin/policies/{id}:retire` | ACTIVE/APPROVED → RETIRED |
| GET/POST | `/l4pc/fx/v1/admin/kill-switch/*` | Kill-Switch 管控 |
| GET | `/l4pc/fx/v1/admin/quotes` | 报价列表 |
| GET | `/l4pc/fx/v1/admin/audit` | 审计查询 (entityId/quoteId/policyId/时间范围) |
| GET/PUT | `/l4pc/fx/v1/admin/mock-rates/*` | Mock 汇率管理 |

## 8. 策略状态机

```
DRAFT → SUBMITTED → APPROVED (延迟生效) → ACTIVE → RETIRED
                  → ACTIVE   (立即生效)  → RETIRED
                  → RETIRED  (拒绝)
```

- `approve()` 不传 `effectiveAt` → 立即激活，退役旧 ACTIVE
- `approve(effectiveAt=future)` → 设为 APPROVED，现网 ACTIVE 继续服务
- `activatePendingPolicy()` → 调度器调用，到期原子切换

## 9. Provider 配置

| Provider | 默认 | 环境变量 |
|----------|------|----------|
| ECB | 启用 | — |
| CoinMarketCap | 禁用 | `CMC_ENABLED=true` + `CMC_API_KEY` |
| XC | 禁用 | `XC_ENABLED=true` + `XC_BASE_URL` + `XC_API_KEY` |
| BOC | 禁用 | `BOC_ENABLED=true` + `BOC_BASE_URL` + `BOC_API_KEY` |

## 10. 数据库

独立库 `l4pc_fx`，通过 Flyway 管理 schema。

**表清单** (7 张)：
`fx_pricing_policy`, `fx_policy_rate_source`, `fx_pricing_tier`,
`fx_quote`, `fx_rate_evidence`, `fx_kill_switch`, `fx_mock_rate`

**重要约束**：
- `uq_single_active_per_scope` — 保证同一 product_line+scenario 只有一个 ACTIVE policy
- `fx_quote.id` — UUID, 报价幂等键
- `fx_rate_evidence.quote_id` — 关联聚合证据

## 11. 环境变量

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3307/l4pc_fx...` | 数据库连接 |
| `SPRING_DATASOURCE_USERNAME` | `genesis` | 数据库用户 |
| `SPRING_DATASOURCE_PASSWORD` | `genesis` | 数据库密码 |
| `SERVER_PORT` | `8081` | 服务端口 |
| `GOOGLE_CLIENT_ID` | — | Google SSO (可选) |
| `GOOGLE_CLIENT_SECRET` | — | Google SSO (可选) |
| `CMC_API_KEY` | — | CoinMarketCap API key |
| `CMC_ENABLED` | `false` | 启用 CMC provider |
| `XC_BASE_URL` / `XC_API_KEY` / `XC_ENABLED` | — | XC provider |
| `BOC_BASE_URL` / `BOC_API_KEY` / `BOC_ENABLED` | — | BOC provider |

## 12. Docker 部署

```bash
# 开发环境 (本地)
docker compose up -d

# 生产构建
docker build -t l4pc-fx:latest .
docker run -p 8081:8081 \
  -e SPRING_DATASOURCE_URL=jdbc:mysql://db:3306/l4pc_fx \
  -e SPRING_DATASOURCE_USERNAME=prod_user \
  -e SPRING_DATASOURCE_PASSWORD=prod_pass \
  l4pc-fx:latest
```

镜像特征：
- 多阶段构建 (builder + runtime)
- Corretto 21 base
- ZGC 垃圾回收
- MaxRAMPercentage=75% (容器友好)
- 最终镜像不包含源码和构建工具

## 13. CLI 接口

```
pc-fx policies list
pc-fx policies get --id <id>
pc-fx policies submit --id <id>
pc-fx policies approve --id <id>
pc-fx kill-switch list
pc-fx kill-switch activate --product-line XPAY --reason "..."
pc-fx kill-switch restore --product-line XPAY
pc-fx quotes list --product-line XPAY
pc-fx quote generate --product-line XPAY --scenario CARD_AUTH --base EUR --quote USD --amount 1000
```

---

# FX 开发规范 (L4PC-FX Development Specification v2)

以下内容源自 L4PC-FX 开发规范 v2，是本模块的**工程落地标准**。

## 14. 策略维度与匹配规则 (Policy Matching)

### 14.1 维度（Phase 2 必须支持）

- `product_line`: `BANK` | `PAY` | `XPAY` | `CRYPTO`
- `scenario`: 业务场景码（如 `FX_CONVERT`, `CARD_AUTH`, `ACQUIRING_SETTLEMENT`, `ONRAMP` 等）
- `currency_pair`: base/quote（如 EUR/USD）
- `amount` + `amount_currency`（用于阶梯匹配）
- 可选：`channel_id` / `entity_segment`（预留但不强制）

### 14.2 匹配优先级（从高到低）

1. 精确匹配：`product_line + scenario + currency_pair`
2. 回退：`product_line + scenario + ALL_PAIRS`
3. 回退：`product_line + DEFAULT + currency_pair`
4. 最后兜底：`GLOBAL + DEFAULT + ALL_PAIRS`

**规则：必须永远能匹配到一条 ACTIVE policy。**

### 14.3 Policy Resolve 详细流程

1. 用 `(product_line, scenario)` 选 ACTIVE policy
2. 按 `pair_scope` 匹配：`ALL` 或 `LIST` 包含该币对
3. 计算 `amount_in_base`（若 `amount_currency != base`，先用 mid 折算）
4. 按 `min_amount_in_base <= amount_in_base < max_amount_in_base` (or null) 选 tier
5. 通过 guardrails（可选）：偏离 reference 超阈值则拒绝或切换来源
6. 生成 quote（带 `policy_id/version/tier_id` 以便审计回放）

### 14.4 场景枚举（最小集合）

| product_line | scenarios |
|---|---|
| BANK | `FX_CONVERT`, `TRANSFER`, `WITHDRAW` |
| PAY | `ACQUIRING_SETTLEMENT`, `REFUND`, `PAYOUT` |
| XPAY | `CARD_AUTH`, `CARD_CLEARING` |
| CRYPTO | `ONRAMP`, `OFFRAMP`, `WITHDRAW`, `SWAP` |

先用最小集合，后续扩场景只新增枚举+策略，不改算法。

## 15. 阶梯点差/滑点模型 (Tiered Spread & Slippage)

### 15.1 Tier 定义

以"本次换汇的名义金额"做 tier，统一用 `amount_in_base`（`tiering_basis = AMOUNT_IN_BASE`，固定不可更改）。

若 `amount_currency != base`：需先把 amount 换算成 base 再做 tier 匹配（用 mid 换算 tier，避免买卖差异导致跨档抖动）。

Tier 结构：
- `min_amount_in_base`（含）
- `max_amount_in_base`（不含，null = 无上限）
- `buy_markup_bps`
- `sell_markup_bps`
- `slippage_bps`（可单独配置）
- `rounding`（可选，覆盖 policy 默认 rounding）
- `enabled`

### 15.2 计算公式（固定口径，不允许各产品线自定义）

令 `bps(x) = x / 10000`

```
buy_rate  = mid_rate * (1 + bps(buy_markup_bps + slippage_bps))
sell_rate  = mid_rate * (1 - bps(sell_markup_bps + slippage_bps))
```

然后对 `buy_rate` / `sell_rate` 做 rounding（tier 可覆盖 policy 默认 rounding）。

- 若请求 `side=BUY` → `applied_rate = buy_rate`
- 若请求 `side=SELL` → `applied_rate = sell_rate`

### 15.3 术语定义

| 术语 | 定义 |
|------|------|
| `mid_rate` | 外部或参考源的中间价（base→quote） |
| `buy_rate` | 用户"买 quote、卖 base"时的 rate（通常比 mid 更差） |
| `sell_rate` | 用户"卖 quote、买 base"时的 rate（通常比 mid 更差） |
| `markup_bps` | 点差（bps），施加在 mid 上 |
| `slippage_bps` | 额外缓冲（波动/执行风险缓冲），同样施加在 mid 上 |

### 15.4 输出必须包含

- `applied_tier_id`
- `policy_id` + `version`
- `mid_rate_source`（provider/ECB）
- `inputs_hash`（可选，用于快速审计一致性校验）

## 16. 数据模型 (JSON Schema)

### 16.1 FXPricingPolicy（主表）

核心字段：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `policy_id` | UUID | Y | 主键 |
| `name` | string(3-120) | Y | 策略名称 |
| `status` | enum | Y | `DRAFT` / `ACTIVE` / `DEPRECATED` |
| `version` | int >= 1 | Y | 版本号 |
| `product_line` | enum | Y | `BANK` / `PAY` / `XPAY` / `CRYPTO` |
| `scenario` | string(2-64) | Y | 场景码 |
| `pair_scope` | object | Y | `{type: "ALL"}` 或 `{type: "LIST", pairs: [{base, quote}]}` |
| `tiering_basis` | enum | Y | 固定 `AMOUNT_IN_BASE` |
| `rounding` | object | N | `{scale: 0-12, mode: "HALF_UP"/"HALF_EVEN"/"DOWN"/"UP"}` |
| `guardrails` | object | N | `{max_deviation_bps_vs_reference, kill_switch}` |
| `effective_at` | datetime | Y | 生效时间 |
| `expires_at` | datetime | N | 失效时间 |
| `governance` | object | Y | 含 `created_by`, `approved_by`, `change_reason` 等 |
| `tiers` | array | Y | 阶梯配置（至少 1 条） |

### 16.2 FXPricingTier（子表）

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `tier_id` | string(1-64) | Y | 阶梯标识 |
| `min_amount_in_base` | number > 0 | Y | 最小金额（含） |
| `max_amount_in_base` | number > 0 / null | N | 最大金额（不含），null = 无上限 |
| `buy_markup_bps` | int 0-100000 | Y | 买入点差 |
| `sell_markup_bps` | int 0-100000 | Y | 卖出点差 |
| `slippage_bps` | int 0-100000 | Y | 滑点缓冲 |
| `rounding` | object / null | N | 覆盖 policy 默认 rounding |
| `enabled` | boolean | Y | 启停 |

### 16.3 FXQuote（报价审计表）

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `quote_id` | UUID | Y | 报价 ID，幂等键 |
| `requested_at` | datetime | Y | 请求时间 |
| `base` / `quote` | ISO 4217 | Y | 币对 |
| `side` | enum | Y | `BUY` / `SELL` |
| `amount` / `amount_currency` | number / ISO 4217 | Y | 金额与币种 |
| `product_line` / `scenario` | string | Y | 业务范围 |
| `mid_rate` | number | Y | 中间价 |
| `mid_source` | object | Y | `{type: "PROVIDER"/"REFERENCE", provider?, reference?}` |
| `provider_timestamp` | datetime | Y | Provider 报价时间 |
| `buy_rate` / `sell_rate` | number | Y | 买入/卖出价 |
| `applied_rate` | number | Y | 最终适用价 |
| `policy` | object | Y | `{policy_id, version, tier_id, buy_markup_bps, sell_markup_bps, slippage_bps}` |
| `expiry_at` | datetime | Y | 报价失效时间 |
| `trace` | object | Y | `{trace_id, entity_id?, channel_id?}` |
| `raw_pointer` | string / null | N | 原始 provider 响应指针 |
| `inputs_hash` | SHA-256 hex / null | N | 输入一致性校验 |

## 17. API 契约详细定义

### 17.1 POST `/l4pc/fx/v1/quote` — 生成报价

**Request 必填字段**：`base`, `quote`, `side` (BUY/SELL), `amount`, `amount_currency`, `product_line`, `scenario`

**可选字段**：`entity_id`, `channel_id`, `quote_ttl_ms` (默认 10000ms, 范围 100-600000), `prefer_source` (PROVIDER/REFERENCE), `trace` (含 `trace_id`)

**Response（给 L3 Domain 最小字段集）**：
`quote_id`, `requested_at`, `expiry_at`, `base`, `quote`, `side`, `amount`, `amount_currency`, `mid_rate`, `provider_timestamp`, `buy_rate`, `sell_rate`, `applied_rate`, `policy` (含 `policy_id/version/tier_id/markup_bps`), `trace` (含 `trace_id`)

**Response（Ops/UI 扩展字段）**：
额外包含 `mid_source`, `guardrail_check` (含 `passed/deviation_bps_vs_reference/max_allowed_bps/reason`), `calculation` (含 markup/slippage/rounding 明细), `raw_pointer`, `inputs_hash`

### 17.2 POST `/l4pc/fx/v1/policy:resolve` — 策略解析预览

**Request**：同 quote 但不生成 quote_id。必填 `base`, `quote`, `product_line`, `scenario`, `amount`, `amount_currency`

**Response**：
- `resolved` (boolean) + `resolution_id` (确定性 hash)
- `match`: 命中的 policy/tier + `applied` (buy/sell/slippage bps + rounding) + `guardrails`
- `not_found_reason`: `NO_ACTIVE_POLICY` / `PAIR_NOT_COVERED` / `TIER_NOT_COVERED` / `KILL_SWITCH_ON` / `GUARDRAIL_BLOCKED`
- `inputs_hash`: SHA-256

### 17.3 POST `/l4pc/fx/v1/quote:validate` — 报价校验

校验内容：TTL 未过期 + 金额匹配 + policy 版本未变更

## 18. 事件定义

| 事件 | 触发条件 | 用途 |
|------|----------|------|
| `FxQuoteCreated` | 报价成功创建 | 下游订阅、审计 |
| `FxGuardrailBreached` | 护栏检查未通过 | 告警、运营介入 |
| `FxPolicyActivated` | Policy 激活 | 配置变更通知 |
| `FxKillSwitchToggled` | Kill-Switch 变更 | 紧急管控通知 |

## 19. 错误码规范

| 错误码 | 含义 |
|--------|------|
| `KILL_SWITCH_ON` | 该产品线/场景的 Kill-Switch 已开启 |
| `NO_ACTIVE_POLICY` | 未找到 ACTIVE 策略 |
| `PAIR_NOT_COVERED` | 策略不覆盖该币对 |
| `TIER_NOT_COVERED` | 金额不在任何阶梯范围内 |
| `GUARDRAIL_BLOCKED` | 偏离参考价超过护栏阈值 |
| `QUOTE_EXPIRED` | 报价已过 TTL |
| `QUOTE_NOT_FOUND` | 报价不存在 |
| `POLICY_VERSION_CHANGED` | 报价时的策略版本已变更 |
| `INVALID_CURRENCY_PAIR` | 不支持的币对 |
| `INVALID_AMOUNT` | 金额无效（0/负数） |

## 20. 策略校验规则（工程必须实现）

1. tiers 必须覆盖所有金额：第一档 min > 0，最后一档 max = null，中间不允许空洞
2. tier 不能重叠：相邻档位 `prev.max == next.min`（或 `next.min >= prev.max` 且不交叉）
3. `buy_markup_bps` / `sell_markup_bps` / `slippage_bps` 不得为负
4. `pair_scope.type=LIST` 必须给 pairs；`ALL` 不允许给 pairs
5. ACTIVE policy 必须已审批：`approved_by` / `approved_at` 不为空
6. 同一 `(product_line, scenario, pair_scope)` 同一时间窗口只能有 1 条 ACTIVE（避免匹配歧义）

## 21. 管理后台 UI 结构

### A. Policy Registry

列表展示：`product_line / scenario / pair_scope / version / status / effective_at`，支持按币对、场景、状态搜索。

### B. Policy Editor（策略编辑）

- scope：`product_line` + `scenario` + currency pair(s)
- `tiering_basis` 固定显示 `AMOUNT_IN_BASE`（不可改）
- tiers 表格编辑（增删行）
- preview：输入 amount → 预览命中 tier + 计算后的 buy/sell

### C. Guardrails（护栏）

- max deviation vs reference（可选但建议）
- kill switch
- 生效窗口（effective_at）

### D. Approval（审批流）

- maker 提交 → checker 审批
- 变更原因必填
- 版本 diff 自动生成（tiers 改了什么）

### E. Quote Audit（报价审计）

按 `quote_id / 时间 / 场景` 查询，展示：mid、bps、policy 版本、tier、最终 buy/sell、证据指针。

## 22. 架构边界 (PC 层规则)

本服务 **可以**：
- 评估规则、产生决策输入
- 持久化报价和证据
- 发布事件
- 暴露只读/查询 API

本服务 **不可以**：
- 调用 L2 记账
- 写 L1 余额
- 执行资金扣减/补偿/结算
- 持有业务状态机
- 绕过 L3 直接执行业务决策

## 23. 与其他服务的关系

本服务与 `genesis-pc` 仓库内的其他模块 (pricing, eligibility 等) **共享同一个 git 仓库**，但：
- 独立 `pom.xml`（无 parent 依赖，artifactId = `l4pc-fx`）
- 独立数据库 (`l4pc_fx`)
- 独立 Docker 镜像 (`l4pc-fx`) 和部署单元
- 独立端口 (8081)
- 无运行时代码依赖
- 命名符合统一 7 层规范：Layer `l4pc` + Domain `fx`

## 24. 变更检查清单

改动前回答：
1. 改动属于哪个包？(api / domain / service / web / config)
2. 是否碰了资金路径？(必须回答 No)
3. 是否影响 policy 状态机？
4. 是否影响 API 契约？(需同步更新测试和文档)
5. 最小验证范围？(`./mvnw test` 或具体测试类)
6. 是否影响阶梯点差计算公式？（公式固定，不允许各产品线自定义）
7. 是否影响 tier 校验规则？（6 条校验规则必须全部通过）
