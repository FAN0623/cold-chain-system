import pymysql

c = pymysql.connect(host='localhost', user='root', password='123456', database='coldchain')
cur = c.cursor()
cur.execute("ALTER TABLE t_transport_order ADD COLUMN min_temp decimal(6,2) DEFAULT NULL COMMENT '要求温区下限' AFTER goods_qty")
cur.execute("ALTER TABLE t_transport_order ADD COLUMN max_temp decimal(6,2) DEFAULT NULL COMMENT '要求温区上限' AFTER min_temp")
cur.execute("UPDATE t_transport_order SET min_temp=-18, max_temp=8 WHERE category_code='transport'")
c.commit()
cur.execute('SHOW COLUMNS FROM t_transport_order')
for row in cur.fetchall():
    print(row[0], row[1])
