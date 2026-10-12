# -*- coding: utf-8 -*-
"""幂等给 t_warning_record 增加 email_sent / email_sent_time 列"""
import pymysql

conn = pymysql.connect(host='127.0.0.1', user='root', password='123456',
                       database='coldchain', charset='utf8mb4')
cur = conn.cursor()

def has_col(table, col):
    cur.execute("SELECT COUNT(*) FROM information_schema.columns "
                "WHERE table_schema='coldchain' AND table_name=%s AND column_name=%s",
                (table, col))
    return cur.fetchone()[0] > 0

if not has_col('t_warning_record', 'email_sent'):
    cur.execute("ALTER TABLE t_warning_record ADD COLUMN email_sent TINYINT DEFAULT 0 COMMENT '是否已发送超温邮件提醒(0否/1是)' AFTER `status`")
    print('added email_sent')
else:
    print('email_sent exists')

if not has_col('t_warning_record', 'email_sent_time'):
    cur.execute("ALTER TABLE t_warning_record ADD COLUMN email_sent_time DATETIME DEFAULT NULL COMMENT '邮件发送时间' AFTER `email_sent`")
    print('added email_sent_time')
else:
    print('email_sent_time exists')

conn.commit()
cur.execute("SELECT COUNT(*) FROM t_warning_record WHERE email_sent=0 OR email_sent IS NULL")
print('pending warnings:', cur.fetchone()[0])
cur.close()
conn.close()
