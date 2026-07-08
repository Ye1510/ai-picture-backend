# API CRUD Generator Skill 设计文档

> 日期：2026-07-08 | 状态：设计中 | 关联：文件树 `.claude/skills/api-crud-generator/`

## 目标

创建一个 Claude Code skill，根据用户描述的实体字段，自动生成符合本项目代码风格的完整 CRUD 代码。

## 输入方式

两者都支持，Claude 智能判断：
- **口头描述**：用户说"创建 Tag 表，字段 name(String, max=50), type(Integer)" → 从零生成全部文件
- **指向已有 Entity**：用户说"给 Tag.java 补全 Controller/Service/DTO" → 读取 Entity 后只补缺失文件
- 默认全量生成，用户可指定跳过某些层

## 生成范围（每层一个文件）

| 层 | 文件名 | 说明 |
|---|---|---|
| Entity | `{{Entity}}.java` | 表名、字段、@TableLogic、通用字段自动注入 |
| Mapper | `{{Entity}}Mapper.java` | 空接口继承 BaseMapper |
| Mapper XML | `{{Entity}}Mapper.xml` | resultMap + Base_Column_List |
| AddRequest | `{{Entity}}AddRequest.java` | 无 id，仅创建字段 |
| UpdateRequest | `{{Entity}}UpdateRequest.java` | 有 id，管理员全字段 |
| EditRequest | `{{Entity}}EditRequest.java` | 有 id，用户可改字段（较 UpdateRequest 少） |
| QueryRequest | `{{Entity}}QueryRequest.java` | 继承 PageRequest，@EqualsAndHashCode(callSuper = true) |
| VO | `{{Entity}}VO.java` | 实体字段 + UserVO user + permissionList + objToVo/voToObj |
| Service | `{{Entity}}Service.java` | extends IService，5 个标准方法 |
| ServiceImpl | `{{Entity}}ServiceImpl.java` | 完整业务实现（含批量查询优化） |
| Controller | `{{Entity}}Controller.java` | 8 个端点，逐端点可选认证模式 |
| ControllerTest | `{{Entity}}ControllerTest.java` | @SpringBootTest + MockMvc |
| ServiceTest | `{{Entity}}ServiceTest.java` | @SpringBootTest + 功能验证 |

## 认证模式

逐端点选择，三种模式：

| 模式 | 注解 | 适用场景 |
|---|---|---|
| 管理员 | `@AuthCheck(mustRole = UserConstant.ADMIN_ROLE)` | update、get(原始)、list/page |
| 空间权限 | `@SaSpaceCheckPermission(value = "...")` | add、delete、edit |
| 公开 | 无注解 | get/vo、list/page/vo |

## 模板系统

### 占位符

| 占位符 | 含义 | 示例 |
|---|---|---|
| `{{Entity}}` | 大驼峰类名 | Tag |
| `{{entity}}` | 小驼峰变量名 | tag |
| `{{tableName}}` | 数据库表名 | tag |
| `{{package}}` | 基础包 | com.yezi.aipicturebackend |
| `{{module}}` | DTO 目录名 | tag |
| `{{fieldDeclarations}}` | 字段声明 | `private String name;` |
| `{{fieldDefaults}}` | 默认值设置 | `if (StrUtil.isBlank(...)) set...` |
| `{{fieldValidations}}` | 字段校验 | `if (add && StrUtil.isBlank(...)) throw...` |
| `{{queryConditions}}` | QueryWrapper 条件 | `qw.eq(ObjUtil.isNotEmpty(id), "id", id);` |
| `{{fieldColumns}}` | XML result 列 | `<result property="name" column="name" jdbcType="VARCHAR"/>` |
| `{{fieldColumnList}}` | XML 列列表 | `id,name,type,userId` |
| `{{addAuth}}` 等 | 端点权限 | `@AuthCheck(mustRole = ...)` 或空 |
| `{{voFieldDeclarations}}` | VO 字段 | 与 Entity 相同的 private 声明 |

### 类型映射规则

| Java 类型 | MySQL 列类型示例 | jdbcType | 校验方式 |
|---|---|---|---|
| String | VARCHAR(256) | VARCHAR | `StrUtil.isBlank/NotBlank` + 长度 |
| Long | BIGINT | BIGINT | `ObjUtil.isNotEmpty` |
| Integer | INT | INTEGER | `ObjUtil.isNotEmpty` |
| Date | DATETIME | TIMESTAMP | 不校验 |
| Boolean | TINYINT(1) | TINYINT | — |

### 通用字段（自动注入，用户无需指定）

- `id` — `@TableId(type = IdType.ASSIGN_ID)`，Long
- `createTime` — Date，自动填充
- `editTime` — Date
- `updateTime` — Date
- `isDelete` — `@TableLogic`，Integer

## 目录结构

```
.claude/skills/api-crud-generator/
├── SKILL.md                        # Skill 定义 + 生成流程
└── templates/
    ├── Entity.java.tmpl
    ├── AddRequest.java.tmpl
    ├── UpdateRequest.java.tmpl
    ├── EditRequest.java.tmpl
    ├── QueryRequest.java.tmpl
    ├── VO.java.tmpl
    ├── Mapper.java.tmpl
    ├── Mapper.xml.tmpl
    ├── Service.java.tmpl
    ├── ServiceImpl.java.tmpl
    ├── Controller.java.tmpl
    ├── ControllerTest.java.tmpl
    └── ServiceTest.java.tmpl
```

## SKILL.md 流程

```
1. 识别输入方式（口头描述 / 指向 Entity）
   ↓
2. 收集信息：Entity名、表名、字段（名称/类型/约束）、模块名
   ↓
3. 逐端点确认认证模式
   ↓
4. 确认生成范围（全量 / 跳过指定层）
   ↓
5. 逐个读取模板 → Claude 智能替换占位符 → 写入目标文件
   ↓
6. 输出生成摘要（文件列表 + 代码行数）
```

## SKILL.md 元数据

- name: `api-crud-generator`
- description: 根据实体描述自动生成 Spring Boot + MyBatis-Plus 标准 CRUD 代码（Entity、Mapper、DTO、VO、Service、Controller、Test）
- 触发条件：用户提到"创建 CRUD""生成代码""新建 API""创建实体""补全 Controller""生成 DTO"等

## 约束与边界

- 只生成代码，不修改已有文件（除非用户明确要求覆盖）
- 不创建数据库表（DDL 由 `sql/create_table.sql` 手动管理）
- 生成的 Mapper XML 仅包含 resultMap + Base_Column_List，不生成自定义 SQL
- QueryRequest 的 sortField 使用前端传来的列名，不做白名单校验（与现有代码保持一致）
- Controller 的 pageSize 限制 ≤20 仅在 `/list/page/vo` 端点生效
