package com.xfty.homeworkchecker.controller.settings;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.service.ui.settings.PersonalizationService;
import com.xfty.homeworkchecker.service.ui.theme.ThemeService;
import javafx.fxml.FXML;
import javafx.scene.Cursor;
import javafx.scene.layout.StackPane;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 个性化设置页面控制器。
 *
 * <p>展示可选配色方案卡片（经典 / 米白色），点击卡片即选中并把方案代码写入
 * config.json，下次启动由 {@link PersonalizationService#getThemeCode()} 读回。</p>
 */
public class Personalization {

    /** 卡片本体圆角，外圈半径在其基础上加 2，使描边看起来均匀 */
    private static final double SURFACE_RADIUS = 8.0;

    /** 未被选中且未悬停时的外圈色：取当前主题页面底色，视觉上不可见 */
    private final String ringIdle = ThemeService.palette().hex("bg");
    /** 悬停时的外圈色：取当前主题描边色，给可点击区域一点提示 */
    private final String ringHover = ThemeService.palette().hex("border");

    /** 「HomeworkChecker 经典」配色卡片 */
    @FXML
    private StackPane classicThemeCard;
    /** 「米白色」配色卡片 */
    @FXML
    private StackPane creamThemeCard;

    /** 配色方案代码 → 卡片，顺序与小格网一致 */
    private final Map<String, StackPane> themeCards = new LinkedHashMap<>();

    private final PersonalizationService service = new PersonalizationService();

    /** 当前选中的卡片 */
    private StackPane selectedCard;

    /**
     * 初始化：登记配色卡片、绑定悬停效果，并按已保存的配置选中对应卡片。
     */
    @FXML
    public void initialize() {
        themeCards.put(Idf.THEME_CLASSIC, classicThemeCard);
        themeCards.put(Idf.THEME_CREAM, creamThemeCard);

        themeCards.forEach((themeCode, card) -> {
            card.setCursor(Cursor.HAND);
            card.setOnMouseEntered(event -> {
                // 悬停只影响未选中的卡片，选中卡片保持强调色外圈
                if (card != selectedCard) {
                    applyCardStyle(card, ringHover);
                }
            });
            card.setOnMouseExited(event -> {
                if (card != selectedCard) {
                    applyCardStyle(card, ringIdle);
                }
            });
        });

        // 启动时只回显已保存的选择，不重复写配置
        selectCard(service.getThemeCode(), false);
    }

    /**
     * 点击「HomeworkChecker 经典」卡片。
     */
    @FXML
    private void onClassicThemeClicked() {
        selectCard(Idf.THEME_CLASSIC, true);
    }

    /**
     * 点击「米白色」卡片。
     */
    @FXML
    private void onCreamThemeClicked() {
        selectCard(Idf.THEME_CREAM, true);
    }

    /**
     * 选中指定配色方案。
     *
     * @param themeCode 配色方案代码
     * @param persist   true 表示写入 config.json（用户点击），false 表示仅回显（初始化）
     */
    private void selectCard(String themeCode, boolean persist) {
        StackPane card = themeCards.get(themeCode);
        if (card == null) {
            return;
        }

        if (selectedCard != null && selectedCard != card) {
            applyCardStyle(selectedCard, ringIdle);
        }
        selectedCard = card;
        // 选中外圈取该配色方案自己的强调色（-c-preview-accent），与卡片缩略图一致
        applyCardStyle(card, ThemeService.palette(themeCode).hex("preview-accent"));

        if (persist) {
            service.saveThemeCode(themeCode);
        }
    }

    /**
     * 用多层背景实现卡片外圈：外层为描边色，内层为卡片本体底色，通过 inset 露出 2px 边。
     * 相比 -fx-border-width，多层背景不会改变节点的布局尺寸。
     *
     * @param card      配色卡片
     * @param ringColor 外圈颜色
     */
    private void applyCardStyle(StackPane card, String ringColor) {
        card.setStyle(
            "-fx-background-color: " + ringColor + ", " + ringIdle + ";"
                + " -fx-background-insets: 0, 2;"
                + " -fx-background-radius: " + (SURFACE_RADIUS + 2) + ", " + SURFACE_RADIUS + ";"
        );
    }
}
