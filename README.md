# Art of Forging: Community Edition（Minecraft 1.20.1 Forge）

本项目是 Tetra 附属模组 **Art of Forging: A Tetra Addon** 的 **Minecraft 1.20.1 Forge** 社区维护与扩展版工作区，基于 Forge 47.4.23、Java 17 与 Mojang 官方映射构建。

## 必须依赖

| 模组 | Mod ID | 用途说明 |
| :--- | :--- | :--- |
| **Tetra** | `tetra` | 核心模块化装备前置（开发依赖 1.20.1 最新版 `6.17.0`） |
| **mutil** | `mutil` | Tetra 与本模组核心库前置（开发依赖 1.20.1 最新版 `6.3.0`） |
| **Curios API** | `curios` | 模块化饰品（`ModularArtifact`）与饰品效果前置（开发依赖 `5.14.1+1.20.1`） |

> 本社区版已移除原版对 `Soul Fire'd`（及 `Cobweb`）的强制前置依赖。开发环境同时保留模板自带的 JEI、Just Enough Characters（仅客户端）与 Jade 辅助依赖，它们均不写入 `mods.toml`，也不会打入正式产物。

## 构建与运行

```powershell
$env:JAVA_HOME = 'C:\Users\30819\.jdks\ms-17.0.18'
.\gradlew.bat compileJava processResources
.\gradlew.bat runClient
```

## 原作者署名与致谢（Credits & Attribution）

本社区版源自 **Art of Forging: A Tetra Addon**，完整保留原作者及历代贡献者署名，特此致谢：

- **原作者（Original Author）**：`AceTheEldritchKing`（CurseForge：`Ace_The_Eldritch_King`）
- **原项目共同作者与维护者（Co-Authors & Maintainers）**：`MindFaer`、`GamerK`、`meeprdib`、`PeriBooty`、`FaerMinded`
- **原项目历史贡献与致谢名单（Special Thanks）**：`Noobulus`、`Legomastar`、`Nexus`、`Panda`、`Smartin-B`
- **Tetra / mutil 原作者**：`Mickelus`
- **社区版维护（Community Edition）**：`HP`

### 原项目链接

- CurseForge：[Art of Forging: A Tetra Addon](https://www.curseforge.com/minecraft/mc-mods/art-of-forging-a-tetra-addon)
- Modrinth：[Art of Forging: A Tetra Addon](https://modrinth.com/mod/art-of-forging-tetra)
- GitHub：[AceTheEldritchKing/art_of_forging](https://github.com/AceTheEldritchKing/art_of_forging)

## 许可证（License）

本项目沿用原项目在 CurseForge、Modrinth 与 `mods.toml` 中声明的 **MIT License**，完整许可证条款见根目录 [LICENSE](LICENSE)。
