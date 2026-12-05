# -*- coding: utf-8 -*-
"""检查 coldchain 库当前状态：表数、各表行数"""
import pymysql

conn = pymysql.connect(host='127.0.0.1', user='root', password='123456',
                       database='coldchain', charset='utf8mb4')
cur = conn.cursor()
cur.execute("""
SELECT table_name, table_rows FROM information_schema.tables
WHERE table_schema='coldchain' AND table_type='BASE TABLE'
ORDER BY table_name
""")
rows = cur.fetchall()
print('tables:', len(rows))
total = 0
for t, r in rows:
    cur.execute('SELECT COUNT(*) FROM `%s`' % t)
    n = cur.fetchone()[0]
    total += n
    flag = '  <-- 空!' if n == 0 else ''
    print('%-24s %6d%s' % (t, n, flag))
print('TOTAL ROWS:', total)
cur.close()
conn.close()
