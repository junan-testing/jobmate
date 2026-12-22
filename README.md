# 海投助手（JobMate）

本地运行的 Android 求职自动化应用，把 BOSS直聘、智联招聘的账号管理、消息同步、海投任务、定时追聊和自动化定位管理集中在一个 App 内。数据和配置均保存在本机 SQLite，应用未申请网络权限。

当前版本：**2.8.0**（versionCode 39）

## 主要功能

- 多平台账号管理：BOSS直聘 / 智联招聘，多账号、登录检测、账号切换、启用停用与昵称管理。
- 消息中心：通知监听、手动同步消息、分类筛选、平台筛选、搜索、会话内发消息、快捷回复和自动追聊。
- 海投任务：三步任务向导、筛选方案、关键词与排除词、公司黑名单、投递上限、每日上限、随机间隔、自动打招呼。
- 任务进度：按账号独立保存投递进度；任务状态按进度显示未开始、未完成、已完成。
- 自动化组件：在「设置 → 自动化 → 自动化组件」按 BOSS直聘/智联招聘和同步流程、海投流程、账号流程查看和修改组件名称、定位方式和定位内容，支持恢复默认。
- 悬浮窗：无障碍服务开启后常驻，支持开始/同步/暂停/继续/退出、任务列表选择、拖动吸边、气泡透明度与颜色设置。
- 设置与外观：主题色、未选中组件底色、输入框底色、提示框底色、气泡背景色与透明度；支持 HSV 色度轮、亮度滑杆、预设颜色和十六进制颜色。
- 其他：变量管理、话术模板、自动化日志、权限引导、更新日志、缺陷归档与发版检查清单。

## 技术栈

- Kotlin 2.0.20 / Jetpack Compose BOM 2024.06.00 / Material3 / Material Icons Core
- AGP 8.5.2，Gradle 8.7，JDK 17
- minSdk 26，compileSdk / targetSdk 34
- 本地存储：`SQLiteOpenHelper`，数据库 `jobmate.db`（当前版本 8）
- 自动化：`AccessibilityService`、手势分发、`NotificationListenerService`、`AlarmManager`
- 单 Activity + Compose 页面路由；无第三方 DI、无网络库

## 目录结构

```text
app/src/main/java/com/jobmate/app/
  JobMateApp.kt                 应用入口与服务装配
  core/                         纯逻辑：模型、解析、过滤、模板、主题配置、自动化组件定义
  data/                         Db.kt（表结构与迁移）、DataStore.kt（读写与快照）
  automation/                   无障碍驱动、自动化引擎、消息同步进度、悬浮窗
    boss/BossAdapter.kt         BOSS直聘流程与默认定位
    zhaopin/ZhaopinAdapter.kt   智联招聘流程与默认定位
  notify/                       通知监听、追聊调度、通知提醒
  ui/                           Compose 页面、图标导航、主题与通用组件
app/src/test/                    JUnit 单元测试（72 项）
docs/                            架构、测试、版本、缺陷和发版文档
scripts/preflight.sh             单元测试 + Lint + 构建预检脚本
```

## 构建与测试

普通电脑安装 JDK 17、Android SDK Platform 34 和 Build-Tools 34.0.0 后：

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
```

APK 输出：`app/build/outputs/apk/debug/app-debug.apk`。

当前手机 ARM/proot 环境使用：

```bash
export ANDROID_HOME=/opt/android-sdk
export ANDROID_SDK_ROOT=/opt/android-sdk
export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-arm64
/opt/gradle/gradle-8.7/bin/gradle \
  :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

ARM 环境编译时，用户级 `~/.gradle/gradle.properties` 配置了 `android.aapt2FromMavenOverride=/opt/aapt2-bin/aapt2`。该路径属于本机环境，不提交到仓库；`local.properties` 同样不提交。详情见 [本机 ARM/proot 构建说明](docs/构建说明.md)。

## 当前提交流程

- `main`：稳定发布分支，当前 `v2.8.0` 标签在此。
- `develop`：后续开发集成分支。
- 功能开发使用 `feature/<主题>`；紧急问题从 `main` 创建 `hotfix/<问题>`。
- 提交信息使用 Conventional Commits：`feat:`、`fix:`、`docs:`、`refactor:`、`chore:`。
- 每次发布更新 [版本管理规范](docs/版本管理规范.md)、[发版前检查清单](docs/发版前检查清单.md) 与 [缺陷归档](docs/缺陷归档.md)。

完整流程见 [贡献指南](CONTRIBUTING.md)。

## 文档索引

- [贡献指南（分支 / 提交 / 发布）](CONTRIBUTING.md)
- [架构说明](docs/架构说明.md)
- [构建说明](docs/构建说明.md)
- [测试报告](docs/测试报告.md)
- [版本管理规范](docs/版本管理规范.md)
- [发版前检查清单](docs/发版前检查清单.md)
- [缺陷归档](docs/缺陷归档.md)
- [更新日志摘要](CHANGELOG.md)

## 注意事项

- 自动化依赖招聘 App 的界面节点和用户开启无障碍、通知使用权；平台改版后可在「自动化组件」中调整组件定位。
- 不要提交 `local.properties`、APK、签名文件、Gradle 缓存或任何账号凭据。
- 所有数据仅保存在当前设备；更换设备或卸载应用会丢失本地数据。
