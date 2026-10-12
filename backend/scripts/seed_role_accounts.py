# -*- coding: utf-8 -*-
"""为 5 个此前无账号的角色补建演示账号（幂等）：operator1/monitor1/devmgr1/approver1
密码 123456（复用系统内 BCrypt 哈希）"""
import pymysql

conn = pymysql.connect(host='127.0.0.1', user='root', password='123456',
                       database='coldchain', charset='utf8mb4')
cur = conn.cursor()

PW = '$2a$10$qjzheKK2cJQN5YGhs.XVP.vTP7C7hNtocLFIBkyayJftgQmZyM4kK'

ACCOUNTS = [
    ('operator1', '运营主管', 'OPERATOR'),
    ('monitor1', '温控监控员', 'MONITOR'),
    ('devmgr1', '设备管理员', 'DEVICE_MGR'),
    ('approver1', '审批人', 'APPROVER'),
]

for username, real_name, role_code in ACCOUNTS:
    cur.execute("SELECT id FROM sys_user WHERE username=%s AND deleted=0", (username,))
    row = cur.fetchone()
    if row:
        user_id = row[0]
        print('%-10s 已存在 id=%s' % (username, user_id))
    else:
        cur.execute("""INSERT INTO sys_user (username, password, real_name, status, remark, create_time, update_time, deleted)
                       VALUES (%s, %s, %s, 1, '演示账号', NOW(), NOW(), 0)""",
                    (username, PW, real_name))
        user_id = cur.lastrowid
        print('%-10s 新建 id=%s' % (username, user_id))
    cur.execute("SELECT id FROM sys_role WHERE role_code=%s AND deleted=0", (role_code,))
    role_id = cur.fetchone()[0]
    cur.execute("SELECT COUNT(*) FROM sys_user_role WHERE user_id=%s AND role_id=%s", (user_id, role_id))
    if cur.fetchone()[0] == 0:
        cur.execute("INSERT INTO sys_user_role (user_id, role_id) VALUES (%s, %s)", (user_id, role_id))
        print('   绑定角色 %s' % role_code)

conn.commit()
cur.close()
conn.close()
print('done')
