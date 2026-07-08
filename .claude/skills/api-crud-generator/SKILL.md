---
name: api-crud-generator
description: Use when creating CRUD API endpoints, generating Controller/Service/Mapper/DTO/VO/Entity code from a description, building new database entities with standard CRUD operations, or completing missing layers for an existing entity in this Spring Boot + MyBatis-Plus project.
---

# API CRUD Generator

自动生成符合本项目代码风格的完整 CRUD 代码。

## 输入方式

两者都支持，智能判断：

- **口头描述**：用户说"创建 Tag 表，字段 name(String), type(Integer)" → 从零生成全部文件
- **指向已有 Entity**：用户说"给 Tag.java 补全 Controller/Service/DTO" → 读取 Entity 后只补缺失层
- 默认全量生成，用户可指定跳过某些层

## 生成流程

```
1. 识别输入方式 → 收集实体信息（表名、字段、模块名）
    ↓
2. 逐端点确认认证模式 — 三种选择：
   - 管理员：@AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
   - 空间权限：@SaSpaceCheckPermission(value = "...")
   - 公开：无注解
   涉及的端点：add, delete, update, get, list/page, edit
   用户可逐个指定，也可统一（如"全部用管理员"）
    ↓
3. 确认生成范围 — 默认全量，用户可跳过指定层
    ↓
4. 逐个读取 templates/ 下的模板 → 替换占位符 → 写入目标文件
    ↓
5. 输出生成摘要：文件列表 + 行数
```

## 占位符

| 占位符 | 含义 | 生成来源 |
|---|---|---|
| `{{Entity}}` | 大驼峰类名，如 `Tag` | 用户输入 |
| `{{entity}}` | 小驼峰变量名，如 `tag` | {{Entity}} 首字母小写 |
| `{{tableName}}` | 数据库表名 | 用户输入，或 {{Entity}} 转下划线 |
| `{{package}}` | 基础包 | 固定 `com.yezi.aipicturebackend` |
| `{{module}}` | DTO 子目录名 | {{entity}} 全小写 |
| `{{fieldDeclarations}}` | private 字段声明 | 用户描述 + 默认值 |
| `{{fieldDefaults}}` | ServiceImpl 中的默认值设置 | String 字段生成 set 调用 |
| `{{fieldValidations}}` | validXxx() 中的校验逻辑 | 根据字段类型和约束生成 |
| `{{queryConditions}}` | QueryWrapper 中的条件 | String→like, Number→eq |
| `{{voFieldDeclarations}}` | VO 中的字段声明 | 与 Entity 相同结构 |
| `{{fieldColumns}}` | XML <result> 元素 | 字段名+类型映射 |
| `{{fieldColumnList}}` | XML 逗号分隔列名 | 所有字段名 |
| `{{addAuth}}`…`{{editAuth}}` | 端点权限注解 | 用户选择的认证模式 |

## 类型映射

| Java 类型 | MySQL 列类型 | jdbcType | 校验库 | QueryWrapper |
|---|---|---|---|---|
| String | VARCHAR(N) | VARCHAR | StrUtil.isBlank/isNotBlank + length | qw.like(...) |
| Long | BIGINT | BIGINT | ObjUtil.isNotEmpty | qw.eq(...) |
| Integer | INT | INTEGER | ObjUtil.isNotEmpty | qw.eq(...) |
| Date | DATETIME | TIMESTAMP | 不校验 | qw.eq(...) |
| Boolean | TINYINT(1) | TINYINT | ObjUtil.isNotEmpty | qw.eq(...) |

## 通用字段（自动注入）

以下字段无需用户指定，自动添加到 Entity 和 VO：

- `id`：Long，`@TableId(type = IdType.ASSIGN_ID)`
- `userId`：Long，关联用户（如用户明确不需要则省略）
- `createTime`、`editTime`、`updateTime`：Date
- `isDelete`：Integer，`@TableLogic`

## 常见错误

| 问题 | 修复 |
|---|---|
| 忘记 `@EqualsAndHashCode(callSuper = true)` | QueryRequest 继承 PageRequest 必须加此注解 |
| Entity 中缺少 `@TableLogic` | isDelete 字段必须标注 |
| ServiceImpl 批量查询 N+1 | getVOPage 必须用 `listByIds` 批量查关联用户 |
| QueryWrapper 字符串用 eq 而非 like | 字符串字段用 `qw.like(condition, "col", val)` |
| Controller pageSize 无上限 | list/page/vo 端点必须加 `throwIf(req.getPageSize() > 20)` |
