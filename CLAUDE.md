# CLAUDE.md

入口索引。硬规则在 `AGENTS.md`，细节规范在 `docs/`，模块规则在各目录的 `CLAUDE.md`；本文件不复制细节，避免上下文浪费与多处不一致。

## 项目定位

本地运行的 Android 求职自动化应用（Kotlin / Jetpack Compose，单 Activity，无网络权限）：BOSS直聘、智联招聘的账号管理、消息同步、海投任务、定时追聊与自动化定位管理，数据存本机 SQLite（`jobmate.db`）。

## 目录地图

```text
app/src/main/java/com/jobmate/app/
  JobMateApp.kt   应用入口与服务装配
  core/           纯逻辑：模型、解析、过滤、模板、主题、定位组件定义（见 core/CLAUDE.md）
  data/           Db.kt 表结构与迁移、DataStore.kt 读写快照、BackupManager.kt 备份（见 data/CLAUDE.md）
  automation/     无障碍驱动、自动化引擎、悬浮窗、平台适配器（见 automation/CLAUDE.md）
  notify/         通知监听、追聊调度、通知提醒
  ui/             Compose 页面与主题（见 ui/CLAUDE.md）
app/src/test/     JUnit 单元测试
docs/             架构、设计、版本、缺陷、发版文档
.workflow/        Gitee Go CI 配置
```

## 构建与测试

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

JDK 17、Android SDK Platform 34、Build-Tools 34.0.0。CI 在 push main/develop 与 PR 到 main 时自动跑同一组命令。手动打包校验与发版流程见 `AGENTS.md` 与 `docs/发版前检查清单.md`。

## 先读哪份文档

- 改任何代码前：`AGENTS.md` + 对应模块的 `CLAUDE.md`
- 架构与数据层：`docs/架构说明.md`
- 界面与文案：`docs/设计规范.md`
- 版本号与更新日志：`docs/版本管理规范.md`
- 历史缺陷与防复发：`docs/缺陷归档.md`
