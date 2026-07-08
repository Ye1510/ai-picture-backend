# 智能协同云图库 - 项目文档

> 作者：yezi7 | 技术栈：Vue 3 + Spring Boot + COS + WebSocket

---

## 一、项目概览

基于 Vue 3 + Spring Boot + COS + WebSocket 的 **企业级智能协同云图库平台**。

### 应用场景

| 场景 | 说明 |
|------|------|
| 公共图库 | 公开上传和检索图片素材（表情包/壁纸/素材网站） |
| 私有空间 | 个人网盘、相册、作品集，支持批量管理/检索/编辑/分析 |
| 团队协同 | 企业开通团队空间，邀请成员共享图片并 **实时协同编辑** |

### 三大阶段

1. **第一阶段** - 公共图库平台：文件存管、图片上传/检索/审核
2. **第二阶段** - C 端扩展：私有空间、多维检索、扫码分享、批量管理、快速编辑、用量分析
3. **第三阶段** - B 端扩展：团队空间、成员管理、实时协同编辑（WebSocket + Disruptor）

---

## 二、技术栈速查

### 后端

| 技术 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 2.7.6 | 核心框架 |
| MyBatis-Plus | 3.5.9 | ORM 框架 |
| MySQL | - | 关系型数据库 |
| Redis + Spring Session | - | 分布式缓存 + 会话管理 |
| Caffeine | 3.1.8 | 本地缓存（多级缓存） |
| ShardingSphere | 5.2.0 | 分库分表 |
| Sa-Token | 1.39.0 | 权限认证框架 |
| WebSocket | - | 双向通信 |
| Disruptor | 3.4.2 | 高性能无锁队列 |
| 腾讯云 COS | 5.6.227 | 对象存储 |
| Jsoup | 1.15.3 | HTML 数据抓取 |
| Hutool | 5.8.26 | 工具库 |
| Knife4j | 4.4.0 | 接口文档（OpenAPI2） |
| Lombok | - | 简化代码 |

### 前端

- Vue 3 + Vite + TypeScript
- Ant Design Vue 组件库
- Pinia 全局状态管理
- Axios 请求库
- OpenAPI 前端代码生成

---

## 三、数据库设计

### 3.1 用户表 `user`

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| userAccount | varchar(256) | 账号（唯一索引） |
| userPassword | varchar(512) | 密码 |
| userName | varchar(256) | 昵称 |
| userAvatar | varchar(1024) | 头像 |
| userProfile | varchar(512) | 简介 |
| userRole | varchar(256) | 角色：user/admin |
| vipExpireTime | datetime | 会员过期时间 |
| vipCode | varchar(128) | 会员兑换码 |
| vipNumber | bigint | 会员编号 |
| editTime / createTime / updateTime | datetime | 时间字段 |
| isDelete | tinyint | 逻辑删除 |

### 3.2 图片表 `picture`

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| url | varchar(512) | 图片 URL |
| name | varchar(128) | 名称 |
| introduction | varchar(512) | 简介 |
| category | varchar(64) | 分类 |
| tags | varchar(512) | 标签（JSON 数组） |
| picSize / picWidth / picHeight / picScale / picFormat | - | 图片元信息 |
| thumbnailUrl | varchar(512) | 缩略图 URL |
| picColor | varchar(16) | 主色调 |
| userId | bigint | 创建用户 ID |
| spaceId | bigint | 空间 ID（空=公共空间） |
| reviewStatus | int | 审核状态：0-待审核 1-通过 2-拒绝 |
| reviewMessage | varchar(512) | 审核信息 |
| reviewerId / reviewTime | - | 审核人/时间 |

> **分表策略**：通过 ShardingSphere 按 `spaceId` 动态分表

### 3.3 空间表 `space`

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| spaceName | varchar(128) | 空间名称 |
| spaceLevel | int | 级别：0-普通版 1-专业版 2-旗舰版 |
| spaceType | int | 类型：0-私有 1-团队 |
| maxSize / maxCount | bigint | 容量/数量上限 |
| totalSize / totalCount | bigint | 当前使用量 |
| userId | bigint | 创建用户 ID |

### 3.4 空间成员表 `space_user`

| 字段 | 类型 | 说明 |
|------|------|------|
| id | bigint | 主键 |
| spaceId | bigint | 空间 ID |
| userId | bigint | 用户 ID |
| spaceRole | varchar(128) | 角色：viewer/editor/admin |

> 唯一索引 `(spaceId, userId)`，一个用户在空间中只能有一个角色

---

## 四、项目模块结构

```
src/main/java/com/yezi/aipicturebackend/
├── controller/          # 接口层（7 个 Controller）
│   ├── UserController         # 用户管理
│   ├── PictureController      # 图片管理（核心）
│   ├── FileController         # 文件上传/下载测试
│   ├── SpaceController        # 空间管理
│   ├── SpaceUserController    # 空间成员管理
│   ├── SpaceAnalyzeController # 空间用量分析
│   └── MainController         # 健康检查
├── service/             # 业务接口层
│   ├── UserService
│   ├── PictureService
│   ├── SpaceService
│   ├── SpaceUserService
│   └── SpaceAnalyzeService
├── service/impl/        # 业务实现层
├── mapper/              # 数据访问层（MyBatis-Plus Mapper）
├── model/
│   ├── entity/          # 实体类（User / Picture / Space / SpaceUser）
│   ├── dto/             # 请求 DTO
│   ├── vo/              # 响应 VO
│   └── enums/           # 枚举（审核状态/空间级别/空间角色/空间类型）
├── manager/             # 核心管理器
│   ├── CosManager             # 腾讯云 COS 操作
│   ├── FileManager            # 文件管理
│   ├── auth/                  # 权限认证（Sa-Token + RBAC）
│   │   ├── SpaceUserAuthManager    # 权限管理器
│   │   ├── SpaceUserAuthContext    # 权限上下文
│   │   ├── StpKit                  # Sa-Token 工具包
│   │   ├── StpInterfaceImpl        # 权限加载实现
│   │   ├── annotation/             # @SaSpaceCheckPermission 注解
│   │   └── model/                  # 权限常量/模型
│   ├── sharding/            # 分库分表
│   │   ├── PictureShardingAlgorithm  # 分片算法
│   │   └── DynamicShardingManager    # 动态分表管理
│   ├── upload/              # 图片上传（模板方法模式）
│   │   ├── PictureUploadTemplate   # 抽象模板
│   │   ├── FilePictureUpload       # 文件上传实现
│   │   └── UrlPictureUpload        # URL 上传实现
│   └── websocket/           # WebSocket 协同编辑
│       ├── PictureEditHandler      # 图片编辑处理器
│       ├── WebSocketConfig         # WS 配置
│       ├── WsHandshakeInterceptor  # 握手拦截器
│       └── disruptor/              # Disruptor 无锁队列
├── config/                # 配置类
│   ├── CorsConfig               # 跨域配置
│   ├── CosClientConfig          # COS 客户端配置
│   ├── JsonConfig               # JSON 序列化配置
│   ├── MybatisPlusConfig        # MyBatis-Plus 配置
│   ├── HttpRequestWrapperFilter # 请求包装过滤器
│   └── RequestWrapper           # 请求包装器
├── aop/                   # 切面
│   └── AuthInterceptor          # 权限校验切面
├── annotation/            # 自定义注解
│   └── AuthCheck                # 权限校验注解
├── exception/             # 异常处理
│   ├── BusinessException        # 业务异常
│   ├── ErrorCode                # 错误码枚举
│   ├── GlobalExceptionHandler   # 全局异常处理器
│   └── ThrowUtils               # 抛异常工具
├── utils/                 # 工具类
│   ├── ColorSimilarUtils        # 颜色相似度计算
│   └── ColorTransformUtils      # 颜色格式转换
├── api/                   # 外部 API 调用
│   ├── aliyunai/                # 阿里云 AI（扩图）
│   └── imagesearch/             # 以图搜图
└── constant/              # 常量
    └── UserConstant             # 用户角色常量
```

---

## 五、核心业务流程

### 5.1 图片上传流程（模板方法模式）

```
客户端请求 → PictureController.uploadPicture()
    → PictureService.uploadPicture()
        → PictureUploadTemplate.uploadPicture()  [抽象模板]
            1. 校验参数（文件大小/格式/尺寸）
            2. 校验空间容量（是否超限）
            3. 图片处理（裁剪/压缩/生成缩略图/提取主色调）
            4. 上传到 COS 对象存储
            5. 写入数据库
            6. 更新空间用量统计
```

- `FilePictureUpload`：处理 MultipartFile 文件上传
- `UrlPictureUpload`：处理 URL 远程抓取上传

### 5.2 图片审核流程

```
管理员发起审核请求 → PictureController.doPictureReview()
    → PictureService.doPictureReview()
        1. 校验图片是否存在
        2. 更新 reviewStatus / reviewMessage / reviewerId / reviewTime
```

- 状态：0-待审核 → 1-通过 / 2-拒绝
- 普通用户只能看到审核通过的图片

### 5.3 空间权限控制流程（Sa-Token + RBAC）

```
请求 → @SaSpaceCheckPermission("PICTURE_UPLOAD")
    → StpKit.SPACE.hasPermission()
        → StpInterfaceImpl.getPermissionList()
            → SpaceUserAuthManager.getPermissionList()
                1. 判断空间是否存在（空=公共空间，放行）
                2. 判断用户是否为空间创建者（全部权限）
                3. 查询 space_user 表获取角色
                4. 根据角色加载权限列表（spaceUserAuthConfig.json）
```

- 角色：admin / editor / viewer
- 权限：PICTURE_VIEW / PICTURE_UPLOAD / PICTURE_EDIT / PICTURE_DELETE / SPACE_USER_MANAGE

### 5.4 WebSocket 协同编辑流程

```
用户 A 打开编辑器 → WebSocket 握手（WsHandshakeInterceptor）
    → 建立连接 → PictureEditHandler
用户 A 编辑操作 → 发送 WS 消息
    → Disruptor 无锁队列（高性能异步处理）
        → 广播给同一空间的所有在线用户
```

### 5.5 分库分表策略

```
SQL 查询 → ShardingSphere 拦截
    → PictureShardingAlgorithm.doSharding()
        → 根据 spaceId 路由到对应表（picture_{spaceId}）
```

- 配置在 `application.yml` 的 `shardingsphere` 节点
- 支持动态扩容（DynamicShardingManager）

### 5.6 多级缓存策略

```
请求 → Caffeine 本地缓存（5 分钟过期）
    → 未命中 → Redis 分布式缓存（5-10 分钟随机过期，防雪崩）
        → 未命中 → MySQL 数据库
            → 回写 Redis + Caffeine
```

---

## 六、API 接口清单

### 6.1 UserController `/user`

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| POST | /user/register | 用户注册 | 公开 |
| POST | /user/login | 用户登录 | 公开 |
| GET | /user/get/login | 获取当前登录用户 | 登录 |
| POST | /user/logout | 用户注销 | 登录 |
| POST | /user/add | 创建用户 | admin |
| GET | /user/get | 根据 ID 获取用户 | admin |
| GET | /user/get/vo | 获取用户 VO | 登录 |
| POST | /user/delete | 删除用户 | admin |
| POST | /user/update | 更新用户 | admin |
| POST | /user/list/page/vo | 分页获取用户列表 | admin |
| POST | /user/exchange/vip | 兑换会员 | 登录 |

### 6.2 PictureController `/picture`

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| POST | /picture/upload | 文件上传图片 | 空间权限 |
| POST | /picture/upload/url | URL 上传图片 | 空间权限 |
| POST | /picture/upload/batch | 批量抓取上传 | admin |
| POST | /picture/delete | 删除图片 | 空间权限 |
| POST | /picture/update | 更新图片 | admin |
| GET | /picture/get | 获取图片实体 | admin |
| GET | /picture/get/vo | 获取图片 VO | 空间权限 |
| POST | /picture/list/page | 分页获取图片 | admin |
| POST | /picture/list/page/vo | 分页获取图片 VO | 登录 |
| POST | /picture/list/page/vo/cache | 分页获取（带缓存） | 登录 |
| POST | /picture/edit | 编辑图片 | 空间权限 |
| POST | /picture/edit/batch | 批量编辑图片 | 空间权限 |
| GET | /picture/tag_category | 获取标签分类列表 | 公开 |
| POST | /picture/review | 审核图片 | admin |
| POST | /picture/search/picture | 以图搜图 | 登录 |
| POST | /picture/search/color | 按颜色搜索 | 空间权限 |
| POST | /picture/out_painting/create_task | 创建 AI 扩图任务 | 空间权限 |
| GET | /picture/out_painting/get_task | 查询 AI 扩图任务 | 登录 |

### 6.3 FileController `/file`

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| POST | /file/test/upload | 测试文件上传 | admin |
| GET | /file/test/download | 测试文件下载 | admin |

### 6.4 SpaceController `/space`

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| POST | /space/add | 创建空间 | 登录 |
| POST | /space/delete | 删除空间 | 本人/admin |
| POST | /space/update | 更新空间 | admin |
| GET | /space/get | 获取空间实体 | admin |
| GET | /space/get/vo | 获取空间 VO | 登录 |
| POST | /space/list/page | 分页获取空间 | admin |
| POST | /space/list/page/vo | 分页获取空间 VO | 登录 |
| POST | /space/edit | 编辑空间 | 本人/admin |
| GET | /space/list/level | 获取空间级别列表 | 公开 |

### 6.5 SpaceUserController `/spaceUser`

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| POST | /spaceUser/add | 添加成员 | 空间管理权限 |
| POST | /spaceUser/delete | 移除成员 | 空间管理权限 |
| POST | /spaceUser/get | 查询成员信息 | 空间管理权限 |
| POST | /spaceUser/list | 查询成员列表 | 空间管理权限 |
| POST | /spaceUser/edit | 编辑成员权限 | 空间管理权限 |
| POST | /spaceUser/list/my | 我加入的团队空间 | 登录 |

### 6.6 SpaceAnalyzeController `/space/analyze`

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| POST | /space/analyze/usage | 空间使用量分析 | 登录 |
| POST | /space/analyze/category | 图片分类分析 | 登录 |
| POST | /space/analyze/tag | 图片标签分析 | 登录 |
| POST | /space/analyze/size | 图片大小分析 | 登录 |
| POST | /space/analyze/user | 用户行为分析 | 登录 |
| POST | /space/analyze/rank | 使用排行分析 | 登录 |

### 6.7 MainController `/`

| 方法 | 路径 | 说明 | 权限 |
|------|------|------|------|
| GET | /health | 健康检查 | 公开 |

---

## 七、技术亮点与优化策略

### 7.1 多级缓存（Redis + Caffeine）
- **本地缓存**：Caffeine，最大 10000 条，5 分钟过期
- **分布式缓存**：Redis，5-10 分钟随机过期（防缓存雪崩）
- **回源策略**：本地 → Redis → MySQL → 回写

### 7.2 分库分表（ShardingSphere）
- 按 `spaceId` 动态分表，支持数据隔离和水平扩展
- `PictureShardingAlgorithm` 自定义分片算法
- `DynamicShardingManager` 动态管理分表规则

### 7.3 高性能并发（Disruptor 无锁队列）
- WebSocket 消息通过 Disruptor 异步广播
- 避免传统阻塞队列的锁竞争，提升吞吐量

### 7.4 模板方法模式（图片上传）
- `PictureUploadTemplate` 定义上传骨架流程
- `FilePictureUpload` / `UrlPictureUpload` 实现差异化逻辑
- 便于扩展新的上传方式

### 7.5 Sa-Token 权限框架 + RBAC
- 基于注解 `@SaSpaceCheckPermission` 实现空间级细粒度鉴权
- 权限配置外置 JSON（`spaceUserAuthConfig.json`）
- 支持空间创建者自动获得全部权限

### 7.6 WebSocket 实时协同
- 支持多用户同时编辑同一空间图片
- 握手拦截器校验用户身份
- 消息通过 Disruptor 高性能分发

### 7.7 对象存储（腾讯云 COS）
- 文件统一存储在 COS，数据库仅保存 URL
- 支持文件上传/下载/删除
- 临时文件中转，上传后清理

### 7.8 AI 大模型接入
- 接入阿里云 AI 扩图 API
- 异步任务模式：创建任务 → 轮询查询结果
- 以图搜图功能（ImageSearchApiFacade）

### 7.9 其他优化
- **逻辑删除**：全局配置 `isDelete` 字段
- **防爬虫**：分页大小限制（max 20）
- **颜色搜索**：基于图片主色调的相似度匹配
- **批量操作**：批量抓取上传、批量编辑
- **会员体系**：兑换码机制 + 过期时间管理

---

## 八、配置与部署

### 运行配置

| 配置项 | 值 |
|--------|-----|
| 端口 | 8123 |
| 上下文路径 | /api |
| Session 过期 | 30 天 |
| 文件上传限制 | 10MB |

### 配置文件

| 文件 | 说明 |
|------|------|
| application.yml | 主配置（数据库/Redis/COS/分表/接口文档） |
| application-local.yml | 本地开发环境 |
| application-prod.yml | 生产环境 |

### 外部依赖

| 服务 | 用途 |
|------|------|
| MySQL | 主数据库（ai_picture） |
| Redis | 缓存 + Session + Sa-Token 持久化 |
| 腾讯云 COS | 文件对象存储 |
| 阿里云 AI | AI 扩图能力 |

### 关键配置项（需填写）

```yaml
# 腾讯云 COS
cos:
  client:
    host: xxx
    secretId: xxx
    secretKey: xxx
    region: xxx
    bucket: xxx

# 阿里云 AI
aliYunAi:
  apiKey: xxx
```

---

## 九、设计模式总结

| 设计模式 | 应用场景 | 对应代码 |
|----------|----------|----------|
| 模板方法 | 图片上传流程 | PictureUploadTemplate |
| 策略模式 | 文件上传 vs URL 上传 | FilePictureUpload / UrlPictureUpload |
| 工厂模式 | 分片算法加载 | PictureShardingAlgorithm |
| 观察者模式 | WebSocket 消息广播 | PictureEditHandler + Disruptor |
| 代理模式 | 权限校验 AOP | AuthInterceptor + @AuthCheck |
| 门面模式 | 图片搜索 API 封装 | ImageSearchApiFacade |

---

## 十、复习 Checklist

- [ ] 能手写图片上传的模板方法模式完整流程
- [ ] 能解释多级缓存的读写流程和防雪崩策略
- [ ] 能说清 Sa-Token + RBAC 的鉴权链路
- [ ] 能描述 ShardingSphere 分表的路由过程
- [ ] 能画出 WebSocket + Disruptor 的协同编辑架构
- [ ] 能列举至少 5 种设计模式在项目中的应用
- [ ] 能说明空间容量限制的实现方式
- [ ] 能解释以图搜图和颜色搜索的实现原理
