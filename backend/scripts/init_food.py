# -*- coding: utf-8 -*-
"""M3 食品溯源域建表 + 种子数据（幂等）"""
import pymysql

c = pymysql.connect(host='localhost', user='root', password='123456', database='coldchain', charset='utf8mb4')
cur = c.cursor()

TABLES = [
    # 1. 产地信息
    """
    CREATE TABLE IF NOT EXISTS t_origin_base (
        id            BIGINT AUTO_INCREMENT PRIMARY KEY,
        category_code VARCHAR(20)  NOT NULL COMMENT '品类编码=food',
        origin_code   VARCHAR(40)  NOT NULL COMMENT '产地编码',
        origin_name   VARCHAR(100) NOT NULL COMMENT '产地名称',
        province      VARCHAR(50)  DEFAULT NULL,
        city          VARCHAR(50)  DEFAULT NULL,
        address       VARCHAR(200) DEFAULT NULL,
        contact       VARCHAR(50)  DEFAULT NULL COMMENT '联系人',
        status        TINYINT      DEFAULT 1 COMMENT '1启用/0停用',
        remark        VARCHAR(255) DEFAULT NULL,
        create_by     BIGINT       DEFAULT NULL,
        create_time   DATETIME     DEFAULT NULL,
        update_by     BIGINT       DEFAULT NULL,
        update_time   DATETIME     DEFAULT NULL,
        deleted       TINYINT      DEFAULT 0,
        UNIQUE KEY uk_origin_code (origin_code)
    ) ENGINE=InnoDB COMMENT='食品产地'
    """,
    # 2. 物流节点
    """
    CREATE TABLE IF NOT EXISTS t_logistics_node (
        id            BIGINT AUTO_INCREMENT PRIMARY KEY,
        category_code VARCHAR(20) NOT NULL COMMENT '品类编码',
        node_code     VARCHAR(40) NOT NULL COMMENT '节点编码',
        node_name     VARCHAR(100) NOT NULL COMMENT '节点名称',
        node_type     VARCHAR(30) DEFAULT 'TRANSIT' COMMENT 'ORIGIN产地/COLD_STORAGE冷库/TRANSIT中转/TERMINAL终端',
        address       VARCHAR(200) DEFAULT NULL,
        sort          INT         DEFAULT 0 COMMENT '链路顺序',
        status        TINYINT     DEFAULT 1 COMMENT '1启用/0停用（断链检查）',
        remark        VARCHAR(255) DEFAULT NULL,
        create_by     BIGINT      DEFAULT NULL,
        create_time   DATETIME    DEFAULT NULL,
        update_by     BIGINT      DEFAULT NULL,
        update_time   DATETIME    DEFAULT NULL,
        deleted       TINYINT     DEFAULT 0,
        UNIQUE KEY uk_node_code (node_code)
    ) ENGINE=InnoDB COMMENT='物流节点'
    """,
    # 3. 食品批次（含溯源链）
    """
    CREATE TABLE IF NOT EXISTS t_food_batch (
        id            BIGINT AUTO_INCREMENT PRIMARY KEY,
        category_code VARCHAR(20)  NOT NULL COMMENT '品类编码',
        batch_no      VARCHAR(40)  NOT NULL COMMENT '批次号/溯源码',
        food_name     VARCHAR(100) NOT NULL COMMENT '食品名称',
        specification VARCHAR(50)  DEFAULT NULL,
        producer      VARCHAR(100) DEFAULT NULL,
        origin_id     BIGINT       DEFAULT NULL COMMENT '产地',
        produce_date  DATE         DEFAULT NULL,
        expire_date   DATE         DEFAULT NULL,
        quantity      INT          DEFAULT 0,
        unit          VARCHAR(20)  DEFAULT '箱',
        status        TINYINT      DEFAULT 0 COMMENT '0待流通/1流通中/2已售罄/3已下架',
        remark        VARCHAR(255) DEFAULT NULL,
        create_by     BIGINT       DEFAULT NULL,
        create_time   DATETIME     DEFAULT NULL,
        update_by     BIGINT       DEFAULT NULL,
        update_time   DATETIME     DEFAULT NULL,
        deleted       TINYINT      DEFAULT 0,
        UNIQUE KEY uk_food_batch (batch_no)
    ) ENGINE=InnoDB COMMENT='食品批次'
    """,
    # 4. 零售终端
    """
    CREATE TABLE IF NOT EXISTS t_retail_terminal (
        id            BIGINT AUTO_INCREMENT PRIMARY KEY,
        category_code VARCHAR(20)  NOT NULL COMMENT '品类编码',
        terminal_code VARCHAR(40)  NOT NULL COMMENT '终端编码',
        terminal_name VARCHAR(100) NOT NULL COMMENT '终端名称',
        address       VARCHAR(200) DEFAULT NULL,
        contact       VARCHAR(50)  DEFAULT NULL,
        audit_status  TINYINT      DEFAULT 0 COMMENT '0待接入/1已接入/2已驳回',
        status        TINYINT      DEFAULT 0 COMMENT '0停用/1启用',
        remark        VARCHAR(255) DEFAULT NULL,
        create_by     BIGINT       DEFAULT NULL,
        create_time   DATETIME     DEFAULT NULL,
        update_by     BIGINT       DEFAULT NULL,
        update_time   DATETIME     DEFAULT NULL,
        deleted       TINYINT      DEFAULT 0,
        UNIQUE KEY uk_terminal_code (terminal_code)
    ) ENGINE=InnoDB COMMENT='零售终端'
    """,
    # 5. 扫码记录
    """
    CREATE TABLE IF NOT EXISTS t_scan_record (
        id            BIGINT AUTO_INCREMENT PRIMARY KEY,
        category_code VARCHAR(20) NOT NULL COMMENT '品类编码',
        batch_id      BIGINT       DEFAULT NULL,
        scan_code     VARCHAR(40)  NOT NULL COMMENT '被扫的溯源码',
        ip            VARCHAR(50)  DEFAULT NULL,
        scan_time     DATETIME     NOT NULL,
        status        TINYINT      DEFAULT 1,
        KEY idx_scan_code (scan_code)
    ) ENGINE=InnoDB COMMENT='扫码溯源记录'
    """,
]
for sql in TABLES:
    cur.execute(sql)

cur.execute("SELECT COUNT(*) FROM t_food_batch")
if cur.fetchone()[0] == 0:
    # 产地 2 个
    cur.execute(
        "INSERT INTO t_origin_base (category_code, origin_code, origin_name, province, city, address, contact, status, create_by, create_time, update_time, deleted) VALUES "
        "('food','OR20260901','山东烟台苹果基地','山东省','烟台市','栖霞市西城镇','王经理',1,1,NOW(),NOW(),0),"
        "('food','OR20260902','内蒙古锡盟牛羊肉基地','内蒙古自治区','锡林郭勒盟','锡林浩特市','李经理',1,1,NOW(),NOW(),0)")
    cur.execute("SELECT id FROM t_origin_base WHERE origin_code='OR20260901'")
    o1 = cur.fetchone()[0]
    cur.execute("SELECT id FROM t_origin_base WHERE origin_code='OR20260902'")
    o2 = cur.fetchone()[0]
    # 物流节点 4 个（产地→分拨冷库→中转→终端）
    cur.execute(
        "INSERT INTO t_logistics_node (category_code, node_code, node_name, node_type, address, sort, status, create_by, create_time, update_time, deleted) VALUES "
        "('food','ND-OR-01','烟台产地集配站','ORIGIN','烟台市栖霞市',1,1,1,NOW(),NOW(),0),"
        "('food','ND-CS-01','北京分拨中心冷库','COLD_STORAGE','北京市大兴区',2,1,1,NOW(),NOW(),0),"
        "('food','ND-TR-01','京广冷链干线中转','TRANSIT','河北石家庄',3,1,1,NOW(),NOW(),0),"
        "('food','ND-TM-01','西单商超终端','TERMINAL','北京市西城区',4,0,1,NOW(),NOW(),0)")
    # 食品批次 2 个（关联产地）
    cur.execute(
        "INSERT INTO t_food_batch (category_code, batch_no, food_name, specification, producer, origin_id, produce_date, expire_date, quantity, unit, status, remark, create_by, create_time, update_time, deleted) VALUES "
        "('food','FB2026090101','栖霞红富士苹果','5kg/箱','烟台果业合作社',%s,'2026-09-10','2026-12-09',2000,'箱',1,'产地直发，链路完整',1,NOW(),NOW(),0),"
        "('food','FB2026090201','锡盟羔羊肉卷','2.5kg/盒','锡盟肉业公司',%s,'2026-09-15','2026-11-14',800,'盒',1,'冷链在途',1,NOW(),NOW(),0)",
        (o1, o2))
    # 零售终端 2 个（1 接入 1 待接入）
    cur.execute(
        "INSERT INTO t_retail_terminal (category_code, terminal_code, terminal_name, address, contact, audit_status, status, remark, create_by, create_time, update_time, deleted) VALUES "
        "('food','TM001','西单大悦城生鲜区','北京市西城区西单北大街131号','赵店长',1,1,'已接入',1,NOW(),NOW(),0),"
        "('food','TM002','朝阳合生汇超市','北京市朝阳区西大望路21号','钱店长',0,0,'提交接入申请待审批',1,NOW(),NOW(),0)")
    # 扫码记录 1 条
    cur.execute(
        "INSERT INTO t_scan_record (category_code, batch_id, scan_code, ip, scan_time, status) VALUES "
        "('food',1,'FB2026090101','127.0.0.1',NOW(),1)")
    c.commit()
    print('food seed inserted; o1=%s o2=%s' % (o1, o2))
else:
    print('food batch exists, skip seed')

for t in ['t_origin_base', 't_logistics_node', 't_food_batch', 't_retail_terminal', 't_scan_record']:
    cur.execute("SELECT COUNT(*) FROM %s" % t)
    print('%s = %s' % (t, cur.fetchone()[0]))
