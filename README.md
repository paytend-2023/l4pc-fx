# FX Module

FX 是 Genesis PC 中的汇率服务模块，当前按 v2 契约实现以下核心能力：

- 多源汇率聚合
- 可版本化的 policy / tier 定价
- `quote` / `quote:validate` / `policy:resolve`
- 多作用域 kill-switch
- Admin API
- `pc-fx` CLI

## 关键路径

服务入口：

- Quote API: `/pc/fx/v1`
- Admin API: `/pc/fx/v1/admin`
- CLI: `/Users/antoine/Documents/Paytend_code/genesis-pc/FX/cli/bin/pc-fx`

文档与样例：

- CLI 快速开始: [docs/cli-quickstart.md](/Users/antoine/Documents/Paytend_code/genesis-pc/FX/docs/cli-quickstart.md)
- Policy JSON 模板: [docs/policy-template.json](/Users/antoine/Documents/Paytend_code/genesis-pc/FX/docs/policy-template.json)
- 整改说明: [docs/整改方案.md](/Users/antoine/Documents/Paytend_code/genesis-pc/FX/docs/整改方案.md)

## 当前状态

这轮整改已经把主链切到新版本语义：

- policy 状态机: `DRAFT -> SUBMITTED -> APPROVED/ACTIVE -> RETIRED`
- tier 定价: `buy_markup_bps / sell_markup_bps / slippage_bps`
- quote 响应: `appliedRate / policy / guardrail / trace`
- kill-switch scope: `GLOBAL / PRODUCT_LINE / SCENARIO / PAIR`
- CLI 支持 policy lifecycle、quote、validate、resolve-policy

## 注意

当前工作区里的 Maven 在此环境下会出现长时间静默挂起，所以代码整改主要通过静态检查和单元测试代码收口，尚未拿到一轮稳定的整仓编译确认。
