import pymysql

c = pymysql.connect(host='localhost', user='root', password='123456', database='coldchain')
cur = c.cursor()
cur.execute("SHOW TABLES LIKE 't_%'")
tables = [r[0] for r in cur.fetchall()]
for t in tables:
    cur.execute(f"SHOW COLUMNS FROM `{t}`")
    cols = {r[0] for r in cur.fetchall()}
    missing = []
    for col, ddl in (('create_by', 'bigint DEFAULT NULL'), ('update_by', 'bigint DEFAULT NULL')):
        if col not in cols:
            missing.append(f'ADD COLUMN `{col}` {ddl}')
    if missing:
        cur.execute(f"ALTER TABLE `{t}` {', '.join(missing)}")
        print(f'{t}: added {", ".join(m.split()[1] for m in missing)}')
    else:
        print(f'{t}: ok')
c.commit()
