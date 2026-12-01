package com.lxj.brandcollateral.system.dto;

public class MenuNode {

    private Long id;
    private Long parentId;
    private String menuName;
    private String path;
    private String permLevel;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getMenuName() {
        return menuName;
    }

    public void setMenuName(String menuName) {
        this.menuName = menuName;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getPermLevel() {
        return permLevel;
    }

    public void setPermLevel(String permLevel) {
        this.permLevel = permLevel;
    }
}
