# RBAC 权限管理后台系统（设备预约示例）

> 课程设计 / 实训项目。技术栈：**Vue 3 + Spring Boot 3 + Spring Security + JWT + Spring Data JPA + H2（文件持久化）**。
> 本文档包含项目简介、信息表、技术栈、系统架构、RBAC 设计、数据库设计、功能清单、接口文档、本地运行步骤、演示账号、第三方代码声明、AI 使用说明等完整内容。

---

## 1. 项目简介

- **题目名称**：RBAC 权限管理后台系统 —— 以「设备预约」为示例业务
- **解决的问题**：
  1. 演示一个**真正在后端强制校验**的 RBAC 权限体系（用户-角色-权限 5 张表、权限细分到接口/操作级）；
  2. 演示**数据归属校验**（防水平越权：普通用户改 ID 也改不了别人的数据）；
  3. 演示带**状态流转**的业务流程（预约单：提交 → 审批通过/驳回 → 完成/取消），非法跳转由后端拒绝；
  4. 演示 JWT 认证、服务端退出登录（Token 黑名单）、改角色权限后**无需重新登录即时生效**。
- **目标用户**：
  - 学校 / 企业内部的设备、会议室等公共资源管理场景；
  - 需要按角色区分「谁能管用户、谁能审批预约、谁只能提交申请」的组织；
  - 作为课程作业，面向授课教师与助教做功能验收演示。

---

## 2. 信息表

| 姓名 | 学号 | 负责模块 | 主要文件 / 目录 |
| --- | --- | --- | --- |
| 周文凯 | 24219111429 | 单人完成全部模块：后端认证与 RBAC（JWT、BCrypt、权限校验、用户/角色/权限管理）、业务模块（设备、预约状态机、审计日志）、数据库脚本、Vue 3 前端与文档 | `backend/src/main/java/com/example/rbac/`（`security/`、`controller/`、`service/impl/`、`repository/`、`domain/`、`dto/`、`vo/`、`common/`、`config/`）、`backend/src/main/resources/db/schema.sql`、`data.sql`、`frontend/src/`（`views/`、`api/`、`router/`、`store/`）、`README.md`、`docs/prompts.md` |

> 本项目由本人单人完成，故信息表合并为一行。

---

## 3. 技术栈

| 分类 | 技术 / 框架 | 版本 | 说明 |
| --- | --- | --- | --- |
| 运行时 | JDK | 21（要求 17+） | Spring Boot 3 最低要求 JDK 17 |
| 后端框架 | Spring Boot | 3.3.5 | Web、Validation、Data JPA |
| 安全 | Spring Security | 6.3.x（随 Boot 3.3.5） | 无状态 JWT + `@PreAuthorize` 方法级权限 |
| ORM | Spring Data JPA (Hibernate) | 6.5.x | Repository + Specification 动态查询 |
| 数据库 | H2 Database（**文件模式**） | 2.2.224 | 持久化到 `backend/data/rbacdb.mv.db`，不是内存 Map / 假数据 |
| 认证令牌 | JJWT | 0.12.6 | HS256 签名，含 `jti`、`iat`、`exp` |
| 接口文档 | springdoc-openapi (Swagger UI) | 2.6.0 | `/swagger-ui.html`、`/v3/api-docs` |
| 构建 | Maven | 3.9.x | `mvn spring-boot:run` / `mvn package` |
| 前端框架 | Vue | 3.5.48 | `<script setup>` 组合式 API |
| 前端构建 | Vite | 5.4.21 | 开发端口 5173，`/api` 代理到 8080 |
| 前端路由 | Vue Router | 4.6.5 | Hash 模式，路由级权限守卫 |
| 前端状态 | Pinia | 2.3.1 | 保存 Token 与当前用户权限 |
| UI 库 | Element Plus | 2.14.10 | 表格、表单、弹窗、消息提示 |
| HTTP | Axios | 1.22.0 | 统一拦截 401 / 错误提示 |
| 缓存 | **未使用 Redis** | — | 见 5.6：Token 黑名单使用数据库表实现；Redis 为可选项，本项目未引入 |

---

## 4. 系统架构

### 4.1 总体架构图

```mermaid
flowchart LR
    U[浏览器<br/>Chrome / Edge] -->|HTTP :5173| FE[前端 Vue 3 + Vite<br/>Element Plus / Pinia / Vue Router]
    FE -->|REST JSON + Authorization: Bearer JWT<br/>Vite 代理 /api| BE[后端 Spring Boot 3 :8080]
    subgraph BE_INNER[后端内部]
        F[JwtAuthenticationFilter<br/>JWT 解析 + 黑名单校验] --> SEC[Spring Security<br/>@PreAuthorize 权限校验]
        SEC --> C[Controller 参数接收/返回 DTO·VO]
        C --> S[Service 业务逻辑<br/>状态机 / 数据归属校验]
        S --> R[Repository / JPA]
    end
    BE --> DB[(H2 文件数据库<br/>backend/data/rbacdb.mv.db)]
    BE --> DOC[Swagger UI<br/>/swagger-ui.html]
    DOC -.->|在线调试| BE
    FE -.->|可选：Postman / curl 直接调接口验证 401/403| BE
```

> 未使用 Redis：JWT 黑名单用表 `sys_token_blacklist` 实现（持久化、重启不丢失），满足「服务端使凭证失效」的要求；如需缓存可在此基础上加 Redis。

### 4.2 后端分层与包结构

```text
backend/src/main/java/com/example/rbac
├── RbacApplication.java          # 启动类
├── common/                       # 统一返回体、异常、分页
│   ├── ApiResponse.java          # {code, message, data, timestamp}
│   ├── ErrorCode.java
│   ├── BusinessException.java
│   ├── GlobalExceptionHandler.java   # 全局异常处理（不返回堆栈）
│   ├── PageResult.java
│   └── PageUtils.java
├── config/
│   ├── SecurityConfig.java       # 过滤链、CORS、BCrypt、方法级权限开关
│   └── OpenApiConfig.java        # Swagger 安全方案
├── security/
│   ├── JwtService.java           # 生成 / 解析 Token
│   ├── JwtAuthenticationFilter.java  # 每次请求：校验 jti 黑名单 + 实时加载权限
│   ├── UserPrincipalLoader.java  # 从数据库加载角色/权限
│   ├── UserPrincipal.java
│   ├── SecurityUtils.java
│   ├── RestAuthenticationEntryPoint.java  # 401
│   └── RestAccessDeniedHandler.java       # 403
├── controller/                   # 只做参数接收与返回（Auth / User / Role / Permission / Asset / Reservation / AuditLog）
├── service/                      # 业务接口
│   └── impl/                     # 业务实现（状态机、数据归属、唯一性校验）
├── repository/                   # Spring Data JPA Repository
├── domain/                       # 数据库实体（User / Role / Permission / Asset / Reservation / AuditLog / TokenBlacklist / ReservationStatus）
├── dto/                          # 入参对象（Bean Validation 注解）
└── vo/                           # 出参对象（绝不包含密码字段）
```

分层约束：
- **Controller**：仅接收参数（`@Valid`）、调用 Service、包装 `ApiResponse`，不写业务逻辑；
- **Service**：业务规则（唯一性、状态机、数据归属、审批），事务边界；
- **Repository**：数据访问，动态查询使用 `Specification`；
- **Entity 不出 Controller**：所有出参为 VO（`UserVO`、`RoleVO`、`AssetVO`、`ReservationVO`…），因此密码哈希不可能被返回。

### 4.3 一次请求从登录到权限校验的时序图

```mermaid
sequenceDiagram
    autonumber
    participant B as 浏览器（Vue 3）
    participant F as JwtAuthenticationFilter
    participant S as AuthService / 业务 Service
    participant R as Repository
    participant DB as H2 数据库

    B->>S: POST /api/auth/login {account, password}
    S->>R: 按用户名或邮箱查询用户
    R->>DB: SELECT ... FROM sys_user
    S->>S: BCryptPasswordEncoder.matches 校验密码
    Note over S: 失败统一返回「用户名或密码错误」<br/>被禁用账号返回 403
    S->>R: 加载角色与权限
    S-->>B: {token, tokenType, expiresIn, user:{roles, permissions}}

    B->>F: GET /api/assets  Authorization: Bearer <token>
    F->>F: 解析 JWT（签名 / 过期时间）
    F->>DB: 查询 jti 是否在 sys_token_blacklist
    alt jti 已拉黑或 Token 过期
        F-->>B: 401 {code:401, message:"未登录或登录状态已失效"}
    else Token 有效
        F->>DB: 按 userId 实时加载用户、角色、权限
        F->>F: 写入 SecurityContext（authorities = 权限码）
        F->>S: 进入 Controller / Service
        S->>S: @PreAuthorize("hasAuthority('asset:list')") 校验
        alt 缺少权限
            S-->>B: 403 {code:403, message:"无权限执行该操作"}
        else 权限通过
            S->>R: 业务查询（含数据归属过滤）
            R->>DB: SELECT ...
            S-->>B: {code:200, message:"success", data:{...}}
        end
    end
```

---

## 5. RBAC 设计

### 5.1 数据模型

5 张核心表：`sys_user`、`sys_role`、`sys_permission`、`sys_user_role`、`sys_role_permission`。
用户与角色、角色与权限均为**多对多**，因此一个用户可以同时拥有多个角色，最终权限为所有角色权限的并集。

### 5.2 角色列表

| 角色编码 | 角色名称 | 定位 | 种子账号 |
| --- | --- | --- | --- |
| `SUPER_ADMIN` | 超级管理员 | 全部权限：用户、角色、权限、设备、预约、审计 | `admin / admin123` |
| `ASSET_ADMIN` | 资产管理员 | 设备全生命周期管理 + 预约审批/驳回/完成，可查看全部预约 | `asset_admin / asset123` |
| `EMPLOYEE` | 普通员工 | 提交预约、维护自己的设备、取消/修改自己的预约；**不能审批** | `employee / employee123`、`employee2 / employee123` |
| `AUDITOR` | 审计员 | 只读：查看全部设备、全部预约与审计日志，不能新增/修改/删除 | `auditor / auditor123` |

注册接口创建的新用户**默认分配 `EMPLOYEE`（最低权限角色）**。

### 5.3 「角色 × 权限」矩阵

图例：✅ 拥有；— 无。共 29 项权限，全部为接口/操作级。

| 权限分组 | 权限编码 | 说明（对应接口） | SUPER_ADMIN | ASSET_ADMIN | EMPLOYEE | AUDITOR |
| --- | --- | --- | :---: | :---: | :---: | :---: |
| 用户管理 | `user:list` | GET /api/users | ✅ | — | — | — |
| 用户管理 | `user:create` | POST /api/users | ✅ | — | — | — |
| 用户管理 | `user:update` | PUT /api/users/{id} | ✅ | — | — | — |
| 用户管理 | `user:delete` | DELETE /api/users/{id} | ✅ | — | — | — |
| 用户管理 | `user:toggle-status` | PUT /api/users/{id}/status | ✅ | — | — | — |
| 用户管理 | `user:assign-role` | PUT /api/users/{id}/roles | ✅ | — | — | — |
| 角色管理 | `role:list` | GET /api/roles | ✅ | — | — | — |
| 角色管理 | `role:create` | POST /api/roles | ✅ | — | — | — |
| 角色管理 | `role:update` | PUT /api/roles/{id} | ✅ | — | — | — |
| 角色管理 | `role:delete` | DELETE /api/roles/{id} | ✅ | — | — | — |
| 角色管理 | `role:assign-permission` | PUT /api/roles/{id}/permissions | ✅ | — | — | — |
| 角色管理 | `permission:list` | GET /api/permissions | ✅ | — | — | — |
| 设备管理 | `asset:list` | GET /api/assets | ✅ | ✅ | ✅ | ✅ |
| 设备管理 | `asset:read` | GET /api/assets/{id} | ✅ | ✅ | ✅ | ✅ |
| 设备管理 | `asset:create` | POST /api/assets | ✅ | ✅ | ✅ | — |
| 设备管理 | `asset:update` | PUT /api/assets/{id} | ✅ | ✅ | ✅ | — |
| 设备管理 | `asset:delete` | DELETE /api/assets/{id} | ✅ | ✅ | ✅ | — |
| 设备管理 | `asset:manage-all` | 数据权限：可改/删他人设备 | ✅ | ✅ | — | — |
| 预约管理 | `reservation:list` | GET /api/reservations | ✅ | ✅ | ✅ | ✅ |
| 预约管理 | `reservation:read` | GET /api/reservations/{id} | ✅ | ✅ | ✅ | ✅ |
| 预约管理 | `reservation:create` | POST /api/reservations | ✅ | — | ✅ | — |
| 预约管理 | `reservation:update` | PUT /api/reservations/{id} | ✅ | — | ✅ | — |
| 预约管理 | `reservation:delete` | DELETE /api/reservations/{id} | ✅ | — | ✅ | — |
| 预约管理 | `reservation:approve` | POST /api/reservations/{id}/approve | ✅ | ✅ | — | — |
| 预约管理 | `reservation:reject` | POST /api/reservations/{id}/reject | ✅ | ✅ | — | — |
| 预约管理 | `reservation:complete` | POST /api/reservations/{id}/complete | ✅ | ✅ | — | — |
| 预约管理 | `reservation:cancel` | POST /api/reservations/{id}/cancel | ✅ | — | ✅ | — |
| 预约管理 | `reservation:manage-all` | 数据权限：可查看/操作他人预约 | ✅ | ✅ | — | ✅ |
| 审计日志 | `audit:list` | GET /api/audit-logs | ✅ | — | — | ✅ |

> 矩阵保存在数据库 `sys_role_permission` 中，可在「角色权限」页面实时修改，**代码中没有写死任何角色-权限映射**（代码中只有权限码常量字符串用于注解声明）。

### 5.4 权限校验在代码中的实现位置

| 层次 | 文件 | 作用 |
| --- | --- | --- |
| 过滤链 | `security/JwtAuthenticationFilter.java` | 解析 Token → 校验 `jti` 黑名单 → 按 userId 实时加载角色权限 → 写入 `SecurityContext` |
| 方法级 | 各 `controller/*.java` 上的 `@PreAuthorize("hasAuthority('asset:create')")` | 每个业务接口单独声明所需权限，缺失返回 **403** |
| 数据归属 | `service/impl/AssetServiceImpl.java#checkOwnership`、`ReservationServiceImpl.java#checkOwner` | 非本人数据且无 `*:manage-all` 权限 → **403**（防水平越权） |
| 状态机 | `domain/ReservationStatus.java` + `ReservationServiceImpl#transition` | 非法状态跳转 → **409** |
| 未认证 | `security/RestAuthenticationEntryPoint.java` | 无 Token / Token 过期 / Token 已拉黑 → **401** |
| 无权限 | `security/RestAccessDeniedHandler.java` | 已登录但权限不足 → **403** |
| 异常兜底 | `common/GlobalExceptionHandler.java` | 参数校验 400、业务 409、未知异常 500（不返回堆栈） |

示例（`AssetController`）：

```java
@DeleteMapping("/{id}")
@PreAuthorize("hasAuthority('asset:delete')")
public ApiResponse<Void> delete(@PathVariable Long id) {
    assetService.delete(id);          // 内部还会做数据归属校验
    return ApiResponse.success("删除成功", null);
}
```

### 5.5 数据归属校验（防水平越权）

- 设备与预约单都记录了归属人（`asset.owner_id`、`reservation.applicant_id`）；
- 普通用户只能修改/删除**自己创建**的数据；拥有 `asset:manage-all` / `reservation:manage-all` 的角色可跨用户操作；
- 已验证：`employee2` 用自己的 Token 去 `PUT/DELETE /api/assets/{employee的设备id}` 返回 **403**；修改请求中的 ID 无法越权。

### 5.6 权限实时生效（不写死、不用重新登录）

`JwtAuthenticationFilter` **不信任 Token 中的权限信息**（Token 只含 userId 与 jti），每次请求都用 `UserPrincipalLoader` 从数据库重新查询「用户 → 角色 → 权限」。
因此管理员在「角色权限」页面调整权限后，该角色用户的**下一次请求**即按新权限校验，无需重新登录。

已实测：管理员把 `EMPLOYEE` 的 `asset:create` 去掉后，员工用**同一个旧 Token** 新增设备立即返回 403；恢复权限后立即恢复 200。

---

## 6. 数据库设计

### 6.1 ER 图

```mermaid
erDiagram
    SYS_USER ||--o{ SYS_USER_ROLE : "拥有"
    SYS_ROLE ||--o{ SYS_USER_ROLE : "被分配"
    SYS_ROLE ||--o{ SYS_ROLE_PERMISSION : "拥有"
    SYS_PERMISSION ||--o{ SYS_ROLE_PERMISSION : "被授予"
    SYS_USER ||--o{ ASSET : "创建(owner_id)"
    ASSET ||--o{ RESERVATION : "被预约(asset_id)"
    SYS_USER ||--o{ RESERVATION : "申请(applicant_id)"
    SYS_USER ||--o{ RESERVATION : "审批(approver_id)"
    SYS_USER ||--o{ AUDIT_LOG : "操作(user_id)"

    SYS_USER {
        BIGINT id PK
        VARCHAR username UK
        VARCHAR email UK
        VARCHAR password_hash
        VARCHAR status
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }
    SYS_ROLE {
        BIGINT id PK
        VARCHAR code UK
        VARCHAR name
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }
    SYS_PERMISSION {
        BIGINT id PK
        VARCHAR code UK
        VARCHAR name
        VARCHAR group_name
    }
    ASSET {
        BIGINT id PK
        VARCHAR code UK
        VARCHAR name
        VARCHAR status
        BIGINT owner_id FK
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }
    RESERVATION {
        BIGINT id PK
        BIGINT asset_id FK
        BIGINT applicant_id FK
        BIGINT approver_id FK
        VARCHAR status
        TIMESTAMP start_time
        TIMESTAMP end_time
        TIMESTAMP created_at
        TIMESTAMP updated_at
    }
```

### 6.2 表说明（共 9 张）

| # | 表名 | 用途 | 关键约束 |
| --- | --- | --- | --- |
| 1 | `sys_user` | 用户账号（BCrypt 密码哈希、启用状态） | 主键 `id`；`username`、`email` 唯一 |
| 2 | `sys_role` | 角色 | 主键；`code` 唯一 |
| 3 | `sys_permission` | 权限字典（接口/操作级） | 主键；`code` 唯一 |
| 4 | `sys_user_role` | 用户-角色关联（多对多） | 复合主键；两个外键 |
| 5 | `sys_role_permission` | 角色-权限关联（多对多） | 复合主键；两个外键 |
| 6 | `sys_token_blacklist` | 退出登录的 JWT 黑名单（jti + 过期时间） | 主键 `jti`；按 `expires_at` 建索引 |
| 7 | `asset` | 业务实体一：设备 | 主键；`code` 唯一；`owner_id` 外键（数据归属）；`created_at/updated_at` |
| 8 | `reservation` | 业务实体二：预约单（与 asset 多对一） | 主键；`asset_id`、`applicant_id`、`approver_id` 外键；状态字段；`created_at/updated_at` |
| 9 | `audit_log` | 关键操作审计日志 | 主键；`user_id` 关联字段；`created_at` |

建表脚本：[schema.sql](backend/src/main/resources/db/schema.sql)；种子数据：[data.sql](backend/src/main/resources/db/data.sql)。
两份脚本均**可重复执行**（`CREATE TABLE IF NOT EXISTS`、`MERGE`、`NOT EXISTS` 保护），应用启动时由 `spring.sql.init` 自动执行，因此**不需要手工建库**。种子数据不会被重复插入，也不会覆盖运行期修改（如角色权限）。

重置数据库：停止后端 → 删除 `backend/data/` 目录 → 重新启动。

### 6.3 预约单状态流转

```text
                 ┌────────────(审批通过)──────────┐
 [提交] → PENDING ├──(审批驳回)──→ REJECTED        ├──→ APPROVED ──(完成)──→ COMPLETED
                 └──(申请人取消)──→ CANCELLED      └──(申请人取消)──→ CANCELLED
```

- `PENDING`：员工提交后的初始状态，可修改/删除/取消；
- `APPROVED`：资产管理员审批通过（设备自动置为 `IN_USE`），可完成或取消；
- `COMPLETED`：设备自动恢复 `AVAILABLE`；`REJECTED` / `CANCELLED` / `COMPLETED` 为终态；
- 其他任何跳转（例如对已通过的预约再次「通过」、取消已完成的预约）都会被后端拒绝并返回 **409**。

---

## 7. 功能清单

### 7.1 按角色

| 功能 | 超级管理员 | 资产管理员 | 普通员工 | 审计员 |
| --- | :---: | :---: | :---: | :---: |
| 注册 / 登录 / 退出登录 | ✅ | ✅ | ✅ | ✅ |
| 查看自己的角色与权限（`/api/auth/me`） | ✅ | ✅ | ✅ | ✅ |
| 用户增删改查、启用/禁用 | ✅ | — | — | — |
| 为用户分配角色（可多角色） | ✅ | — | — | — |
| 角色增删改查、分配权限 | ✅ | — | — | — |
| 设备查询 / 详情 | ✅ | ✅ | ✅ | ✅ |
| 新增 / 编辑 / 删除设备 | ✅（可管理全部） | ✅（可管理全部） | ✅（仅自己的） | — |
| 提交预约 | ✅ | — | ✅ | — |
| 修改 / 删除自己的待审批预约 | ✅ | — | ✅ | — |
| 取消自己的预约 | ✅ | — | ✅ | — |
| 审批通过 / 驳回 | ✅ | ✅ | — | — |
| 完成预约 | ✅ | ✅ | — | — |
| 查看全部预约 | ✅ | ✅ | —（仅自己的） | ✅ |
| 审计日志查询 | ✅ | — | — | ✅ |
| 前端菜单 / 按钮按权限显示 | ✅ | ✅ | ✅ | ✅ |

### 7.2 需求逐条对照

| 需求 | 实现位置 |
| --- | --- |
| 注册唯一性校验、密码强度后端校验、默认最低权限角色 | `AuthServiceImpl#register`、`RegisterRequest`（`@Pattern`）、默认角色 `EMPLOYEE` |
| BCrypt 加盐存储、任何接口不返回密码 | `SecurityConfig#passwordEncoder`、`UserVO`（无密码字段） |
| JWT 有过期时间、登录失败统一提示 | `app.jwt.expiration-minutes=120`、`AuthServiceImpl#login` |
| 退出登录服务端使凭证失效 | `POST /api/auth/logout` 写入 `sys_token_blacklist`；旧 Token 返回 401 |
| 5 张 RBAC 表、一人多角色 | `schema.sql` + `sys_user_role` |
| ≥3 个角色、权限细分到操作级 | 4 个角色、29 项权限（见 5.2 / 5.3） |
| 用户管理、角色管理接口 | `UserController`、`RoleController` |
| 后端强制校验、无权限 403 | `@PreAuthorize` + `RestAccessDeniedHandler` |
| 权限实时生效 | `JwtAuthenticationFilter` + `UserPrincipalLoader` 每次请求读库 |
| 数据归属校验（防水平越权） | `AssetServiceImpl#checkOwnership`、`ReservationServiceImpl#checkOwner` |
| 当前用户权限接口 | `GET /api/auth/me` |
| ≥2 个业务实体、完整 CRUD、一对多关系 | 设备 `asset`、预约 `reservation`（`asset 1 : N reservation`） |
| 有状态流转的业务流程 + 不同角色执行 | `PENDING → APPROVED/REJECTED → COMPLETED/CANCELLED`，员工提交、管理员审批 |
| 服务端分页 + 条件搜索 | 所有列表接口 `page/size`，`Specification` 关键字/状态/角色筛选 |
| 后端参数校验 | DTO 上 `@Valid` + Bean Validation |
| 统一返回格式 + 全局异常处理 | `ApiResponse` / `GlobalExceptionHandler` |
| schema.sql + data.sql 一键建库 | `backend/src/main/resources/db/`，启动自动执行 |
| ≥8 张表、外键/唯一约束、业务表时间字段 | 9 张表（见 6.2） |
| 每个角色至少 1 个演示账号 | `data.sql`（见第 10 节） |
| 后端分层、DTO/VO、RESTful | 见 4.2 |
| 接口文档 | Swagger：`http://localhost:8080/swagger-ui.html` |

### 7.3 未完成 / 已知问题（如实说明）

1. **未使用 Redis**：缓存与 Token 黑名单均未接入 Redis，黑名单落库（`sys_token_blacklist`），量大时性能不如 Redis；需求中此项为可选。
2. **无 Refresh Token**：Token 过期（默认 2 小时）后需重新登录，未实现自动续期。
3. **退出登录只失效当前 Token**：同一账号在其他设备/浏览器签发的 Token 仍然有效（未做全局版本号踢下线）。
4. **无邮箱验证 / 找回密码 / 验证码**：注册只做格式与唯一性校验。
5. **前端未做动态路由**：菜单与按钮按权限显示/隐藏，路由表是静态的（前端隐藏不属于安全边界，安全由后端保证）。
6. **数据库脚本使用 H2 语法**（`MERGE`、`DATEADD`）：切换 MySQL / PostgreSQL 需要改写部分语句（表结构本身是通用 SQL）。
7. **H2 单文件数据库**：适合演示与单机部署，不适合多实例并发写入。
8. **无单元测试**：通过接口验收脚本（见第 11 节）完成功能验证，未编写 JUnit 用例。
9. **未实现文件上传、导出 Excel、操作日志可视化图表** 等扩展功能。
10. **版本管理**：项目已完成 Git 提交并推送到**私有**仓库 `wenkai10086/rbac_admin_system`（`main` 分支），教师 / 助教需由 owner 添加为协作者后访问，详见第 14 节。

---

## 8. 接口文档

### 8.1 Swagger / OpenAPI（推荐）

- Swagger UI：<http://localhost:8080/swagger-ui.html>
- OpenAPI JSON：<http://localhost:8080/v3/api-docs>
- 使用方式：先调用 `/api/auth/login` 拿到 Token，点击页面右上角 **Authorize** 填入 Token，即可在线调试所有需要鉴权的接口。

### 8.2 统一返回格式

```json
{ "code": 200, "message": "success", "data": { }, "timestamp": 1797929462544 }
```

| code | 含义 |
| --- | --- |
| 200 | 成功 |
| 400 | 参数校验失败 / 时间区间非法 |
| 401 | 未登录、Token 过期或已退出登录（黑名单） |
| 403 | 已登录但无权限（或操作他人数据） |
| 404 | 资源不存在 |
| 405 | 请求方法不支持 |
| 409 | 业务冲突（用户名重复、非法状态流转、设备被引用等） |
| 500 | 系统内部错误（不返回堆栈） |

分页返回：`data = { records: [], total, page, size, pages }`

### 8.3 接口列表

| 方法 | 路径 | 说明 | 所需权限 |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | 注册（默认分配 EMPLOYEE） | 公开 |
| POST | `/api/auth/login` | 登录（用户名或邮箱） | 公开 |
| POST | `/api/auth/logout` | 退出登录（jti 入黑名单） | 登录即可 |
| GET | `/api/auth/me` | 当前用户、角色、权限 | 登录即可 |
| GET | `/api/users` | 分页查询用户（keyword/status/roleId） | `user:list` |
| GET | `/api/users/{id}` | 用户详情 | `user:list` |
| POST | `/api/users` | 创建用户 | `user:create` |
| PUT | `/api/users/{id}` | 更新用户 | `user:update` |
| DELETE | `/api/users/{id}` | 删除用户 | `user:delete` |
| PUT | `/api/users/{id}/status` | 启用 / 禁用 | `user:toggle-status` |
| PUT | `/api/users/{id}/roles` | 分配角色 | `user:assign-role` |
| GET | `/api/roles` | 角色列表（含权限） | `role:list` 等 |
| GET | `/api/roles/{id}` | 角色详情 | `role:list` |
| POST | `/api/roles` | 创建角色 | `role:create` |
| PUT | `/api/roles/{id}` | 更新角色 | `role:update` |
| DELETE | `/api/roles/{id}` | 删除角色（有用户占用时 409） | `role:delete` |
| PUT | `/api/roles/{id}/permissions` | 分配权限（全量覆盖） | `role:assign-permission` |
| GET | `/api/permissions` | 全部权限（按分组） | `permission:list` |
| GET | `/api/assets` | 分页查询设备（keyword/status/category/ownerId） | `asset:list` |
| GET | `/api/assets/options` | 可预约设备下拉 | `asset:list` |
| GET | `/api/assets/{id}` | 设备详情 | `asset:read` |
| POST | `/api/assets` | 新增设备（归属当前用户） | `asset:create` |
| PUT | `/api/assets/{id}` | 更新设备（归属校验） | `asset:update` |
| DELETE | `/api/assets/{id}` | 删除设备（归属校验） | `asset:delete` |
| GET | `/api/reservations` | 分页查询预约（keyword/status/assetId/mineOnly） | `reservation:list` |
| GET | `/api/reservations/{id}` | 预约详情 | `reservation:read` |
| POST | `/api/reservations` | 提交预约（PENDING） | `reservation:create` |
| PUT | `/api/reservations/{id}` | 修改预约（仅待审批且本人） | `reservation:update` |
| DELETE | `/api/reservations/{id}` | 删除预约 | `reservation:delete` |
| POST | `/api/reservations/{id}/approve` | 审批通过 | `reservation:approve` |
| POST | `/api/reservations/{id}/reject` | 审批驳回 | `reservation:reject` |
| POST | `/api/reservations/{id}/complete` | 完成预约 | `reservation:complete` |
| POST | `/api/reservations/{id}/cancel` | 取消预约 | `reservation:cancel` |
| GET | `/api/audit-logs` | 分页查询审计日志（keyword/action） | `audit:list` |

---

## 9. 本地运行步骤

### 9.1 环境要求

| 软件 | 版本要求 | 说明 |
| --- | --- | --- |
| JDK | 17 及以上 | 已在 JDK 21 验证 |
| Maven | 3.6 及以上（或使用项目自带 `mvnw`，无需预装） | 首次启动会下载依赖 |
| Node.js | 18 及以上（含 npm） | 已在 Node 22 验证 |
| 浏览器 | Chrome / Edge | — |

不需要安装 MySQL / Redis，数据库使用 H2 文件模式，首次启动自动建库建表并写入种子数据。

### 9.2 启动后端（终端 1）

```bash
cd backend
mvn spring-boot:run
```

未安装 Maven 时可使用项目自带的 Maven Wrapper（会自动下载 Maven 3.9.9）：

```bash
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

或打包后运行：

```bash
cd backend
mvn clean package -DskipTests
java -jar target/rbac-admin-1.0.0.jar
```

启动成功后：
- 后端接口：<http://localhost:8080>
- Swagger：<http://localhost:8080/swagger-ui.html>
- H2 控制台：<http://localhost:8080/h2-console>（JDBC URL：`jdbc:h2:file:./data/rbacdb;MODE=MySQL`，用户名 `sa`，密码空）

### 9.3 启动前端（终端 2）

```bash
cd frontend
npm install
npm run dev
```

浏览器打开 <http://localhost:5173>，用下方演示账号登录。
（Vite 已配置 `/api` 代理到 `http://localhost:8080`，无需额外配置跨域。）

### 9.4 构建前端静态文件（可选）

```bash
cd frontend
npm run build      # 产物在 frontend/dist
npm run preview    # 预览 http://localhost:4173
```

> 说明：`npm run preview` 不带 `/api` 代理，若要长期部署，建议用 Nginx 将 `/api` 反向代理到 8080，或直接使用 `npm run dev` 演示。

### 9.5 15 分钟跑起来检查清单

1. 安装 JDK 17+、Maven、Node 18+（约 5 分钟，若已安装则跳过）；
2. `cd backend && mvn spring-boot:run`，等待出现 `Started RbacApplication`（首次约 1–3 分钟下载依赖）；
3. `cd frontend && npm install && npm run dev`（约 1–2 分钟）；
4. 打开 <http://localhost:5173>，用 `admin / admin123` 登录；
5. 打开 <http://localhost:8080/swagger-ui.html> 验证接口文档可访问。

---

## 10. 演示账号

| 用户名 | 密码 | 角色 | 说明 |
| --- | --- | --- | --- |
| `admin` | `admin123` | 超级管理员 | 全部功能 |
| `asset_admin` | `asset123` | 资产管理员 | 设备管理 + 预约审批/完成 |
| `employee` | `employee123` | 普通员工 | 只能管自己的设备与预约（演示越权用） |
| `employee2` | `employee123` | 普通员工 | 第二个员工，用于演示水平越权被拒绝 |
| `auditor` | `auditor123` | 审计员 | 只读全部数据 + 审计日志 |

> 密码均满足「≥6 位且含字母和数字」，数据库中保存的是 BCrypt 加盐哈希（见 `data.sql`）。

---

## 11. 验收演示脚本（curl）

以下命令可直接复制到终端，用于向教师演示关键要求（Windows PowerShell 下 `curl` 为 `curl.exe` 亦可）。

```bash
# 1) 登录，拿到 Token
curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"account":"employee","password":"employee123"}'

# 2) 无 Token 访问业务接口 → 401
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/api/assets

# 3) 员工访问用户管理（无权限）→ 403
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/api/users \
  -H "Authorization: Bearer <员工Token>"

# 4) 退出登录后，用旧 Token 调接口 → 401（服务端黑名单生效）
curl -s -X POST http://localhost:8080/api/auth/logout -H "Authorization: Bearer <Token>"
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8080/api/auth/me -H "Authorization: Bearer <Token>"

# 5) 水平越权：employee2 修改 employee 的设备 → 403
curl -s -X PUT http://localhost:8080/api/assets/<employee的设备ID> \
  -H "Authorization: Bearer <employee2的Token>" \
  -H "Content-Type: application/json" \
  -d '{"code":"AST-001","name":"篡改","category":"打印设备","status":"AVAILABLE"}'

# 6) 非法状态流转：对已通过的预约再次审批 → 409
curl -s -X POST http://localhost:8080/api/reservations/<预约ID>/approve \
  -H "Authorization: Bearer <资产管理员Token>" \
  -H "Content-Type: application/json" -d '{"remark":"重复审批"}'
```

建议演示顺序：
1. `admin` 登录 → 用户管理（新增用户、禁用/启用、分配角色）→ 角色权限（给 `EMPLOYEE` 勾掉 `asset:create`）；
2. 另开浏览器无痕窗口，用 `employee` 登录 → 新增设备按钮消失；用 Postman 直接调 `POST /api/assets` → **403**；恢复权限后 → 200（**权限实时生效**）；
3. `employee` 提交一笔预约 → `asset_admin` 登录 → 审批通过 → 完成；再次审批 → **409**；
4. `auditor` 登录 → 只能看，不能改（按钮不显示，接口 403）；
5. 退出登录后用旧 Token 调 `/api/auth/me` → **401**。

---

## 12. 第三方代码声明

本项目**未使用** RuoYi、JeecgBoot、Pig 等全栈后台脚手架，权限、登录、业务代码均为自行实现（仅参考了常见的 RBAC 表结构设计思想）。

使用的开源依赖：

| 依赖 | 版本 | 用途 | 许可证 |
| --- | --- | --- | --- |
| Spring Boot（Web / Security / Data JPA / Validation） | 3.3.5 | 后端基础框架 | Apache-2.0 |
| JJWT | 0.12.6 | JWT 生成与校验 | Apache-2.0 |
| H2 Database | 2.2.224 | 持久化数据库 | MPL-2.0 / EPL-1.0 |
| springdoc-openapi | 2.6.0 | Swagger UI 接口文档 | Apache-2.0 |
| Vue | 3.5.48 | 前端框架 | MIT |
| Vite | 5.4.21 | 前端构建 | MIT |
| Vue Router | 4.6.5 | 前端路由 | MIT |
| Pinia | 2.3.1 | 前端状态管理 | MIT |
| Element Plus | 2.14.10 | UI 组件库 | MIT |
| Axios | 1.22.0 | HTTP 客户端 | MIT |

所有第三方代码仅通过 Maven / npm 依赖方式引入，未复制粘贴源码到本项目中。

---

## 13. AI 使用说明与核心提示词

- 使用的 AI 工具：**Trae（AI IDE，DeepSeek 模型）**，用于代码生成、接口联调排查与文档撰写。
- 使用范围：后端骨架与安全配置、RBAC 管理接口、设备/预约业务、前端页面、SQL 脚本与 README 初稿。
- 核心提示词原文、每条提示词对应的代码文件、以及人工修改内容，见 **[docs/prompts.md](docs/prompts.md)**。
- 所有生成代码均已在本地实际编译、启动、用接口脚本逐条验证（46 项断言全部通过），并经过人工审阅与修改。

---

## 14. 版本管理（GitHub / GitLab）

仓库已托管在 GitHub，当前为**私有仓库**（Private）：教师 / 助教需要由仓库 owner（`wenkai10086`）在 GitHub 的
Settings → Collaborators 中邀请为协作者，接受邀请并登录对应账号后才能访问。

```
仓库地址：https://github.com/wenkai10086/rbac_admin_system
访问权限：Private（需 owner 添加协作者后访问）
默认分支：main
```

协作者被添加后，用其账号登录并克隆（首次会要求输入 GitHub 账号凭据 / PAT）：

```bash
git clone https://github.com/wenkai10086/rbac_admin_system.git
```

> 仓库中不包含数据库文件（`backend/data/`）、构建产物（`target/`、`dist/`）、依赖（`node_modules/`）与本地工具目录，克隆后按第 9 节步骤启动即可自动建库。

---

## 附录：目录结构

```text
e:\trae_code
├── backend/                     # Spring Boot 后端
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd / .mvn/  # Maven Wrapper（未安装 Maven 时可直接使用）
│   └── src/main
│       ├── java/com/example/rbac/   # 分层代码（见 4.2）
│       └── resources
│           ├── application.yml      # 端口、H2、JWT、CORS 配置
│           └── db/
│               ├── schema.sql       # 建表脚本（9 张表）
│               └── data.sql         # 种子数据（角色、权限、账号、业务数据）
├── frontend/                    # Vue 3 前端
│   ├── package.json
│   ├── vite.config.js           # 端口 5173 + /api 代理
│   └── src/
│       ├── api/                 # Axios 封装与接口定义
│       ├── store/auth.js        # Token / 权限状态
│       ├── router/index.js      # 路由与权限守卫
│       └── views/               # 登录、工作台、设备、预约、用户、角色、审计
├── docs/prompts.md              # AI 提示词记录
└── README.md
```
