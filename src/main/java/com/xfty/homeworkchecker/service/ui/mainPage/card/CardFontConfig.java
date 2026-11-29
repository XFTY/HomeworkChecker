package com.xfty.homeworkchecker.service.ui.mainPage.card;

/**
 * CardFontConfig —— 卡片字体配置的可变持有者。
 * <p>
 * 卡片渲染与编辑控件构建都需要「字体族 + 字号」，且两者会随设置页变更。
 * 用一个共享对象承载这组配置，避免在多个协作类之间层层传递 {@code String}/{@code double} 参数。
 * </p>
 * <p>默认值与历史实现保持一致：字体族 {@code System}，字号 {@code 18}。</p>
 */
public class CardFontConfig {

    /** 卡片默认字体族。 */
    private String family = "System";
    /** 卡片默认字号（像素）。 */
    private double size = 18;

    /** 返回当前字体族。 */
    public String family() {
        return family;
    }

    /** 返回当前字号（像素）。 */
    public double size() {
        return size;
    }

    /**
     * 更新字体配置。
     *
     * @param family 字体族
     * @param size   字号（像素）
     */
    public void update(String family, double size) {
        this.family = family;
        this.size = size;
    }
}
