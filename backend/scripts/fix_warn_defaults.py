import pymysql

c = pymysql.connect(host='localhost', user='root', password='123456', database='coldchain')
cur = c.cursor()
cur.execute(
    "UPDATE t_category SET warn_defaults=%s WHERE category_code=%s",
    ('{"durationSec":60,"level":"HIGH"}', 'transport'))
cur.execute(
    "UPDATE t_category SET warn_defaults=%s WHERE category_code=%s",
    ('{"durationSec":120,"level":"CRITICAL"}', 'drug'))
c.commit()
cur.execute('SELECT category_code, warn_defaults FROM t_category')
for row in cur.fetchall():
    print(row)
