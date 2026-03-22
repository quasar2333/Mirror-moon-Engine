# Skill Runtime Phase 2 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 打通按钮到服务端再回到客户端的最小技能运行时链路，让 demo 技能能真实驱动按钮状态。

**Architecture:** 继续沿用 phase1 已有桥接结构，但把运行时状态收敛成一份服务端快照，并通过最小 S2C 包同步到 `ClientSkillData`。服务端玩家数据用 mixin 正式挂到 `ServerPlayerEntity`，施法改为模板驱动的 GCD/CD 判定，同时在 join/respawn 上注入最小 demo 数据。

**Tech Stack:** Java 17, Fabric API networking/events, Mixin, JUnit 5

---

### Task 1: 定义可测的最小运行时快照与模板驱动施法

**Files:**
- Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/runtime/SkillRuntimeSnapshot.java`
- Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/runtime/SkillTemplateRegistry.java`
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/player/SkillPlayerData.java`
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/runtime/SkillCaster.java`
- Test: `src/test/java/com/ultimate_kevin/mirror_moon_engine/skill/runtime/...`

- [ ] Step 1: 先写快照导出和模板驱动 GCD/CD 的失败测试
- [ ] Step 2: 运行单测确认红态是因为行为缺失
- [ ] Step 3: 补最小 `SkillRuntimeSnapshot`、模板注册表和 `SkillCaster` 纯逻辑入口
- [ ] Step 4: 重跑单测确认绿态

### Task 2: 把 `SkillPlayerData` 正式挂到玩家生命周期并注入 demo 数据

**Files:**
- Modify: `src/main/resources/mirror_moon_engine.mixins.json`
- Modify/Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/mixin/server/...`
- Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/player/SkillDemoDataBootstrap.java`
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/player/ISkillPlayerDataHolder.java`
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/ServerInit.java`
- Test: `src/test/java/com/ultimate_kevin/mirror_moon_engine/skill/player/...`

- [ ] Step 1: 先写 demo 数据种子和复制语义的失败测试
- [ ] Step 2: 运行单测确认红态
- [ ] Step 3: 用 mixin + server lifecycle 事件接入 holder、join/respawn/disconnect 最小闭环
- [ ] Step 4: 重跑相关单测确认绿态

### Task 3: 增加最小 S2C 同步并喂给客户端按钮桥

**Files:**
- Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/network/s2c/...`
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/ClientSkillData.java`
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/ClientCastGateway.java`
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/network/c2s/CastSkillC2SPacket.java`
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/ClientInit.java`
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/SkillButtonBridge.java`
- Optional Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/button/ButtonConfigScreen.java`
- Test: `src/test/java/com/ultimate_kevin/mirror_moon_engine/skill/network/...`

- [ ] Step 1: 先写 S2C 快照编解码和客户端应用入口的失败测试
- [ ] Step 2: 运行单测确认红态
- [ ] Step 3: 实现 S2C 注册、客户端应用和施法后回推同步
- [ ] Step 4: 视余量补 editor 的技能/命令按钮识别提示
- [ ] Step 5: 跑目标测试、`.\gradlew.bat test`、`.\gradlew.bat compileJava`
