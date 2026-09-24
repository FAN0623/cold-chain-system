# -*- coding: utf-8 -*-
"""
多品类冷链运输系统 - 数据库初始化脚本
执行 backend/sql/schema.sql（建库 + 建表），种子数据由后端启动时自动初始化。
用法：python init-db.py
"""
import os
import sys

try:
    import pymysql
except ImportError:
    print("[ERROR] 缺少 pymysql，请先执行: python -m pip install pymysql")
    sys.exit(1)

SQL_FILE = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "sql", "schema.sql")

HOST = os.environ.get("DB_HOST", "127.0.0.1")
PORT = int(os.environ.get("DB_PORT", "3306"))
USER = os.environ.get("DB_USER", "root")
PASSWORD = os.environ.get("DB_PASSWORD", "123456")


def main():
    if not os.path.exists(SQL_FILE):
        print(f"[ERROR] 找不到 schema.sql: {SQL_FILE}")
        sys.exit(1)
    with open(SQL_FILE, "r", encoding="utf-8") as f:
        sql = f.read()

    # 按语句切分执行（忽略注释行与空行）
    statements = []
    for stmt in sql.split(";"):
        cleaned = "\n".join(line for line in stmt.splitlines()
                            if line.strip() and not line.strip().startswith("--"))
        if cleaned.strip():
            statements.append(cleaned.strip())

    conn = pymysql.connect(host=HOST, port=PORT, user=USER, password=PASSWORD, charset="utf8mb4")
    try:
        with conn.cursor() as cur:
            for stmt in statements:
                cur.execute(stmt)
        conn.commit()
        print(f"[OK] 数据库初始化完成，共执行 {len(statements)} 条语句 -> coldchain")
    except Exception as e:
        conn.rollback()
        print(f"[ERROR] 执行失败: {e}")
        sys.exit(1)
    finally:
        conn.close()


if __name__ == "__main__":
    main()
