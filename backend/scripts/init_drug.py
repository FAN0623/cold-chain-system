# -*- coding: utf-8 -*-
"""M2 药品合规域建表 + 种子数据（幂等）"""
import pymysql

c = pymysql.connect(host='localhost', user='root', password='123456', database='coldchain', charset='utf8mb4')
cur = c.cursor()

TABLES = [
    # 1. 药品批次
    """
    CREATE TABLE IF NOT EXISTS t_drug_batch (
        id            BIGINT AUTO_INCREMENT PRIMARY KEY,
        category_code VARCHAR(20)  NOT NULL COMMENT '品类编码=drug',
        batch_no      VARCHAR(40)  NOT NULL COMMENT '批号',
        drug_name     VARCHAR(100) NOT NULL COMMENT '药品名称',
        specification VARCHAR(50)  DEFAULT NULL COMMENT '规格',
        producer      VARCHAR(100) DEFAULT NULL COMMENT '生产厂家',
        produce_date  DATE         DEFAULT NULL COMMENT '生产日期',
        expire_date   DATE         DEFAULT NULL COMMENT '有效期至',
        min_temp      DECIMAL(6,2) DEFAULT NULL COMMENT '要求温区下限',
        max_temp      DECIMAL(6,2) DEFAULT NULL COMMENT '要求温区上限',
        quantity      INT          DEFAULT 0 COMMENT '数量',
        unit          VARCHAR(20)  DEFAULT '盒' COMMENT '单位',
        storage_location VARCHAR(100) DEFAULT NULL COMMENT '存放位置',
        status        TINYINT      DEFAULT 0 COMMENT '0在库/1已发货/2已售罄/3已过期/4已销毁',
        remark        VARCHAR(255) DEFAULT NULL,
        create_by     BIGINT       DEFAULT NULL,
        create_time   DATETIME     DEFAULT NULL,
        update_by     BIGINT       DEFAULT NULL,
        update_time   DATETIME     DEFAULT NULL,
        deleted       TINYINT      DEFAULT 0,
        UNIQUE KEY uk_batch_no (batch_no),
        KEY idx_batch_status (status)
    ) ENGINE=InnoDB COMMENT='药品批次'
    """,
    # 2. 电子追溯码
    """
    CREATE TABLE IF NOT EXISTS t_traceability_code (
        id            BIGINT AUTO_INCREMENT PRIMARY KEY,
        category_code VARCHAR(20) NOT NULL COMMENT '品类编码',
        batch_id      BIGINT       NOT NULL COMMENT '批次ID',
        batch_no      VARCHAR(40)  NOT NULL COMMENT '批号冗余',
        code          VARCHAR(40)  NOT NULL COMMENT '追溯码',
        status        TINYINT      DEFAULT 0 COMMENT '0未激活/1流通中/2已核销/3异常',
        scan_count    INT          DEFAULT 0 COMMENT '扫码次数',
        last_scan_time DATETIME    DEFAULT NULL,
        remark        VARCHAR(255) DEFAULT NULL,
        create_by     BIGINT       DEFAULT NULL,
        create_time   DATETIME     DEFAULT NULL,
        update_by     BIGINT       DEFAULT NULL,
        update_time   DATETIME     DEFAULT NULL,
        deleted       TINYINT      DEFAULT 0,
        UNIQUE KEY uk_trace_code (code),
        KEY idx_trace_batch (batch_id)
    ) ENGINE=InnoDB COMMENT='电子追溯码'
    """,
    # 3. 合规检查单
    """
    CREATE TABLE IF NOT EXISTS t_compliance_check (
        id            BIGINT AUTO_INCREMENT PRIMARY KEY,
        category_code VARCHAR(20) NOT NULL COMMENT '品类编码',
        batch_id      BIGINT       NOT NULL COMMENT '批次ID',
        batch_no      VARCHAR(40)  NOT NULL COMMENT '批号冗余',
        check_type    VARCHAR(20)  DEFAULT 'STORAGE' COMMENT 'STORAGE入库/OUT出库/TRANSPORT运输',
        temp_pass     TINYINT      DEFAULT NULL COMMENT '温控自动判定: 1通过/0不通过',
        items         VARCHAR(500) DEFAULT NULL COMMENT '检查项明细(JSON或文本)',
        result        TINYINT      DEFAULT 0 COMMENT '0待确认/1合规/2不合规',
        checker       VARCHAR(50)  DEFAULT NULL COMMENT '检查人',
        check_time    DATETIME     DEFAULT NULL COMMENT '检查时间',
        remark        VARCHAR(255) DEFAULT NULL,
        create_by     BIGINT       DEFAULT NULL,
        create_time   DATETIME     DEFAULT NULL,
        update_by     BIGINT       DEFAULT NULL,
        update_time   DATETIME     DEFAULT NULL,
        deleted       TINYINT      DEFAULT 0,
        KEY idx_check_batch (batch_id, check_type)
    ) ENGINE=InnoDB COMMENT='药品合规检查单'
    """,
    # 4. 冷链验证报告
    """
    CREATE TABLE IF NOT EXISTS t_validation_report (
        id            BIGINT AUTO_INCREMENT PRIMARY KEY,
        category_code VARCHAR(20) NOT NULL COMMENT '品类编码',
        report_no     VARCHAR(40) NOT NULL COMMENT '报告编号',
        report_type   VARCHAR(20) DEFAULT 'TEMPERATURE' COMMENT 'TEMPERATURE温度/DEVICE设备/TRANSPORT运输验证',
        device_id     BIGINT       DEFAULT NULL COMMENT '关联设备',
        batch_id      BIGINT       DEFAULT NULL COMMENT '关联批次',
        scope_desc    VARCHAR(255) DEFAULT NULL COMMENT '验证范围',
        content       TEXT         DEFAULT NULL COMMENT '验证内容与数据',
        conclusion    VARCHAR(10)  DEFAULT 'PENDING' COMMENT 'PENDING/QUALIFIED/UNQUALIFIED',
        audit_status  TINYINT      DEFAULT 0 COMMENT '0待审批/1已批准/2已驳回',
        approver      VARCHAR(50)  DEFAULT NULL COMMENT '审批人',
        approve_time  DATETIME     DEFAULT NULL COMMENT '审批时间',
        remark        VARCHAR(255) DEFAULT NULL,
        create_by     BIGINT       DEFAULT NULL,
        create_time   DATETIME     DEFAULT NULL,
        update_by     BIGINT       DEFAULT NULL,
        update_time   DATETIME     DEFAULT NULL,
        deleted       TINYINT      DEFAULT 0,
        UNIQUE KEY uk_report_no (report_no),
        KEY idx_val_device (device_id)
    ) ENGINE=InnoDB COMMENT='冷链验证报告'
    """,
    # 5. 温度偏差
    """
    CREATE TABLE IF NOT EXISTS t_temperature_deviation (
        id            BIGINT AUTO_INCREMENT PRIMARY KEY,
        category_code VARCHAR(20) NOT NULL COMMENT '品类编码',
        batch_id      BIGINT       DEFAULT NULL COMMENT '关联批次',
        device_id     BIGINT       DEFAULT NULL COMMENT '关联设备',
        happen_time   DATETIME     DEFAULT NULL COMMENT '发生时间',
        min_temp      DECIMAL(6,2) DEFAULT NULL COMMENT '最低实测温度',
        max_temp      DECIMAL(6,2) DEFAULT NULL COMMENT '最高实测温度',
        duration_min  INT          DEFAULT 0 COMMENT '持续时间(分钟)',
        level         VARCHAR(10)  DEFAULT 'MINOR' COMMENT 'MINOR轻微/MAJOR严重/CRITICAL重大',
        status        TINYINT      DEFAULT 0 COMMENT '0待评估/1已评估/2已关闭',
        measure       VARCHAR(255) DEFAULT NULL COMMENT '纠正与预防措施',
        remark        VARCHAR(255) DEFAULT NULL,
        create_by     BIGINT       DEFAULT NULL,
        create_time   DATETIME     DEFAULT NULL,
        update_by     BIGINT       DEFAULT NULL,
        update_time   DATETIME     DEFAULT NULL,
        deleted       TINYINT      DEFAULT 0,
        KEY idx_dev_batch (batch_id)
    ) ENGINE=InnoDB COMMENT='温度偏差'
    """,
]
for sql in TABLES:
    cur.execute(sql)

# 幂等检查：已有批次则不重复种
cur.execute("SELECT COUNT(*) FROM t_drug_batch")
if cur.fetchone()[0] == 0:
    cur.execute("SELECT id, default_min_temp, default_max_temp FROM t_category WHERE category_code='drug'")
    cat = cur.fetchone()
    dmin, dmax = (cat[1], cat[2]) if cat else (2.0, 8.0)
    cur.execute(
        "INSERT INTO t_drug_batch (category_code, batch_no, drug_name, specification, producer, produce_date, expire_date, min_temp, max_temp, quantity, unit, storage_location, status, remark, create_by, create_time, update_time, deleted) VALUES "
        "('drug','DR20260901','重组人胰岛素注射液','3ml:300IU','北京生物制药有限公司','2026-03-10','2028-03-09',%s,%s,1200,'支','冷库A-01',0,'冷链在库',1,NOW(),NOW(),0),"
        "('drug','DR20260902','四价流感疫苗','0.5ml/支','华北疫苗制造有限公司','2026-05-20','2026-10-15',%s,%s,800,'支','冷库A-02',0,'效期临近需关注',1,NOW(),NOW(),0),"
        "('drug','DR20250810','冻干人用狂犬疫苗','复溶后1ml','华南生物制品公司','2025-08-01','2026-08-31',%s,%s,60,'支','待报废区',4,'已过期待销毁',1,NOW(),NOW(),0)",
        (dmin, dmax, dmin, dmax, dmin, dmax))
    b1 = cur.lastrowid  # 这里 lastrowid 是第 3 条（INSERT 多值）——改为查回
    cur.execute("SELECT id FROM t_drug_batch WHERE batch_no='DR20260901'")
    b1 = cur.fetchone()[0]
    cur.execute("SELECT id FROM t_drug_batch WHERE batch_no='DR20260902'")
    b2 = cur.fetchone()[0]
    # 追溯码：每批 2 个
    cur.execute(
        "INSERT INTO t_traceability_code (category_code, batch_id, batch_no, code, status, scan_count, create_by, create_time, update_time, deleted) VALUES "
        "('drug',%s,'DR20260901','CN20260901A001',1,3,NOW(),NOW(),NOW(),0),"
        "('drug',%s,'DR20260901','CN20260901A002',1,1,NOW(),NOW(),NOW(),0),"
        "('drug',%s,'DR20260902','CN20260902B001',0,0,NOW(),NOW(),NOW(),0)",
        (b1, b1, b2))
    # 验证报告
    cur.execute(
        "INSERT INTO t_validation_report (category_code, report_no, report_type, device_id, batch_id, scope_desc, content, conclusion, audit_status, create_by, create_time, update_time, deleted) VALUES "
        "('drug','VDR20260901','TEMPERATURE',6,%s,'冷库A区2~8℃温度验证','连续7日温度数据验证，平均5.2℃，最大偏差0.6℃，符合2~8℃要求','QUALIFIED',1,1,NOW(),NOW(),0),"
        "('drug','VDR20260902','DEVICE',6,%s,'DRG-001温度记录仪校准验证','设备校准报告待质量负责人复核','PENDING',0,1,NOW(),NOW(),0)",
        (b1, b1))
    # 合规检查单
    cur.execute(
        "INSERT INTO t_compliance_check (category_code, batch_id, batch_no, check_type, temp_pass, items, result, checker, check_time, remark, create_by, create_time, update_time, deleted) VALUES "
        "('drug',%s,'DR20260901','STORAGE',1,'外观完好;标识清晰;温区2~8℃达标',0,'质检员李工',NOW(),'入库检查待确认',1,NOW(),NOW(),0)",
        (b1,))
    # 温度偏差
    cur.execute(
        "INSERT INTO t_temperature_deviation (category_code, batch_id, device_id, happen_time, min_temp, max_temp, duration_min, level, status, remark, create_by, create_time, update_time, deleted) VALUES "
        "('drug',%s,6,'2026-09-20 03:20:00',1.4,8.9,45,'MAJOR',0,'冷藏柜开门时长超限导致瞬时偏差，待评估',1,NOW(),NOW(),0)",
        (b1,))
    c.commit()
    print('drug seed inserted; b1=%s b2=%s' % (b1, b2))
else:
    print('drug batch exists, skip seed')

cur.execute("SELECT COUNT(*) FROM t_drug_batch")
print('drug_batch count =', cur.fetchone()[0])
cur.execute("SELECT COUNT(*) FROM t_traceability_code")
print('trace_code count =', cur.fetchone()[0])
cur.execute("SELECT COUNT(*) FROM t_validation_report")
print('validation count =', cur.fetchone()[0])
cur.execute("SELECT COUNT(*) FROM t_compliance_check")
print('check count =', cur.fetchone()[0])
cur.execute("SELECT COUNT(*) FROM t_temperature_deviation")
print('deviation count =', cur.fetchone()[0])
