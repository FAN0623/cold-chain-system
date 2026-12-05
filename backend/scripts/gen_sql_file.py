# -*- coding: utf-8 -*-
"""生成 coldchain 全库建表 SQL 脚本（部署可直接执行）"""
import pymysql

conn = pymysql.connect(host='127.0.0.1', user='root', password='123456',
                       database='coldchain', charset='utf8mb4')
cur = conn.cursor()
cur.execute("SELECT schema_name FROM information_schema.schemata WHERE schema_name='coldchain'")
if not cur.fetchone():
    raise SystemExit('coldchain 库不存在')
cur.execute("""
SELECT table_name FROM information_schema.tables
WHERE table_schema='coldchain' AND table_type='BASE TABLE'
ORDER BY table_name
""")
tables = [r[0] for r in cur.fetchall()]

lines = [
    '-- ============================================================',
    '-- 多品类冷链运输系统 · 全量建表脚本（coldchain）',
    '-- 生成时间：2026-10-12  （来源：SHOW CREATE TABLE 实时导出）',
    '-- 共 %d 张表：系统表 9 张 + 业务表 20 张' % len(tables),
    '-- 注意：密码/邮箱等敏感配置在 application.yml，不在本脚本',
    '-- ============================================================',
    'SET NAMES utf8mb4;',
    'SET FOREIGN_KEY_CHECKS = 0;',
    'DROP DATABASE IF EXISTS `coldchain`;',
    'CREATE DATABASE `coldchain` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;',
    'USE `coldchain`;',
    '',
]
for t in tables:
    cur.execute('SHOW CREATE TABLE `%s`' % t)
    ddl = cur.fetchone()[1]
    lines.append(ddl.rstrip(';') + ';')
    lines.append('')
cur.close()
conn.close()

header = lines[:]
header.append('SET FOREIGN_KEY_CHECKS = 1;')
header.append('')
# 表清单脚注
foot = [
    '-- -------------------- 表清单（%d 张） --------------------' % len(tables),
]
for i, t in enumerate(tables, 1):
    foot.append('-- %2d. %s' % (i, t))
foot.append('')
out = '\n'.join(header) + '\n'.join(foot)

path = 'D:/multi-category-cold-chain-transportation-system/docs/coldchain_schema.sql'
with open(path, 'w', encoding='utf-8') as f:
    f.write(out)
print('written:', path, 'tables:', len(tables), 'chars:', len(out))
