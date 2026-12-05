# -*- coding: utf-8 -*-
"""导出 coldchain 库全部表结构到 JSON（供生成 Excel）"""
import json
import pymysql

conn = pymysql.connect(host='127.0.0.1', user='root', password='123456',
                       database='coldchain', charset='utf8mb4')
cur = conn.cursor()

cur.execute("""
SELECT table_name, table_comment, engine, table_rows
FROM information_schema.tables
WHERE table_schema='coldchain' AND table_type='BASE TABLE'
ORDER BY table_name
""")
tables = cur.fetchall()

result = []
for t in tables:
    name, comment, engine, rows = t
    cur.execute("""
    SELECT column_name, column_type, is_nullable, column_default, column_key, extra, column_comment
    FROM information_schema.columns
    WHERE table_schema='coldchain' AND table_name=%s
    ORDER BY ordinal_position
    """, (name,))
    cols = [{
        'name': r[0], 'type': r[1], 'nullable': r[2], 'default': r[3],
        'key': r[4], 'extra': r[5], 'comment': r[6]
    } for r in cur.fetchall()]
    cur.execute("""
    SELECT index_name, GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ','), non_unique
    FROM information_schema.statistics
    WHERE table_schema='coldchain' AND table_name=%s
    GROUP BY index_name, non_unique
    """, (name,))
    idx = [{'name': r[0], 'cols': r[1], 'unique': r[2] == 0} for r in cur.fetchall()]
    result.append({'table': name, 'comment': comment, 'engine': engine,
                   'rows': rows, 'columns': cols, 'indexes': idx})

with open('D:/multi-category-cold-chain-transportation-system/docs/db_schema_dump.json',
          'w', encoding='utf-8') as f:
    json.dump(result, f, ensure_ascii=False, indent=1)

print('tables:', len(result), 'total columns:', sum(len(t['columns']) for t in result))
for t in result:
    print('  %-24s %-16s cols=%d idx=%d rows=%s' % (t['table'], t['comment'] or '', len(t['columns']), len(t['indexes']), t['rows']))
cur.close()
conn.close()
