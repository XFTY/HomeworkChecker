package com.xfty.homeworkchecker.controller.settings;

import javafx.fxml.FXML;
import javafx.scene.Cursor;
import javafx.scene.layout.StackPane;

/**
 * 个性化设置页面控制器。
 *
 * <p>当前只提供「HomeworkChecker 经典」（darkness）一种配色方案，因此这里只负责
 * 卡片的悬停与选中态展示；接入多套方案时再补充方案数据与配置读写。</p>
 */
public class Personalization {

    /** 卡片未被选中且未悬停时的高亮外圈颜色，与页面底色一致即视觉上不可见 */
    private static final String RING_IDLE = "#1e1e1e";
    /** 鼠标悬停在卡片上时的外圈颜色，给可点击区域一点提示 */
    private static final String RING_HOVER = "#3e3e3e";
    /** 选中状态下的外圈颜色，即主题强调色 */
    private static final String RING_SELECTED = "#5a9cf0";
    /** 卡片本体圆角，外圈半径在其基础上加 2，使描边看起来均匀 */
    private static final double SURFACE_RADIUS = 8.0;

    /** 「HomeworkChecker 经典」配色卡片（外层容器，仅用于画高亮外圈） */
    @FXML
    private StackPane classicThemeCard;

    /** 当前选中的卡片 */
    private StackPane selectedCard;

    /**
     * 初始化：登记所有配色卡片，把当前方案标记为选中并绑定悬停效果。
     */
    @FXML
    public void initialize() {
        for (StackPane card : new StackPane[]{classicThemeCard}) {
            card.setCursor(Cursor.HAND);
            card.setOnMouseEntered(event -> {
                // 悬停只影响未选中的卡片，选中卡片保持强调色外圈
                if (card != selectedCard) {
                    applyCardStyle(card, RING_HOVER);
                }
            });
            card.setOnMouseExited(event -> {
                if (card != selectedCard) {
                    applyCardStyle(card, RING_IDLE);
                }
            });
        }

        // 仅有一种方案，默认选中；将来读取配置确定初始选中项
        selectCard(classicThemeCard);
    }

    /**
     * 点击「HomeworkChecker 经典」卡片。
     */
    @FXML
    private void onClassicThemeClicked() {
        selectCard(classicThemeCard);
    }

    /**
     * 选中指定卡片：旧选中项恢复为无外圈，新选中项显示强调色外圈。
     *
     * @param card 被点击的配色卡片
     */
    private void selectCard(StackPane card) {
        if (selectedCard != null && selectedCard != card) {
            applyCardStyle(selectedCard, RING_IDLE);
        }
        selectedCard = card;
        applyCardStyle(card, RING_SELECTED);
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
            "-fx-background-color: " + ringColor + ", #1e1e1e;"
                + " -fx-background-insets: 0, 2;"
                + " -fx-background-radius: " + (SURFACE_RADIUS + 2) + ", " + SURFACE_RADIUS + ";"
        );
    }
}
