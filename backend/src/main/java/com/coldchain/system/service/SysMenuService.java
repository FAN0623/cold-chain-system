package com.coldchain.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.coldchain.common.BusinessException;
import com.coldchain.common.ResultCode;
import com.coldchain.system.dto.RouterVO;
import com.coldchain.system.entity.SysMenu;
import com.coldchain.system.mapper.SysMenuMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 菜单服务：动态路由构建 + 菜单管理
 */
@Service
@RequiredArgsConstructor
public class SysMenuService {

    private final SysMenuMapper sysMenuMapper;

    /**
     * 构建用户可见的动态路由树（目录/菜单）
     */
    public List<RouterVO> buildUserRouters(Long userId) {
        List<SysMenu> menus = sysMenuMapper.selectMenusByUserId(userId);
        return buildTree(menus, 0L);
    }

    public Set<String> getUserPerms(Long userId) {
        return sysMenuMapper.selectPermsByUserId(userId);
    }

    /**
     * 全部菜单树（菜单管理页用，含按钮）
     */
    public List<SysMenu> getMenuTreeAll() {
        return sysMenuMapper.selectList(
                new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getParentId).orderByAsc(SysMenu::getSort));
    }

    public List<SysMenu> listMenus(String categoryCode) {
        LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<SysMenu>()
                .orderByAsc(SysMenu::getParentId)
                .orderByAsc(SysMenu::getSort);
        if (StringUtils.hasText(categoryCode)) {
            wrapper.eq(SysMenu::getCategoryCode, categoryCode);
        }
        return sysMenuMapper.selectList(wrapper);
    }

    public void saveMenu(SysMenu menu) {
        if (menu.getParentId() == null) {
            menu.setParentId(0L);
        }
        if (menu.getMenuType() == null) {
            menu.setMenuType(2);
        }
        if (menu.getVisible() == null) {
            menu.setVisible(1);
        }
        if (menu.getStatus() == null) {
            menu.setStatus(1);
        }
        sysMenuMapper.insert(menu);
    }

    public void updateMenu(SysMenu menu) {
        sysMenuMapper.updateById(menu);
    }

    public void deleteMenu(Long menuId) {
        Long children = sysMenuMapper.selectCount(
                new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, menuId));
        if (children != null && children > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "存在子菜单，无法删除");
        }
        sysMenuMapper.deleteById(menuId);
    }

    /**
     * 递归构建路由树
     */
    private List<RouterVO> buildTree(List<SysMenu> menus, Long parentId) {
        List<RouterVO> result = new ArrayList<>();
        for (SysMenu menu : menus) {
            if (!parentId.equals(menu.getParentId())) {
                continue;
            }
            String component = menu.getMenuType() == 1 ? "Layout" : menu.getComponent();
            RouterVO router = new RouterVO(
                    menu.getPath(),
                    component,
                    menu.getPath(),
                    new RouterVO.Meta(menu.getMenuName(), menu.getIcon(), menu.getCategoryCode()));
            // 目录：递归挂子路由
            if (menu.getMenuType() == 1) {
                List<RouterVO> children = buildTree(menus, menu.getId());
                if (!children.isEmpty()) {
                    router.setChildren(children);
                }
            }
            result.add(router);
        }
        return result;
    }
}
