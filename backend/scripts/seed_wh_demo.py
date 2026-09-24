# -*- coding: utf-8 -*-
"""M3 仓储管理员演示账号 + food 品类菜单授权（幂等）"""
import pymysql

c = pymysql.connect(host='localhost', user='root', password='123456', database='coldchain', charset='utf8mb4')
cur = c.cursor()

# 1. 创建 wh1 用户（复用 admin 的 BCrypt 哈希）
cur.execute("SELECT password FROM sys_user WHERE username='admin'")
admin_pwd = cur.fetchone()[0]
cur.execute("SELECT COUNT(*) FROM sys_user WHERE username='wh1'")
if cur.fetchone()[0] == 0:
    cur.execute(
        "INSERT INTO sys_user (username, password, real_name, status, create_by, create_time, update_time, deleted) "
        "VALUES ('wh1', %s, '仓储管理员', 1, 1, NOW(), NOW(), 0)", (admin_pwd,))
    user_id = cur.lastrowid
    cur.execute("SELECT id FROM sys_role WHERE role_code='WAREHOUSE'")
    role_id = cur.fetchone()[0]
    cur.execute("INSERT INTO sys_user_role (user_id, role_id) VALUES (%s, %s)", (user_id, role_id))
    print('wh1 created, id =', user_id)
else:
    print('wh1 exists')

# 2. WAREHOUSE 角色授权：工作台 + 食品溯源全部菜单（不含系统管理/物流温控/药品）
cur.execute("SELECT id FROM sys_role WHERE role_code='WAREHOUSE'")
role_id = cur.fetchone()[0]
cur.execute("SELECT id, path, perms, menu_name FROM sys_menu WHERE deleted=0 AND (path='/dashboard' OR category_code='food')")
menus = cur.fetchall()
granted = 0
for menu_id, path, perms, name in menus:
    cur.execute("SELECT COUNT(*) FROM sys_role_menu WHERE role_id=%s AND menu_id=%s", (role_id, menu_id))
    if cur.fetchone()[0] == 0:
        cur.execute("INSERT INTO sys_role_menu (role_id, menu_id) VALUES (%s, %s)", (role_id, menu_id))
        granted += 1
print('menus granted:', granted, 'total:', len(menus))
c.commit()

# 3. 校验
cur.execute("SELECT username, real_name FROM sys_user WHERE username IN ('admin','qa1','wh1','driver1')")
for row in cur.fetchall():
    print(row)
