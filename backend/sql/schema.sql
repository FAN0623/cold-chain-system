-- ============================================================
-- 多品类冷链运输系统 - 数据库初始化脚本（M0）
-- MySQL 8.0+ | utf8mb4
-- 执行方式：mysql -uroot -p < schema.sql（或 scripts/init-db.py）
-- ============================================================

CREATE DATABASE IF NOT EXISTS coldchain DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE coldchain;

-- ------------------------------------------------------------
-- 1. 系统用户
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL COMMENT '登录名',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码',
    real_name   VARCHAR(50)  DEFAULT '' COMMENT '真实姓名',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    email       VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    dept_id     BIGINT       DEFAULT NULL COMMENT '部门ID（数据权限用）',
    status      TINYINT      DEFAULT 1 COMMENT '状态：0停用/1启用',
    remark      VARCHAR(255) DEFAULT NULL,
    create_by   BIGINT       DEFAULT NULL,
    create_time DATETIME     DEFAULT NULL,
    update_by   BIGINT       DEFAULT NULL,
    update_time DATETIME     DEFAULT NULL,
    deleted     TINYINT      DEFAULT 0 COMMENT '逻辑删除',
    UNIQUE KEY uk_sys_user_username (username)
) ENGINE = InnoDB COMMENT ='系统用户';

-- ------------------------------------------------------------
-- 2. 系统角色
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_code   VARCHAR(50) NOT NULL COMMENT '角色编码',
    role_name   VARCHAR(50) NOT NULL COMMENT '角色名称',
    status      TINYINT     DEFAULT 1 COMMENT '状态',
    remark      VARCHAR(255) DEFAULT NULL,
    create_by   BIGINT      DEFAULT NULL,
    create_time DATETIME    DEFAULT NULL,
    update_by   BIGINT      DEFAULT NULL,
    update_time DATETIME    DEFAULT NULL,
    deleted     TINYINT     DEFAULT 0,
    UNIQUE KEY uk_sys_role_code (role_code)
) ENGINE = InnoDB COMMENT ='系统角色';

-- ------------------------------------------------------------
-- 3. 用户-角色关联
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user_role (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    KEY idx_sys_user_role_user (user_id),
    KEY idx_sys_user_role_role (role_id)
) ENGINE = InnoDB COMMENT ='用户-角色关联';

-- ------------------------------------------------------------
-- 4. 系统菜单（目录/菜单/按钮，含品类与前端路由）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_menu (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    parent_id     BIGINT      DEFAULT 0 COMMENT '父菜单ID',
    menu_name     VARCHAR(50) NOT NULL COMMENT '菜单名称',
    path          VARCHAR(100) DEFAULT NULL COMMENT '前端路由路径',
    component     VARCHAR(100) DEFAULT NULL COMMENT '前端组件路径',
    menu_type     TINYINT     DEFAULT 2 COMMENT '1目录/2菜单/3按钮',
    perms         VARCHAR(100) DEFAULT NULL COMMENT '权限标识',
    icon          VARCHAR(50)  DEFAULT NULL COMMENT '图标',
    sort          INT         DEFAULT 0,
    visible       TINYINT     DEFAULT 1 COMMENT '1显示/0隐藏',
    status        TINYINT     DEFAULT 1 COMMENT '0停用/1启用',
    category_code VARCHAR(50) DEFAULT NULL COMMENT '归属品类，null为公共',
    create_by     BIGINT      DEFAULT NULL,
    create_time   DATETIME    DEFAULT NULL,
    update_by     BIGINT      DEFAULT NULL,
    update_time   DATETIME    DEFAULT NULL,
    deleted       TINYINT     DEFAULT 0,
    KEY idx_sys_menu_parent (parent_id),
    KEY idx_sys_menu_category (category_code)
) ENGINE = InnoDB COMMENT ='系统菜单';

-- ------------------------------------------------------------
-- 5. 角色-菜单关联
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_role_menu (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id BIGINT NOT NULL,
    menu_id BIGINT NOT NULL,
    KEY idx_sys_role_menu_role (role_id),
    KEY idx_sys_role_menu_menu (menu_id)
) ENGINE = InnoDB COMMENT ='角色-菜单关联';

-- ------------------------------------------------------------
-- 6. 字典类型
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_dict_type (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    dict_name   VARCHAR(100) NOT NULL COMMENT '字典名称',
    dict_type   VARCHAR(100) NOT NULL COMMENT '字典类型编码',
    status      TINYINT      DEFAULT 1,
    remark      VARCHAR(255) DEFAULT NULL,
    create_by   BIGINT       DEFAULT NULL,
    create_time DATETIME     DEFAULT NULL,
    update_by   BIGINT       DEFAULT NULL,
    update_time DATETIME     DEFAULT NULL,
    deleted     TINYINT      DEFAULT 0,
    UNIQUE KEY uk_sys_dict_type (dict_type)
) ENGINE = InnoDB COMMENT ='字典类型';

-- ------------------------------------------------------------
-- 7. 字典数据项
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_dict_data (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    dict_type   VARCHAR(100) NOT NULL COMMENT '所属类型',
    dict_label  VARCHAR(100) NOT NULL COMMENT '显示标签',
    dict_value  VARCHAR(100) NOT NULL COMMENT '存储值',
    sort        INT          DEFAULT 0,
    status      TINYINT      DEFAULT 1,
    create_by   BIGINT       DEFAULT NULL,
    create_time DATETIME     DEFAULT NULL,
    update_by   BIGINT       DEFAULT NULL,
    update_time DATETIME     DEFAULT NULL,
    deleted     TINYINT      DEFAULT 0,
    KEY idx_sys_dict_data_type (dict_type)
) ENGINE = InnoDB COMMENT ='字典数据项';

-- ------------------------------------------------------------
-- 8. 品类配置（扩容核心）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_category (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_code    VARCHAR(50) NOT NULL COMMENT '品类编码：transport/drug/food/...',
    category_name    VARCHAR(50) NOT NULL COMMENT '品类名称',
    enabled          TINYINT     DEFAULT 1 COMMENT '启用：1/0',
    default_min_temp DOUBLE      DEFAULT NULL COMMENT '默认最低温度',
    default_max_temp DOUBLE      DEFAULT NULL COMMENT '默认最高温度',
    warn_defaults    VARCHAR(500) DEFAULT NULL COMMENT '默认预警规则(JSON)',
    front_route      VARCHAR(100) DEFAULT NULL COMMENT '前端路由根路径',
    sort             INT         DEFAULT 0,
    remark           VARCHAR(255) DEFAULT NULL,
    create_by        BIGINT      DEFAULT NULL,
    create_time      DATETIME    DEFAULT NULL,
    update_by        BIGINT      DEFAULT NULL,
    update_time      DATETIME    DEFAULT NULL,
    deleted          TINYINT     DEFAULT 0,
    UNIQUE KEY uk_t_category_code (category_code)
) ENGINE = InnoDB COMMENT ='品类配置';

-- ------------------------------------------------------------
-- 9. 操作日志（M1 启用功能，先建表）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_operation_log (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  DEFAULT NULL,
    module      VARCHAR(50)  DEFAULT NULL COMMENT '模块',
    action      VARCHAR(100) DEFAULT NULL COMMENT '操作',
    method      VARCHAR(200) DEFAULT NULL,
    params      TEXT         DEFAULT NULL,
    ip          VARCHAR(50)  DEFAULT NULL,
    status      TINYINT      DEFAULT 1 COMMENT '1成功/0失败',
    error_msg   VARCHAR(1000) DEFAULT NULL,
    cost_ms     BIGINT       DEFAULT NULL,
    create_time DATETIME     DEFAULT NULL,
    KEY idx_sys_operation_log_time (create_time)
) ENGINE = InnoDB COMMENT ='操作日志';

-- ------------------------------------------------------------
-- 10. 登录日志
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_login_log (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  DEFAULT NULL,
    ip          VARCHAR(50)  DEFAULT NULL,
    user_agent  VARCHAR(255) DEFAULT NULL,
    success     TINYINT      DEFAULT 1 COMMENT '1成功/0失败',
    fail_reason VARCHAR(255) DEFAULT NULL,
    login_time  DATETIME     DEFAULT NULL,
    KEY idx_sys_login_log_time (login_time)
) ENGINE = InnoDB COMMENT ='登录日志';

-- ------------------------------------------------------------
-- 11. 站内通知
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_notice (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    title        VARCHAR(100) NOT NULL,
    content      VARCHAR(2000) DEFAULT NULL,
    notice_type  VARCHAR(20)  DEFAULT 'INFO',
    receiver_id  BIGINT       DEFAULT NULL COMMENT 'null为全员',
    read_flag    TINYINT      DEFAULT 0 COMMENT '0未读/1已读',
    create_by    BIGINT       DEFAULT NULL,
    create_time  DATETIME     DEFAULT NULL,
    update_by    BIGINT       DEFAULT NULL,
    update_time  DATETIME     DEFAULT NULL,
    deleted      TINYINT      DEFAULT 0,
    KEY idx_sys_notice_receiver (receiver_id, read_flag)
) ENGINE = InnoDB COMMENT ='站内通知';


-- ============================================================
-- M1 公共底座表（设备/采集/预警/运单/轨迹/报表）
-- ============================================================
-- 12. 温控设备
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_device (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_code VARCHAR(20)  NOT NULL COMMENT '品类编码',
    device_code  VARCHAR(50)   NOT NULL COMMENT '设备编号',
    device_name  VARCHAR(100)  NOT NULL COMMENT '设备名称',
    device_type  VARCHAR(30)   DEFAULT 'REFRIGERATOR' COMMENT 'REFRIGERATOR冷藏/COLD_STORAGE冷库/VEHICLE车载',
    min_temp     DECIMAL(6, 2) DEFAULT NULL COMMENT '设备温区下限，空则取品类默认',
    max_temp     DECIMAL(6, 2) DEFAULT NULL COMMENT '设备温区上限',
    location     VARCHAR(100)  DEFAULT NULL COMMENT '部署位置',
    vehicle_no   VARCHAR(30)   DEFAULT NULL COMMENT '关联车辆号牌',
    status       TINYINT       DEFAULT 1 COMMENT '1启用/0停用/2维修',
    sim_enabled  TINYINT       DEFAULT 1 COMMENT '是否参与模拟采集',
    remark       VARCHAR(255)  DEFAULT NULL,
    create_by    BIGINT        DEFAULT NULL,
    create_time  DATETIME      DEFAULT NULL,
    update_by    BIGINT        DEFAULT NULL,
    update_time  DATETIME      DEFAULT NULL,
    deleted      TINYINT       DEFAULT 0,
    KEY idx_device_category (category_code, status),
    KEY idx_device_code (device_code)
) ENGINE = InnoDB COMMENT ='温控设备';

-- ------------------------------------------------------------
-- 13. 温度记录（大表，按月归档）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_temp_record (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_code VARCHAR(20)  NOT NULL,
    device_id    BIGINT        NOT NULL,
    device_code  VARCHAR(50)   NOT NULL,
    biz_type     VARCHAR(20)   DEFAULT 'DEVICE' COMMENT 'DEVICE/ORDER/BATCH',
    biz_id       BIGINT        DEFAULT NULL,
    temp_value   DECIMAL(6, 2) NOT NULL,
    collect_time DATETIME      NOT NULL,
    create_time  DATETIME      DEFAULT NULL,
    KEY idx_temp_device_time (device_id, collect_time),
    KEY idx_temp_category_time (category_code, collect_time)
) ENGINE = InnoDB COMMENT ='温度采集记录';

-- ------------------------------------------------------------
-- 14. 预警规则（null=品类默认规则，设备级可覆盖）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_warning_rule (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_code VARCHAR(20)  NOT NULL,
    device_id    BIGINT        DEFAULT NULL COMMENT 'null为品类全局',
    rule_name    VARCHAR(100)  NOT NULL,
    min_temp     DECIMAL(6, 2) DEFAULT NULL,
    max_temp     DECIMAL(6, 2) DEFAULT NULL,
    duration_sec INT           DEFAULT 300 COMMENT '持续超温阈值(秒)',
    level        VARCHAR(10)   DEFAULT 'HIGH' COMMENT 'LOW/MEDIUM/HIGH/CRITICAL',
    status       TINYINT       DEFAULT 1,
    remark       VARCHAR(255)  DEFAULT NULL,
    create_by    BIGINT        DEFAULT NULL,
    create_time  DATETIME      DEFAULT NULL,
    update_by    BIGINT        DEFAULT NULL,
    update_time  DATETIME      DEFAULT NULL,
    deleted      TINYINT       DEFAULT 0,
    KEY idx_rule_category (category_code, status)
) ENGINE = InnoDB COMMENT ='预警规则';

-- ------------------------------------------------------------
-- 15. 预警记录
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_warning_record (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_code VARCHAR(20)  NOT NULL,
    device_id    BIGINT        NOT NULL,
    device_code  VARCHAR(50)   NOT NULL,
    rule_id      BIGINT        DEFAULT NULL,
    temp_value   DECIMAL(6, 2) NOT NULL,
    start_time   DATETIME      NOT NULL,
    end_time     DATETIME      DEFAULT NULL,
    duration_sec INT           DEFAULT 0,
    level        VARCHAR(10)   DEFAULT 'HIGH',
    status       TINYINT       DEFAULT 0 COMMENT '0待处置/1处置中/2已关闭/3误报',
    email_sent   TINYINT       DEFAULT 0 COMMENT '是否已发送超温邮件提醒(0否/1是)',
    email_sent_time DATETIME    DEFAULT NULL COMMENT '邮件发送时间',
    handle_by    BIGINT        DEFAULT NULL,
    handle_name  VARCHAR(50)   DEFAULT NULL,
    handle_time  DATETIME      DEFAULT NULL,
    remark       VARCHAR(500)  DEFAULT NULL,
    create_time  DATETIME      DEFAULT NULL,
    update_time  DATETIME      DEFAULT NULL,
    deleted      TINYINT       DEFAULT 0,
    KEY idx_warn_category_status (category_code, status),
    KEY idx_warn_device (device_id, status)
) ENGINE = InnoDB COMMENT ='超温预警记录';

-- ------------------------------------------------------------
-- 16. 预警处置日志
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_warning_handle_log (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    warning_id   BIGINT        NOT NULL,
    handler_id   BIGINT        DEFAULT NULL,
    handler_name VARCHAR(50)   DEFAULT NULL,
    action       VARCHAR(20)   DEFAULT NULL COMMENT 'CLOSE关闭/MARK_FALSE误报/ESCALATE升级',
    remark       VARCHAR(500)  DEFAULT NULL,
    create_time  DATETIME      DEFAULT NULL,
    KEY idx_handle_warning (warning_id)
) ENGINE = InnoDB COMMENT ='预警处置日志';

-- ------------------------------------------------------------
-- 17. 运输订单
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_transport_order (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_code VARCHAR(20)  NOT NULL,
    order_no     VARCHAR(40)   NOT NULL COMMENT '运单号',
    goods_name   VARCHAR(100)  DEFAULT NULL,
    goods_qty    INT           DEFAULT NULL,
    source       VARCHAR(100)  DEFAULT NULL,
    destination  VARCHAR(100)  DEFAULT NULL,
    driver_id    BIGINT        DEFAULT NULL,
    driver_name  VARCHAR(50)   DEFAULT NULL,
    vehicle_no   VARCHAR(30)   DEFAULT NULL,
    device_id    BIGINT        DEFAULT NULL,
    plan_start   DATETIME      DEFAULT NULL,
    plan_end     DATETIME      DEFAULT NULL,
    actual_start DATETIME      DEFAULT NULL,
    actual_end   DATETIME      DEFAULT NULL,
    status       TINYINT       DEFAULT 0 COMMENT '0待调度/1待发运/2运输中/3已完成/4异常',
    temp_ok      TINYINT       DEFAULT 1 COMMENT '全程温度是否达标',
    remark       VARCHAR(500)  DEFAULT NULL,
    create_by    BIGINT        DEFAULT NULL,
    create_time  DATETIME      DEFAULT NULL,
    update_by    BIGINT        DEFAULT NULL,
    update_time  DATETIME      DEFAULT NULL,
    deleted      TINYINT       DEFAULT 0,
    KEY idx_order_category (category_code, status),
    KEY idx_order_driver (driver_id, status),
    KEY idx_order_no (order_no)
) ENGINE = InnoDB COMMENT ='运输订单';

-- ------------------------------------------------------------
-- 18. GPS 轨迹点
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_gps_point (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id     BIGINT        NOT NULL,
    device_id    BIGINT        DEFAULT NULL,
    lng          DECIMAL(10, 6) DEFAULT NULL,
    lat          DECIMAL(10, 6) DEFAULT NULL,
    speed        DECIMAL(5, 2) DEFAULT NULL COMMENT 'km/h',
    record_time  DATETIME      NOT NULL,
    create_time  DATETIME      DEFAULT NULL,
    KEY idx_gps_order (order_id, record_time)
) ENGINE = InnoDB COMMENT ='GPS轨迹点';

-- ------------------------------------------------------------
-- 19. 设备维护记录
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_device_maintenance (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_code VARCHAR(20)  NOT NULL,
    device_id    BIGINT        NOT NULL,
    device_code  VARCHAR(50)   NOT NULL,
    maint_type   VARCHAR(30)   DEFAULT NULL COMMENT 'CALIBRATE校准/REPAIR维修/CLEAN清洁',
    maint_date   DATE          DEFAULT NULL,
    content      VARCHAR(500)  DEFAULT NULL,
    handler_name VARCHAR(50)   DEFAULT NULL,
    cost         DECIMAL(10, 2) DEFAULT NULL,
    create_time  DATETIME      DEFAULT NULL,
    KEY idx_maint_device (device_id)
) ENGINE = InnoDB COMMENT ='设备维护记录';
