# -*- coding: utf-8 -*-
"""生成《冷链运输系统-数据库表结构说明.xlsx》：总览 / 字段明细 / 索引与约束"""
import json
import unicodedata
from openpyxl import Workbook
from openpyxl.styles import Alignment, Font, PatternFill, Border, Side
from openpyxl.utils import get_column_letter

with open('D:/multi-category-cold-chain-transportation-system/docs/db_schema_dump.json',
          encoding='utf-8') as f:
    tables = json.load(f)

# ---- 样式（浅色系：雪花风格，与系统 UI 相邻色调）----
HEADER_FILL = PatternFill('solid', fgColor='5C8FA8')      # 雾蓝
GROUP_FILL = PatternFill('solid', fgColor='EAF3F6')       # 极浅雾蓝
ZEBRA_FILL = PatternFill('solid', fgColor='F7FAFB')       # 浅灰蓝
TITLE_FONT = Font(name='微软雅黑', size=14, bold=True, color='2C3E50')
HEADER_FONT = Font(name='微软雅黑', size=11, bold=True, color='FFFFFF')
BODY_FONT = Font(name='微软雅黑', size=10, color='333333')
BODY_BOLD = Font(name='微软雅黑', size=10, bold=True, color='2C3E50')
CENTER = Alignment(horizontal='center', vertical='center', wrap_text=True)
LEFT = Alignment(horizontal='left', vertical='center', wrap_text=True)
THIN = Side(style='thin', color='C5D5DE')
BORDER = Border(left=THIN, right=THIN, top=THIN, bottom=THIN)


def dw(v):
    return sum(2 if unicodedata.east_asian_width(ch) in ('F', 'W') else 1 for ch in str(v or ''))


def fit(ws, widths):
    for col, w in widths.items():
        ws.column_dimensions[get_column_letter(col)].width = min(max(w, 8), 50)


def header(ws, row, headers, widths):
    for i, h in enumerate(headers, 1):
        c = ws.cell(row=row, column=i, value=h)
        c.fill, c.font, c.alignment, c.border = HEADER_FILL, HEADER_FONT, CENTER, BORDER
    fit(ws, widths)


wb = Workbook()

# ---------- Sheet1 表结构总览 ----------
ws = wb.active
ws.title = '表结构总览'
ws.merge_cells('A1:H1')
ws['A1'] = '多品类冷链运输系统 · 数据库表结构总览（coldchain 库，共 %d 张表）' % len(tables)
ws['A1'].font, ws['A1'].alignment = TITLE_FONT, CENTER
ws.row_dimensions[1].height = 28
headers = ['序号', '表名', '表注释', '引擎', '数据行数', '字段数', '索引数', '说明']
header(ws, 2, headers, {1: 6, 2: 24, 3: 20, 4: 12, 5: 10, 6: 8, 7: 8, 8: 34})
r = 3
for i, t in enumerate(tables, 1):
    row = [i, t['table'], t['comment'] or '', t['engine'], t['rows'],
           len(t['columns']), len(t['indexes']), '']
    for j, v in enumerate(row, 1):
        c = ws.cell(row=r, column=j, value=v)
        c.font, c.border = BODY_FONT, BORDER
        c.alignment = CENTER if j != 8 else LEFT
        if i % 2 == 0:
            c.fill = ZEBRA_FILL
    r += 1
ws.freeze_panes = 'A3'

# ---------- Sheet2 字段明细 ----------
ws2 = wb.create_sheet('字段明细')
ws2.merge_cells('A1:I1')
ws2['A1'] = '全部表字段明细（%d 张表 · %d 个字段）' % (len(tables), sum(len(t['columns']) for t in tables))
ws2['A1'].font, ws2['A1'].alignment = TITLE_FONT, CENTER
ws2.row_dimensions[1].height = 28
headers2 = ['表名', '序号', '字段名', '数据类型', '允许空', '默认值', '键', '额外', '字段注释']
header(ws2, 2, headers2, {1: 24, 2: 6, 3: 26, 4: 24, 5: 8, 6: 12, 7: 8, 8: 14, 9: 34})
r = 3
for t in tables:
    start = r
    for i, col in enumerate(t['columns'], 1):
        default = col['default']
        if default is None:
            default = ''
        row = [t['table'], i, col['name'], col['type'],
               '是' if col['nullable'] == 'YES' else '否', default,
               col['key'], col['extra'], col['comment'] or '']
        for j, v in enumerate(row, 1):
            c = ws2.cell(row=r, column=j, value=v)
            c.font, c.border = BODY_FONT, BORDER
            c.alignment = CENTER if j in (2, 5, 6, 7, 8) else LEFT
            if i % 2 == 0:
                c.fill = ZEBRA_FILL
        r += 1
    # 表名分组底色 + 加粗
    for rr in range(start, r):
        c = ws2.cell(row=rr, column=1)
        c.fill, c.font = GROUP_FILL, BODY_BOLD
ws2.freeze_panes = 'A3'

# ---------- Sheet3 索引与约束 ----------
ws3 = wb.create_sheet('索引与约束')
ws3.merge_cells('A1:E1')
ws3['A1'] = '索引与约束（%d 张表）' % len(tables)
ws3['A1'].font, ws3['A1'].alignment = TITLE_FONT, CENTER
ws3.row_dimensions[1].height = 28
headers3 = ['表名', '索引名', '覆盖字段', '唯一性', '说明']
header(ws3, 2, headers3, {1: 24, 2: 22, 3: 30, 4: 10, 5: 24})
r = 3
for t in tables:
    start = r
    for idx in t['indexes']:
        row = [t['table'], idx['name'], idx['cols'], '唯一' if idx['unique'] else '普通', '']
        for j, v in enumerate(row, 1):
            c = ws3.cell(row=r, column=j, value=v)
            c.font, c.border = BODY_FONT, BORDER
            c.alignment = CENTER if j == 4 else LEFT
            if r % 2 == 0:
                c.fill = ZEBRA_FILL
        r += 1
    for rr in range(start, r):
        ws3.cell(row=rr, column=1).fill, ws3.cell(row=rr, column=1).font = GROUP_FILL, BODY_BOLD
ws3.freeze_panes = 'A3'

out = 'D:/multi-category-cold-chain-transportation-system/docs/冷链运输系统_数据库表结构说明.xlsx'
wb.save(out)
print('saved:', out)
