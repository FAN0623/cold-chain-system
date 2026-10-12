# -*- coding: utf-8 -*-
"""
字典种子数据（幂等）：清空 sys_dict_type / sys_dict_data 后重建。
16 个字典类型 + 数据项，覆盖全部业务页面下拉与状态列。
运行：python backend/scripts/seed_dict_data.py
"""
import pymysql

conn = pymysql.connect(host='localhost', user='root', password='123456',
                       database='coldchain', charset='utf8mb4')
cur = conn.cursor()

# 类型: (dict_name, dict_type, remark)
TYPES = [
    ('系统开关', 'sys_normal_disable', '启用/停用（用户、产地、设备、终端启用状态）'),
    ('设备类型', 'device_type', '温控设备类型'),
    ('设备状态', 'device_status', '1启用/0停用/2维修'),
    ('运单状态', 'order_status', '运单生命周期 0待调度/1待发运/2运输中/3已完成/4异常'),
    ('预警状态', 'warning_status', '0待处置/1处置中/2已关闭/3误报'),
    ('预警等级', 'warning_level', 'HIGH/CRITICAL/WARNING'),
    ('药品批次状态', 'drug_batch_status', '0在库/1已发货/2已售罄/3已过期/4已销毁'),
    ('追溯码状态', 'trace_status', '0未激活/1流通中/2已核销/3异常'),
    ('合规检查类型', 'check_type', 'STORAGE 入库检查/OUT 出库检查/TRANSPORT 运输检查'),
    ('合规检查结果', 'compliance_result', '0待确认/1合规/2不合规'),
    ('验证报告类型', 'validation_type', 'TEMPERATURE 温度验证/DEVICE 设备验证/TRANSPORT 运输验证'),
    ('验证审批状态', 'validation_audit_status', '0待审批/1已批准/2已驳回'),
    ('验证结论', 'validation_conclusion', 'PENDING 待定/QUALIFIED 合格/UNQUALIFIED 不合格'),
    ('偏差等级', 'deviation_level', 'MINOR 轻微/MAJOR 严重/CRITICAL 重大'),
    ('偏差状态', 'deviation_status', '0待评估/1已评估/2已关闭'),
    ('终端接入状态', 'terminal_audit_status', '0待接入/1已接入/2已驳回'),
    ('食品批次状态', 'food_batch_status', '0待流通/1流通中/2已售罄/3已下架'),
    ('物流节点类型', 'node_type', 'ORIGIN 产地集配站/COLD_STORAGE 冷库/TRANSIT 干线中转/TERMINAL 零售终端'),
]

# (dict_type, dict_label, dict_value, sort)
DATA = [
    # sys_normal_disable
    ('sys_normal_disable', '启用', '1', 1),
    ('sys_normal_disable', '停用', '0', 2),
    # device_type
    ('device_type', '冷藏车', 'VEHICLE', 1),
    ('device_type', '冷库', 'COLD_STORAGE', 2),
    ('device_type', '保温箱', 'BOX', 3),
    # device_status
    ('device_status', '启用', '1', 1),
    ('device_status', '停用', '0', 2),
    ('device_status', '维修', '2', 3),
    # order_status
    ('order_status', '待调度', '0', 1),
    ('order_status', '待发运', '1', 2),
    ('order_status', '运输中', '2', 3),
    ('order_status', '已完成', '3', 4),
    ('order_status', '异常', '4', 5),
    # warning_status
    ('warning_status', '待处置', '0', 1),
    ('warning_status', '处置中', '1', 2),
    ('warning_status', '已关闭', '2', 3),
    ('warning_status', '误报', '3', 4),
    # warning_level
    ('warning_level', '高', 'HIGH', 1),
    ('warning_level', '严重', 'CRITICAL', 2),
    ('warning_level', '一般', 'WARNING', 3),
    # drug_batch_status
    ('drug_batch_status', '在库', '0', 1),
    ('drug_batch_status', '已发货', '1', 2),
    ('drug_batch_status', '已售罄', '2', 3),
    ('drug_batch_status', '已过期', '3', 4),
    ('drug_batch_status', '已销毁', '4', 5),
    # trace_status
    ('trace_status', '未激活', '0', 1),
    ('trace_status', '流通中', '1', 2),
    ('trace_status', '已核销', '2', 3),
    ('trace_status', '异常', '3', 4),
    # check_type
    ('check_type', '入库检查', 'STORAGE', 1),
    ('check_type', '出库检查', 'OUT', 2),
    ('check_type', '运输检查', 'TRANSPORT', 3),
    # compliance_result
    ('compliance_result', '待确认', '0', 1),
    ('compliance_result', '合规', '1', 2),
    ('compliance_result', '不合规', '2', 3),
    # validation_type
    ('validation_type', '温度验证', 'TEMPERATURE', 1),
    ('validation_type', '设备验证', 'DEVICE', 2),
    ('validation_type', '运输验证', 'TRANSPORT', 3),
    # validation_audit_status
    ('validation_audit_status', '待审批', '0', 1),
    ('validation_audit_status', '已批准', '1', 2),
    ('validation_audit_status', '已驳回', '2', 3),
    # validation_conclusion
    ('validation_conclusion', '待定', 'PENDING', 1),
    ('validation_conclusion', '合格', 'QUALIFIED', 2),
    ('validation_conclusion', '不合格', 'UNQUALIFIED', 3),
    # deviation_level
    ('deviation_level', '轻微', 'MINOR', 1),
    ('deviation_level', '严重', 'MAJOR', 2),
    ('deviation_level', '重大', 'CRITICAL', 3),
    # deviation_status
    ('deviation_status', '待评估', '0', 1),
    ('deviation_status', '已评估', '1', 2),
    ('deviation_status', '已关闭', '2', 3),
    # terminal_audit_status
    ('terminal_audit_status', '待接入', '0', 1),
    ('terminal_audit_status', '已接入', '1', 2),
    ('terminal_audit_status', '已驳回', '2', 3),
    # food_batch_status
    ('food_batch_status', '待流通', '0', 1),
    ('food_batch_status', '流通中', '1', 2),
    ('food_batch_status', '已售罄', '2', 3),
    ('food_batch_status', '已下架', '3', 4),
    # node_type
    ('node_type', '产地集配站', 'ORIGIN', 1),
    ('node_type', '冷库', 'COLD_STORAGE', 2),
    ('node_type', '干线中转', 'TRANSIT', 3),
    ('node_type', '零售终端', 'TERMINAL', 4),
]

cur.execute('DELETE FROM sys_dict_data')
cur.execute('DELETE FROM sys_dict_type')
for name, dtype, remark in TYPES:
    cur.execute("INSERT INTO sys_dict_type (dict_name, dict_type, status, remark, create_by, create_time, update_time, deleted) "
                "VALUES (%s,%s,1,%s,1,NOW(),NOW(),0)", (name, dtype, remark))
for dtype, label, value, sort in DATA:
    cur.execute("INSERT INTO sys_dict_data (dict_type, dict_label, dict_value, sort, status, create_by, create_time, update_time, deleted) "
                "VALUES (%s,%s,%s,%s,1,1,NOW(),NOW(),0)", (dtype, label, value, sort))
conn.commit()

cur.execute('SELECT COUNT(*) FROM sys_dict_type')
print('dict_type rows:', cur.fetchone()[0])
cur.execute('SELECT COUNT(*) FROM sys_dict_data')
print('dict_data rows:', cur.fetchone()[0])
cur.execute('SELECT dict_type, COUNT(*) FROM sys_dict_data GROUP BY dict_type ORDER BY dict_type')
for r in cur.fetchall():
    print('  %-28s %s' % (r[0], r[1]))
cur.close()
conn.close()
print('===== 字典种子数据灌入完成 =====')
