---
name: art-of-forging-community-dev
description: 开发、维护、修复和扩展 Art of Forging: Community Edition（1.20.1 Forge）时使用。强制执行全代码块中文注释规范、UTF-8 编码、Tetra 6.17+ 兼容约束、无 Soul Fire'd 独立实现及构建校验流程。
---

# Art of Forging: Community Edition 开发规范

## 强制代码注释规范（必须遵守）

- **全代码块中文注释**：本项目中的所有 Java 类、内部类、方法、事件回调、关键条件分支、循环及独立逻辑代码块，**必须**编写简洁准确的**中文注释**，说明“为什么做”和“做什么”。
- **严禁英文注释**：不允许残留或新增任何英文注释（包含行内注释 `//`、块注释 `/* */` 与 Javadoc `/** */`）；修改已有文件时，须同步将文件内遗留的英文注释替换为中文注释。
- **文件编码**：所有源码、资源、配置与文档统一使用 **UTF-8（无 BOM）**；注意 `gradle.properties` 中会被 `processResources` 展开到 `mods.toml` 的文本字段需避免 ISO-8859-1 中文乱码（使用英文或 `\uXXXX` 转义，注释仍仅用中文）。

## 项目基线与依赖约束

- **目标环境**：Minecraft `1.20.1`、Forge `47.4.23`、Java `17`（`C:\Users\30819\.jdks\ms-17.0.18`）、Mojang 官方映射（`official`）。
- **必须依赖（写入 `mods.toml`）**：
  - `tetra`（开发基线 `6.17.0`，`curse.maven:tetra-289712:8570756`）
  - `mutil`（开发基线 `6.3.0`，`curse.maven:mutil-351914:7772906`）
  - `curios`（开发基线 `5.14.1+1.20.1`，`curse.maven:curios-309927:6418456`）
- **已移除的前置**：本项目**不依赖 `Soul Fire'd` 与 `Cobweb`**，禁止重新引入对 `it.crystalnest.soul_fire_d` 的硬依赖；灵魂火焰相关效果统一用原版机制与粒子自行实现。
- **`mods.toml` 规范**：仅写入必须依赖，禁止写入可选依赖；默认不设最高版本上限，最低版本默认 `[0.0.1,)`（`minecraft` 为 `[1.20.1,)`）。
- **保留开发辅助依赖**：`build.gradle` 中模板自带的 `jei`、`just-enough-characters`（服务端任务自动排除）、`jade` 不可删除，且不可写入 `mods.toml`。

## Tetra 6.13+ / 6.17+ 兼容性要点

- **蓄力技能冷却签名**：`ChargedAbilityEffect.getCooldown` 在 Tetra 6.14+ 中已变更为三参数 `getCooldown(ItemModularHandheld, ItemStack, LivingEntity)`，调用时必须传入 `attacker`。
- **Mixin 映射配置**：目标为 Tetra 非混淆类/字段的 Mixin（如 `ItemModularHandheldAccessor`、`ItemModularHandheldMixin`）统一标注 `remap = false`。
- **模块模型 JSON 格式**：遵循 Tetra `6.13.0+` 的 `ModuleModelRegistry` 格式（如 `tetra:filtered_grid_texture` + `filter`、`tetra:shield`），不得使用已废弃的 `"type": "draw_0"` 等旧类型。
- **常见服务端/客户端边界**：
  - `TickEvent.PlayerTickEvent` 必须检查 `event.phase == TickEvent.Phase.END` 并用 `instanceof ServerLevel` 判定，禁止无校验强转 `(ServerLevel)`。
  - 范围查询生物使用 `level.getEntitiesOfClass(LivingEntity.class, ...)`，禁止将 `getEntities(...)` 粗暴强转为 `List<LivingEntity>`。
- **饰品栏专属词条后缀规范**：
  - 仅在 Curios 饰品栏生效的词条统一在 `net.acetheeldritchking.art_of_forging.client.CurioEffectDisplayHelper` 中登记，客户端通过 `art_of_forging.effect.curio_suffix` 语言键动态拼接后缀（如中文 `【饰品】`、英文 ` [Curio]`），不在单个词条翻译值里写死后缀，确保外部汉化包与多语言兼容。
  - 凡新增仅在饰品栏生效的词条，必须同步登记到 `CurioEffectDisplayHelper` 并补齐中英文语言键。

## 版权与署名保留

- 保留 `LICENSE`（MIT License）以及 `mods.toml`、`README.md` 中对原作者 `AceTheEldritchKing` 及共同作者/贡献者（`MindFaer`、`GamerK`、`meeprdib`、`PeriBooty`、`FaerMinded` 等）的完整署名与致谢。

## Git 与验证命令

- **禁止主动推送**：除非开发者明确要求，否则不要主动推送代码到远程仓库（`git push`）。
- 常规改动验证（不主动打包 JAR）：
  ```powershell
  $env:JAVA_HOME = 'C:\Users\30819\.jdks\ms-17.0.18'
  .\gradlew.bat compileJava processResources --no-daemon
  ```
- 涉及数据包、Mixin 或启动流程改动时，使用 `.\gradlew.bat runServer --no-daemon` 实测确认所有 Tetra 数据表与世界正常加载。
