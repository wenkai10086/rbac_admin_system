# AI 使用说明与核心提示词

## 一、使用的 AI 工具

| 工具 | 模型 / 形态 | 用途 |
| --- | --- | --- |
| Trae（AI IDE） | DeepSeek 系列模型，Agent 模式 | 生成后端/前端代码、SQL 脚本、排查编译与联调问题、撰写文档 |

使用范围：
- 后端：项目骨架、Spring Security 配置、JWT、RBAC 管理接口、设备/预约业务、全局异常处理；
- 数据库：`schema.sql`、`data.sql`；
- 前端：Vue 3 + Element Plus 页面与 Axios 封装；
- 文档：README、本文件。

所有生成内容均经本地实际运行验证（编译通过、服务启动、46 项接口断言全部通过），并做了人工审阅与修改（见每条的「人工修改」）。

---

## 二、提示词原文与对应代码

### 提示词 1：后端骨架与统一返回格式

> 用 Spring Boot 3.3.5（JDK 17+）搭建一个严格分层的后端项目，包结构为 controller / service / service.impl / repository / domain / dto / vo / security / config / common。
> 要求：统一返回体 `{code, message, data, timestamp}`；全局异常处理不得把 Java 堆栈返回给前端；参数校验失败返回 400，业务冲突返回 409，未知异常返回 500；分页返回 `{records, total, page, size, pages}`。

对应文件：
- `backend/pom.xml`
- `backend/src/main/java/com/example/rbac/RbacApplication.java`
- `backend/src/main/java/com/example/rbac/common/ApiResponse.java`
- `backend/src/main/java/com/example/rbac/common/ErrorCode.java`
- `backend/src/main/java/com/example/rbac/common/BusinessException.java`
- `backend/src/main/java/com/example/rbac/common/GlobalExceptionHandler.java`
- `backend/src/main/java/com/example/rbac/common/PageResult.java`、`PageUtils.java`

人工修改：
- 调整异常处理器的 HTTP 状态码映射（`AccessDeniedException` → 403、`DataIntegrityViolationException` → 409）；
- 分页工具增加页码下限与每页最大 100 条的限制；
- 删除 AI 生成的 `@NonNull` 冗余判空与无用注释。

---

### 提示词 2：JWT 认证、BCrypt 密码与退出登录

> 用 Spring Security 6 + JJWT 0.12.6 实现无状态 JWT 认证：登录成功返回 Token 与过期时间；密码用 BCrypt 加盐哈希存储；任何接口都不得返回密码字段；退出登录必须在服务端使 Token 失效（把 jti 写入黑名单表），退出后旧 Token 调接口必须返回 401；Token 无效/缺失时返回统一 JSON 而不是默认错误页。

对应文件：
- `backend/src/main/java/com/example/rbac/security/JwtService.java`
- `backend/src/main/java/com/example/rbac/security/JwtAuthenticationFilter.java`
- `backend/src/main/java/com/example/rbac/security/RestAuthenticationEntryPoint.java`
- `backend/src/main/java/com/example/rbac/security/RestAccessDeniedHandler.java`
- `backend/src/main/java/com/example/rbac/security/UserPrincipal.java`、`SecurityUtils.java`
- `backend/src/main/java/com/example/rbac/config/SecurityConfig.java`
- `backend/src/main/java/com/example/rbac/service/impl/AuthServiceImpl.java`
- `backend/src/main/java/com/example/rbac/controller/AuthController.java`
- `backend/src/main/java/com/example/rbac/domain/TokenBlacklist.java`

人工修改：
- 将 JWT 密钥改为从 `application.yml` / 环境变量读取，长度校验后使用 HS256；
- 在过滤器中增加「Token 已拉黑」「用户被禁用」的判断，避免禁用账号仍可凭旧 Token 访问；
- 密码错误与用户不存在统一返回「用户名或密码错误」，被禁用账号单独返回 403（需求允许统一提示，此处为了演示禁用逻辑做了区分并写入 README）。

---

### 提示词 3：RBAC 数据模型与权限实时生效

> 设计 RBAC：用户、角色、权限、用户-角色、角色-权限 5 张表，一个用户可有多个角色；权限细分到接口级（如 `asset:create`、`reservation:approve`）。提供用户管理（增删改查、启用/禁用、分配角色）与角色管理（增删改查、分配权限）接口，每个接口用 `@PreAuthorize` 校验权限，无权限返回 403。权限不能在代码里写死：每次请求都从数据库加载角色和权限，管理员修改角色权限后，该角色用户的下一次请求立即生效。提供 `/api/auth/me` 返回当前用户角色与权限。

对应文件：
- `backend/src/main/java/com/example/rbac/domain/User.java`、`Role.java`、`Permission.java`
- `backend/src/main/java/com/example/rbac/repository/UserRepository.java`、`RoleRepository.java`、`PermissionRepository.java`
- `backend/src/main/java/com/example/rbac/security/UserPrincipalLoader.java`（每次请求实时加载权限）
- `backend/src/main/java/com/example/rbac/service/impl/UserServiceImpl.java`、`RoleServiceImpl.java`
- `backend/src/main/java/com/example/rbac/controller/UserController.java`、`RoleController.java`、`PermissionController.java`
- `backend/src/main/java/com/example/rbac/dto/*Request.java`、`vo/UserVO.java`、`RoleVO.java`、`PermissionVO.java`

人工修改：
- 增加「不能删除/禁用当前登录账号」「系统必须保留至少一个超级管理员」「不能修改自己的角色」等保护性规则；
- 角色删除前检查是否仍被用户占用；
- 将用户-角色关联改为 JPA `@ManyToMany`，并保证分页查询使用 `distinct` 防止重复行；
- 角色列表接口的 `@PreAuthorize` 改为 `hasAnyAuthority('role:list','user:create','user:update','user:assign-role')`，便于用户编辑页复用它做角色下拉。

---

### 提示词 4：设备与预约业务（状态机、数据归属、分页搜索）

> 实现两个业务实体：设备（asset）与预约单（reservation），关系为一对多。两者都要有完整增删改查接口、服务端分页与关键字/状态筛选、`@Valid` 参数校验。预约单要有状态流转：员工提交（PENDING）→ 资产管理员审批通过（APPROVED）或驳回（REJECTED）→ 完成后（COMPLETED）或取消（CANCELLED）；非法跳转必须被后端拒绝（409）。普通用户只能修改/删除自己的数据，篡改请求 ID 不能操作他人数据（403）。审批通过时把设备置为使用中，完成/取消时恢复空闲。

对应文件：
- `backend/src/main/java/com/example/rbac/domain/Asset.java`、`Reservation.java`、`ReservationStatus.java`
- `backend/src/main/java/com/example/rbac/repository/AssetRepository.java`、`ReservationRepository.java`
- `backend/src/main/java/com/example/rbac/service/impl/AssetServiceImpl.java`、`ReservationServiceImpl.java`
- `backend/src/main/java/com/example/rbac/controller/AssetController.java`、`ReservationController.java`
- `backend/src/main/java/com/example/rbac/dto/AssetRequest.java`、`ReservationCreateRequest.java`、`ReservationUpdateRequest.java`、`ApprovalRequest.java`

人工修改：
- 新增 `asset:manage-all` / `reservation:manage-all` 数据权限，改为「有该权限才可跨用户操作」，避免把管理员判断写死成角色名；
- 新增预约时间冲突校验（`countOverlap`）与「普通员工只能看到自己的预约单」的查询过滤；
- 状态机改为独立的 `ReservationStatus` 枚举 + `canTransitionTo`，并让设备状态随审批/完成联动；
- 审批通过前要求设备必须为 `AVAILABLE`，防止重复占用。

---

### 提示词 5：数据库脚本

> 写 H2 2.x（MySQL 兼容）的 schema.sql 和 data.sql：9 张表（含 5 张 RBAC 表、Token 黑名单、设备、预约、审计日志），有主键、唯一约束、必要外键，业务表含 created_at / updated_at。脚本要能重复执行，不能覆盖运行期修改的数据；种子数据包含 4 个角色、29 项权限、每个角色至少 1 个演示账号（密码用 BCrypt 哈希），以及若干设备与不同状态的预约单。

对应文件：
- `backend/src/main/resources/db/schema.sql`
- `backend/src/main/resources/db/data.sql`

人工修改：
- 用 `MERGE ... KEY(code)` 维护角色/权限字典，用 `INSERT ... SELECT ... WHERE NOT EXISTS` 保护用户、设备、预约等业务数据，保证重复执行不产生重复行；
- 用 Python `bcrypt` 生成演示密码哈希并填入脚本，再用 Java 实际登录验证可用；
- 去掉 H2 不支持的列内联 `COMMENT` 语法，改为 SQL 注释；
- 修正种子预约的时间区间（避免开始时间等于结束时间）。

---

### 提示词 6：前端 Vue 3 页面

> 用 Vue 3 + Vite + Element Plus 实现后台前端：登录/注册页、带侧边菜单的布局、工作台（展示当前用户角色与权限）、设备管理、预约管理、用户管理、角色权限（勾选分配权限）、审计日志。请求统一走 Axios，自动带 `Authorization: Bearer token`，401 统一跳转登录页并提示。菜单和操作按钮根据 `/api/auth/me` 返回的权限显示/隐藏。

对应文件：
- `frontend/src/main.js`、`App.vue`、`styles.css`
- `frontend/src/api/http.js`、`api/index.js`
- `frontend/src/store/auth.js`
- `frontend/src/router/index.js`
- `frontend/src/views/LoginView.vue`、`LayoutView.vue`、`DashboardView.vue`、`AssetsView.vue`、`ReservationsView.vue`、`UsersView.vue`、`RolesView.vue`、`AuditLogsView.vue`
- `frontend/vite.config.js`（`/api` 代理到 8080）

人工修改：
- 调整 Element Plus 2.14 的 `el-checkbox` / `el-radio` 用法（使用 `value` 属性）；
- 预约页增加「只看我的」开关、审批备注弹窗、按状态与归属显示不同操作按钮；
- 设备/预约按钮增加归属判断（非本人且无 `manage-all` 权限时显示「仅本人可操作」）；
- 修复路由守卫：已登录访问登录页时跳转工作台。

---

### 提示词 7：文档

> 按课程验收要求写 README：项目简介、信息表、技术栈及版本、系统架构图（浏览器→前端→后端→数据库）、后端分层说明、登录到权限校验的时序图、RBAC 角色与权限矩阵、数据库 ER 图与表说明、按角色的功能清单与未完成项、接口文档、本地运行步骤、演示账号、第三方代码声明、AI 使用说明；架构图用 Mermaid，未完成的功能要如实列出。

对应文件：
- `README.md`
- `docs/prompts.md`

人工修改：
- 补充实际验证过的数据（29 项权限、9 张表、端口、版本号、46 项接口断言）；
- 如实填写未完成项（未用 Redis、无 Refresh Token、前端未做动态路由等）；
- 姓名（周文凯）、学号（24219111429）与负责模块已按本人信息填写；GitHub/GitLab 仓库地址仍保留占位符，待推送后补充。

---

## 三、AI 生成代码的验证方式

1. `mvn -B -DskipTests package` 编译打包通过；
2. 启动后端，H2 自动执行 `schema.sql` + `data.sql`（重复执行两次验证幂等）；
3. 用接口脚本逐条验证 46 项要求（登录、401、403、越权、状态机、分页搜索、权限实时生效、参数校验、审计日志等）全部通过；
4. 前端 `npm run build` 构建通过，并在浏览器中登录、切换角色、操作各页面验证。
