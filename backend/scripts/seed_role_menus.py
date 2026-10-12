# -*- coding: utf-8 -*-
"""
RBAC 权限补全脚本（幂等）：
1. 清理 sys_menu 重复数据（按 menu_name+perms+parent_id+menu_type 唯一，保留最小 id），并重映射 sys_role_menu 引用
2. 按权限矩阵为各角色重建 sys_role_menu 绑定
"""
import pymysql

conn = pymysql.connect(host='127.0.0.1', user='root', password='123456',
                       database='coldchain', charset='utf8mb4')
cur = conn.cursor()

# ---------- 1. 菜单去重 ----------
cur.execute("""SELECT id, menu_name, perms, parent_id, menu_type, path, category_code
               FROM sys_menu WHERE deleted=0 ORDER BY id""")
menus = cur.fetchall()

# 唯一键 -> 保留最小 id
keep = {}
for m in menus:
    key = (m[1], m[2], m[3], m[4])  # name, perms, parent_id, menu_type
    if key not in keep or m[0] < keep[key]:
        keep[key] = m[0]

keep_ids = set(keep.values())
old2new = {}
for m in menus:
    key = (m[1], m[2], m[3], m[4])
    if m[0] != keep[key]:
        old2new[m[0]] = keep[key]

print('菜单总数=%d 去重后=%d 待删=%d' % (len(menus), len(keep_ids), len(old2new)))

# 重映射 role_menu
if old2new:
    cur.execute("SELECT id, role_id, menu_id FROM sys_role_menu")
    rms = cur.fetchall()
    touched = 0
    for rid, role_id, menu_id in rms:
        if menu_id in old2new:
            cur.execute("UPDATE sys_role_menu SET menu_id=%s WHERE id=%s", (old2new[menu_id], rid))
            touched += 1
    print('role_menu 重映射 %d 条' % touched)

# 删除重复菜单（含其 role_menu 残留，已映射完）
dup_ids = list(old2new.keys())
for i in range(0, len(dup_ids), 200):
    chunk = dup_ids[i:i + 200]
    fmt = ','.join(['%s'] * len(chunk))
    cur.execute("DELETE FROM sys_menu WHERE id IN (%s)" % fmt, chunk)
print('删除重复菜单 %d 条' % len(dup_ids))

# role_menu 按 (role_id, menu_id) 去重
cur.execute("""
DELETE rm FROM sys_role_menu rm
JOIN sys_role_menu rm2 ON rm.role_id=rm2.role_id AND rm.menu_id=rm2.menu_id AND rm.id>rm2.id
""")
print('role_menu 去重完成')

# ---------- 2. 重建去重后的 id 索引 ----------
cur.execute("""SELECT id, menu_name, perms, parent_id, menu_type FROM sys_menu WHERE deleted=0""")
menus2 = cur.fetchall()
by_perm = {}     # perms -> id
by_name_dir = {} # (name, type) -> id
for m in menus2:
    if m[2]:
        by_perm.setdefault(m[2], m[0])
    if m[1]:
        by_name_dir.setdefault((m[1], m[4]), m[0])

def mid(**kw):
    if 'perm' in kw:
        return by_perm.get(kw['perm'])
    if 'name' in kw:
        return by_name_dir.get((kw['name'], kw.get('type', 2)))
    return None

# 常用 id
WORKBENCH = mid(name='工作台', type=2)
MONITOR_DIR = mid(name='物流温控', type=1)
DRUG_DIR = mid(name='药品合规', type=1)
FOOD_DIR = mid(name='食品溯源', type=1)
print('工作台=%s 物流温控=%s 药品=%s 食品=%s' % (WORKBENCH, MONITOR_DIR, DRUG_DIR, FOOD_DIR))

# ---------- 3. 权限矩阵 ----------
ROLES = {
    # 运营主管：全局运营视角，运输调度可操作，药品/食品列表只读
    'OPERATOR': [
        WORKBENCH, MONITOR_DIR, DRUG_DIR, FOOD_DIR,
        'monitor:live', 'warning:list', 'warning:handle', 'warning:rule',
        'order:list', 'order:add', 'order:edit', 'order:dispatch', 'order:start', 'order:complete',
        'report:list',
        'drug:batch:list', 'drug:check:list', 'drug:trace:list', 'drug:validation:list', 'drug:deviation:list',
        'food:batch:list', 'food:terminal:list', 'food:report:list',
    ],
    # 温控监控员：盯温度，处置预警，配置规则
    'MONITOR': [
        WORKBENCH, MONITOR_DIR,
        'monitor:live', 'warning:list', 'warning:handle', 'warning:rule', 'report:list',
    ],
    # 设备管理员：设备台账维护 + 实时监控
    'DEVICE_MGR': [
        WORKBENCH, MONITOR_DIR,
        'device:list', 'device:add', 'device:edit', 'device:delete', 'monitor:live',
    ],
    # 审批人：药品验证报告审批 + 食品零售终端接入审批
    'APPROVER': [
        WORKBENCH, DRUG_DIR, FOOD_DIR,
        'drug:validation:list', 'drug:validation:approve',
        'food:terminal:list', 'food:terminal:audit',
    ],
    # 质量合规专员：药品合规全套 + 温控只读视角（看温控记录辅助合规判断）
    'QA': [
        WORKBENCH, MONITOR_DIR, DRUG_DIR,
        'monitor:live', 'warning:list', 'report:list',
        'drug:batch:list', 'drug:batch:add', 'drug:batch:edit', 'drug:batch:delete',
        'drug:check:list', 'drug:check:add', 'drug:check:confirm',
        'drug:trace:list', 'drug:trace:add', 'drug:trace:scan',
        'drug:validation:list', 'drug:validation:add', 'drug:validation:approve', 'drug:validation:delete',
        'drug:deviation:list', 'drug:deviation:add', 'drug:deviation:evaluate', 'drug:deviation:close',
    ],
    # 仓储管理员：食品溯源全套 + 运输调度只读（收货衔接看运输状态）
    'WAREHOUSE': [
        WORKBENCH, MONITOR_DIR, FOOD_DIR,
        'order:list',
        'food:origin:list', 'food:origin:add', 'food:origin:edit', 'food:origin:delete',
        'food:node:list', 'food:node:add', 'food:node:edit', 'food:node:delete',
        'food:batch:list', 'food:batch:add', 'food:batch:edit', 'food:batch:delete',
        'food:terminal:list', 'food:terminal:add', 'food:terminal:edit', 'food:terminal:audit', 'food:terminal:delete',
        'food:report:list',
    ],
    # 司机/配送员：执行运输任务（保持现有配置，脚本重建时确保完整）
    'DRIVER': [
        WORKBENCH, MONITOR_DIR,
        'monitor:live', 'order:list', 'order:start', 'order:complete',
    ],
}

missing = []
for role, items in ROLES.items():
    cur.execute("SELECT id FROM sys_role WHERE role_code=%s AND deleted=0", (role,))
    row = cur.fetchone()
    if not row:
        print('!! 角色不存在:', role)
        continue
    role_id = row[0]
    # 幂等：清空该角色绑定后重建
    cur.execute("DELETE FROM sys_role_menu WHERE role_id=%s", (role_id,))
    inserted = 0
    for item in items:
        if isinstance(item, int):
            menu_id = item
        else:
            menu_id = by_perm.get(item)
        if menu_id is None:
            missing.append('%s -> %s' % (role, item))
            continue
        cur.execute("INSERT INTO sys_role_menu (role_id, menu_id) VALUES (%s, %s)", (role_id, menu_id))
        inserted += 1
    print('%-12s 绑定 %d 个菜单' % (role, inserted))

if missing:
    print('\n!! 未匹配到菜单的权限:', missing)
else:
    print('\n全部权限标识匹配成功')

conn.commit()
cur.close()
conn.close()
