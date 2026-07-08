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
