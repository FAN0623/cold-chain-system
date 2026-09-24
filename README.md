# 多品类冷链运输系统（Cold Chain OS）

> 冷链物流温控（058）/ 药品冷链合规（067）/ 食品冷链溯源（074）三域合一的企业级前后端分离项目。
> 定位：**真实上线交付**，非演示项目——公共底座 + 品类可插拔架构，新增品类零改动公共代码；岗位驱动多角色协同 + 数据权限 + 按钮级权限。

---

## 一、项目概览

| 项目 | 说明 |
| --- | --- |
| 项目名称 | 多品类冷链运输系统（Cold Chain OS） |
| 形态 | 前后端分离：Vue 3 前端 + Spring Boot 4 REST API |
| 已接入品类 | transport（物流温控）/ drug（药品合规）/ food（食品溯源） |
| 数据库 | MySQL 8 · 29 张业务表 |
| 演示角色 | ADMIN / DRIVER / QA / WAREHOUSE 四类账号协同 |
| 架构核心 | **公共底座 + 品类可插拔**（新增品类零改动公共代码） |

三个题目对应关系：

| 题目 | 品类 | 业务域 | 状态 |
| --- | --- | --- | --- |
| 058 冷链物流温控 | transport | 设备 / 实时监控 / 预警 / 调度 / 报表 | ✅ M1 已闭环 |
| 067 药品冷链合规 | drug | 批次 / 合规检查 / 追溯码 / 验证报告 / 偏差 | ✅ M2 已闭环 |
| 074 食品冷链溯源 | food | 产地 / 节点 / 追溯链 / 终端 / 消费者扫码 | ✅ M3 已闭环 |

---

## 二、技术栈

| 端 | 技术 | 版本/说明 |
| --- | --- | --- |
| 后端 | Java | JDK 17（LTS，与构建/部署一致） |
| 后端 | Spring Boot | 4.0.8 |
| 后端 | Spring Security | 7（JWT 无状态认证 + RBAC 授权） |
| 后端 | MyBatis-Plus | 3.5.17（`mybatis-plus-spring-boot4-starter` + `mybatis-plus-jsqlparser` 分页） |
| 后端 | JWT | jjwt 0.12.6 |
| 后端 | JSON | Jackson 3（`tools.jackson.databind`，Boot4 默认） |
| 后端 | 缓存 | Redis（登录态 / 刷新令牌 / 最新温度） |
| 后端 | 实时推送 | SSE（Server-Sent Events，实时温度监控） |
| 后端 | 定时任务 | `@Scheduled`（温度采集 / 预警引擎 / 轨迹模拟） |
| 前端 | 框架 | Vue 3 + Vite 5 |
| 前端 | UI | Element Plus（雪花冰蓝通体画布 + 卡片 hover 浮现风格） |
| 前端 | 状态 | Pinia |
| 前端 | 路由 | Vue Router（登录后按角色动态挂载） |
| 前端 | HTTP | Axios（统一拦截 / JWT 注入 / 刷新重试） |
| 前端 | 图表 | ECharts（温度趋势 / 轨迹 / 报表圆环） |
| 前端 | 权限 | `v-permission` 按钮级指令 + 动态菜单 |

---

## 三、架构设计

### 3.1 分层架构

```
frontend (Vue3)                     backend (Spring Boot 4)
┌───────────────────┐              ┌───────────────────────────────┐
│ 雪花通体画布 UI     │   /api/rest  │  Security 层：JWT过滤器 + RBAC   │
│ 动态路由/菜单       │ ───────────► │  ┌─ system  系统管理（用户/角色/   │
│ v-permission 按钮   │              │  │          菜单/字典/品类）      │
│ ECharts 可视化      │              │  ├─ base    公共底座（设备/监控/   │
│ SSE 实时温度        │ ◄─────────── │  │          预警/调度/报表）      │
└───────────────────┘    JSON/SSE    │  ├─ drug    M2 药品合规业务模块    │
                                    │  ├─ food    M3 食品溯源业务模块    │
                                    │  └─ config  安全/Redis/MP/种子     │
                                    └───────────────────────────────┘
```

### 3.2 品类可插拔核心机制

- **品类注册**：`t_category` 表配置化（编码 / 名称 / 默认温区 / 预警参数 / 前端路由），运行时启停
- **菜单隔离**：每个品类一个目录节点（`category_code` 标记），子菜单/按钮权限按品类挂载
- **模块隔离**：品类业务代码独立成包 `com.coldchain.{base,drug,food}`，公共能力（设备/温度/预警）沉淀在 `base` 供各品类复用
- **零改动接入**：新增品类只需 ① 注册 `t_category` ② 建业务表 ③ 写 `com.coldchain.xxx` 包 ④ 挂菜单——**公共代码零修改**

```
                 ┌──────────────────────── 公共底座 base ────────────────────────┐
                 │ 设备管理 │ 温度采集 │ 实时监控(SSE) │ 预警引擎 │ 报表聚合        │
                 └──────────────────────────────────────────────────────────────┘
                                  ▲ 复用           ▲ 复用           ▲ 复用
              ┌───────────────────┴────┐  ┌────────┴────────┐  ┌──┴──────────────────┐
              │ transport 物流温控      │  │ drug 药品合规     │  │ food 食品溯源        │
              │ 运单/轨迹/司机数据权限   │  │ 批次/追溯码/审批  │  │ 产地/节点/扫码H5     │
              └────────────────────────┘  └─────────────────┘  └─────────────────────┘
```

### 3.3 权限模型（岗位驱动）

- **认证**：JWT（access + refresh 双令牌，Redis 存储，失败锁定）
- **授权**：RBAC（用户-角色-菜单），后端 `@PreAuthorize` + 前端 `v-permission` 双重控制
- **数据权限**：司机仅见本人运单（`driver_id` 过滤）
- **角色矩阵**：

| 角色 | 账号 | 可见范围 | 定位 |
| --- | --- | --- | --- |
| ADMIN 系统管理员 | admin/123456 | 全部 | 框架与全局运维 |
| DRIVER 司机/配送员 | driver1/123456 | 工作台 + 物流温控（仅本人运单） | 一线配送 |
| QA 质量合规专员 | qa1/123456 | 工作台 + 药品合规 | 药品合规由 QA 管理 |
| WAREHOUSE 仓储管理员 | wh1/123456 | 工作台 + 食品溯源 | 食品溯源由仓储管理 |

> 设计原则：**每个品类的日常业务由对应业务角色操作，管理员只做框架维护**，符合真实企业分工。

---

## 四、数据库设计（29 张表）

| 域 | 表 | 说明 |
| --- | --- | --- |
| 系统 M0 | sys_user / sys_role / sys_user_role / sys_menu / sys_role_menu / sys_dict_type / sys_dict_data / sys_category | 用户、RBAC、字典、品类配置 |
| 公共底座 M1 | t_device / t_temp_record / t_warning_rule / t_warning_record / t_warning_handle_log / t_transport_order / t_gps_point / t_device_maintenance | 设备、温度、预警、运单、轨迹 |
| 药品 M2 | t_drug_batch / t_traceability_code / t_compliance_check / t_validation_report / t_temperature_deviation | 批次、追溯码、检查、验证、偏差 |
| 食品 M3 | t_origin_base / t_logistics_node / t_food_batch / t_retail_terminal / t_scan_record | 产地、节点、批次、终端、扫码留痕 |

建表脚本：`backend/sql/schema.sql`（19 张基础表）+ `backend/scripts/init_drug.py` / `init_food.py`（品类表 + 种子数据，幂等）。

---

## 五、功能清单

### M0 系统底座（已完成）

- [x] JWT 认证：登录 / 刷新 / 登出 / 登录失败锁定
- [x] 动态路由：登录后按角色加载菜单树（含品类目录）
- [x] 按钮级权限：后端 `@PreAuthorize` + 前端 `v-permission`
- [x] 系统管理：用户 / 角色 / 菜单 / 字典 / 品类（CRUD + 角色授权）
- [x] 品类框架：`t_category` 配置化，运行时启停
- [x] 统一返回 / 全局异常 / 参数校验 / 审计字段 / 逻辑删除

### M1 物流温控（transport，公共底座，已完成）

- [x] 温控设备管理：CRUD / 温区覆盖 / 启停维修
- [x] 温度采集模拟器：`@Scheduled` 15s 采集 + 随机游走 + 超温状态机（`simulator-enabled` 开关，真实设备接入仅换实现）
- [x] 实时温度监控：SSE 推送 + 轮询兜底 + 超温卡片高亮
- [x] 预警引擎：规则三级（设备级 > 品类级 > 默认）/ 持续达阈值自动生成 / 处置闭环（关闭 / 误报 / 升级 + 日志）
- [x] 运输调度：运单全生命周期（待调度→待发运→运输中→完成/异常）+ 轨迹模拟（30s 插值点）
- [x] 温度报表：按天×设备聚合（合格率 / 超温数）+ ECharts 趋势图

### M2 药品合规（drug，已完成）

- [x] 药品批次管理：CRUD + 效期临期/过期自动标红 + 存放环境温控摘要（实时判定达标/超标）
- [x] 合规检查：检查单（入库/出库/运输）+ 温控自动判定 + 人工确认
- [x] 电子追溯码：按批次批量生成（一药一码）+ 状态机（未激活→流通中→已核销）+ 扫码溯源
- [x] 冷链验证报告：编制 → 质量负责人审批 → 生效（批准自动转合格结论，记录审批人/时间）
- [x] 温度偏差管理：登记 → 评估（CAPA 措施）→ 关闭闭环

### M3 食品溯源（food，已完成）

- [x] 产地管理：CRUD + 启停（产地停用导致追溯链断链）
- [x] 物流节点：链路顺序（产地→冷库→中转→终端）+ 启停断链检查
- [x] 食品批次与追溯链：批次台账 + 追溯链组装 + 断链自动标注
- [x] 零售终端：台账 + 接入申请 → 审批通过/驳回 → 启用闭环
- [x] 消费者扫码溯源：`/scan/{码}` 免登录 H5（移动端适配），扫码即查全链路 + 自动留痕
- [x] 溯源报表：产地覆盖率 / 追溯链完整率 / 节点启用数 + ECharts 圆环

### 权限串速查

| 域 | 权限串 |
| --- | --- |
| 设备 | `device:list/add/edit/delete` |
| 监控 | `monitor:live` |
| 预警 | `warning:list/handle/rule` |
| 运单 | `order:list/add/edit/dispatch/start/complete` |
| 报表 | `report:list` |
| 药品 | `drug:batch/check/trace/validation/deviation` 的 `list/add/edit/delete/confirm/scan/approve/evaluate/close` |
| 食品 | `food:origin/node/batch/terminal` 的 `list/add/edit/delete/audit` + `food:report:list` |

---

## 六、快速启动

### 6.1 环境要求

| 依赖 | 版本 |
| --- | --- |
| JDK | 17（IDEA 项目 SDK 与 Maven 编译目标一致） |
| Maven | 3.9+（`mvn` 在 PATH） |
| Node.js | 18+ |
| MySQL | 8.0（root/123456，字符集 utf8mb4） |
| Redis | 任意版本（db0） |

### 6.2 启动步骤

```bash
# 1. 初始化数据库（建库建表；品类种子由后端启动自动插入）
python backend/scripts/init-db.py
python backend/scripts/init_drug.py     # M2 药品表 + 种子
python backend/scripts/init_food.py     # M3 食品表 + 种子

# 2. 启动后端（8080）
cd backend && mvn spring-boot:run

# 3. 启动前端（5173，已代理 /api → 8080）
cd frontend && npm install && npm run dev

# 4. 访问
# 后台系统：http://localhost:5173
# 消费者扫码（免登录）：http://localhost:5173/scan/FB2026090101
```

### 6.3 演示账号

| 账号 | 密码 | 角色 | 可见范围 |
| --- | --- | --- | --- |
| admin | 123456 | 系统管理员 | 全部（框架运维） |
| qa1 | 123456 | 质量合规专员 | 工作台 + 药品合规 |
| wh1 | 123456 | 仓储管理员 | 工作台 + 食品溯源 |
| driver1 | 123456 | 司机 | 工作台 + 物流温控（仅本人运单） |

> 提示：`driver1 / qa1 / wh1` 复用 admin 的 BCrypt 哈希创建，由 `backend/scripts/seed_*_demo.py` 维护（幂等）。

---

## 七、品类扩展指南（新增第 4 个品类）

以新增 `cosmetics`（美妆冷链）为例：

1. **注册品类**：`t_category` 插入一行（category_code=cosmetics、默认温区、预警参数、前端路由 `/cosmetics`）
2. **建业务表**：按品类域设计表（如 `t_cosmetics_batch`），可复用 `t_device` / `t_temp_record` 公共底座
3. **写业务包**：新建 `com.coldchain.cosmetics`（entity/mapper/service/controller），权限串 `cosmetics:*`
4. **挂菜单**：在 `DataInitializer` 增加 `ensureM4Menus()`，目录节点 `category_code=cosmetics`
5. **建角色/账号**：为品类建业务角色与演示账号（沿用 RBAC 授权）
6. **前端页面**：`views/cosmetics/**` + `api/cosmetics.js`

**全程公共代码零修改**——这是本项目"品类可插拔"的验收标准。

---

## 八、核心业务闭环

| 闭环 | 链路 |
| --- | --- |
| 超温预警 | 采集(15s) → 持续超阈值(60s) → 生成预警 → 处置(关闭/误报/升级) → 日志留痕 |
| 药品追溯 | 批次登记 → 批量生成追溯码 → 扫码激活(未激活→流通中) → 销售核销(已核销) |
| 验证报告 | 编制(待审批) → 质量负责人审批(通过/驳回) → 生效(自动转合格+审批人) |
| 食品追溯 | 产地登记 → 批次关联产地 → 节点链路 → 消费者扫码 → 断链自动检查 → 扫码留痕 |
| 终端接入 | 提交申请(待接入) → 审批通过 → 启用 → 进入追溯链路 |

---

## 九、上线待办（持续增强）

- [ ] 真实设备接入：Modbus TCP / 4G DTU 协议适配（替换模拟采集器实现）
- [ ] 通知渠道：短信 / 邮件（超温第一时间触达值班人）
- [ ] 报表导出：EasyExcel（温度报表 / 溯源报告 Excel 留档）
- [ ] 轨迹地图：运单轨迹接高德地图底图
- [ ] 部署交付：Docker Compose 一键起 + Nginx 反代 + HTTPS + 配置分离 + 备份脚本
- [ ] 大屏看板：监控中心大屏模式

---

## 十、常见问题（排障记录）

| 现象 | 原因 / 解法 |
| --- | --- |
| IDEA 报 `SpringApplication` 无法解析 | 改过 pom / 切过 JDK 后未重新导入：Maven 面板 Reload，必要时 Invalidate Caches |
| IDEA 项目 SDK 需为 17 | `.idea/misc.xml` 已配置 `JDK_17` + SDK `17`（ms-17.0.17） |
| 报表 SQL 报 only_full_group_by | GROUP BY 与 SELECT 字段须一致（已修复，见 ReportController） |
| 修改预警阈值不生效 | 阈值在 `t_category.warn_defaults`，UPDATE 必须走 Python 脚本（PowerShell 引号会吞 SQL） |
| 登录后空白页 | 清 localStorage 并刷新（路由缓存）；Edge 需硬刷新 |
| 后端重启方法 | 查 8080 占用进程 → Stop-Process → `mvn spring-boot:run`（日志在 backend/target/boot.log） |
| 数据库改表 | 一律使用 `backend/scripts/*.py`（pymysql），不用手工 SQL |

---

## 十一、提交规范

- 提交前：后端删除 `target/`，前端删除 `node_modules/` 与 `dist/`，避免提交体积过大
- 根目录 `.gitignore` 已排除：`backend/target`、`frontend/node_modules`、`frontend/dist`、`.idea`、日志
- 提交信息建议：`feat: xxx` / `fix: xxx` / `docs: xxx`

---

## 十二、目录结构

```
├── README.md
├── .gitignore
├── docs/
│   └── 01-功能规划与实施方案.md      # 规划 v3（含 M1/M2/M3 章节、数据模型、里程碑）
├── backend/                          # Spring Boot 后端（8080）
│   ├── pom.xml
│   ├── sql/schema.sql                # 19 张基础表
│   ├── scripts/                      # 建库/修复/种子 Python 脚本（幂等）
│   └── src/main/java/com/coldchain/
│       ├── ColdChainApplication.java
│       ├── common/                   # 统一返回/异常/基类
│       ├── config/                   # Security/Redis/MyBatisPlus/种子
│       ├── security/                 # JWT 过滤器/登录/权限工具
│       ├── system/                   # 用户/角色/菜单/字典/品类
│       ├── base/                     # M1 公共底座（设备/监控/预警/调度/报表）
│       ├── drug/                     # M2 药品合规业务模块
│       └── food/                     # M3 食品溯源业务模块
└── frontend/                         # Vue 3 前端（5173）
    └── src/
        ├── api/                      # axios 封装 + 各模块接口
        ├── router/                   # 静态路由 + 动态路由
        ├── stores/                   # Pinia（user）
        ├── directives/               # v-permission
        ├── layout/                   # 通体画布布局
        ├── theme.css                 # 雪花冰蓝主题
        └── views/                    # login/dashboard/system/monitor/drug/food/scan
```
