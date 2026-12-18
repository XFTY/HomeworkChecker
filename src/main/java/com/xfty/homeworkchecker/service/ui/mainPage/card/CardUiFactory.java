package com.xfty.homeworkchecker.service.ui.mainPage.card;

import com.xfty.homeworkchecker.service.ui.theme.ThemeService;
import com.xfty.homeworkchecker.service.ui.theme.ThemeIcons;
import com.xfty.homeworkchecker.Entry;
import com.xfty.homeworkchecker.model.CardItem;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.util.Objects;

/**
 * CardUiFactory —— 卡片区域的通用构件工厂与节点约定。
 * <p>
 * 收敛三类「多处共用的小东西」：
 * <ul>
 *   <li><b>节点属性键</b>：卡片根节点上登记的按钮栏、编辑按钮、删除确认层引用，
 *       以及动画引用，供锁定状态切换、编辑动画、列表重建等流程跨类读取；</li>
 *   <li><b>图标与图标按钮工厂</b>：从 classpath 加载 png 并设定尺寸；</li>
 *   <li><b>严重性映射</b>：警示程度 → 图标 / CSS 样式类。</li>
 * </ul>
 * 本类无状态，全部为静态成员，不持有任何 UI 引用。
 * </p>
 */
public final class CardUiFactory {

    /** 卡片根节点上保存按钮栏引用的属性键，供锁定状态切换时播放展开/收起动画。 */
    public static final String BUTTON_BAR_PROPERTY = "cardButtonBar";
    /** 卡片根节点上保存「编辑」按钮引用的属性键，供编辑期间对其他卡片的编辑按钮做渐隐/渐显。 */
    public static final String EDIT_BUTTON_PROPERTY = "cardEditButton";
    /** 卡片根节点上保存删除确认层的属性键，供锁定时统一关闭确认层，以及编辑退出时迁移引用。 */
    public static final String DELETE_CONFIRM_PROPERTY = "cardDeleteConfirm";
    /** 卡片根节点上保存编辑切换动画引用的属性键，用于中断动画与判断「是否正在切换编辑态」。 */
    public static final String CARD_EDIT_ANIM_KEY = "cardEditAnim";

    /** 工具类不允许实例化。 */
    private CardUiFactory() {
    }

    /**
     * 从 classpath 加载图标并设置尺寸。
     *
     * @param path 相对于图标主题目录的路径，如 {@code card/警告.png}（目录由配色方案决定）
     * @param size 图标边长（像素）
     * @return 设置好尺寸的 ImageView
     */
    public static ImageView buildIcon(String path, double size) {
        ImageView view = new ImageView();
        // 由主题服务按当前配色方案选择 darkness / light 图标，并记录逻辑路径便于切换时刷新
        ThemeIcons.setIcon(view, path);
        view.getStyleClass().add("card-icon");
        view.setFitWidth(size);
        view.setFitHeight(size);
        return view;
    }

    /**
     * 构建一个纯图标按钮。
     *
     * @param iconPath     图标资源路径
     * @param size         图标边长（像素）
     * @param styleClasses 追加到按钮上的样式类
     * @return 带图标的 Button
     */
    public static Button buildIconButton(String iconPath, double size, String... styleClasses) {
        ImageView iconView = buildIcon(iconPath, size);
        Button btn = new Button();
        btn.setGraphic(iconView);
        btn.getStyleClass().addAll(styleClasses);
        return btn;
    }

    /**
     * 根据严重性构建对应的状态图标。
     *
     * @param severity 严重性级别
     * @param size     图标边长（像素）
     * @return 状态图标节点
     */
    public static ImageView buildSeverityIcon(CardItem.Severity severity, double size) {
        String iconPath = switch (severity) {
            case WARNING -> "card/警告.png";
            case CRITICAL -> "card/严重.png";
            default -> "card/提示.png";
        };
        return buildIcon(iconPath, size);
    }

    /**
     * 构建一个严重性选择按钮（图标 + 互斥切换）。
     *
     * @param iconPath 图标资源路径
     * @param size     图标边长（像素）
     * @param group    所属的互斥切换组
     * @return 带图标、已加入切换组的 ToggleButton
     */
    public static ToggleButton buildSeverityToggle(String iconPath, double size, ToggleGroup group) {
        ImageView iconView = buildIcon(iconPath, size);
        ToggleButton btn = new ToggleButton();
        btn.setGraphic(iconView);
        btn.setToggleGroup(group);
        btn.getStyleClass().add("card-severity-toggle");
        return btn;
    }

    /**
     * 把严重性枚举映射为 CSS 样式类名，供卡片配色使用。
     *
     * @param severity 严重性级别
     * @return {@code "warning"}、{@code "critical"} 或 {@code "info"}
     */
    public static String severityStyleClass(CardItem.Severity severity) {
        return switch (severity) {
            case WARNING -> "warning";
            case CRITICAL -> "critical";
            default -> "info";
        };
    }
}
