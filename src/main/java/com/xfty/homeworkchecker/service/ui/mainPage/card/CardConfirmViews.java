package com.xfty.homeworkchecker.service.ui.mainPage.card;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.service.ui.mainPage.popup.PopupService;
import com.xfty.homeworkchecker.service.ui.motion.MotionEasing;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.util.function.Consumer;

/**
 * CardConfirmViews —— 卡片相关的两类确认界面。
 * <p>
 * 一类是<b>卡片内删除确认层</b>：点击删除按钮后在卡片内部模糊变暗并渐显确认选项，
 * 取消可逆，确认后交回删除流程；另一类是<b>保存确认弹窗</b>：编辑未完成时切换场景
 * （截屏、锁定、打开设置等）弹出，询问保存 / 丢弃 / 取消。
 * </p>
 * <p>
 * 两类确认都只负责「画界面 + 播放动画 + 把用户选择转成回调」，不做任何数据读写：
 * <ul>
 *   <li>删除确认层由 {@link CardRenderer} 在渲染卡片时构建；</li>
 *   <li>保存确认弹窗的容器由主界面注入，因此本类持有弹窗相关容器引用。</li>
 * </ul>
 * </p>
 */
public class CardConfirmViews {

    /** 删除确认层显示时长：遮罩淡入与模糊加深同步完成。 */
    private static final Duration DELETE_CONFIRM_SHOW_DURATION = Duration.millis(220);
    /** 删除确认层文字相对遮罩延迟显示的时长，形成先变暗再渐显文字的层次感。 */
    private static final Duration DELETE_CONFIRM_TEXT_DELAY = Duration.millis(60);
    /** 删除确认层文字渐显时长。 */
    private static final Duration DELETE_CONFIRM_TEXT_DURATION = Duration.millis(200);
    /** 删除确认层收起时长；确认删除时先收起确认层，再交给原有删除动画。 */
    private static final Duration DELETE_CONFIRM_HIDE_DURATION = Duration.millis(160);
    /** 卡片模糊半径：值越大越模糊，12 在卡片尺寸下清晰可辨又不显脏。 */
    private static final double DELETE_CONFIRM_BLUR_RADIUS = 12;
    /** 删除确认层动画在节点属性中的键，用于快速切换时停止旧动画。 */
    private static final String DELETE_CONFIRM_ANIM_KEY = "cardDeleteConfirmAnim";

    /** 弹窗服务，用于展示保存确认框。 */
    private final PopupService popupService;
    /** 主显示区容器，弹窗关闭时需要清除其高斯模糊效果。 */
    private final AnchorPane showingMainArea;
    /** 中央弹窗内容容器，弹窗关闭时需要清空其子节点。 */
    private final AnchorPane centerShowingArea;
    /** 弹窗外层容器，弹窗关闭时恢复其鼠标事件响应。 */
    private final VBox centerOutBox;
    /** 弹窗背后的黑色遮罩，关闭弹窗时将其透明度归零。 */
    private final Pane blackPane;

    /**
     * @param popupService      弹窗服务
     * @param showingMainArea   主显示区容器（用于清除模糊效果）
     * @param centerShowingArea 中央弹窗内容容器（用于清空弹窗内容）
     * @param centerOutBox      弹窗外层容器（用于恢复鼠标事件响应）
     * @param blackPane         弹窗背后的黑色遮罩
     */
    public CardConfirmViews(PopupService popupService, AnchorPane showingMainArea,
                            AnchorPane centerShowingArea, VBox centerOutBox, Pane blackPane) {
        this.popupService = popupService;
        this.showingMainArea = showingMainArea;
        this.centerShowingArea = centerShowingArea;
        this.centerOutBox = centerOutBox;
        this.blackPane = blackPane;
    }

    // ==================== 卡片内删除确认层 ====================

    /**
     * 构建卡片内的删除确认层。
     * <p>
     * 确认层覆盖在卡片内容上方，初始不可见且不参与布局；点击删除按钮后由
     * {@link #showDeleteConfirm(Region, StackPane)} 播放渐显动画。标题左侧使用与
     * 删除按钮相同的垃圾桶图标，按钮位于右下角。
     * </p>
     *
     * @param index          卡片下标，确认删除时回传给删除回调
     * @param cardFontFamily 卡片字体家族
     * @param cardFontSize   卡片基础字号
     * @param onDelete       确认删除后的回调
     * @return 可直接叠加到卡片内容上方的确认层
     */
    public StackPane buildDeleteOverlay(int index, String cardFontFamily, double cardFontSize,
                                        Consumer<Integer> onDelete) {
        StackPane overlay = new StackPane();
        overlay.getStyleClass().add("card-delete-confirm");
        overlay.setVisible(false);
        overlay.setManaged(false);
        overlay.setOpacity(0);
        // 确认层不参与卡片尺寸计算：显示在矮卡片上时不应把卡片撑高
        overlay.setMinSize(0, 0);
        overlay.setPrefSize(0, 0);
        overlay.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // 内容层使用 VBox：标题/说明占据剩余空间并垂直居中，按钮固定在右下角
        VBox content = new VBox(6);
        content.getStyleClass().add("card-delete-confirm-content");
        content.setFillWidth(true);
        content.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        // 标题行：垃圾桶图标 +「确认删除？」，标题字号大于说明文字
        HBox titleRow = new HBox(8);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        ImageView trashIcon = CardUiFactory.buildIcon("icon/darkness/card/删除.png", cardFontSize * 1.1);
        Label titleLabel = new Label(Idf.userLanguageBundle.getString("card.delete.confirm.title"));
        titleLabel.getStyleClass().add("card-delete-confirm-title");
        titleLabel.setFont(Font.font(cardFontFamily, FontWeight.BOLD, cardFontSize));
        titleLabel.setWrapText(true);
        titleRow.getChildren().addAll(trashIcon, titleLabel);

        // 说明文字字号比标题小 3px，但不小于 11px，保证缩小字体后仍可阅读
        Label messageLabel = new Label(Idf.userLanguageBundle.getString("card.delete.confirm.message"));
        messageLabel.getStyleClass().add("card-delete-confirm-message");
        messageLabel.setFont(Font.font(cardFontFamily, Math.max(cardFontSize - 3, 11)));
        messageLabel.setWrapText(true);
        messageLabel.setMaxWidth(Double.MAX_VALUE);

        // 标题与说明作为一组，占满按钮上方的剩余空间并在此区域内水平靠左、垂直居中
        VBox textBlock = new VBox(6, titleRow, messageLabel);
        textBlock.setAlignment(Pos.CENTER_LEFT);
        textBlock.setFillWidth(true);
        textBlock.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        VBox.setVgrow(textBlock, Priority.ALWAYS);

        Button confirmDeleteBtn = new Button(Idf.userLanguageBundle.getString("card.delete"));
        confirmDeleteBtn.getStyleClass().addAll("card-delete-confirm-button", "danger");
        Button cancelBtn = new Button(Idf.userLanguageBundle.getString("card.cancel"));
        cancelBtn.getStyleClass().addAll("card-delete-confirm-button", "secondary");

        // 选项靠右排列：删除（红）在左，取消（灰）在右
        HBox actionBar = new HBox(8, confirmDeleteBtn, cancelBtn);
        actionBar.setAlignment(Pos.CENTER_RIGHT);
        actionBar.setMaxWidth(Double.MAX_VALUE);

        content.getChildren().addAll(textBlock, actionBar);
        overlay.getChildren().add(content);
        StackPane.setAlignment(content, Pos.CENTER);

        confirmDeleteBtn.setOnAction(e -> {
            // 确认后先收起确认层，动画结束再交给原有卡片删除收起动画
            hideDeleteConfirm(overlay, true, () -> onDelete.accept(index));
        });
        cancelBtn.setOnAction(e -> hideDeleteConfirm(overlay, true, null));

        // 确认层可见时吞掉点击与拖拽检测，避免穿透到下方卡片触发拖拽
        overlay.setOnMouseClicked(e -> e.consume());
        overlay.setOnDragDetected(e -> e.consume());
        return overlay;
    }

    /**
     * 播放删除确认层的显示动画：卡片内容逐渐模糊，深色遮罩淡入，文字稍后渐显。
     *
     * @param cardBody 需要模糊的卡片内容体
     * @param overlay  删除确认层
     */
    public void showDeleteConfirm(Region cardBody, StackPane overlay) {
        // 已经显示时不重复播放，避免快速点击导致动画叠加
        if (overlay.isVisible()) {
            return;
        }
        stopDeleteConfirmAnimation(overlay);

        // 模糊只作用在卡片内容上，确认文字作为兄弟节点保持清晰
        GaussianBlur blur = new GaussianBlur(0);
        cardBody.setEffect(blur);

        overlay.setVisible(true);
        overlay.setManaged(true);
        overlay.setOpacity(0);
        overlay.setMouseTransparent(false);

        Node content = overlay.getChildren().isEmpty() ? null : overlay.getChildren().get(0);
        if (content != null) {
            // 文字初始向下偏移，渐显时上移归位，形成轻微浮现感
            content.setOpacity(0);
            content.setTranslateY(8);
        }

        // 第一阶段：遮罩淡入与模糊加深同时进行
        Timeline dimTimeline = new Timeline(
            new KeyFrame(DELETE_CONFIRM_SHOW_DURATION,
                new KeyValue(overlay.opacityProperty(), 1, MotionEasing.SPRING_FADE),
                new KeyValue(blur.radiusProperty(), DELETE_CONFIRM_BLUR_RADIUS, MotionEasing.EASE_OUT_CUBIC)
            )
        );

        ParallelTransition animation;
        if (content != null) {
            // 第二阶段：文字延迟 60ms 渐显并上移，与遮罩淡入略微错开
            Timeline textTimeline = new Timeline(
                new KeyFrame(DELETE_CONFIRM_TEXT_DURATION,
                    new KeyValue(content.opacityProperty(), 1, MotionEasing.SPRING_FADE),
                    new KeyValue(content.translateYProperty(), 0, MotionEasing.SPRING)
                )
            );
            SequentialTransition textReveal = new SequentialTransition(
                new PauseTransition(DELETE_CONFIRM_TEXT_DELAY), textTimeline
            );
            animation = new ParallelTransition(dimTimeline, textReveal);
        } else {
            animation = new ParallelTransition(dimTimeline);
        }
        animation.setOnFinished(e -> overlay.getProperties().remove(DELETE_CONFIRM_ANIM_KEY));
        overlay.getProperties().put(DELETE_CONFIRM_ANIM_KEY, animation);
        animation.play();
    }

    /**
     * 关闭卡片上的删除确认层。锁定或卡片刷新时使用无动画的立即关闭。
     *
     * @param cardRoot 卡片根节点
     */
    public void dismissDeleteConfirm(Node cardRoot) {
        Object node = cardRoot.getProperties().get(CardUiFactory.DELETE_CONFIRM_PROPERTY);
        if (node instanceof StackPane overlay && overlay.isVisible()) {
            hideDeleteConfirm(overlay, false, null);
        }
    }

    /**
     * 收起删除确认层并恢复卡片内容。
     *
     * @param overlay 删除确认层
     * @param animate 是否播放淡出与去模糊动画
     * @param after   动画结束后的回调，可为 null
     */
    private void hideDeleteConfirm(StackPane overlay, boolean animate, Runnable after) {
        stopDeleteConfirmAnimation(overlay);
        // 收起动画期间禁止再次点击
        overlay.setMouseTransparent(true);

        Region blurTarget = resolveBlurTarget(overlay);
        GaussianBlur blur = blurTarget != null && blurTarget.getEffect() instanceof GaussianBlur gaussianBlur
            ? gaussianBlur : null;

        if (!animate || blur == null) {
            finishHideDeleteConfirm(overlay, blurTarget, after);
            return;
        }

        Timeline hideTimeline = new Timeline(
            new KeyFrame(DELETE_CONFIRM_HIDE_DURATION,
                new KeyValue(overlay.opacityProperty(), 0, Interpolator.EASE_OUT),
                new KeyValue(blur.radiusProperty(), 0, MotionEasing.EASE_OUT_CUBIC)
            )
        );
        hideTimeline.setOnFinished(e -> {
            overlay.getProperties().remove(DELETE_CONFIRM_ANIM_KEY);
            finishHideDeleteConfirm(overlay, blurTarget, after);
        });
        overlay.getProperties().put(DELETE_CONFIRM_ANIM_KEY, hideTimeline);
        hideTimeline.play();
    }

    /**
     * 完成确认层的收起：隐藏节点、清除模糊并恢复文字初始状态。
     *
     * @param overlay    删除确认层
     * @param blurTarget 被模糊的卡片内容体
     * @param after      收起完成后的回调，可为 null
     */
    private void finishHideDeleteConfirm(StackPane overlay, Region blurTarget, Runnable after) {
        overlay.setVisible(false);
        overlay.setManaged(false);
        overlay.setOpacity(0);
        if (blurTarget != null) {
            blurTarget.setEffect(null);
        }
        if (!overlay.getChildren().isEmpty()) {
            Node content = overlay.getChildren().get(0);
            content.setOpacity(1);
            content.setTranslateY(0);
        }
        if (after != null) {
            after.run();
        }
    }

    /**
     * 找到确认层下方真正应用模糊的卡片内容体。
     *
     * @param overlay 删除确认层
     * @return 卡片内容体；节点结构异常时返回 null
     */
    private Region resolveBlurTarget(StackPane overlay) {
        if (overlay.getParent() instanceof StackPane surface
                && !surface.getChildren().isEmpty()
                && surface.getChildren().get(0) instanceof Region body) {
            return body;
        }
        return null;
    }

    /**
     * 停止删除确认层上正在播放的显示/收起动画。
     *
     * @param overlay 删除确认层
     */
    private void stopDeleteConfirmAnimation(StackPane overlay) {
        Object animation = overlay.getProperties().remove(DELETE_CONFIRM_ANIM_KEY);
        if (animation instanceof Animation playable) {
            playable.stop();
        }
    }

    // ==================== 保存确认弹窗 ====================

    /**
     * 展示「是否保存正在编辑的卡片」确认框。
     * <p>
     * 用于用户在有未完成编辑时切换场景（截屏、锁定、打开设置等）。
     * 三个按钮分别对应三个回调：保存、丢弃、取消（留在当前页继续编辑）。
     * 当 {@code hasFullContent} 为 {@code false}（标题或正文只填了一半）时，
     * 保存按钮的文案会变成「返回编辑」，因为此时没有可保存的完整内容。
     * </p>
     *
     * @param onSave         点击「保存」时执行
     * @param onDiscard      点击「丢弃」时执行
     * @param onCancel       点击「取消」时执行
     * @param hasFullContent 标题与正文是否都已填写
     */
    public void showSaveConfirm(Runnable onSave, Runnable onDiscard, Runnable onCancel,
                                boolean hasFullContent) {
        // 弹窗根容器：深色背景 + 20px 圆角，固定 400x200 便于居中展示
        AnchorPane root = new AnchorPane();
        root.setStyle("-fx-background-color: #1e1e1e; -fx-background-radius: 20;");
        root.setPrefSize(400, 200);

        // 标题：白色 18px，距顶部与左侧各 20px
        Label titleLabel = new Label(Idf.userLanguageBundle.getString("card.save.confirm.title"));
        titleLabel.setTextFill(Color.WHITE);
        titleLabel.setFont(new Font(18));
        AnchorPane.setTopAnchor(titleLabel, 20.0);
        AnchorPane.setLeftAnchor(titleLabel, 20.0);

        // 提示文案：浅灰色 14px，允许自动换行，占据标题下方区域
        Label messageLabel = new Label(Idf.userLanguageBundle.getString("card.save.confirm.message"));
        messageLabel.setTextFill(Color.web("#cccccc"));
        messageLabel.setFont(new Font(14));
        messageLabel.setWrapText(true);
        AnchorPane.setTopAnchor(messageLabel, 55.0);
        AnchorPane.setLeftAnchor(messageLabel, 20.0);
        AnchorPane.setRightAnchor(messageLabel, 20.0);

        // 有完整内容时按钮写「保存」，否则写「返回编辑」（语义上等同取消）
        String saveText = hasFullContent
            ? Idf.userLanguageBundle.getString("card.save.confirm.save")
            : Idf.userLanguageBundle.getString("card.save.confirm.return.edit");
        Button saveBtn = new Button(saveText);
        saveBtn.getStyleClass().addAll("card-edit-text-button", "primary");
        saveBtn.setOnAction(e -> onSave.run());
        // 绿色主按钮（#4CAF50）
        saveBtn.setStyle("-fx-text-fill: white; -fx-background-color: #4CAF50; -fx-background-radius: 5; -fx-padding: 6 16;");

        Button discardBtn = new Button(Idf.userLanguageBundle.getString("card.save.confirm.discard"));
        discardBtn.getStyleClass().addAll("card-edit-text-button", "danger");
        discardBtn.setOnAction(e -> onDiscard.run());
        // 红色危险按钮（#f44336）
        discardBtn.setStyle("-fx-text-fill: white; -fx-background-color: #f44336; -fx-background-radius: 5; -fx-padding: 6 16;");

        Button cancelBtn = new Button(Idf.userLanguageBundle.getString("card.cancel"));
        cancelBtn.getStyleClass().addAll("card-edit-text-button");
        cancelBtn.setOnAction(e -> onCancel.run());
        // 灰色次要按钮（#555555）
        cancelBtn.setStyle("-fx-text-fill: white; -fx-background-color: #555555; -fx-background-radius: 5; -fx-padding: 6 16;");

        // 按钮靠右排列，距底部与左右各 20px
        HBox buttonBar = new HBox(10, saveBtn, discardBtn, cancelBtn);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);
        AnchorPane.setBottomAnchor(buttonBar, 20.0);
        AnchorPane.setLeftAnchor(buttonBar, 20.0);
        AnchorPane.setRightAnchor(buttonBar, 20.0);

        root.getChildren().addAll(titleLabel, messageLabel, buttonBar);

        popupService.showPopup(root, null);
    }

    /**
     * 同步关闭保存确认框（不做淡出动画）。
     * <p>
     * 依次清除主区域的模糊效果、清空中央弹窗内容、恢复外层容器的鼠标响应、隐藏黑色遮罩。
     * 用于确认框按钮回调中，需要立即关闭并继续后续操作的场景。
     * </p>
     */
    public void hideSaveConfirmSync() {
        showingMainArea.setEffect(null);
        centerShowingArea.getChildren().clear();
        centerOutBox.setMouseTransparent(true);
        blackPane.setOpacity(0);
    }
}
