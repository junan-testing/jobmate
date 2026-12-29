# 海投助手（JobMate）

[![Android CI](https://img.shields.io/badge/Android%20CI-Gitee%20Go-blue)](https://gitee.com/lyh53/jobmate/gitee_go/pipelines)
本地运行的 Android 求职自动化应用，把 BOSS直聘、智联招聘的账号管理、消息同步、海投任务、定时追聊和自动化定位管理集中在一个 App 内。数据和配置均保存在本机 SQLite；应用本身未申请网络权限。

当前开发版本：**2.25.2**（versionCode 82）

## 主要功能

- 首次使用引导：首次启动进入「使用说明」并自动开始四步引导，依次覆盖权限准备、添加招聘账号、创建并运行海投、消息同步与追聊。页面顶部使用气泡卡提示，切换步骤会自动滚动定位并高亮当前区域；权限准备步骤可直接跳转对应系统设置，后三步提供手机框示意的操作演示动画（页面切换、点击波纹、步骤说明与进度点，循环播放）。后续可在「设置 → 使用说明」重新查看。
- 多平台账号管理：BOSS直聘 / 智联招聘，多账号、登录检测、账号切换、启用停用与昵称管理。
- 消息中心：通知监听、手动同步消息、分类筛选、平台筛选、搜索、会话内发消息、快捷回复和自动追聊；支持日期筛选和首页统计卡片快捷跳转。
- 会话同步：同步时一并读取平台列表显示的时间（昨天/周X/月日等）作为消息日期；同步完成后会清理该账号平台下已不在平台列表中的旧会话；联系人名称与公司名称会过滤系统提示、聊天预览、岗位名等误识别内容。
- 海投任务：三步任务向导、筛选方案（除薪资与 BOSS 活跃单选外其余多选，多选中「不限」与具体选项互斥）、职位搜索关键词、任务投递上限（本任务实际投递的简历份数，重置进度后可重新投递）、随机间隔、自动打招呼；悬浮窗暂停在关键动作前响应；任务卡支持关键词与筛选条件合并折叠，置顶、重置、删除收纳在更多菜单中，同一时间仅支持置顶一个任务。
- 首页：采用「极简专注」布局，突出今日投递和主操作；今日投递 / 今日追聊 / 待追聊 / 未读消息支持点击跳转，保留自动任务进度、快捷追聊、消息同步和最近投递。
- 筛选标签：福利和其他标签支持中文逗号、英文逗号、顿号、分号、换行拆分，任务卡展示和平台筛选执行使用同一套解析规则。
- 任务进度：按账号独立保存投递进度；任务状态按进度显示未开始、未完成、已完成。
- 定位组件：在「设置 → 自动化 → 定位组件」按 BOSS直聘/智联招聘和同步流程、海投流程、账号流程查看和修改组件名称、定位方式和定位内容，支持恢复默认。
- 悬浮窗：无障碍服务开启后常驻，支持开始/同步/暂停/继续/退出、任务列表选择、拖动吸边；气泡背景色、气泡不透明度、面板不透明度和面板预览可配置。
- 设置与外观：主题色、未选中组件底色、输入框底色、提示框底色、气泡背景色与透明度；所有开关按钮的开启颜色统一跟随主题强调色；自定义颜色使用色相/饱和度/亮度渐变色滑杆，并保留预设颜色和十六进制输入。
- 设置页：按招聘账号、运行权限、自动化、话术与名单、外观、帮助与关于重新分组；入口命名同步为招聘账号、定位组件、运行日志、话术变量、屏蔽管理、已投公司（屏蔽公司、岗位屏蔽词与标签黑名单在「屏蔽管理」内各有独立页面，每页可搜索名单，并附说明与职位卡片示例示意（高亮检查位置）；全局共用，所有任务与平台生效，旧任务值自动合并迁入）；设置页采用分组卡片布局。
- 招聘账号：账号以分组卡片展示，支持当前设备标记、启用开关、检测登录、设为当前；编辑与删除收纳在更多菜单，编辑使用居中弹窗并展示账号上下文。
- 数据备份：「我的 → 数据与隐私」可把账号、任务、会话、投递记录、已投公司、屏蔽公司、话术与设置导出为单个 JSON 备份文件（不含运行日志），通过系统文件选择器保存；导入时先校验格式与版本并弹窗确认，事务内覆盖当前数据，失败自动回滚。卸载或换机前先导出，导入即可恢复。
- 说明与关于：独立「数据与隐私」页面详细说明本地数据、权限用途、删除方式和自动化适配边界；「关于海投助手」页面集中提供版本、更新日志、Gitee Star、开发者主页和开源许可。
- 运行日志：支持按内容、级别、时间或账号模糊搜索。
- 图标：首页、设置页、招聘账号页和底部导航统一使用 Iconsax 图标；应用内需保留 Iconsax 免费许可说明。
- 其他：话术变量、话术模板、运行日志、公司名单、缺陷归档与发版检查清单。

## 技术栈

- Kotlin 2.0.20 / Jetpack Compose BOM 2024.06.00 / Material3 / Material Icons Core
- AGP 8.5.2，Gradle 8.7，JDK 17
- minSdk 26，compileSdk / targetSdk 34
- 本地存储：`SQLiteOpenHelper`，数据库 `jobmate.db`（当前版本 14）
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
    GuideScreen.kt              四步使用说明与页面引导
    DataPrivacyScreen.kt        数据与隐私说明
    AboutScreen.kt              关于海投助手
    LicenseScreen.kt            开源许可
app/src/test/                    JUnit 单元测试（103 项）
docs/                            架构、测试、版本、缺陷和发版文档
scripts/preflight.sh             单元测试 + Lint + 构建预检脚本
LICENSE                          MIT License
```

## 架构

```mermaid
flowchart TD
    UI["ui/ Compose 页面"] -->|StateFlow LoadedData| DATA["data/ DataStore + SQLite"]
    AUTO["automation/ 引擎与悬浮窗"] --> DATA
    AUTO --> BOSS["boss/ BOSS直聘适配器"]
    AUTO --> ZHAOPIN["zhaopin/ 智联招聘适配器"]
    NOTIFY["notify/ 通知监听与追聊调度"] --> DATA
    UI --> CORE["core/ 纯逻辑：解析、过滤、模板"]
    AUTO --> CORE
    DATA --> CORE
```

分层职责、数据表与自动化流程见 [架构说明](docs/架构说明.md)。

## 研发流程

需求拆解 → 影响面清单 → 文档先行更新 → 实现 → 全量单元测试与影响回归 → CI（Gitee Go，push main/develop 与 PR 到 main 自动跑单测、Lint、assembleDebug）→ 打包强制校验 → 真机验证。硬规则见 [AGENTS.md](AGENTS.md)，模块规则见各目录 `CLAUDE.md`，发版逐项核对见 [发版前检查清单](docs/发版前检查清单.md)，历史缺陷与防复发见 [缺陷归档](docs/缺陷归档.md)。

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

## 开源许可与链接

- 许可证：**MIT License**，全文见 [LICENSE](LICENSE)。
- 项目主页：https://gitee.com/lyh53/jobmate
- 开发者主页：https://gitee.com/lyh53

应用内「关于海投助手 → 开源许可」展示与仓库一致的 MIT License 文本。

## 文档索引

- [贡献指南](CONTRIBUTING.md)
- [工程硬规则 AGENTS.md](AGENTS.md)
- [AI 协作入口 CLAUDE.md](CLAUDE.md)
- [架构说明](docs/架构说明.md)
- [构建说明](docs/构建说明.md)
- [测试报告](docs/测试报告.md)
- [版本管理规范](docs/版本管理规范.md)
- [发版前检查清单](docs/发版前检查清单.md)
- [缺陷归档](docs/缺陷归档.md)
- [更新日志摘要](CHANGELOG.md)

## 注意事项

- 自动化依赖招聘 App 的界面节点和用户开启无障碍、通知使用权；平台改版后可在「定位组件」中调整组件定位。
- 不要提交 `local.properties`、APK、签名文件、Gradle 缓存或任何账号凭据。
- 所有数据仅保存在当前设备；更换设备或卸载应用会丢失本地数据。
- 引导第 2–4 步的动态演示为应用内循环动画；真实界面 GIF 如需替换，需要额外录制素材。
