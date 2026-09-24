package com.coldchain.system.dto;

import lombok.Data;

import java.util.List;

/**
 * 前端动态路由节点
 */
@Data
public class RouterVO {

    private String path;
    /** 目录为 Layout，菜单为实际组件路径 */
    private String component;
    private String name;
    private Meta meta;
    private List<RouterVO> children;

    @Data
    public static class Meta {
        private String title;
        private String icon;
        /** 归属品类编码 */
        private String categoryCode;

        public Meta(String title, String icon, String categoryCode) {
            this.title = title;
            this.icon = icon;
            this.categoryCode = categoryCode;
        }
    }

    public RouterVO(String path, String component, String name, Meta meta) {
        this.path = path;
        this.component = component;
        this.name = name;
        this.meta = meta;
    }
}
