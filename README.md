# 多品类冷链运输系统

冷链物流温控（058）/ 药品冷链合规（067）/ 食品冷链溯源（074）三域合一，**前后端分离**企业级实现：Vue 3 前端 + Spring Boot 4 REST API。

> 架构：公共底座 + 品类可插拔（新增品类零改动公共代码）；岗位驱动（运营 / 监控 / 仓储 / 司机 / 质检 / 审批多角色协同 + 数据权限）。

## 技术栈



| 端  | 技术                                                                                                       |
| -- | -------------------------------------------------------------------------------------------------------- |
| 后端 | Spring Boot 4.0.8 · MyBatis-Plus 3.5.17（spring-boot4-starter）· Spring Security 7（JWT）· MySQL 8 · Redis 7 |
| 前端 | Vue 3・Vite 5・Element Plus・Pinia・Vue Router・Axios・ECharts（M1 引入）                                          |

## 目录结构



```
backend/    Spring Boot 后端（REST API，端口 8080）

&#x20; ├── sql/           建表脚本（schema.sql）

&#x20; ├── scripts/       init-db.py 数据库初始化

&#x20; └── src/main/java/com/coldchain/

&#x20;     ├── common/     统一返回/异常/校验/基类

&#x20;     ├── config/     Security(JWT)/Redis/MyBatisPlus/审计/种子数据

&#x20;     ├── security/   登录/刷新/登出/当前用户 + JWT 过滤器

&#x20;     ├── system/     用户/角色/菜单/字典/品类管理

&#x20;     └── category/   （M1 起）品类业务模块 transport/drug/food

frontend/   Vue 3 前端（开发端口 5173）

&#x20; └── src/

&#x20;     ├── api/        axios 封装 + 各模块接口

&#x20;     ├── router/     静态路由 + 登录后动态路由（按角色+品类）

&#x20;     ├── stores/     Pinia（user）

&#x20;     ├── directives/ v-permission 按钮级权限

&#x20;     ├── layout/     后台布局（动态侧边菜单）

&#x20;     └── views/      login/dashboard/system/\*
```

## 快速启动（M0）

前置：JDK 17+、Maven 3.9+、Node 18+、MySQL 8（root/123456）、Redis。



```
\# 1. 初始化数据库（建库建表；种子数据由后端启动时自动插入）

python backend/scripts/init-db.py

\# 2. 启动后端（8080）

cd backend && mvn spring-boot:run

\# 3. 启动前端（5173，已代理 /api → 8080）

cd frontend && npm install && npm run dev

\# 访问 http://localhost:5173
```

演示账号：`admin / 123456`（系统管理员，全权限）；`qa1 / 123456`（质量合规专员，药品品类）；`wh1 / 123456`（仓储管理员，食品品类）；`driver1 / 123456`（司机，仅见本人运单）。

## M0 已完成



* [x] 双端工程骨架（backend + frontend）

* [x] JWT 认证：登录 / 刷新（Redis 存储）/ 登出 / 登录失败锁定

* [x] 动态路由：登录后按角色加载菜单树（含品类目录）

* [x] 按钮级权限：后端 @PreAuthorize + 前端 v-permission

* [x] 系统管理：用户 / 角色 / 菜单 / 字典 / 品类（CRUD + 角色授权）

* [x] 品类框架：t\_category 配置化，transport/drug/food 已注册，运行时启停

* [x] 统一返回 / 全局异常 / 参数校验 / 审计字段 / 逻辑删除

## M1 已完成（transport 品类，公共底座）



* [x] 温控设备管理：CRUD / 温区覆盖 / 启停维修（`com.coldchain.base` 公共模块，drug/food 直接复用）

* [x] 温度采集模拟器：@Scheduled 每 15s 采集 + 随机游走 + 超温状态机（真实设备接入仅换实现）

* [x] 实时温度监控：SSE 推送 + 轮询兜底 + 超温卡片高亮

* [x] 预警引擎：规则（设备级>品类级>默认）/ 持续达阈值自动生成 / 处置闭环（关闭/误报/升级 + 日志）

* [x] 运输调度：运单全生命周期（待调度→待发运→运输中→完成/异常）+ 轨迹模拟（30s 插值点）

* [x] 温度报表：按天×设备聚合（合格率/超温数）+ ECharts 趋势图

* [x] 菜单按需挂载：transport 目录下 5 个子菜单 + 按钮权限种子（幂等，重启自动补齐）

* [x] 多角色协同：DRIVER 角色仅见本人运单 + 实时监控；按钮级权限（新建/调度/处置按权限显示）

## M2 已完成（drug 药品合规，`com.coldchain.drug` 业务模块）



* [x] 药品批次管理：CRUD + 效期临期/过期自动标红 + 存放环境温控摘要（自动判定达标/超标）

* [x] 合规检查：检查单（入库/出库/运输）+ 温控自动判定 + 人工确认闭环

* [x] 电子追溯码：按批次批量生成（一药一码）+ 状态机（未激活→流通中→已核销）+ 扫码溯源查询（药品信息+效期+温区）

* [x] 冷链验证报告：编制 → 质量负责人审批 → 生效（批准自动转合格结论，记录审批人/时间）

* [x] 温度偏差管理：登记 → 评估（CAPA 措施）→ 关闭闭环

* [x] 多角色协同：QA 质量合规专员账号（qa1）仅见工作台 + 药品合规全模块；药品业务由 QA 而非管理员操作

## M3 已完成（food 食品溯源，`com.coldchain.food` 业务模块）



* [x] 产地管理：CRUD + 启停（产地停用导致追溯链断链）

* [x] 物流节点：链路顺序（产地→冷库→中转→终端）+ 启停断链检查

* [x] 食品批次与追溯链：批次台账 + 追溯链组装（产地 + 全节点步骤条）+ 断链自动标注

* [x] 零售终端：台账 + 接入申请 → 审批通过/驳回 → 启用闭环（`food:terminal:audit`）

* [x] 消费者扫码溯源：`/scan/{码}` 免登录 H5（移动端适配），扫码即查全链路 + 自动留痕（公开接口 `/api/public/scan/{code}`）

* [x] 溯源报表：产地覆盖率 / 追溯链完整率 / 节点启用数 + ECharts 圆环

* [x] 多角色协同：WAREHOUSE 仓储管理员账号（wh1）仅见工作台 + 食品溯源全模块；食品业务由仓储而非管理员操作

## 下一步（上线增强）



* 真实设备接入（Modbus/4G DTU）、短信/邮件通知渠道、报表 Excel 导出

* 大屏模式与轨迹地图（高德）

## 提交规范



* 提交前：后端删除 `target/`，前端删除 `node_modules/` 与 `dist/`，避免提交体积过大