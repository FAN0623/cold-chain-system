-- ============================================================
-- 多品类冷链运输系统 · 全量建表脚本（coldchain）
-- 生成时间：2026-10-12  （来源：SHOW CREATE TABLE 实时导出）
-- 共 29 张表：系统表 9 张 + 业务表 20 张
-- 注意：密码/邮箱等敏感配置在 application.yml，不在本脚本
-- ============================================================
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;
DROP DATABASE IF EXISTS `coldchain`;
CREATE DATABASE `coldchain` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `coldchain`;

CREATE TABLE `sys_dict_data` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `dict_type` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '所属类型',
  `dict_label` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '显示标签',
  `dict_value` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '存储值',
  `sort` int DEFAULT '0',
  `status` tinyint DEFAULT '1',
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_sys_dict_data_type` (`dict_type`)
) ENGINE=InnoDB AUTO_INCREMENT=120 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='字典数据项';

CREATE TABLE `sys_dict_type` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `dict_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '字典名称',
  `dict_type` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '字典类型编码',
  `status` tinyint DEFAULT '1',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_dict_type` (`dict_type`)
) ENGINE=InnoDB AUTO_INCREMENT=36 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='字典类型';

CREATE TABLE `sys_login_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `ip` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `user_agent` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `success` tinyint DEFAULT '1' COMMENT '1成功/0失败',
  `fail_reason` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `login_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_sys_login_log_time` (`login_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='登录日志';

CREATE TABLE `sys_menu` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `parent_id` bigint DEFAULT '0' COMMENT '父菜单ID',
  `menu_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '菜单名称',
  `path` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '前端路由路径',
  `component` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '前端组件路径',
  `menu_type` tinyint DEFAULT '2' COMMENT '1目录/2菜单/3按钮',
  `perms` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '权限标识',
  `icon` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '图标',
  `sort` int DEFAULT '0',
  `visible` tinyint DEFAULT '1' COMMENT '1显示/0隐藏',
  `status` tinyint DEFAULT '1' COMMENT '0停用/1启用',
  `category_code` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '归属品类，null为公共',
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_sys_menu_parent` (`parent_id`),
  KEY `idx_sys_menu_category` (`category_code`)
) ENGINE=InnoDB AUTO_INCREMENT=342 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统菜单';

CREATE TABLE `sys_notice` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `title` varchar(100) COLLATE utf8mb4_general_ci NOT NULL,
  `content` varchar(2000) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `notice_type` varchar(20) COLLATE utf8mb4_general_ci DEFAULT 'INFO',
  `receiver_id` bigint DEFAULT NULL COMMENT 'null为全员',
  `read_flag` tinyint DEFAULT '0' COMMENT '0未读/1已读',
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_sys_notice_receiver` (`receiver_id`,`read_flag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='站内通知';

CREATE TABLE `sys_operation_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `module` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '模块',
  `action` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '操作',
  `method` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `params` text COLLATE utf8mb4_general_ci,
  `ip` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `status` tinyint DEFAULT '1' COMMENT '1成功/0失败',
  `error_msg` varchar(1000) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `cost_ms` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_sys_operation_log_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='操作日志';

CREATE TABLE `sys_role` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `role_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '角色编码',
  `role_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '角色名称',
  `status` tinyint DEFAULT '1' COMMENT '状态',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_role_code` (`role_code`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统角色';

CREATE TABLE `sys_role_menu` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `role_id` bigint NOT NULL,
  `menu_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_sys_role_menu_role` (`role_id`),
  KEY `idx_sys_role_menu_menu` (`menu_id`)
) ENGINE=InnoDB AUTO_INCREMENT=661 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='角色-菜单关联';

CREATE TABLE `sys_user` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '登录名',
  `password` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'BCrypt 密码',
  `real_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '真实姓名',
  `phone` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '邮箱',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID（数据权限用）',
  `status` tinyint DEFAULT '1' COMMENT '状态：0停用/1启用',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0' COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sys_user_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统用户';

CREATE TABLE `sys_user_role` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `role_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_sys_user_role_user` (`user_id`),
  KEY `idx_sys_user_role_role` (`role_id`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户-角色关联';

CREATE TABLE `t_category` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类编码：transport/drug/food/...',
  `category_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类名称',
  `enabled` tinyint DEFAULT '1' COMMENT '启用：1/0',
  `default_min_temp` double DEFAULT NULL COMMENT '默认最低温度',
  `default_max_temp` double DEFAULT NULL COMMENT '默认最高温度',
  `warn_defaults` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '默认预警规则(JSON)',
  `front_route` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '前端路由根路径',
  `sort` int DEFAULT '0',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_t_category_code` (`category_code`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='品类配置';

CREATE TABLE `t_compliance_check` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类编码',
  `batch_id` bigint NOT NULL COMMENT '批次ID',
  `batch_no` varchar(40) COLLATE utf8mb4_general_ci NOT NULL COMMENT '批号冗余',
  `check_type` varchar(20) COLLATE utf8mb4_general_ci DEFAULT 'STORAGE' COMMENT 'STORAGE入库/OUT出库/TRANSPORT运输',
  `temp_pass` tinyint DEFAULT NULL COMMENT '温控自动判定: 1通过/0不通过',
  `items` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '检查项明细(JSON或文本)',
  `result` tinyint DEFAULT '0' COMMENT '0待确认/1合规/2不合规',
  `checker` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '检查人',
  `check_time` datetime DEFAULT NULL COMMENT '检查时间',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_check_batch` (`batch_id`,`check_type`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='药品合规检查单';

CREATE TABLE `t_device` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类编码',
  `device_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '设备编号',
  `device_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '设备名称',
  `device_type` varchar(30) COLLATE utf8mb4_general_ci DEFAULT 'REFRIGERATOR' COMMENT 'REFRIGERATOR冷藏/COLD_STORAGE冷库/VEHICLE车载',
  `min_temp` decimal(6,2) DEFAULT NULL COMMENT '设备温区下限，空则取品类默认',
  `max_temp` decimal(6,2) DEFAULT NULL COMMENT '设备温区上限',
  `location` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '部署位置',
  `vehicle_no` varchar(30) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '关联车辆号牌',
  `status` tinyint DEFAULT '1' COMMENT '1启用/0停用/2维修',
  `sim_enabled` tinyint DEFAULT '1' COMMENT '是否参与模拟采集',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_device_category` (`category_code`,`status`),
  KEY `idx_device_code` (`device_code`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='温控设备';

CREATE TABLE `t_device_maintenance` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `device_id` bigint NOT NULL,
  `device_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL,
  `maint_type` varchar(30) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'CALIBRATE校准/REPAIR维修/CLEAN清洁',
  `maint_date` date DEFAULT NULL,
  `content` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `handler_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `cost` decimal(10,2) DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_maint_device` (`device_id`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='设备维护记录';

CREATE TABLE `t_drug_batch` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类编码=drug',
  `batch_no` varchar(40) COLLATE utf8mb4_general_ci NOT NULL COMMENT '批号',
  `drug_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '药品名称',
  `specification` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '规格',
  `producer` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '生产厂家',
  `produce_date` date DEFAULT NULL COMMENT '生产日期',
  `expire_date` date DEFAULT NULL COMMENT '有效期至',
  `min_temp` decimal(6,2) DEFAULT NULL COMMENT '要求温区下限',
  `max_temp` decimal(6,2) DEFAULT NULL COMMENT '要求温区上限',
  `quantity` int DEFAULT '0' COMMENT '数量',
  `unit` varchar(20) COLLATE utf8mb4_general_ci DEFAULT '盒' COMMENT '单位',
  `storage_location` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '存放位置',
  `status` tinyint DEFAULT '0' COMMENT '0在库/1已发货/2已售罄/3已过期/4已销毁',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_batch_no` (`batch_no`),
  KEY `idx_batch_status` (`status`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='药品批次';

CREATE TABLE `t_food_batch` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类编码',
  `batch_no` varchar(40) COLLATE utf8mb4_general_ci NOT NULL COMMENT '批次号/溯源码',
  `food_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '食品名称',
  `specification` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `producer` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `origin_id` bigint DEFAULT NULL COMMENT '产地',
  `produce_date` date DEFAULT NULL,
  `expire_date` date DEFAULT NULL,
  `quantity` int DEFAULT '0',
  `unit` varchar(20) COLLATE utf8mb4_general_ci DEFAULT '箱',
  `status` tinyint DEFAULT '0' COMMENT '0待流通/1流通中/2已售罄/3已下架',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_food_batch` (`batch_no`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='食品批次';

CREATE TABLE `t_gps_point` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `order_id` bigint NOT NULL,
  `device_id` bigint DEFAULT NULL,
  `lng` decimal(10,6) DEFAULT NULL,
  `lat` decimal(10,6) DEFAULT NULL,
  `speed` decimal(5,2) DEFAULT NULL COMMENT 'km/h',
  `record_time` datetime NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_gps_order` (`order_id`,`record_time`)
) ENGINE=InnoDB AUTO_INCREMENT=8743 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='GPS轨迹点';

CREATE TABLE `t_logistics_node` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类编码',
  `node_code` varchar(40) COLLATE utf8mb4_general_ci NOT NULL COMMENT '节点编码',
  `node_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '节点名称',
  `node_type` varchar(30) COLLATE utf8mb4_general_ci DEFAULT 'TRANSIT' COMMENT 'ORIGIN产地/COLD_STORAGE冷库/TRANSIT中转/TERMINAL终端',
  `address` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `sort` int DEFAULT '0' COMMENT '链路顺序',
  `status` tinyint DEFAULT '1' COMMENT '1启用/0停用（断链检查）',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_node_code` (`node_code`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='物流节点';

CREATE TABLE `t_origin_base` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类编码=food',
  `origin_code` varchar(40) COLLATE utf8mb4_general_ci NOT NULL COMMENT '产地编码',
  `origin_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '产地名称',
  `province` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `city` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `address` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `contact` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '联系人',
  `status` tinyint DEFAULT '1' COMMENT '1启用/0停用',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_origin_code` (`origin_code`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='食品产地';

CREATE TABLE `t_retail_terminal` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类编码',
  `terminal_code` varchar(40) COLLATE utf8mb4_general_ci NOT NULL COMMENT '终端编码',
  `terminal_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '终端名称',
  `address` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `contact` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `audit_status` tinyint DEFAULT '0' COMMENT '0待接入/1已接入/2已驳回',
  `status` tinyint DEFAULT '0' COMMENT '0停用/1启用',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_terminal_code` (`terminal_code`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='零售终端';

CREATE TABLE `t_scan_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类编码',
  `batch_id` bigint DEFAULT NULL,
  `scan_code` varchar(40) COLLATE utf8mb4_general_ci NOT NULL COMMENT '被扫的溯源码',
  `ip` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `scan_time` datetime NOT NULL,
  `status` tinyint DEFAULT '1',
  PRIMARY KEY (`id`),
  KEY `idx_scan_code` (`scan_code`)
) ENGINE=InnoDB AUTO_INCREMENT=45 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='扫码溯源记录';

CREATE TABLE `t_temp_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `device_id` bigint NOT NULL,
  `device_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL,
  `biz_type` varchar(20) COLLATE utf8mb4_general_ci DEFAULT 'DEVICE' COMMENT 'DEVICE/ORDER/BATCH',
  `biz_id` bigint DEFAULT NULL,
  `temp_value` decimal(6,2) NOT NULL,
  `collect_time` datetime NOT NULL,
  `create_time` datetime DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_temp_device_time` (`device_id`,`collect_time`),
  KEY `idx_temp_category_time` (`category_code`,`collect_time`)
) ENGINE=InnoDB AUTO_INCREMENT=42463 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='温度采集记录';

CREATE TABLE `t_temperature_deviation` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类编码',
  `batch_id` bigint DEFAULT NULL COMMENT '关联批次',
  `device_id` bigint DEFAULT NULL COMMENT '关联设备',
  `happen_time` datetime DEFAULT NULL COMMENT '发生时间',
  `min_temp` decimal(6,2) DEFAULT NULL COMMENT '最低实测温度',
  `max_temp` decimal(6,2) DEFAULT NULL COMMENT '最高实测温度',
  `duration_min` int DEFAULT '0' COMMENT '持续时间(分钟)',
  `level` varchar(10) COLLATE utf8mb4_general_ci DEFAULT 'MINOR' COMMENT 'MINOR轻微/MAJOR严重/CRITICAL重大',
  `status` tinyint DEFAULT '0' COMMENT '0待评估/1已评估/2已关闭',
  `measure` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '纠正与预防措施',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_dev_batch` (`batch_id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='温度偏差';

CREATE TABLE `t_traceability_code` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类编码',
  `batch_id` bigint NOT NULL COMMENT '批次ID',
  `batch_no` varchar(40) COLLATE utf8mb4_general_ci NOT NULL COMMENT '批号冗余',
  `code` varchar(40) COLLATE utf8mb4_general_ci NOT NULL COMMENT '追溯码',
  `status` tinyint DEFAULT '0' COMMENT '0未激活/1流通中/2已核销/3异常',
  `scan_count` int DEFAULT '0' COMMENT '扫码次数',
  `last_scan_time` datetime DEFAULT NULL,
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_trace_code` (`code`),
  KEY `idx_trace_batch` (`batch_id`)
) ENGINE=InnoDB AUTO_INCREMENT=35 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='电子追溯码';

CREATE TABLE `t_transport_order` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `order_no` varchar(40) COLLATE utf8mb4_general_ci NOT NULL COMMENT '运单号',
  `goods_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `goods_qty` int DEFAULT NULL,
  `min_temp` decimal(6,2) DEFAULT NULL COMMENT '要求温区下限',
  `max_temp` decimal(6,2) DEFAULT NULL COMMENT '要求温区上限',
  `source` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `destination` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `driver_id` bigint DEFAULT NULL,
  `driver_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `vehicle_no` varchar(30) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `device_id` bigint DEFAULT NULL,
  `plan_start` datetime DEFAULT NULL,
  `plan_end` datetime DEFAULT NULL,
  `actual_start` datetime DEFAULT NULL,
  `actual_end` datetime DEFAULT NULL,
  `status` tinyint DEFAULT '0' COMMENT '0待调度/1待发运/2运输中/3已完成/4异常',
  `temp_ok` tinyint DEFAULT '1' COMMENT '全程温度是否达标',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  `source_lng` decimal(10,6) DEFAULT NULL COMMENT '坐标',
  `source_lat` decimal(10,6) DEFAULT NULL COMMENT '坐标',
  `dest_lng` decimal(10,6) DEFAULT NULL COMMENT '坐标',
  `dest_lat` decimal(10,6) DEFAULT NULL COMMENT '坐标',
  PRIMARY KEY (`id`),
  KEY `idx_order_category` (`category_code`,`status`),
  KEY `idx_order_driver` (`driver_id`,`status`),
  KEY `idx_order_no` (`order_no`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='运输订单';

CREATE TABLE `t_validation_report` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '品类编码',
  `report_no` varchar(40) COLLATE utf8mb4_general_ci NOT NULL COMMENT '报告编号',
  `report_type` varchar(20) COLLATE utf8mb4_general_ci DEFAULT 'TEMPERATURE' COMMENT 'TEMPERATURE温度/DEVICE设备/TRANSPORT运输验证',
  `device_id` bigint DEFAULT NULL COMMENT '关联设备',
  `batch_id` bigint DEFAULT NULL COMMENT '关联批次',
  `scope_desc` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '验证范围',
  `content` text COLLATE utf8mb4_general_ci COMMENT '验证内容与数据',
  `conclusion` varchar(20) COLLATE utf8mb4_general_ci DEFAULT 'PENDING',
  `audit_status` tinyint DEFAULT '0' COMMENT '0待审批/1已批准/2已驳回',
  `approver` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审批人',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_report_no` (`report_no`),
  KEY `idx_val_device` (`device_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='冷链验证报告';

CREATE TABLE `t_warning_handle_log` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `warning_id` bigint NOT NULL,
  `handler_id` bigint DEFAULT NULL,
  `handler_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `action` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'CLOSE关闭/MARK_FALSE误报/ESCALATE升级',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_handle_warning` (`warning_id`)
) ENGINE=InnoDB AUTO_INCREMENT=468 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='预警处置日志';

CREATE TABLE `t_warning_record` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `device_id` bigint NOT NULL,
  `device_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL,
  `rule_id` bigint DEFAULT NULL,
  `temp_value` decimal(6,2) NOT NULL,
  `start_time` datetime NOT NULL,
  `end_time` datetime DEFAULT NULL,
  `duration_sec` int DEFAULT '0',
  `level` varchar(10) COLLATE utf8mb4_general_ci DEFAULT 'HIGH',
  `status` tinyint DEFAULT '0' COMMENT '0待处置/1处置中/2已关闭/3误报',
  `email_sent` tinyint DEFAULT '0' COMMENT '是否已发送超温邮件提醒(0否/1是)',
  `email_sent_time` datetime DEFAULT NULL COMMENT '邮件发送时间',
  `handle_by` bigint DEFAULT NULL,
  `handle_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `handle_time` datetime DEFAULT NULL,
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  `create_by` bigint DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_warn_category_status` (`category_code`,`status`),
  KEY `idx_warn_device` (`device_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=475 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='超温预警记录';

CREATE TABLE `t_warning_rule` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `category_code` varchar(20) COLLATE utf8mb4_general_ci NOT NULL,
  `device_id` bigint DEFAULT NULL COMMENT 'null为品类全局',
  `rule_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL,
  `min_temp` decimal(6,2) DEFAULT NULL,
  `max_temp` decimal(6,2) DEFAULT NULL,
  `duration_sec` int DEFAULT '300' COMMENT '持续超温阈值(秒)',
  `level` varchar(10) COLLATE utf8mb4_general_ci DEFAULT 'HIGH' COMMENT 'LOW/MEDIUM/HIGH/CRITICAL',
  `status` tinyint DEFAULT '1',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL,
  `create_by` bigint DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` bigint DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `deleted` tinyint DEFAULT '0',
  PRIMARY KEY (`id`),
  KEY `idx_rule_category` (`category_code`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='预警规则';

SET FOREIGN_KEY_CHECKS = 1;
-- -------------------- 表清单（29 张） --------------------
--  1. sys_dict_data
--  2. sys_dict_type
--  3. sys_login_log
--  4. sys_menu
--  5. sys_notice
--  6. sys_operation_log
--  7. sys_role
--  8. sys_role_menu
--  9. sys_user
-- 10. sys_user_role
-- 11. t_category
-- 12. t_compliance_check
-- 13. t_device
-- 14. t_device_maintenance
-- 15. t_drug_batch
-- 16. t_food_batch
-- 17. t_gps_point
-- 18. t_logistics_node
-- 19. t_origin_base
-- 20. t_retail_terminal
-- 21. t_scan_record
-- 22. t_temp_record
-- 23. t_temperature_deviation
-- 24. t_traceability_code
-- 25. t_transport_order
-- 26. t_validation_report
-- 27. t_warning_handle_log
-- 28. t_warning_record
-- 29. t_warning_rule
