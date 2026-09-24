package com.coldchain.config;

import com.coldchain.system.entity.SysCategory;
import com.coldchain.system.entity.SysMenu;
import com.coldchain.system.entity.SysRole;
import com.coldchain.system.entity.SysRoleMenu;
import com.coldchain.system.entity.SysUser;
import com.coldchain.system.entity.SysUserRole;
import com.coldchain.system.mapper.SysCategoryMapper;
import com.coldchain.system.mapper.SysMenuMapper;
import com.coldchain.system.mapper.SysRoleMapper;
import com.coldchain.system.mapper.SysRoleMenuMapper;
import com.coldchain.system.mapper.SysUserMapper;
import com.coldchain.system.mapper.SysUserRoleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 基础数据初始化（幂等：仅当对应数据不存在时插入）
 * 覆盖：品类 / 角色 / 菜单 / 管理员账号 / 字典
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final SysCategoryMapper categoryMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        try {
            initCategories();
            initRoles();
            initMenus();
            ensureM1Menus();
            ensureM2Menus();
            ensureM3Menus();
            initAdmin();
            ensureAdminAllMenus();
        } catch (Exception e) {
            log.error("基础数据初始化失败（不影响启动，可稍后手动补齐）", e);
        }
    }

    private void initCategories() {
        if (categoryMapper.selectCount(null) > 0) {
            return;
        }
        insertCategory("transport", "冷链物流温控", -18.0, 8.0, "{\"durationSec\":300,\"level\":\"HIGH\"}", "/monitor", 1);
        insertCategory("drug", "药品冷链合规", 2.0, 8.0, "{\"durationSec\":300,\"level\":\"CRITICAL\"}", "/drug", 2);
        insertCategory("food", "食品冷链溯源", -18.0, 8.0, "{\"durationSec\":600,\"level\":\"HIGH\"}", "/food", 3);
        log.info("品类种子数据已初始化");
    }

    private void insertCategory(String code, String name, Double minTemp, Double maxTemp,
                                String warnDefaults, String frontRoute, int sort) {
        SysCategory category = new SysCategory();
        category.setCategoryCode(code);
        category.setCategoryName(name);
        category.setEnabled(1);
        category.setDefaultMinTemp(minTemp);
        category.setDefaultMaxTemp(maxTemp);
        category.setWarnDefaults(warnDefaults);
        category.setFrontRoute(frontRoute);
        category.setSort(sort);
        categoryMapper.insert(category);
    }

    private void initRoles() {
        if (roleMapper.selectCount(null) > 0) {
            return;
        }
        insertRole("ADMIN", "系统管理员");
        insertRole("OPERATOR", "运营主管");
        insertRole("MONITOR", "温控监控员");
        insertRole("DEVICE_MGR", "设备管理员");
        insertRole("QA", "质量合规专员");
        insertRole("WAREHOUSE", "仓储管理员");
        insertRole("DRIVER", "司机/配送员");
        insertRole("APPROVER", "审批人");
        log.info("角色种子数据已初始化");
    }

    private void insertRole(String code, String name) {
        SysRole role = new SysRole();
        role.setRoleCode(code);
        role.setRoleName(name);
        role.setStatus(1);
        roleMapper.insert(role);
    }

    /**
     * 菜单种子：工作台 + 系统管理（含按钮权限）+ 三个品类目录
     * 菜单 id 记录在 map 中，供 ADMIN 角色全量授权
     */
    private void initMenus() {
        if (menuMapper.selectCount(null) > 0) {
            return;
        }
        Map<String, Long> ids = new HashMap<>();

        // 工作台
        ids.put("dashboard", insertMenu(0L, "工作台", "/dashboard", "dashboard/index", 2,
                null, "Odometer", 1, null));
        // 系统管理目录
        ids.put("system", insertMenu(0L, "系统管理", "/system", "Layout", 1,
                null, "Setting", 2, null));
        ids.put("user", insertMenu(ids.get("system"), "用户管理", "/system/user", "system/user/index", 2,
                "system:user:list", "User", 1, null));
        ids.put("role", insertMenu(ids.get("system"), "角色管理", "/system/role", "system/role/index", 2,
                "system:role:list", "Avatar", 2, null));
        ids.put("menu", insertMenu(ids.get("system"), "菜单管理", "/system/menu", "system/menu/index", 2,
                "system:menu:list", "Menu", 3, null));
        ids.put("dict", insertMenu(ids.get("system"), "字典管理", "/system/dict", "system/dict/index", 2,
                "system:dict:list", "Collection", 4, null));
        ids.put("category", insertMenu(ids.get("system"), "品类管理", "/system/category", "system/category/index", 2,
                "system:category:list", "Grid", 5, null));

        // 用户管理按钮权限（演示按钮级权限）
        insertMenu(ids.get("user"), "新增用户", null, null, 3, "system:user:add", null, 1, null);
        insertMenu(ids.get("user"), "编辑用户", null, null, 3, "system:user:edit", null, 2, null);
        insertMenu(ids.get("user"), "删除用户", null, null, 3, "system:user:delete", null, 3, null);
        insertMenu(ids.get("user"), "重置密码", null, null, 3, "system:user:resetPwd", null, 4, null);
        insertMenu(ids.get("user"), "分配角色", null, null, 3, "system:user:assignRole", null, 5, null);
        insertMenu(ids.get("role"), "新增角色", null, null, 3, "system:role:add", null, 1, null);
        insertMenu(ids.get("role"), "编辑角色", null, null, 3, "system:role:edit", null, 2, null);
        insertMenu(ids.get("role"), "删除角色", null, null, 3, "system:role:delete", null, 3, null);
        insertMenu(ids.get("role"), "分配菜单", null, null, 3, "system:role:assignMenu", null, 4, null);
        insertMenu(ids.get("category"), "新增品类", null, null, 3, "system:category:add", null, 1, null);
        insertMenu(ids.get("category"), "编辑品类", null, null, 3, "system:category:edit", null, 2, null);

        // 三个品类目录（M1 起在目录下挂业务菜单）
        ids.put("monitorDir", insertMenu(0L, "物流温控", "/monitor", "Layout", 1,
                null, "Monitor", 10, "transport"));
        ids.put("drugDir", insertMenu(0L, "药品合规", "/drug", "Layout", 1,
                null, "FirstAidKit", 20, "drug"));
        ids.put("foodDir", insertMenu(0L, "食品溯源", "/food", "Layout", 1,
                null, "Food", 30, "food"));

        log.info("菜单种子数据已初始化");
    }

    /**
     * M1 菜单补齐（幂等）：transport 品类挂载业务子菜单 + 按钮权限。
     * 既有库升级时也生效：按 parent+path+name 查重，缺失才插入；新菜单对 ADMIN 幂等授权。
     */
    private void ensureM1Menus() {
        Long monitorDir = findMenuIdByPath("/monitor");
        if (monitorDir == null) {
            return;
        }
        // 设备管理
        Long device = ensureMenu(monitorDir, "设备管理", "/monitor/device", "monitor/device/index", 2,
                "device:list", "Odometer", 1, "transport");
        ensureMenu(device, "新增设备", null, null, 3, "device:add", null, 1, "transport");
        ensureMenu(device, "编辑设备", null, null, 3, "device:edit", null, 2, "transport");
        ensureMenu(device, "删除设备", null, null, 3, "device:delete", null, 3, "transport");
        // 实时监控
        ensureMenu(monitorDir, "实时监控", "/monitor/live", "monitor/live/index", 2,
                "monitor:live", "Monitor", 2, "transport");
        // 超温预警
        Long warning = ensureMenu(monitorDir, "超温预警", "/monitor/warning", "monitor/warning/index", 2,
                "warning:list", "Bell", 3, "transport");
        ensureMenu(warning, "处置预警", null, null, 3, "warning:handle", null, 1, "transport");
        ensureMenu(warning, "规则配置", null, null, 3, "warning:rule", null, 2, "transport");
        // 运输调度
        Long order = ensureMenu(monitorDir, "运输调度", "/monitor/order", "monitor/order/index", 2,
                "order:list", "Van", 4, "transport");
        ensureMenu(order, "新建运单", null, null, 3, "order:add", null, 1, "transport");
        ensureMenu(order, "编辑运单", null, null, 3, "order:edit", null, 2, "transport");
        ensureMenu(order, "调度指派", null, null, 3, "order:dispatch", null, 3, "transport");
        ensureMenu(order, "发运", null, null, 3, "order:start", null, 4, "transport");
        ensureMenu(order, "完成/异常", null, null, 3, "order:complete", null, 5, "transport");
        // 温度报表
        ensureMenu(monitorDir, "温度报表", "/monitor/report", "monitor/report/index", 2,
                "report:list", "TrendCharts", 5, "transport");

        log.info("M1 菜单已补齐（transport 业务模块）");
    }

    /**
     * M2 菜单补齐（幂等）：drug 品类挂载药品业务子菜单 + 按钮权限。
     */
    private void ensureM2Menus() {
        Long drugDir = findMenuIdByPath("/drug");
        if (drugDir == null) {
            return;
        }
        // 批次管理
        Long batch = ensureMenu(drugDir, "批次管理", "/drug/batch", "drug/batch/index", 2,
                "drug:batch:list", "Box", 1, "drug");
        ensureMenu(batch, "新增批次", null, null, 3, "drug:batch:add", null, 1, "drug");
        ensureMenu(batch, "编辑批次", null, null, 3, "drug:batch:edit", null, 2, "drug");
        ensureMenu(batch, "删除批次", null, null, 3, "drug:batch:delete", null, 3, "drug");
        // 合规检查
        Long check = ensureMenu(drugDir, "合规检查", "/drug/check", "drug/check/index", 2,
                "drug:check:list", "CircleCheck", 2, "drug");
        ensureMenu(check, "新建检查单", null, null, 3, "drug:check:add", null, 1, "drug");
        ensureMenu(check, "确认结果", null, null, 3, "drug:check:confirm", null, 2, "drug");
        // 电子追溯码
        Long trace = ensureMenu(drugDir, "电子追溯码", "/drug/trace", "drug/trace/index", 2,
                "drug:trace:list", "Postcard", 3, "drug");
        ensureMenu(trace, "生成追溯码", null, null, 3, "drug:trace:add", null, 1, "drug");
        ensureMenu(trace, "扫码查询", null, null, 3, "drug:trace:scan", null, 2, "drug");
        // 验证报告
        Long validation = ensureMenu(drugDir, "验证报告", "/drug/validation", "drug/validation/index", 2,
                "drug:validation:list", "DocumentChecked", 4, "drug");
        ensureMenu(validation, "新建报告", null, null, 3, "drug:validation:add", null, 1, "drug");
        ensureMenu(validation, "审批报告", null, null, 3, "drug:validation:approve", null, 2, "drug");
        ensureMenu(validation, "删除报告", null, null, 3, "drug:validation:delete", null, 3, "drug");
        // 偏差管理
        Long deviation = ensureMenu(drugDir, "偏差管理", "/drug/deviation", "drug/deviation/index", 2,
                "drug:deviation:list", "Warning", 5, "drug");
        ensureMenu(deviation, "登记偏差", null, null, 3, "drug:deviation:add", null, 1, "drug");
        ensureMenu(deviation, "评估措施", null, null, 3, "drug:deviation:evaluate", null, 2, "drug");
        ensureMenu(deviation, "关闭偏差", null, null, 3, "drug:deviation:close", null, 3, "drug");

        log.info("M2 菜单已补齐（drug 业务模块）");
    }

    /**
     * M3 菜单补齐（幂等）：food 品类挂载食品溯源子菜单 + 按钮权限。
     */
    private void ensureM3Menus() {
        Long foodDir = findMenuIdByPath("/food");
        if (foodDir == null) {
            return;
        }
        // 产地管理
        Long origin = ensureMenu(foodDir, "产地管理", "/food/origin", "food/origin/index", 2,
                "food:origin:list", "Location", 1, "food");
        ensureMenu(origin, "新增产地", null, null, 3, "food:origin:add", null, 1, "food");
        ensureMenu(origin, "编辑产地", null, null, 3, "food:origin:edit", null, 2, "food");
        ensureMenu(origin, "删除产地", null, null, 3, "food:origin:delete", null, 3, "food");
        // 物流节点
        Long node = ensureMenu(foodDir, "物流节点", "/food/node", "food/node/index", 2,
                "food:node:list", "Connection", 2, "food");
        ensureMenu(node, "新增节点", null, null, 3, "food:node:add", null, 1, "food");
        ensureMenu(node, "编辑节点", null, null, 3, "food:node:edit", null, 2, "food");
        ensureMenu(node, "删除节点", null, null, 3, "food:node:delete", null, 3, "food");
        // 食品批次/追溯链
        Long batch = ensureMenu(foodDir, "食品批次", "/food/batch", "food/batch/index", 2,
                "food:batch:list", "Bowl", 3, "food");
        ensureMenu(batch, "新增批次", null, null, 3, "food:batch:add", null, 1, "food");
        ensureMenu(batch, "编辑批次", null, null, 3, "food:batch:edit", null, 2, "food");
        ensureMenu(batch, "删除批次", null, null, 3, "food:batch:delete", null, 3, "food");
        // 零售终端
        Long terminal = ensureMenu(foodDir, "零售终端", "/food/terminal", "food/terminal/index", 2,
                "food:terminal:list", "Shop", 4, "food");
        ensureMenu(terminal, "新增终端", null, null, 3, "food:terminal:add", null, 1, "food");
        ensureMenu(terminal, "编辑终端", null, null, 3, "food:terminal:edit", null, 2, "food");
        ensureMenu(terminal, "接入审批", null, null, 3, "food:terminal:audit", null, 3, "food");
        ensureMenu(terminal, "删除终端", null, null, 3, "food:terminal:delete", null, 4, "food");
        // 溯源报表
        ensureMenu(foodDir, "溯源报表", "/food/report", "food/report/index", 2,
                "food:report:list", "PieChart", 5, "food");

        log.info("M3 菜单已补齐（food 业务模块）");
    }

    private Long findMenuIdByPath(String path) {
        List<SysMenu> menus = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getPath, path)
                .eq(SysMenu::getDeleted, 0));
        return menus.isEmpty() ? null : menus.get(0).getId();
    }

    private Long ensureMenu(Long parentId, String name, String path, String component, Integer menuType,
                            String perms, String icon, Integer sort, String categoryCode) {
        List<SysMenu> exist = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getParentId, parentId)
                .eq(SysMenu::getPath, path)
                .eq(SysMenu::getMenuName, name)
                .eq(SysMenu::getDeleted, 0));
        if (!exist.isEmpty()) {
            return exist.get(0).getId();
        }
        return insertMenu(parentId, name, path, component, menuType, perms, icon, sort, categoryCode);
    }

    /**
     * ADMIN 角色对全部菜单幂等授权（新增菜单后自动补齐）
     */
    private void ensureAdminAllMenus() {
        SysRole adminRole = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, "ADMIN"));
        if (adminRole == null) {
            return;
        }
        List<SysMenu> menus = menuMapper.selectList(null);
        for (SysMenu menu : menus) {
            Long cnt = roleMenuMapper.selectCount(new LambdaQueryWrapper<SysRoleMenu>()
                    .eq(SysRoleMenu::getRoleId, adminRole.getId())
                    .eq(SysRoleMenu::getMenuId, menu.getId()));
            if (cnt == null || cnt == 0) {
                SysRoleMenu rm = new SysRoleMenu();
                rm.setRoleId(adminRole.getId());
                rm.setMenuId(menu.getId());
                roleMenuMapper.insert(rm);
            }
        }
    }

    private Long insertMenu(Long parentId, String name, String path, String component, Integer menuType,
                            String perms, String icon, Integer sort, String categoryCode) {
        SysMenu menu = new SysMenu();
        menu.setParentId(parentId == null ? 0L : parentId);
        menu.setMenuName(name);
        menu.setPath(path);
        menu.setComponent(component);
        menu.setMenuType(menuType);
        menu.setPerms(perms);
        menu.setIcon(icon);
        menu.setSort(sort);
        menu.setVisible(1);
        menu.setStatus(1);
        menu.setCategoryCode(categoryCode);
        menuMapper.insert(menu);
        return menu.getId();
    }

    private void initAdmin() {
        SysUser admin = userMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getUsername, "admin"));
        if (admin != null) {
            return;
        }
        SysUser user = new SysUser();
        user.setUsername("admin");
        user.setPassword(passwordEncoder.encode("123456"));
        user.setRealName("系统管理员");
        user.setStatus(1);
        userMapper.insert(user);

        SysRole adminRole = roleMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getRoleCode, "ADMIN"));
        if (adminRole == null) {
            return;
        }
        SysUserRole ur = new SysUserRole();
        ur.setUserId(user.getId());
        ur.setRoleId(adminRole.getId());
        userRoleMapper.insert(ur);

        // ADMIN 角色授予全部菜单
        List<SysMenu> menus = menuMapper.selectList(null);
        for (SysMenu menu : menus) {
            com.coldchain.system.entity.SysRoleMenu rm = new com.coldchain.system.entity.SysRoleMenu();
            rm.setRoleId(adminRole.getId());
            rm.setMenuId(menu.getId());
            roleMenuMapper.insert(rm);
        }
        log.info("管理员账号已创建：admin / 123456");
    }
}
