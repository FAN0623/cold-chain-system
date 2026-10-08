# -*- coding: utf-8 -*-
"""修正 t_validation_report.conclusion 列宽（varchar(10) -> varchar(20)），前端/实体使用 UNQUALIFIED 需要 11 字符"""
import pymysql
c = pymysql.connect(host='localhost', user='root', password='123456', database='coldchain', charset='utf8mb4')
cur = c.cursor()
cur.execute("SHOW FULL COLUMNS FROM t_validation_report LIKE 'conclusion'")
r = cur.fetchone()
print('Field=%s Type=%s Null=%s Default=%s Extra=%s' % (r[0], r[1], r[2], r[4], r[5]))
cur.execute('ALTER TABLE t_validation_report MODIFY COLUMN conclusion VARCHAR(20) DEFAULT \'PENDING\'')
c.commit()
cur.execute("SHOW FULL COLUMNS FROM t_validation_report LIKE 'conclusion'")
r = cur.fetchone()
print('AFTER: Field=%s Type=%s Null=%s Default=%s Extra=%s' % (r[0], r[1], r[2], r[4], r[5]))
