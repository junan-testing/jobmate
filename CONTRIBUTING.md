# 贡献与开发流程

## 分支模型

| 分支 | 用途 |
|---|---|
| `main` | 可发布、已发布版本；每次发布在此打 annotated tag |
| `develop` | 日常开发集成分支 |
| `feature/<主题>` | 从 `develop` 创建的新功能分支，完成后合并回 `develop` |
| `release/vX.Y.Z` | 从 `develop` 创建，只做发布修复；完成后合并 `main`、打标签并回并 `develop` |
| `hotfix/<问题>` | 从 `main` 创建的紧急修复，合并 `main` 和 `develop` |

当前仓库状态：

- `main` 上已有 `v2.8.0` 发布提交和标签。
- `develop` 是后续开发集成分支，当前版本为 `v2.11.0`。

## 功能开发流程

1. 从最新 `develop` 创建功能分支：
   ```bash
   git switch develop
   git pull --ff-only
   git switch -c feature/功能名
   ```
2. **修改代码前先更新说明文档**：根据本次改动范围核对并更新 `README.md`、`CHANGELOG.md`、`docs/` 中受影响文档，以及应用内更新日志源码；文档中的版本号、功能、界面和数据结构描述必须与即将实现的代码一致。
3. 完成代码与必要测试，保持提交粒度清晰。
4. 本地执行：
   ```bash
   bash scripts/preflight.sh
   ```
5. 复查文档：
   - 修复缺陷 → [缺陷归档](docs/缺陷归档.md)
   - 用户可感知的功能变化 → 更新应用内更新日志
   - 发版规则变化 → 更新 [发版前检查清单](docs/发版前检查清单.md)
    - 架构、数据库、依赖或构建方式变化 → 同步更新 [架构说明](docs/架构说明.md)、[构建说明](docs/构建说明.md) 和 [测试报告](docs/测试报告.md)
6. 提交并推送功能分支，在 Gitee 发起合并请求（无 Gitee 远端时可直接合并回 `develop`）。
7. 发布时按 [版本管理规范](docs/版本管理规范.md) 判断版本号，按 [发版前检查清单](docs/发版前检查清单.md) 逐项核对。

## 提交信息规范

使用 Conventional Commits：

```text
feat: 新增自动化组件任务列表
fix: 修复消息同步误切分类
docs: 补充架构说明
refactor: 整理数据层查询
test: 增加主题配置单元测试
chore: 更新构建配置
```

说明：更新日志面向用户，只写用户可感知的修复和新增功能，不写署名、设计过程、真机测试过程或内部实现细节。

## 代码约定

- Kotlin 代码遵循官方代码风格，2/4 空格缩进以现有文件为准。
- UI 使用现有 `IosCard`、`IosField`、`IosButton` 等组件，保持圆角、间距和色彩语义一致。
- 平台默认定位集中在 `BossAdapter.Sel` / `ZhaopinAdapter.Sel`，可管理项定义在 `core/AutomationComponents.kt`；不要在业务页面里复制定位文案。
- 用户可见文本要简洁、准确、无冗余；Toast、提示条等继续使用应用内纯文字样式。
- 新功能不得破坏旧数据：数据库变更必须提供迁移，不删除或清空既有用户数据。
- 平台操作流程要使用状态标记和重试，不硬编码返回次数或固定坐标，除非确实是平台必要。
- 所有修复都应补充或更新单元测试；无法自动化验证的项目要在交付说明中明确标注。

## Code Review 检查

- [ ] 改动范围与影响模块已说明
- [ ] 旧功能和其他招聘平台未受影响
- [ ] 数据库迁移/旧数据兼容已检查
- [ ] 文案、布局、颜色和状态在浅色/深色模式下正常
- [ ] `testDebugUnitTest`、`lintDebug`、`assembleDebug` 通过
- [ ] 缺陷归档 / 更新日志 / 检查清单已同步
- [ ] 代码修改前已更新受影响的说明文档，文档与实际实现一致
- [ ] 没有提交 `local.properties`、APK、签名文件或凭据

## 版本与标签

- 版本号遵循 `MAJOR.MINOR.PATCH`，详见 [版本管理规范](docs/版本管理规范.md)。
- 发布标签使用 annotated tag：`v2.8.0`、`v2.7.0` 等。
- `versionCode` 每次对外交付单调递增；`versionName` 与更新日志首个版本一致。

## Gitee 远端约定

- 当前仓库：https://gitee.com/lyh53/jobmate，已设置为公开仓库。
- 开源许可证：MIT License；仓库根目录 `LICENSE`、Gitee 仓库许可证设置、应用内「关于海投助手 → 开源许可」保持一致。
- 修改许可证时同时更新 `LICENSE`、`AboutScreen`（许可证名称）和 `LicenseScreen`（许可全文），并同步 Gitee 仓库设置。
- HTTPS 推送使用 Gitee 用户名和个人访问令牌，SSH 推送使用已登记的 SSH 公钥；个人访问令牌不得写入仓库或文档。
- 如果远端已经存在初始化提交，先执行 `git pull --rebase origin main`（或对应分支），检查内容后再推送。
