package dev.sapphirelogic.tools.item;

/** 内部保存一件物品在一个创造栏里的位置，登记物品时只需调用物品自己的方法 */
final class TabPosition {
    private final ItemTab tab;
    private final String anchor;
    private final boolean before;

    /** 追加到栏尾，不需要指定参照物 */
    static TabPosition atEnd(ItemTab tab) {
        return new TabPosition(tab, null, false);
    }

    /** 排在指定物品之前 */
    static TabPosition before(ItemTab tab, String itemId) {
        checkAnchor(itemId);
        return new TabPosition(tab, itemId, true);
    }

    /** 排在指定物品之后 */
    static TabPosition after(ItemTab tab, String itemId) {
        checkAnchor(itemId);
        return new TabPosition(tab, itemId, false);
    }

    /** 固定这次登记的栏目和位置，后续调整时整条替换 */
    private TabPosition(ItemTab tab, String anchor, boolean before) {
        if (tab == null) {
            throw new IllegalArgumentException("缺少创造栏类型");
        }
        this.tab = tab;
        this.anchor = anchor;
        this.before = before;
    }

    /** 返回这个位置所属的栏目 */
    ItemTab getTab() {
        return tab;
    }

    /** 返回参照物的完整 ID，排在栏尾时返回 null */
    String getAnchor() {
        return anchor;
    }

    /** 判断是否应插在参照物前面 */
    boolean isBeforeAnchor() {
        return before;
    }

    /** 前后位置都需要完整的物品 ID，避免把显示名称当成注册名 */
    private static void checkAnchor(String itemId) {
        if (itemId == null || !itemId.matches("[a-z0-9_.-]+:[a-z0-9_.-]+(/[a-z0-9_.-]+)*")) {
            throw new IllegalArgumentException("创造栏位置需要完整物品 ID，例如 minecraft:redstone");
        }
    }
}
