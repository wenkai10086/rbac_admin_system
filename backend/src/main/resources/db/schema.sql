-- =====================================================================
-- RBAC 权限管理后台系统 建表脚本（H2 2.x / MySQL 兼容写法）
-- 应用启动时由 spring.sql.init 自动执行，重复执行安全（IF NOT EXISTS）
-- =====================================================================

-- 1. 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL,
    email         VARCHAR(100) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    nickname      VARCHAR(50),
    status        VARCHAR(20)  NOT NULL DEFAULT 'ENABLED',
    created_at    TIMESTAMP    NOT NULL,
    updated_at    TIMESTAMP    NOT NULL,
    CONSTRAINT uk_sys_user_username UNIQUE (username),
    CONSTRAINT uk_sys_user_email UNIQUE (email)
);

-- 2. 角色表
CREATE TABLE IF NOT EXISTS sys_role (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(50)  NOT NULL,
    name        VARCHAR(50)  NOT NULL,
    description VARCHAR(200),
    created_at  TIMESTAMP    NOT NULL,
    updated_at  TIMESTAMP    NOT NULL,
    CONSTRAINT uk_sys_role_code UNIQUE (code)
);

-- 3. 权限表（权限粒度到接口 / 操作）
CREATE TABLE IF NOT EXISTS sys_permission (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(80) NOT NULL,
    name        VARCHAR(80) NOT NULL,
    group_name  VARCHAR(50) NOT NULL,
    description VARCHAR(200),
    created_at  TIMESTAMP   NOT NULL,
    updated_at  TIMESTAMP   NOT NULL,
    CONSTRAINT uk_sys_permission_code UNIQUE (code)
);

-- 4. 用户-角色关联表（支持一个用户多个角色）
CREATE TABLE IF NOT EXISTS sys_user_role (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role (id)
);

-- 5. 角色-权限关联表
CREATE TABLE IF NOT EXISTS sys_role_permission (
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role (id),
    CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES sys_permission (id)
);

-- 6. JWT 黑名单（退出登录后使旧 Token 立即失效）
CREATE TABLE IF NOT EXISTS sys_token_blacklist (
    jti        VARCHAR(64) PRIMARY KEY,
    user_id    BIGINT      NOT NULL,
    expires_at TIMESTAMP   NOT NULL,
    created_at TIMESTAMP   NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_token_blacklist_expires ON sys_token_blacklist (expires_at);

-- 7. 业务表：设备
CREATE TABLE IF NOT EXISTS asset (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(50)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    category    VARCHAR(50)  NOT NULL,
    status      VARCHAR(20)  NOT NULL,
    description VARCHAR(300),
    owner_id    BIGINT       NOT NULL,
    created_at  TIMESTAMP    NOT NULL,
    updated_at  TIMESTAMP    NOT NULL,
    CONSTRAINT uk_asset_code UNIQUE (code),
    CONSTRAINT fk_asset_owner FOREIGN KEY (owner_id) REFERENCES sys_user (id)
);
CREATE INDEX IF NOT EXISTS idx_asset_status ON asset (status);
CREATE INDEX IF NOT EXISTS idx_asset_owner ON asset (owner_id);

-- 8. 业务表：预约单（与设备、用户均为多对一关系）
CREATE TABLE IF NOT EXISTS reservation (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    asset_id       BIGINT       NOT NULL,
    applicant_id   BIGINT       NOT NULL,
    purpose        VARCHAR(300) NOT NULL,
    start_time     TIMESTAMP    NOT NULL,
    end_time       TIMESTAMP    NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    approver_id    BIGINT,
    approve_remark VARCHAR(300),
    created_at     TIMESTAMP    NOT NULL,
    updated_at     TIMESTAMP    NOT NULL,
    CONSTRAINT fk_reservation_asset FOREIGN KEY (asset_id) REFERENCES asset (id),
    CONSTRAINT fk_reservation_applicant FOREIGN KEY (applicant_id) REFERENCES sys_user (id),
    CONSTRAINT fk_reservation_approver FOREIGN KEY (approver_id) REFERENCES sys_user (id)
);
CREATE INDEX IF NOT EXISTS idx_reservation_status ON reservation (status);
CREATE INDEX IF NOT EXISTS idx_reservation_applicant ON reservation (applicant_id);
CREATE INDEX IF NOT EXISTS idx_reservation_asset ON reservation (asset_id);

-- 9. 审计日志
CREATE TABLE IF NOT EXISTS audit_log (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT,
    username    VARCHAR(50),
    action      VARCHAR(50) NOT NULL,
    target_type VARCHAR(50),
    target_id   BIGINT,
    detail      VARCHAR(500),
    created_at  TIMESTAMP   NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_audit_log_action ON audit_log (action);

