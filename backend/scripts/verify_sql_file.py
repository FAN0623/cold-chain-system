# -*- coding: utf-8 -*-
"""在临时库 coldchain_schema_check 实跑建表，验证 coldchain_schema.sql 可执行（按行解析）"""
import pymysql

path = 'D:/multi-category-cold-chain-transportation-system/docs/coldchain_schema.sql'
lines = open(path, encoding='utf-8').read().splitlines()

stmts = []
buf = []
for ln in lines:
    if not ln.strip() or ln.lstrip().startswith('--'):
        continue
    buf.append(ln)
    if ln.rstrip().endswith(';'):
        stmts.append('\n'.join(buf))
        buf = []

bad = [s for s in stmts if not s.lstrip().startswith('CREATE TABLE')]
print('total stmts:', len(stmts), '| non-CREATE-TABLE:', len(bad))
for s in bad[:5]:
    print('---', s[:120])

conn = pymysql.connect(host='127.0.0.1', user='root', password='123456', charset='utf8mb4')
cur = conn.cursor()
cur.execute('DROP DATABASE IF EXISTS coldchain_schema_check')
cur.execute('CREATE DATABASE coldchain_schema_check DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci')
cur.execute('USE coldchain_schema_check')
ok = 0
for s in stmts:
    cur.execute(s)
    ok += 1
cur.execute('SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=%s', ('coldchain_schema_check',))
n = cur.fetchone()[0]
cur.execute('DROP DATABASE coldchain_schema_check')
cur.close()
conn.close()
print('executed ok:', ok, '| tables in tmp db:', n)
assert ok == 29 and n == 29, 'SQL 文件执行验证失败'
print('VERIFY_PASS')
