import pymysql

c = pymysql.connect(host='localhost', user='root', password='123456', database='coldchain')
cur = c.cursor()

# 司机演示账号：复用 admin 的密码哈希（同为 123456）
cur.execute("SELECT password FROM sys_user WHERE username='admin'")
admin_pwd = cur.fetchone()[0]
cur.execute("SELECT COUNT(*) FROM sys_user WHERE username='driver1'")
if cur.fetchone()[0] == 0:
    cur.execute(
        "INSERT INTO sys_user (username, password, real_name, status, create_by, create_time, update_time, deleted) "
        "VALUES ('driver1', %s, '张师傅', 1, 1, NOW(), NOW(), 0)", (admin_pwd,))
    user_id = cur.lastrowid
    cur.execute("SELECT id FROM sys_role WHERE role_code='DRIVER'")
    role_id = cur.fetchone()[0]
    cur.execute("INSERT INTO sys_user_role (user_id, role_id) VALUES (%s, %s)", (user_id, role_id))
    print('driver user created, id =', user_id)
else:
    print('driver user exists')

# DRIVER 角色授权菜单：工作台 + 物流温控目录 + 运输调度 + 发运/完成按钮 + 实时监控
cur.execute("SELECT id FROM sys_role WHERE role_code='DRIVER'")
role_id = cur.fetchone()[0]
menu_paths = ['/dashboard', '/monitor', '/monitor/order', '/monitor/live']
cur.execute("SELECT id, path, perms FROM sys_menu WHERE deleted=0 AND (path IN (%s,%s,%s,%s) OR perms IN ('order:start','order:complete'))", tuple(menu_paths))
menus = cur.fetchall()
granted = 0
for menu_id, path, perms in menus:
    cur.execute("SELECT COUNT(*) FROM sys_role_menu WHERE role_id=%s AND menu_id=%s", (role_id, menu_id))
    if cur.fetchone()[0] == 0:
        cur.execute("INSERT INTO sys_role_menu (role_id, menu_id) VALUES (%s, %s)", (role_id, menu_id))
        granted += 1
print('menu granted:', granted, 'total menus:', len(menus))
c.commit()
