# -*- coding: utf-8 -*-
"""导出全部表 SHOW CREATE TABLE DDL，构造 +table-put 的 --sheets/--styles 载荷"""
import json
import pymysql

conn = pymysql.connect(host='127.0.0.1', user='root', password='123456',
                       database='coldchain', charset='utf8mb4')
cur = conn.cursor()
cur.execute("""
SELECT table_name FROM information_schema.tables
WHERE table_schema='coldchain' AND table_type='BASE TABLE'
ORDER BY table_name
""")
tables = [r[0] for r in cur.fetchall()]

rows = []
for t in tables:
    cur.execute("SHOW CREATE TABLE `%s`" % t)
    ddl = cur.fetchone()[1]
    rows.append([t, ddl])
cur.close()
conn.close()

print('tables:', len(rows))
print('max ddl chars:', max(len(r[1]) for r in rows))

payload = {
    "sheets": [{
        "name": "SQL文档",
        "columns": ["表名", "建表SQL（CREATE TABLE）"],
        "data": rows,
        "dtypes": {"表名": "object", "建表SQL（CREATE TABLE）": "object"},
        "formats": {"表名": "@", "建表SQL（CREATE TABLE）": "@"},
    }]
}
styles = {
    "styles": [{
        "name": "SQL文档",
        "cell_styles": [{
            "range": "A1:B1",
            "font_weight": "bold",
            "font_size": 11,
            "font_color": "#FFFFFF",
            "background_color": "#5C8FA8",
            "horizontal_alignment": "center",
            "vertical_alignment": "middle",
            "word_wrap": "auto-wrap"
        }],
        "col_sizes": [{"range": "A:A", "size": 120}, {"range": "B:B", "size": 760}],
        "row_sizes": [{"range": "1:1", "size": 30}],
        "freeze": {"rows": 1}
    }]
}

with open('D:/multi-category-cold-chain-transportation-system/docs/sql_sheets.json',
          'w', encoding='utf-8') as f:
    json.dump(payload, f, ensure_ascii=False)
with open('D:/multi-category-cold-chain-transportation-system/docs/sql_styles.json',
          'w', encoding='utf-8') as f:
    json.dump(styles, f, ensure_ascii=False)
print('payload written')
