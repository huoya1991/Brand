# 开发与版本管理说明

本目录存放工程协作类文档（分支策略、提交规范、版本号规则、数据库迁移规范、发布流程）。
产品需求、原型与数据库设计文档位于 `my-project/docs/`。

## 1. 仓库与目录约定

- 仓库根目录：项目根目录（`BrandCollateral/`），包含 `my-project/` 前后端代码、工程文档与 `.trae/` 项目规则。
- 版本号来源：根目录 `VERSION` 文件，当前为 `0.1.0`（开发基线，未正式发布）。
- 变更记录：根目录 `CHANGELOG.md`。
- 发布记录：`docs/releases/`，每个正式发布版本一个 Markdown 文件。
- 数据库迁移：`my-project/backend/src/main/resources/db/migration/`（Flyway 自动执行）。

## 2. 版本号规则（语义化版本 MAJOR.MINOR.PATCH）

| 变更类型 | 版本位 | 示例 |
| --- | --- | --- |
| 不兼容的接口/数据结构/业务规则变更 | MAJOR | 1.0.0 → 2.0.0 |
| 向后兼容的功能新增 | MINOR | 0.1.0 → 0.2.0 |
| 向后兼容的缺陷修复、内部优化 | PATCH | 0.1.1 |

- `0.x.y` 表示开发阶段，接口与数据结构仍可能调整。
- 版本号、`CHANGELOG.md`、Git Tag 三者必须一致，且只能由发布负责人修改。

## 3. 分支策略

| 分支 | 用途 | 规则 |
| --- | --- | --- |
| `main` | 生产稳定代码 | 禁止直接提交，必须通过合并请求 |
| `develop` | 日常集成分支 | 集成已通过检查的功能 |
| `feature/*` | 功能开发 | 从 `develop` 创建，完成后合回 `develop` |
| `bugfix/*` | 缺陷修复 | 修复普通缺陷并提交评审 |
| `hotfix/*` | 生产紧急修复 | 从 `main` 创建，修复后同步回 `develop` |

分支命名使用小写英文与短横线，例如 `feature/order-center`、`bugfix/cart-quantity`。

## 4. 提交规范（Conventional Commits）

```
<type>(<scope>): <subject>
```

常用 `type`：`feat`、`fix`、`docs`、`style`、`refactor`、`perf`、`test`、`build`、`ci`、`chore`、`revert`。

要求：

- 一次提交只解决一类问题，提交说明准确描述变更。
- 不提交构建产物、依赖目录、日志、运行时上传文件、IDE 配置与敏感信息。
- 禁止强制推送覆盖共享分支历史。

## 5. 数据库迁移规范（Flyway）

- 迁移目录：`my-project/backend/src/main/resources/db/migration/`。
- 命名规则：`V<版本序号>__<小写下划线描述>.sql`，例如 `V13__store_franchise_type.sql`。
- 已执行脚本禁止修改：任何结构变更必须新增下一个版本号脚本。
- 脚本需同时考虑升级兼容、历史数据兼容与回滚方案（回滚 SQL 写入发布记录）。
- 生产环境禁止手工改表，必须通过迁移脚本执行。
- 新增脚本后需在 `CHANGELOG.md` 记录，并在提测说明中注明数据库变更。

## 6. 发布流程

1. 确认测试通过、阻断缺陷清零，更新 `CHANGELOG.md` 与 `VERSION`。
2. 在 `docs/releases/` 新增该版本发布记录（范围、数据库变更、回滚方案、验证结果）。
3. 由发布负责人创建合并请求，评审通过后合并至 `main`。
4. 打 Tag：`git tag -a v0.1.0 -m "release v0.1.0"`（仅发布负责人可执行）。
5. 发布后执行健康检查与核心业务冒烟测试，记录结果。

## 7. 本地启动与密钥注入

数据库口令与 JWT 密钥不在仓库中保存，必须通过环境变量或被忽略的本地配置文件注入。

```powershell
# 方式一：环境变量（推荐，适合命令行/CI）
$env:DB_PASSWORD = "本地数据库口令"
$env:JWT_SECRET   = "不少于32字节的本地JWT密钥"
mvn spring-boot:run

# 方式二：本地 profile（适合 IDE）
# 复制 application-local.yml.example 为 application-local.yml 并填写，启动时激活 local
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

- `application-local.yml` 已被 `.gitignore` 排除，禁止提交。
- 缺少 `DB_PASSWORD` 或 `JWT_SECRET` 时应用会启动失败，属于预期行为。

## 8. 常用命令

```powershell
# 查看提交历史
git log --oneline --graph --decorate -20

# 查看工作区差异（未暂存 / 已暂存）
git diff
git diff --staged

# 查看指定提交与文件的差异
git show <commit>
git diff <commit1> <commit2> -- my-project/frontend/src/views/orders/OrderListView.vue

# 回退：仅撤销工作区改动（谨慎，不可恢复）
git restore <file>

# 回退：撤销某次提交（生成新的反向提交，已推送历史安全）
git revert <commit>

# 回退：本地未推送提交的软回退（保留改动到工作区）
git reset --soft HEAD~1

# 查看所有分支与标签
git branch -a
git tag -l
```
