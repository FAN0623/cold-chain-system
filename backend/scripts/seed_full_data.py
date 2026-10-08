# -*- coding: utf-8 -*-
"""全量业务演示数据灌入脚本（幂等：清空业务表后重灌）

覆盖：设备(14) / 温度历史(4700+) / 运单(24)+轨迹(600) / 维护(8) / 预警规则与记录 / 药品(8批+30码+12检查+6报告+4偏差) / 食品(6产地+8节点+8批+8终端+40扫码)
系统表不动（仅补建 driver2/driver3）。
"""
import pymysql, random, datetime

random.seed(42)
c = pymysql.connect(host='localhost', user='root', password='123456', database='coldchain', charset='utf8mb4')
cur = c.cursor()

def trunc(*tables):
    for t in tables:
        cur.execute('TRUNCATE TABLE %s' % t)

# ============ 1. 补充用户：driver2 / driver3 ============
cur.execute("SELECT password FROM sys_user WHERE username='admin'")
admin_pwd = cur.fetchone()[0]
cur.execute("SELECT id FROM sys_role WHERE role_code='DRIVER'")
driver_role = cur.fetchone()[0]
drivers = {'driver2': '李师傅', 'driver3': '王师傅'}
for uname, real in drivers.items():
    cur.execute("SELECT COUNT(*) FROM sys_user WHERE username=%s", (uname,))
    if cur.fetchone()[0] == 0:
        cur.execute("INSERT INTO sys_user (username, password, real_name, status, create_by, create_time, update_time, deleted) VALUES (%s,%s,%s,1,1,NOW(),NOW(),0)", (uname, admin_pwd, real))
        uid = cur.lastrowid
        cur.execute("INSERT INTO sys_user_role (user_id, role_id) VALUES (%s,%s)", (uid, driver_role))

# ============ 2. 设备（14 台，覆盖三品类） ============
trunc('t_device')
devices = [
    ('transport','TD-001','冷链冷藏车01','VEHICLE',-18,8,'北京大兴冷链基地','京A·C1101',1,1),
    ('transport','TD-002','冷链冷藏车02','VEHICLE',-18,8,'北京大兴冷链基地','京A·C1102',1,1),
    ('transport','TD-003','冷冻库01（-18℃）','COLD_STORAGE',-25,-15,'北京丰台冷库园区',None,1,1),
    ('transport','TD-004','冷藏库02（0~4℃）','COLD_STORAGE',0,4,'北京丰台冷库园区',None,1,1),
    ('transport','TD-005','冷藏车03（市内配送）','VEHICLE',-18,8,'北京朝阳配送中心','京A·C1103',1,1),
    ('transport','TD-006','移动保温箱组','BOX',-18,8,'北京朝阳配送中心',None,1,1),
    ('drug','DRG-001','药品冷藏库A','COLD_STORAGE',2,8,'北京医药园区1号库',None,1,1),
    ('drug','DRG-002','药品冷藏车','VEHICLE',2,8,'北京医药园区',None,1,1),
    ('drug','DRG-003','疫苗冷链库B','COLD_STORAGE',2,8,'北京医药园区2号库',None,1,1),
    ('drug','DRG-004','医药保温箱组','BOX',2,8,'北京医药园区',None,1,1),
    ('food','FD-001','食品冷库（-18℃）','COLD_STORAGE',-25,-15,'北京新发地冷链中心',None,1,1),
    ('food','FD-002','食品冷藏车','VEHICLE',-18,8,'北京新发地冷链中心',None,1,1),
    ('food','FD-003','水产冷冻柜','COLD_STORAGE',-25,-15,'北京京深海鲜市场',None,1,1),
    ('food','FD-004','商超冷藏柜组','BOX',0,8,'北京西单商圈',None,1,1),
]
for (cc, code, name, dtype, tmin, tmax, loc, vno, status, sim) in devices:
    cur.execute("INSERT INTO t_device (category_code,device_code,device_name,device_type,min_temp,max_temp,location,vehicle_no,status,sim_enabled,remark,create_by,create_time,update_time,deleted) VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,'演示数据',1,NOW(),NOW(),0)",
                (cc, code, name, dtype, tmin, tmax, loc, vno, status, sim))

# ============ 3. 温度历史（14 天 × 每小时 × 14 台，含超温点） ============
trunc('t_temp_record')
cur.execute("SELECT id,device_code,category_code,min_temp,max_temp FROM t_device WHERE deleted=0")
dev_rows = cur.fetchall()
dev_info = {d[0]: (d[1], d[2], float(d[3]), float(d[4])) for d in dev_rows}
start = datetime.datetime(2026, 9, 24, 0, 0)
end = datetime.datetime(2026, 10, 7, 23, 0)
total_temp = 0
walk = {}
for did in dev_info:
    tmin, tmax = dev_info[did][2], dev_info[did][3]
    walk[did] = (tmin + tmax) / 2 + random.uniform(-1, 1)
t = start
while t <= end:
    for did, (dcode, cc, tmin, tmax) in dev_info.items():
        if random.random() < 0.045:
            val = tmax + random.uniform(0.5, 3.0) if random.random() < 0.7 else tmin - random.uniform(0.5, 3.0)
        else:
            walk[did] += random.uniform(-0.8, 0.8)
            walk[did] = max(tmin + 0.3, min(tmax - 0.3, walk[did]))
            val = walk[did]
        cur.execute("INSERT INTO t_temp_record (category_code,device_id,device_code,biz_type,biz_id,temp_value,collect_time,create_time,create_by,update_by) VALUES (%s,%s,%s,'',NULL,%s,%s,NOW(),1,1)",
                    (cc, did, dcode, round(val, 2), t.strftime('%Y-%m-%d %H:%M:%S')))
        total_temp += 1
    t += datetime.timedelta(hours=1)

# ============ 4. 运单（24 单：3 完成/2 运输中/1 待发运/0 待调度/4 异常）+ 轨迹 ============
trunc('t_transport_order', 't_gps_point')
cur.execute("SELECT id,username,real_name FROM sys_user WHERE username IN ('driver1','driver2','driver3')")
driver_map = [r for r in cur.fetchall()]
cur.execute("SELECT id,device_code FROM t_device WHERE category_code='transport' AND deleted=0")
transport_dev = cur.fetchall()

CITY = {
    '北京': (116.40, 39.90), '上海': (121.47, 31.23), '广州': (113.26, 23.13),
    '成都': (104.06, 30.57), '武汉': (114.30, 30.59), '西安': (108.94, 34.34),
    '沈阳': (123.43, 41.80), '郑州': (113.62, 34.75),
}
GOODS = [
    ('智利车厘子', 1200, '箱', -18, 8), ('山东烟台苹果', 2000, '箱', -18, 8),
    ('内蒙古羔羊肉卷', 800, '盒', -18, 8), ('大连冰鲜鲈鱼', 600, '筐', -18, 8),
    ('泰国冷冻榴莲', 400, '箱', -25, -15), ('三文鱼刺身', 300, '盒', -18, 8),
    ('北京烤鸭半成品', 1500, '盒', 0, 4), ('冰淇淋系列', 900, '箱', -25, -15),
    ('冷冻水饺汤圆', 2500, '箱', -25, -15), ('鲜奶酸奶', 1800, '箱', 0, 4),
    ('预制菜料理包', 3000, '箱', -18, 8), ('黄油芝士', 700, '箱', 0, 4),
]
# status: 0待调度/1待发运/2运输中/3已完成/4异常
statuses = [3] * 14 + [2] * 6 + [1] * 2 + [0] * 1 + [4] * 1
random.shuffle(statuses)
orders = []
for i, st in enumerate(statuses):
    no = 'CC202609%02d' % (i + 1)
    goods = random.choice(GOODS)
    src, dst = random.sample(list(CITY.keys()), 2)
    did, dcode = random.choice(transport_dev)
    if st == 3:  # 已完成
        plan_s = datetime.datetime(2026, 9, 24) + datetime.timedelta(hours=random.randint(0, 24 * 10))
        plan_e = plan_s + datetime.timedelta(hours=random.randint(8, 30))
        act_s = plan_s + datetime.timedelta(minutes=random.randint(-30, 30))
        act_e = plan_e + datetime.timedelta(minutes=random.randint(-30, 60))
        driver = random.choice(driver_map)
        temp_ok = random.choice([1, 1, 1, 0])
    elif st == 2:  # 运输中
        plan_s = datetime.datetime(2026, 10, 6) + datetime.timedelta(hours=random.randint(0, 30))
        plan_e = plan_s + datetime.timedelta(hours=random.randint(8, 30))
        act_s = plan_s + datetime.timedelta(minutes=random.randint(-10, 10))
        act_e = None
        driver = random.choice(driver_map)
        temp_ok = None
    elif st == 1:  # 待发运
        plan_s = datetime.datetime(2026, 10, 8) + datetime.timedelta(hours=random.randint(2, 10))
        plan_e = plan_s + datetime.timedelta(hours=random.randint(8, 20))
        act_s, act_e, driver, temp_ok = None, None, random.choice(driver_map), None
    elif st == 4:  # 异常
        plan_s = datetime.datetime(2026, 9, 28) + datetime.timedelta(hours=random.randint(0, 60))
        plan_e = plan_s + datetime.timedelta(hours=random.randint(8, 24))
        act_s = plan_s + datetime.timedelta(minutes=random.randint(-10, 10))
        act_e = None
        driver = random.choice(driver_map)
        temp_ok = 0
    else:  # 待调度
        plan_s = datetime.datetime(2026, 10, 9) + datetime.timedelta(hours=random.randint(0, 20))
        plan_e = plan_s + datetime.timedelta(hours=random.randint(8, 24))
        act_s, act_e, driver, temp_ok = None, None, None, None
    driver_id = driver[0] if driver else None
    driver_name = driver[2] if driver else None
    cur.execute(
        "INSERT INTO t_transport_order (category_code,order_no,goods_name,goods_qty,min_temp,max_temp,source,destination,driver_id,driver_name,vehicle_no,device_id,plan_start,plan_end,actual_start,actual_end,status,temp_ok,remark,create_by,create_time,update_time,deleted,source_lng,source_lat,dest_lng,dest_lat) "
        "VALUES ('transport',%s,%s,%s,%s,%s,%s,%s,%s,%s,NULL,%s,%s,%s,%s,%s,%s,%s,'演示运单',1,NOW(),NOW(),0,%s,%s,%s,%s)",
        (no, goods[0], goods[1] * random.randint(1, 3), goods[3], goods[4], src, dst,
         driver_id, driver_name, did, plan_s, plan_e, act_s, act_e, st, temp_ok,
         CITY[src][0], CITY[src][1], CITY[dst][0], CITY[dst][1]))
    orders.append((no, src, dst, st, cur.lastrowid, did))

# 轨迹：运输中/已完成/异常 各 30 点
gps_total = 0
for no, src, dst, st, oid, did in orders:
    if st not in (3, 2, 4):
        continue
    sx, sy = CITY[src]
    dx, dy = CITY[dst]
    base_t = datetime.datetime(2026, 9, 28) + datetime.timedelta(hours=random.randint(0, 60))
    for k in range(30):
        frac = k / 29
        lng = round(sx + (dx - sx) * frac + random.uniform(-0.05, 0.05), 6)
        lat = round(sy + (dy - sy) * frac + random.uniform(-0.03, 0.03), 6)
        gt = base_t + datetime.timedelta(minutes=15 * k)
        cur.execute("INSERT INTO t_gps_point (order_id,device_id,lng,lat,speed,record_time,create_time,create_by,update_by) VALUES (%s,%s,%s,%s,%s,%s,NOW(),1,1)",
                    (oid, did, lng, lat, round(random.uniform(30, 85), 1), gt.strftime('%Y-%m-%d %H:%M:%S')))
        gps_total += 1

# ============ 5. 设备维护（8 条，按真实列） ============
trunc('t_device_maintenance')
maint_types = ['CALIBRATE', 'REPAIR', 'CLEAN', 'MAINTAIN']
for i in range(8):
    did, dcode = random.choice(transport_dev)
    mt = random.choice(maint_types)
    cur.execute("INSERT INTO t_device_maintenance (category_code,device_id,device_code,maint_type,maint_date,content,handler_name,cost,create_time,create_by,update_by) VALUES ('transport',%s,%s,%s,%s,%s,%s,%s,NOW(),1,1)",
                (did, dcode, mt, datetime.date(2026, 9, 22) + datetime.timedelta(days=i * 2), mt + ' 作业完成', '维修工程师' + str(i % 3 + 1), random.randint(200, 3000)))

# ============ 6. 预警规则 + 记录 + 处置日志 ============
trunc('t_warning_rule', 't_warning_record', 't_warning_handle_log')
# 规则：品类默认（唯一）+ 设备级严控（TD-003 冷冻库）
rules = [
    ('transport', None, '冷藏品类默认', -18, 8, 60, 'HIGH', 1),
    ('drug', None, '药品品类默认(2-8)', 2, 8, 120, 'CRITICAL', 1),
    ('food', None, '食品品类默认', -18, 8, 600, 'HIGH', 1),
]
for cc, did, name, tmin, tmax, dur, lv, st in rules:
    cur.execute("INSERT INTO t_warning_rule (category_code,device_id,rule_name,min_temp,max_temp,duration_sec,level,status,remark,create_by,create_time,update_by,update_time,deleted) VALUES (%s,%s,%s,%s,%s,%s,%s,%s,'演示规则',1,NOW(),1,NOW(),0)",
                (cc, did, name, tmin, tmax, dur, lv, st))
# 设备级：冷冻库01 严控 -25~-15（该设备优先匹配）
cur.execute("SELECT id FROM t_device WHERE device_code='TD-003'")
td003 = cur.fetchone()[0]
cur.execute("INSERT INTO t_warning_rule (category_code,device_id,rule_name,min_temp,max_temp,duration_sec,level,status,remark,create_by,create_time,update_by,update_time,deleted) VALUES ('transport',%s,'冷冻库01严控',-25,-15,30,'HIGH',1,'演示规则',1,NOW(),1,NOW(),0)",
            (td003,))
# 预警记录：status 0待处置/1处置中/2已关闭/3误报
warn_status = [0] * 4 + [1] * 2 + [2] * 4 + [3] * 2
random.shuffle(warn_status)
cur.execute("SELECT id, category_code FROM t_warning_rule WHERE device_id IS NULL")
rule_by_cat = {r[1]: r[0] for r in cur.fetchall()}
for i, ws in enumerate(warn_status):
    did, dcode, cc, tmin, tmax = random.choice(dev_rows)
    val = float(tmax) + random.uniform(0.6, 2.5)
    wt = datetime.datetime(2026, 9, 26) + datetime.timedelta(hours=i * 20)
    end_t = wt + datetime.timedelta(minutes=random.randint(5, 40)) if ws in (2, 3) else None
    handle_by = 1 if ws in (2, 3) else None
    handle_name = '系统管理员' if ws in (2, 3) else None
    handle_time = end_t.strftime('%Y-%m-%d %H:%M:%S') if end_t else None
    cur.execute("INSERT INTO t_warning_record (category_code,device_id,device_code,rule_id,temp_value,start_time,end_time,duration_sec,level,status,handle_by,handle_name,handle_time,remark,create_time,update_time,deleted,create_by,update_by) "
                "VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,'演示预警',NOW(),NOW(),0,1,1)",
                (cc, did, dcode, rule_by_cat.get(cc), round(val, 2), wt.strftime('%Y-%m-%d %H:%M:%S'),
                 end_t.strftime('%Y-%m-%d %H:%M:%S') if end_t else None, random.randint(60, 300), 'HIGH', ws,
                 handle_by, handle_name, handle_time))
    wid = cur.lastrowid
    if ws in (2, 3):
        action = 'CLOSE' if ws == 2 else 'MARK_FALSE'
        remark = '已恢复正常' if ws == 2 else '传感器误报'
        cur.execute("INSERT INTO t_warning_handle_log (warning_id,handler_id,handler_name,action,remark,create_time,create_by,update_by) VALUES (%s,1,'系统管理员',%s,%s,NOW(),1,1)",
                    (wid, action, remark))

# ============ 7. 药品 ============
trunc('t_drug_batch', 't_traceability_code', 't_compliance_check', 't_validation_report', 't_temperature_deviation')
# 批次：status 0在库/1已发货/2已售罄/3已过期/4已销毁
drug_seeds = [
    ('DR20260901', '四价流感疫苗', '0.5ml/支', '华北疫苗制造有限公司', 2, 8, 5000, '支', '医药园区2号库', 0, '2027-03-15'),
    ('DR20260902', '奥司他韦胶囊', '75mg×10粒', '华东制药股份有限公司', 2, 8, 12000, '盒', '医药园区1号库', 0, '2026-10-31'),
    ('DR20260903', '胰岛素注射液', '3ml:300IU', '恒瑞生物医药', 2, 8, 3000, '支', '医药园区1号库', 0, '2027-06-30'),
    ('DR20260904', '人血白蛋白', '10g/瓶', '华兰生物工程', 2, 8, 1500, '瓶', '医药园区2号库', 1, '2026-11-15'),
    ('DR20260905', '阿达木单抗', '40mg/支', '百济神州生物', 2, 8, 800, '支', '医药园区2号库', 2, '2026-12-31'),
    ('DR20260906', '布洛芬混悬液', '100ml/瓶', '华北制药股份有限公司', 2, 8, 20000, '瓶', '医药园区1号库', 0, '2027-09-30'),
    ('DR20261007', '狂犬疫苗', '1ml/支', '东北制药', 2, 8, 4000, '支', '医药园区2号库', 3, '2026-09-15'),
    ('DR20260808', '阿莫西林颗粒', '0.125g×24袋', '鲁南制药集团', 2, 8, 8000, '盒', '医药园区1号库', 4, '2026-08-15'),
]
for i, (no, name, spec, producer, tmin, tmax, qty, unit, loc, status, exp) in enumerate(drug_seeds):
    produce = datetime.date(2025, 10, 1) + datetime.timedelta(days=i * 37)
    cur.execute("INSERT INTO t_drug_batch (category_code,batch_no,drug_name,specification,producer,produce_date,expire_date,min_temp,max_temp,quantity,unit,storage_location,status,remark,create_by,create_time,update_by,update_time,deleted) "
                "VALUES ('drug',%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,'演示批次',1,NOW(),1,NOW(),0)",
                (no, name, spec, producer, produce, exp, tmin, tmax, qty, unit, loc, status))
cur.execute("SELECT id,batch_no FROM t_drug_batch")
drug_batches = cur.fetchall()
# 追溯码：0未激活/1流通中/2已核销/3异常
code_states = [0, 1, 1, 2, 2, 3]
for bi, (bid, bno) in enumerate(drug_batches):
    n = random.randint(3, 6)
    for j in range(n):
        st = code_states[(bi + j) % len(code_states)]
        code = 'CN%s%03d' % (bno[2:], j + 1)
        sc = random.randint(0, 8) if st in (1, 2) else 0
        last = datetime.datetime(2026, 10, 1) + datetime.timedelta(hours=random.randint(0, 160)) if sc else None
        cur.execute("INSERT INTO t_traceability_code (category_code,batch_id,batch_no,code,status,scan_count,last_scan_time,remark,create_by,create_time,update_by,update_time,deleted) VALUES ('drug',%s,%s,%s,%s,%s,%s,'演示',1,NOW(),1,NOW(),0)",
                    (bid, bno, code, st, sc, last.strftime('%Y-%m-%d %H:%M:%S') if last else None))
# 检查单：check_type STORAGE/OUT/TRANSPORT；temp_pass 1/0；result 0待确认/1合规/2不合规
check_types = ['STORAGE', 'OUT', 'TRANSPORT']
for i in range(12):
    bid, bno = random.choice(drug_batches)
    ct = check_types[i % 3]
    temp_pass = random.choice([1, 1, 1, 0])
    result = 0 if temp_pass == 0 else random.choice([1, 1, 1, 2])
    cur.execute("INSERT INTO t_compliance_check (category_code,batch_id,batch_no,check_type,temp_pass,items,result,checker,check_time,remark,create_by,create_time,update_by,update_time,deleted) "
                "VALUES ('drug',%s,%s,%s,%s,%s,%s,%s,%s,'演示',1,NOW(),1,NOW(),0)",
                (bid, bno, ct, temp_pass, '温控达标;包装完好;资质齐全',
                 result, random.choice(['质控员A', '质控员B']), datetime.datetime(2026, 9, 25) + datetime.timedelta(hours=i * 26)))
# 验证报告：audit_status 0待审批/1已批准/2已驳回；conclusion PENDING/QUALIFIED/UNQUALIFIED
report_states = [(0, 'PENDING'), (1, 'QUALIFIED'), (1, 'QUALIFIED'), (1, 'QUALIFIED'), (1, 'UNQUALIFIED'), (2, 'PENDING')]
for i, (audit, concl) in enumerate(report_states):
    cur.execute("INSERT INTO t_validation_report (category_code,report_no,report_type,scope_desc,content,conclusion,audit_status,approver,approve_time,remark,create_by,create_time,update_by,update_time,deleted) "
                "VALUES ('drug',%s,%s,%s,%s,%s,%s,%s,%s,'演示',1,NOW(),1,NOW(),0)",
                ('VDR202610%02d' % (i + 1), random.choice(['TEMPERATURE', 'DEVICE', 'TRANSPORT']),
                 '药品冷链' + random.choice(['温度分布验证', '设备校准验证', '运输过程验证']), '冷库A区2~8℃温度验证',
                 concl, audit,
                 '系统管理员' if audit == 1 else None,
                 datetime.datetime(2026, 9, 27) + datetime.timedelta(days=i) if audit == 1 else None))
# 偏差：status 0待评估/1已评估/2已关闭；level MINOR/MAJOR/CRITICAL
dev_states = [(0, 'MINOR', None), (1, 'MAJOR', '复核运输记录并评估影响'), (1, 'CRITICAL', '启动偏差调查并制定CAPA'), (2, 'MAJOR', '已完成CAPA并关闭')]
for i, (ds, lv, measure) in enumerate(dev_states):
    bid, bno = random.choice(drug_batches)
    did = random.choice([r[0] for r in cur.execute("SELECT id FROM t_device WHERE category_code='drug'")] or [None]) if False else None
    cur.execute("SELECT id FROM t_device WHERE category_code='drug' LIMIT 1")
    r = cur.fetchone()
    did = r[0] if r else None
    cur.execute("INSERT INTO t_temperature_deviation (category_code,batch_id,device_id,happen_time,min_temp,max_temp,duration_min,level,status,measure,remark,create_by,create_time,update_by,update_time,deleted) "
                "VALUES ('drug',%s,%s,%s,2,8,%s,%s,%s,%s,'演示',1,NOW(),1,NOW(),0)",
                (bid, did, datetime.datetime(2026, 9, 27) + datetime.timedelta(days=i),
                 random.randint(10, 90), lv, ds, measure))

# ============ 8. 食品 ============
trunc('t_origin_base', 't_logistics_node', 't_food_batch', 't_retail_terminal', 't_scan_record')
origins = [
    ('OR20260901', '山东烟台苹果基地', '山东省', '烟台市', '栖霞市西城镇', '王经理'),
    ('OR20260902', '内蒙古锡盟牛羊肉基地', '内蒙古自治区', '锡林郭勒盟', '锡林浩特市', '李经理'),
    ('OR20260903', '辽宁大连海产基地', '辽宁省', '大连市', '长海县', '赵经理'),
    ('OR20260904', '陕西洛川苹果基地', '陕西省', '延安市', '洛川县', '孙经理'),
    ('OR20260905', '山东寿光蔬菜基地', '山东省', '潍坊市', '寿光市', '周经理'),
    ('OR20260906', '海南三亚热带水果基地', '海南省', '三亚市', '崖州区', '吴经理'),
]
for oc, on, pv, ct, ad, cp in origins:
    cur.execute("INSERT INTO t_origin_base (category_code,origin_code,origin_name,province,city,address,contact,status,remark,create_by,create_time,update_by,update_time,deleted) VALUES ('food',%s,%s,%s,%s,%s,%s,1,'演示产地',1,NOW(),1,NOW(),0)",
                (oc, on, pv, ct, ad, cp))
cur.execute("SELECT id,origin_code FROM t_origin_base")
origin_map = {r[1]: r[0] for r in cur.fetchall()}
nodes = [
    ('ND-OR-01', '烟台产地集配站', 'ORIGIN', 1), ('ND-CS-01', '北京分拨中心冷库', 'COLD_STORAGE', 2),
    ('ND-TR-01', '京广冷链干线中转', 'TRANSIT', 3), ('ND-TM-01', '西单商超终端', 'TERMINAL', 4),
    ('ND-CS-02', '新发地冷链中心', 'COLD_STORAGE', 5), ('ND-TR-02', '京沪冷链干线中转', 'TRANSIT', 6),
    ('ND-TM-02', '盒马鲜生朝阳店', 'TERMINAL', 7), ('ND-TM-03', '永辉超市丰台店', 'TERMINAL', 8),
]
for nc, nn, nt, sort in nodes:
    cur.execute("INSERT INTO t_logistics_node (category_code,node_code,node_name,node_type,address,sort,status,remark,create_by,create_time,update_by,update_time,deleted) VALUES ('food',%s,%s,%s,'演示地址',%s,1,'演示节点',1,NOW(),1,NOW(),0)",
                (nc, nn, nt, sort))
foods = [
    ('FB2026090101', '栖霞红富士苹果', '5kg/箱', '烟台果业合作社', 'OR20260901', 1),
    ('FB2026090201', '锡盟羔羊肉卷', '2.5kg/盒', '锡盟肉业公司', 'OR20260902', 1),
    ('FB2026090301', '大连冰鲜鲈鱼', '2kg/条', '长海渔业公司', 'OR20260903', 1),
    ('FB2026090401', '洛川红富士苹果', '10kg/箱', '洛川果业集团', 'OR20260904', 2),
    ('FB2026090501', '寿光有机番茄', '5kg/箱', '寿光蔬菜集团', 'OR20260905', 1),
    ('FB2026090601', '海南贵妃芒果', '5kg/箱', '三亚果业公司', 'OR20260906', 1),
    ('FB2026100101', '栖霞冰糖心苹果', '5kg/箱', '烟台果业合作社', 'OR20260901', 0),
    ('FB2026100201', '锡盟手把羊肉', '2.5kg/盒', '锡盟肉业公司', 'OR20260902', 3),
]
for i, (bno, fname, spec, prod, oc, st) in enumerate(foods):
    cur.execute("INSERT INTO t_food_batch (category_code,batch_no,food_name,specification,producer,origin_id,produce_date,expire_date,quantity,unit,status,remark,create_by,create_time,update_by,update_time,deleted) "
                "VALUES ('food',%s,%s,%s,%s,%s,%s,%s,%s,'箱',%s,'演示批次',1,NOW(),1,NOW(),0)",
                (bno, fname, spec, prod, origin_map[oc],
                 datetime.date(2026, 9, 5) + datetime.timedelta(days=i * 3),
                 datetime.date(2026, 12, 1) + datetime.timedelta(days=i * 4),
                 random.randint(500, 3000), st))
terminals = [
    ('TM001', '西单大悦城生鲜区', '北京市西城区', '赵店长', 1, 1),
    ('TM002', '朝阳合生汇超市', '北京市朝阳区', '钱店长', 0, 0),
    ('TM003', '盒马鲜生朝阳店', '北京市朝阳区', '孙店长', 1, 1),
    ('TM004', '永辉超市丰台店', '北京市丰台区', '李店长', 1, 1),
    ('TM005', '山姆会员店亦庄店', '北京市大兴区', '周店长', 1, 1),
    ('TM006', '物美超市通州店', '北京市通州区', '吴店长', 2, 0),
    ('TM007', '华联精品超市望京店', '北京市朝阳区', '郑店长', 1, 1),
    ('TM008', '京东七鲜上海店', '上海市浦东新区', '王店长', 0, 0),
]
for tc, tn, ad, cp, audit, st in terminals:
    cur.execute("INSERT INTO t_retail_terminal (category_code,terminal_code,terminal_name,address,contact,audit_status,status,remark,create_by,create_time,update_by,update_time,deleted) VALUES ('food',%s,%s,%s,%s,%s,%s,%s,1,NOW(),1,NOW(),0)",
                (tc, tn, ad, cp, audit, st, '已接入' if audit == 1 else ('待接入' if audit == 0 else '已驳回')))
cur.execute("SELECT id,batch_no FROM t_food_batch")
food_batches = cur.fetchall()
for i in range(40):
    bid, bno = random.choice(food_batches)
    st = datetime.datetime(2026, 9, 25) + datetime.timedelta(hours=random.randint(0, 24 * 13), minutes=random.randint(0, 59))
    cur.execute("INSERT INTO t_scan_record (category_code,batch_id,scan_code,ip,scan_time,status) VALUES ('food',%s,%s,%s,%s,1)",
                (bid, bno, '223.%d.%d.%d' % (random.randint(1, 100), random.randint(0, 255), random.randint(1, 254)), st.strftime('%Y-%m-%d %H:%M:%S')))

c.commit()

print('===== 灌数完成，各表行数 =====')
for t in ['t_device', 't_temp_record', 't_transport_order', 't_gps_point', 't_device_maintenance',
          't_warning_rule', 't_warning_record', 't_warning_handle_log',
          't_drug_batch', 't_traceability_code', 't_compliance_check', 't_validation_report', 't_temperature_deviation',
          't_origin_base', 't_logistics_node', 't_food_batch', 't_retail_terminal', 't_scan_record']:
    cur.execute('SELECT COUNT(*) FROM %s' % t)
    print('%-28s %s' % (t, cur.fetchone()[0]))
cur.execute("SELECT username, real_name FROM sys_user WHERE deleted=0")
print('--- 用户:', ['%s(%s)' % (r[0], r[1]) for r in cur.fetchall()])
