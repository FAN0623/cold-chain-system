import pymysql

c = pymysql.connect(host='localhost', user='root', password='123456', database='coldchain')
cur = c.cursor()
cur.execute("SELECT menu_name, path, perms, menu_type FROM sys_menu WHERE category_code='drug' ORDER BY sort, menu_type")
for row in cur.fetchall():
    print(row)
