# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 构建和运行

```bash
mvn clean package                          # 构建
mvn spring-boot:run -Dspring-boot.run.profiles=local   # 本地运行
mvn test                                   # 运行全部测试
mvn test -Dtest=RedisStringTest            # 运行单个测试类
```

- 服务端口 `8123`，context-path `/api`
- Knife4j API 文档：`http://localhost:8123/api/doc.html`
- VS Code 启动配置在 `.vscode/launch.json`（激活 `local` profile）
- `application-local.yml` 和 `application-prod.yml` 不在版本控制中（`.gitignore` 已排除）

## 技术栈

| 层 | 技术 | 版本 |
|---|---|---|
| 语言 | Java | 8 |
| 框架 | Spring Boot (Web, AOP) | 2.7.6 |
| ORM | MyBatis-Plus（逻辑删除、分页插件） | 3.5.9 |
| 数据库 | MySQL + ShardingSphere-JDBC（按 spaceId 动态分表） | 5.2.0 |
| 缓存 | Redis（分布式）+ Caffeine（本地） | — / 3.1.8 |
| 认证 | Sa-Token + Spring Session Redis | 1.39.0 |
| 实时通信 | WebSocket + LMAX Disruptor（无锁队列） | 3.4.2 |
| 对象存储 | 腾讯云 COS | 5.6.227 |
| API 文档 | Knife4j（OpenAPI 2） | 4.4.0 |
| 工具 | Hutool 5.8.26、Jsoup 1.15.3 | — |

## 核心架构

```
Controller（薄层：校验入参、获取登录用户、委托 Service）
    │
    ▼
Service（厚层：业务逻辑、事务管理、VO 转换）
    │
    ├── Manager 层（基础设施）
    │   ├── CosManager              # 腾讯云 COS 上传/下载/删除
    │   ├── PictureUploadTemplate   # 上传模板（FilePictureUpload / UrlPictureUpload）
    │   ├── SpaceUserAuthManager    # 空间权限解析
    │   ├── StpInterfaceImpl        # Sa-Token 动态权限加载
    │   ├── DynamicShardingManager  # ShardingSphere 动态分表（当前已注释）
    │   ├── PictureEditHandler      # WebSocket 实时协作编辑
    │   └── WsHandshakeInterceptor  # WebSocket 握手拦截
    │
    ├── 外部 API 客户端
    │   ├── AliYunAiApi             # 阿里云 DashScope AI 图片扩图
    │   └── ImageSearchApiFacade    # 百度识图（Facade 封装三级调用）
    │
    ▼
Mapper（MyBatis-Plus，继承 BaseMapper<T>）
    │
    ▼
MySQL（通过 ShardingSphere）
```

### 双重认证体系

1. **全局角色认证** — `@AuthCheck(mustRole = "admin")` AOP 拦截器，校验 `userRole` 字段（user/admin/vip）
2. **空间级权限认证** — Sa-Token `@SaSpaceCheckPermission("picture:upload")`，根据 `spaceUserAuthConfig.json` 解析权限

**权限配置**（`src/main/resources/biz/spaceUserAuthConfig.json`）：
- `viewer`：`picture:view`
- `editor`：`picture:view`、`picture:upload`、`picture:edit`、`picture:delete`
- `admin`：以上全部 + `spaceUser:manage`

### 关键设计模式

- **模板方法**：`PictureUploadTemplate` — `FilePictureUpload` / `UrlPictureUpload`
- **事件驱动**：WebSocket 消息 → Disruptor RingBuffer → WorkerPool 广播
- **Facade**：`ImageSearchApiFacade` 封装子 API 调用链
- **程序化事务**：`TransactionTemplate` 管理文件上传/删除的原子操作
- **@Async**：`clearPictureFile()` 异步清理 COS 文件

## 数据模型

| 表 | 关键字段 | 说明 |
|---|---|---|
| `user` | userAccount, userRole, vipExpireTime | 用户表，支持 VIP |
| `picture` | url, spaceId, reviewStatus, picColor | 图片表，按 spaceId 分片，含审核流程 |
| `space` | spaceLevel, spaceType, maxSize/maxCount | 空间表（私有/团队，3 等级） |
| `space_user` | spaceId, userId, spaceRole | 空间成员关联表 |

- `picture.reviewStatus`：0=待审核、1=通过、2=拒绝（非管理员上传需审核）
- `space.spaceType`：0=私有空间、1=团队空间
- `space.spaceLevel`：普通版 100张/100MB、专业版 1000张/1GB、旗舰版 10000张/10GB
- 全部实体使用 MyBatis-Plus 逻辑删除（`isDelete` 字段）

## 配置管理

- `application.yml` — 默认配置（占位符密钥）
- `application-local.yml` — 本地开发，包含实际 COS/AliYun 密钥（不入库）
- `application-prod.yml` — 生产环境，数据库/Redis 指向 `111.229.245.80`
- 数据库初始化：手动执行 `sql/create_table.sql`（无 Flyway/Liquibase）

## 外部服务集成

- **腾讯云 COS**：上传自动转 WebP + 生成缩略图
- **阿里云 DashScope**：AI 图片扩图（异步任务模式）
- **百度识图**：以图搜图，Jsoup 爬取结果
- **Bing 图片爬取**：`PictureServiceImpl.uploadPictureByBatch()` 批量抓取

<!-- superpowers-zh:begin (do not edit between these markers) -->
# Superpowers-ZH 中文增强版

本项目已安装 superpowers-zh 技能框架（20 个 skills）。

## 核心规则

1. **收到任务时，先检查是否有匹配的 skill** — 哪怕只有 1% 的可能性也要检查
2. **设计先于编码** — 收到功能需求时，先用 brainstorming skill 做需求分析
3. **测试先于实现** — 写代码前先写测试（TDD）
4. **验证先于完成** — 声称完成前必须运行验证命令

## 可用 Skills

Skills 位于 `.claude/skills/` 目录，每个 skill 有独立的 `SKILL.md` 文件。

- **brainstorming**: 在任何创造性工作之前必须使用此技能——创建功能、构建组件、添加功能或修改行为。在实现之前先探索用户意图、需求和设计。
- **chinese-code-review**: 中文 review 沟通参考——话术模板、分级标注（必须修复/建议修改/仅供参考）、国内团队常见反模式应对。仅在用户显式 /chinese-code-review 时调用，不要根据上下文自动触发。
- **chinese-commit-conventions**: 中文 commit 与 changelog 配置参考——Conventional Commits 中文适配、commitlint/husky/commitizen 中文模板、conventional-changelog 中文配置。仅在用户显式 /chinese-commit-conventions 时调用，不要根据上下文自动触发。
- **chinese-documentation**: 中文文档排版参考——中英文空格、全半角标点、术语保留、链接格式、中文文案排版指北约定。仅在用户显式 /chinese-documentation 时调用，不要根据上下文自动触发。
- **chinese-git-workflow**: 国内 Git 平台配置参考——Gitee、Coding.net、极狐 GitLab、CNB 的 SSH/HTTPS/凭据/CI 接入差异与镜像同步配置。仅在用户显式 /chinese-git-workflow 时调用，不要根据上下文自动触发。
- **dispatching-parallel-agents**: 当面对 2 个以上可以独立进行、无共享状态或顺序依赖的任务时使用
- **executing-plans**: 当你有一份书面实现计划需要在单独的会话中执行，并设有审查检查点时使用
- **finishing-a-development-branch**: 当实现完成、所有测试通过、需要决定如何集成工作时使用——通过提供合并、PR 或清理等结构化选项来引导开发工作的收尾
- **mcp-builder**: MCP 服务器构建方法论 — 系统化构建生产级 MCP 工具，让 AI 助手连接外部能力
- **receiving-code-review**: 收到代码审查反馈后、实施建议之前使用，尤其当反馈不明确或技术上有疑问时——需要技术严谨性和验证，而非敷衍附和或盲目执行
- **requesting-code-review**: 完成任务、实现重要功能或合并前使用，用于验证工作成果是否符合要求
- **subagent-driven-development**: 当在当前会话中执行包含独立任务的实现计划时使用
- **systematic-debugging**: 遇到任何 bug、测试失败或异常行为时使用，在提出修复方案之前执行
- **test-driven-development**: 在实现任何功能或修复 bug 时使用，在编写实现代码之前
- **using-git-worktrees**: 当需要开始与当前工作区隔离的功能开发，或在执行实现计划之前使用——通过原生工具或 git worktree 回退机制确保隔离工作区存在
- **using-superpowers**: 在开始任何对话时使用——确立如何查找和使用技能，要求在任何响应（包括澄清性问题）之前调用 Skill 工具
- **verification-before-completion**: 在宣称工作完成、已修复或测试通过之前使用，在提交或创建 PR 之前——必须运行验证命令并确认输出后才能声称成功；始终用证据支撑断言
- **workflow-runner**: 在 Claude Code / OpenClaw / Cursor 中直接运行 agency-orchestrator YAML 工作流——无需 API key，使用当前会话的 LLM 作为执行引擎。当用户提供 .yaml 工作流文件或要求多角色协作完成任务时触发。
- **writing-plans**: 当你有规格说明或需求用于多步骤任务时使用，在动手写代码之前
- **writing-skills**: 当创建新技能、编辑现有技能或在部署前验证技能是否有效时使用

## 如何使用

当任务匹配某个 skill 时，使用 `Skill` 工具加载对应 skill 并严格遵循其流程。绝不要用 Read 工具读取 SKILL.md 文件。

如果你认为哪怕只有 1% 的可能性某个 skill 适用于你正在做的事情，你必须调用该 skill 检查。
<!-- superpowers-zh:end -->
