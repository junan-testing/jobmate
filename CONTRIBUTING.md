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
- `develop` 作为后续开发分支，与 `main` 保持同一发布基线。

## 功能开发流程

1. 从最新 `develop` 创建功能分支：
   ```bash
   git switch develop
   git pull --ff-only
   git switch -c feature/功能名
   ```
2. 完成代码与必要测试，保持提交粒度清晰。
3. 本地执行：
   ```bash
   bash scripts/preflight.sh
   ```
4. 更新相关文档：
   - 修复缺陷 → [缺陷归档](docs/缺陷归档.md)
   - 用户可感知的功能变化 → 更新应用内更新日志
   - 发版规则变化 → 更新 [发版前检查清单](docs/发版前检查清单.md)
5. 提交并推送功能分支，在 Gitee 发起合并请求（无 Gitee 远端时可直接合并回 `develop`）。
6. 发布时按 [版本管理规范](docs/版本管理规范.md) 判断版本号，按 [发版前检查清单](docs/发版前检查清单.md) 逐项核对。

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
- [ ] 没有提交 `local.properties`、APK、签名文件或凭据

## 版本与标签

- 版本号遵循 `MAJOR.MINOR.PATCH`，详见 [版本管理规范](docs/版本管理规范.md)。
- 发布标签使用 annotated tag：`v2.8.0`、`v2.7.0` 等。
- `versionCode` 每次对外交付单调递增；`versionName` 与更新日志首个版本一致。

## Gitee 远端约定（配置后执行）

- 推荐先创建**空仓库**，不要勾选 README、.gitignore 或 License，避免首次推送冲突。
- 仓库建议设为私有；HTTPS 推送使用 Gitee 用户名和个人访问令牌，SSH 推送使用已登记的 SSH 公钥。
- 首次推送：
  ```bash
  git remote add origin https://gitee.com/USERNAME/REPO.git
  git push -u origin main
  git push -u origin develop
  git push origin v2.8.0
  ```
- 如果远端已经存在初始化提交，先执行 `git pull --rebase origin main`，检查内容后再推送。
