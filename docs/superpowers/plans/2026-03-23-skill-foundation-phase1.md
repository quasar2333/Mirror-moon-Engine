# Skill Foundation Phase 1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 收编当前 skill 原型并补齐最小数据/运行时骨架，使 skill 桥接代码能够进入仓库并通过编译验证。

**Architecture:** 先在纯 Java 层落地可测试的数据模型和按钮技能语义，再补客户端/服务端的最小 holder 与 caster 骨架。现有按钮系统保持兼容命令按钮，只为 skill 按钮增加最小必需字段和运行时状态，不做大重构。

**Tech Stack:** Java 17, Fabric Loom, Mojang Codec, JUnit 5

---

### Task 1: 建立可测试的技能基础模型

**Files:**
- Modify: `build.gradle`
- Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/model/...`
- Test: `src/test/java/com/ultimate_kevin/mirror_moon_engine/skill/model/...`

- [ ] **Step 1: 写失败测试**
- [ ] **Step 2: 运行测试确认失败**
- [ ] **Step 3: 实现角色/技能模板/技能变体/技能树节点与枚举的最小 Codec 模型**
- [ ] **Step 4: 运行测试确认通过**

### Task 2: 收编现有桥接原型并补齐编译缺口

**Files:**
- Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/ClientSkillData.java`
- Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/player/ISkillPlayerDataHolder.java`
- Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/player/SkillPlayerData.java`
- Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/runtime/SkillCaster.java`
- Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/ClientCastGateway.java`
- Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/client/SkillButtonBridge.java`
- Create: `src/main/java/com/ultimate_kevin/mirror_moon_engine/skill/network/c2s/CastSkillC2SPacket.java`

- [ ] **Step 1: 把主工作区现有 3 个原型迁入 worktree**
- [ ] **Step 2: 让最小数据 holder/caster 契约落地并消除缺失类型**
- [ ] **Step 3: 保持服务端权威边界，只做最小验证与日志，不扩成完整玩法**

### Task 3: 对齐按钮系统最小技能语义并验证

**Files:**
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/button/CustomButton.java`
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/button/CustomButtonManager.java`
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/ClientInit.java`
- Modify: `src/main/java/com/ultimate_kevin/mirror_moon_engine/ServerInit.java`
- Test: `src/test/java/com/ultimate_kevin/mirror_moon_engine/button/...`

- [ ] **Step 1: 写按钮技能模式失败测试**
- [ ] **Step 2: 运行测试确认失败**
- [ ] **Step 3: 为 `CustomButton` 增加 skill 字段与运行时状态，保持命令按钮兼容**
- [ ] **Step 4: 接入 client tick / server packet 最小注册**
- [ ] **Step 5: 运行 `.\gradlew.bat test` 与 `.\gradlew.bat compileJava`**
