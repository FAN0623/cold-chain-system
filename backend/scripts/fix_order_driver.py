import pymysql

c = pymysql.connect(host='localhost', user='root', password='123456', database='coldchain')
cur = c.cursor()
# 运输中运单指派给司机 driver1（user_id=2）
cur.execute("UPDATE t_transport_order SET driver_id=2, driver_name='张师傅' WHERE order_no='CC20260923002'")
c.commit()
print('updated rows:', cur.rowcount)
cur.execute("SELECT id, order_no, driver_id, driver_name, status FROM t_transport_order")
for row in cur.fetchall():
    print(row)
