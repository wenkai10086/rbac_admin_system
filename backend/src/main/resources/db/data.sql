-- =====================================================================
-- RBAC 权限管理后台系统 种子数据脚本
-- 说明：全部语句可重复执行（MERGE / NOT EXISTS 保护），不会覆盖运行期修改的
--      角色-权限关系、用户密码等业务数据。
-- 演示账号密码均为 BCrypt 哈希，明文见 README「演示账号」。
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 角色（4 个：超级管理员 + 资产管理员 + 普通员工 + 审计员）
-- ---------------------------------------------------------------------
MERGE INTO sys_role (code, name, description, created_at, updated_at) KEY (code) VALUES
('SUPER_ADMIN', '超级管理员', '系统内置角色，拥有全部权限', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('ASSET_ADMIN', '资产管理员', '负责设备维护与预约审批', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('EMPLOYEE', '普通员工', '可提交预约、管理自己创建的设备与预约单', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('AUDITOR', '审计员', '只读角色，可查看全部业务数据与审计日志', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- ---------------------------------------------------------------------
-- 2. 权限（细分到接口 / 操作级别）
-- ---------------------------------------------------------------------
MERGE INTO sys_permission (code, name, group_name, description, created_at, updated_at) KEY (code) VALUES
('user:list',              '用户列表',    '用户管理', 'GET /api/users',                    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('user:create',            '创建用户',    '用户管理', 'POST /api/users',                   CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('user:update',            '编辑用户',    '用户管理', 'PUT /api/users/{id}',               CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('user:delete',            '删除用户',    '用户管理', 'DELETE /api/users/{id}',            CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('user:toggle-status',     '启用/禁用',   '用户管理', 'PUT /api/users/{id}/status',        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('user:assign-role',       '分配角色',    '用户管理', 'PUT /api/users/{id}/roles',         CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('role:list',              '角色列表',    '角色管理', 'GET /api/roles',                    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('role:create',            '创建角色',    '角色管理', 'POST /api/roles',                   CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('role:update',            '编辑角色',    '角色管理', 'PUT /api/roles/{id}',               CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('role:delete',            '删除角色',    '角色管理', 'DELETE /api/roles/{id}',            CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('role:assign-permission', '分配权限',    '角色管理', 'PUT /api/roles/{id}/permissions',   CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('permission:list',        '权限列表',    '角色管理', 'GET /api/permissions',              CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('asset:list',             '设备列表',    '设备管理', 'GET /api/assets',                   CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('asset:read',             '设备详情',    '设备管理', 'GET /api/assets/{id}',              CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('asset:create',           '新增设备',    '设备管理', 'POST /api/assets',                  CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('asset:update',           '编辑设备',    '设备管理', 'PUT /api/assets/{id}',              CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('asset:delete',           '删除设备',    '设备管理', 'DELETE /api/assets/{id}',           CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('asset:manage-all',       '管理全部设备','设备管理', '可编辑/删除他人创建的设备（数据权限）', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('reservation:list',       '预约列表',    '预约管理', 'GET /api/reservations',             CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('reservation:read',       '预约详情',    '预约管理', 'GET /api/reservations/{id}',        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('reservation:create',     '提交预约',    '预约管理', 'POST /api/reservations',            CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('reservation:update',     '修改预约',    '预约管理', 'PUT /api/reservations/{id}',        CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('reservation:delete',     '删除预约',    '预约管理', 'DELETE /api/reservations/{id}',     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('reservation:approve',    '审批通过',    '预约管理', 'POST /api/reservations/{id}/approve', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('reservation:reject',     '审批驳回',    '预约管理', 'POST /api/reservations/{id}/reject', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('reservation:complete',   '完成预约',    '预约管理', 'POST /api/reservations/{id}/complete', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('reservation:cancel',     '取消预约',    '预约管理', 'POST /api/reservations/{id}/cancel', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('reservation:manage-all', '管理全部预约','预约管理', '可查看/取消他人预约单（数据权限）', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
('audit:list',             '审计日志',    '审计日志', 'GET /api/audit-logs',               CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- ---------------------------------------------------------------------
-- 3. 演示账号（用户名唯一校验；密码为 BCrypt 哈希）
--    admin/admin123、asset_admin/asset123、employee/employee123、
--    employee2/employee123、auditor/auditor123
-- ---------------------------------------------------------------------
INSERT INTO sys_user (username, email, password_hash, nickname, status, created_at, updated_at)
SELECT 'admin', 'admin@example.com', '$2b$10$Vq/qr/w2a28OvM2lwToeFOjHVHhh6gRTlKAyG8DXfae09Zu6FoKqG',
       '系统管理员', 'ENABLED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE username = 'admin');

INSERT INTO sys_user (username, email, password_hash, nickname, status, created_at, updated_at)
SELECT 'asset_admin', 'asset_admin@example.com', '$2b$10$.AxEZ1Ef7ZMKbcat5dvFb.9RdNXPKX1XMZbl2yQ5J6E2D4pJX5siq',
       '资产管理员-王老师', 'ENABLED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE username = 'asset_admin');

INSERT INTO sys_user (username, email, password_hash, nickname, status, created_at, updated_at)
SELECT 'employee', 'employee@example.com', '$2b$10$3gR5KjTdtf5xFmtpx9d9N.9/2EG3X7sfbfzox7JkbwxlNC3OrbHFm',
       '张小明的账号', 'ENABLED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE username = 'employee');

INSERT INTO sys_user (username, email, password_hash, nickname, status, created_at, updated_at)
SELECT 'employee2', 'employee2@example.com', '$2b$10$3gR5KjTdtf5xFmtpx9d9N.9/2EG3X7sfbfzox7JkbwxlNC3OrbHFm',
       '李小红', 'ENABLED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE username = 'employee2');

INSERT INTO sys_user (username, email, password_hash, nickname, status, created_at, updated_at)
SELECT 'auditor', 'auditor@example.com', '$2b$10$YIPotzV7bvpr.bsqspKZe.xc3Dh8RueJOhfmMQDKUlPpmZifxrYQi',
       '审计员-赵老师', 'ENABLED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE username = 'auditor');

-- ---------------------------------------------------------------------
-- 4. 用户-角色关系（一个用户可拥有多个角色）
-- ---------------------------------------------------------------------
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN sys_role r ON r.code = 'SUPER_ADMIN'
WHERE u.username = 'admin'
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id AND ur.role_id = r.id);

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN sys_role r ON r.code = 'ASSET_ADMIN'
WHERE u.username = 'asset_admin'
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id AND ur.role_id = r.id);

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN sys_role r ON r.code = 'EMPLOYEE'
WHERE u.username IN ('employee', 'employee2')
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id AND ur.role_id = r.id);

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.id, r.id FROM sys_user u JOIN sys_role r ON r.code = 'AUDITOR'
WHERE u.username = 'auditor'
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id AND ur.role_id = r.id);

-- ---------------------------------------------------------------------
-- 5. 角色-权限关系
-- ---------------------------------------------------------------------
-- 超级管理员：全部权限
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r CROSS JOIN sys_permission p
WHERE r.code = 'SUPER_ADMIN'
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 资产管理员：设备全部权限 + 预约审批 / 完成 + 查看全部
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r JOIN sys_permission p ON p.code IN (
    'asset:list', 'asset:read', 'asset:create', 'asset:update', 'asset:delete', 'asset:manage-all',
    'reservation:list', 'reservation:read', 'reservation:approve', 'reservation:reject',
    'reservation:complete', 'reservation:manage-all'
)
WHERE r.code = 'ASSET_ADMIN'
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 普通员工：只能管理自己的设备与预约单
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r JOIN sys_permission p ON p.code IN (
    'asset:list', 'asset:read', 'asset:create', 'asset:update', 'asset:delete',
    'reservation:list', 'reservation:read', 'reservation:create', 'reservation:update',
    'reservation:delete', 'reservation:cancel'
)
WHERE r.code = 'EMPLOYEE'
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 审计员：只读 + 查看全部
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r JOIN sys_permission p ON p.code IN (
    'asset:list', 'asset:read', 'reservation:list', 'reservation:read',
    'reservation:manage-all', 'audit:list'
)
WHERE r.code = 'AUDITOR'
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- ---------------------------------------------------------------------
-- 6. 业务演示数据：设备
-- ---------------------------------------------------------------------
INSERT INTO asset (code, name, category, status, description, owner_id, created_at, updated_at)
SELECT 'AST-001', '3D 打印机', '打印设备', 'AVAILABLE', '创客空间 3D 打印机，可预约使用', u.id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM sys_user u WHERE u.username = 'admin' AND NOT EXISTS (SELECT 1 FROM asset WHERE code = 'AST-001');

INSERT INTO asset (code, name, category, status, description, owner_id, created_at, updated_at)
SELECT 'AST-002', '激光投影仪', '显示设备', 'IN_USE', '可移动投影仪，已被预约使用中', u.id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM sys_user u WHERE u.username = 'asset_admin' AND NOT EXISTS (SELECT 1 FROM asset WHERE code = 'AST-002');

INSERT INTO asset (code, name, category, status, description, owner_id, created_at, updated_at)
SELECT 'AST-003', '会议室大屏', '显示设备', 'AVAILABLE', 'A301 会议室 86 寸大屏', u.id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM sys_user u WHERE u.username = 'asset_admin' AND NOT EXISTS (SELECT 1 FROM asset WHERE code = 'AST-003');

INSERT INTO asset (code, name, category, status, description, owner_id, created_at, updated_at)
SELECT 'AST-004', '服务器机柜', '机房设备', 'MAINTENANCE', '机房备用机柜，维护中', u.id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM sys_user u WHERE u.username = 'admin' AND NOT EXISTS (SELECT 1 FROM asset WHERE code = 'AST-004');

INSERT INTO asset (code, name, category, status, description, owner_id, created_at, updated_at)
SELECT 'AST-005', '录音笔', '录音设备', 'AVAILABLE', '采访用录音笔', u.id, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM sys_user u WHERE u.username = 'employee' AND NOT EXISTS (SELECT 1 FROM asset WHERE code = 'AST-005');

-- ---------------------------------------------------------------------
-- 7. 业务演示数据：预约单（覆盖待审批 / 已通过 / 已完成 / 已驳回）
-- ---------------------------------------------------------------------
INSERT INTO reservation (asset_id, applicant_id, purpose, start_time, end_time, status, approver_id, approve_remark, created_at, updated_at)
SELECT a.id, u.id, '创客课程打印模型', DATEADD('HOUR', 24, CURRENT_TIMESTAMP), DATEADD('HOUR', 27, CURRENT_TIMESTAMP),
       'PENDING', NULL, NULL, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM asset a, sys_user u
WHERE a.code = 'AST-001' AND u.username = 'employee'
  AND NOT EXISTS (SELECT 1 FROM reservation r WHERE r.asset_id = a.id AND r.purpose = '创客课程打印模型');

INSERT INTO reservation (asset_id, applicant_id, purpose, start_time, end_time, status, approver_id, approve_remark, created_at, updated_at)
SELECT a.id, u.id, '部门季度总结会', DATEADD('HOUR', -2, CURRENT_TIMESTAMP), DATEADD('HOUR', 4, CURRENT_TIMESTAMP),
       'APPROVED', ap.id, '同意使用，注意归还', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM asset a, sys_user u, sys_user ap
WHERE a.code = 'AST-002' AND u.username = 'employee2' AND ap.username = 'asset_admin'
  AND NOT EXISTS (SELECT 1 FROM reservation r WHERE r.asset_id = a.id AND r.purpose = '部门季度总结会');

INSERT INTO reservation (asset_id, applicant_id, purpose, start_time, end_time, status, approver_id, approve_remark, created_at, updated_at)
SELECT a.id, u.id, '上周项目评审', DATEADD('HOUR', -168, CURRENT_TIMESTAMP), DATEADD('HOUR', -166, CURRENT_TIMESTAMP),
       'COMPLETED', ap.id, '已完成', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM asset a, sys_user u, sys_user ap
WHERE a.code = 'AST-003' AND u.username = 'employee' AND ap.username = 'asset_admin'
  AND NOT EXISTS (SELECT 1 FROM reservation r WHERE r.asset_id = a.id AND r.purpose = '上周项目评审');

INSERT INTO reservation (asset_id, applicant_id, purpose, start_time, end_time, status, approver_id, approve_remark, created_at, updated_at)
SELECT a.id, u.id, '访谈录音（设备维护中）', DATEADD('HOUR', 48, CURRENT_TIMESTAMP), DATEADD('HOUR', 50, CURRENT_TIMESTAMP),
       'REJECTED', ap.id, '设备维护中，请改期', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
FROM asset a, sys_user u, sys_user ap
WHERE a.code = 'AST-004' AND u.username = 'employee2' AND ap.username = 'asset_admin'
  AND NOT EXISTS (SELECT 1 FROM reservation r WHERE r.asset_id = a.id AND r.purpose = '访谈录音（设备维护中）');

-- ---------------------------------------------------------------------
-- 8. 审计日志演示数据
-- ---------------------------------------------------------------------
INSERT INTO audit_log (user_id, username, action, target_type, target_id, detail, created_at)
SELECT NULL, 'system', 'system:init', 'SYSTEM', NULL, '初始化种子数据完成', CURRENT_TIMESTAMP
WHERE NOT EXISTS (SELECT 1 FROM audit_log WHERE action = 'system:init');

