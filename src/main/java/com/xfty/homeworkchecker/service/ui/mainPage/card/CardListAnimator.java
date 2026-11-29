package com.xfty.homeworkchecker.service.ui.mainPage.card;

import com.xfty.homeworkchecker.service.ui.motion.MotionEasing;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/**
 * CardListAnimator —— 卡片「装饰性」动效与锁定态同步。
 * <p>
 * 负责卡片按钮栏、编辑按钮、「添加卡片」按钮这三处与锁定/编辑状态联动的动画：
 * <ul>
 *   <li><b>锁定态同步</b>：锁定/解锁时为每张卡片增删 {@code locked} 样式，并播放按钮栏展开/收起动画；</li>
 *   <li><b>编辑按钮渐隐渐显</b>：某张卡片进入编辑时淡出其余卡片的编辑按钮，退出后渐显；</li>
 *   <li><b>新增按钮淡入淡出</b>：锁定时收起「添加卡片」按钮，解锁时展开。</li>
 * </ul>
 * 本类不修改卡片数据，也不负责列表的插入/删除动画（见 {@link CardInsertDeleteAnimator}）
 * 与编辑态切换动画（见 {@link CardEditAnimator}）。
 * </p>
 */
public class CardListAnimator {

    /** 按钮栏透明度动画时长（保持原有节奏）。 */
    private static final Duration BUTTON_BAR_FADE_DURATION = Duration.millis(200);
    /** 按钮栏高度弹簧动画时长（在原有节奏上放慢一倍）。 */
    private static final Duration BUTTON_BAR_HEIGHT_ANIM_DURATION = Duration.millis(400);
    /** 按钮栏当前动画在节点属性中的键，用于快速切换时停止旧动画。 */
    private static final String BUTTON_BAR_ANIM_KEY = "cardButtonBarAnim";
    /** 添加/收起「添加卡片」按钮的淡入淡出时长。 */
    private static final Duration ADD_BUTTON_FADE_DURATION = Duration.millis(150);
    /** 编辑期间其他卡片「编辑」按钮的渐隐/渐显时长。 */
    private static final Duration EDIT_BUTTON_FADE_DURATION = Duration.millis(150);
    /** 编辑按钮透明度动画在节点属性中的键，用于快速切换时停止旧动画。 */
    private static final String EDIT_BUTTON_ANIM_KEY = "cardEditButtonAnim";

    /** 卡片列表容器：每个子节点为一张卡片。 */
    private final VBox cardList;
    /** 「添加卡片」按钮。 */
    private final Button addCardButton;
    /** 确认界面，锁定时用于关闭仍打开的删除确认层。 */
    private final CardConfirmViews confirmViews;

    /**
     * @param cardList      卡片列表容器
     * @param addCardButton 「添加卡片」按钮
     * @param confirmViews  确认界面（关闭删除确认层）
     */
    public CardListAnimator(VBox cardList, Button addCardButton, CardConfirmViews confirmViews) {
        this.cardList = cardList;
        this.addCardButton = addCardButton;
        this.confirmViews = confirmViews;
    }

    /**
     * 响应锁定状态变化：更新所有卡片的悬停样式，并播放按钮栏动画。
     *
     * @param unlocked {@code true} 表示已解锁，{@code false} 表示已锁定
     */
    public void updateLockState(boolean unlocked) {
        for (Node card : cardList.getChildren()) {
            applyLockedStyle(card, unlocked);
            // 锁定后立即关闭仍打开的删除确认层，避免卡片保持模糊/变暗状态
            if (!unlocked) {
                confirmViews.dismissDeleteConfirm(card);
            }
            Region buttonBar = (Region) card.getProperties().get(CardUiFactory.BUTTON_BAR_PROPERTY);
            if (buttonBar != null && card instanceof Region cardRoot) {
                animateButtonBar(cardRoot, buttonBar, unlocked);
            }
        }
    }

    /**
     * 根据锁定状态为单张卡片增删 {@code locked} 样式类。
     * 锁定状态下卡片保持原色、悬停不高亮；解锁后恢复悬停效果。
     */
    private void applyLockedStyle(Node card, boolean unlocked) {
        if (unlocked) {
            card.getStyleClass().remove("locked");
        } else if (!card.getStyleClass().contains("locked")) {
            // 避免重复添加同名样式类
            card.getStyleClass().add("locked");
        }
    }

    /**
     * 渐隐除正在编辑卡片外的所有「编辑」按钮。
     * <p>
     * 编辑态下只允许操作当前卡片，其他卡片的编辑按钮淡出并禁止点击；
     * 按钮仍保留在布局中，避免按钮栏因节点消失而整体跳动。
     * </p>
     *
     * @param editingIndex 正在编辑的卡片下标，该卡片的按钮不参与渐隐
     */
    public void fadeOutOtherEditButtons(int editingIndex) {
        for (int i = 0; i < cardList.getChildren().size(); i++) {
            // 正在编辑的卡片稍后会被替换为编辑控件，无需处理
            if (i == editingIndex) continue;
            Node editButton = getEditButton(cardList.getChildren().get(i));
            if (editButton == null) continue;
            // 淡出期间立即禁止点击，避免透明按钮被误触
            editButton.setMouseTransparent(true);
            animateEditButtonOpacity(editButton, 0.0);
        }
    }

    /**
     * 让所有卡片的「编辑」按钮渐显。
     * <p>
     * 列表刷新后新渲染的按钮默认不透明，因此先归零再播放动画，才能看到渐显过程。
     * </p>
     */
    public void fadeInAllEditButtons() {
        fadeInOtherEditButtons(-1);
    }

    /**
     * 让除指定卡片外的「编辑」按钮渐显。
     * <p>
     * 编辑退出动画会把目标卡片的只读内容整体渐显，其编辑按钮已包含在内，
     * 因此需要排除该卡片，避免按钮先变透明再重新渐显造成闪烁。
     * </p>
     *
     * @param excludeIndex 不参与渐显的卡片下标，-1 表示处理全部卡片
     */
    public void fadeInOtherEditButtons(int excludeIndex) {
        for (int i = 0; i < cardList.getChildren().size(); i++) {
            if (i == excludeIndex) continue;
            Node editButton = getEditButton(cardList.getChildren().get(i));
            if (editButton == null) continue;
            // 新节点默认 opacity=1，先置零，动画才能从透明过渡到不透明
            editButton.setOpacity(0.0);
            // 渐显开始即恢复点击，避免动画结束后按钮短暂不可用
            editButton.setMouseTransparent(false);
            animateEditButtonOpacity(editButton, 1.0);
        }
    }

    /**
     * 从卡片根节点取出「编辑」按钮引用。
     *
     * @param cardNode 卡片根节点
     * @return 编辑按钮；图片卡片（无编辑按钮）或未登记时返回 null
     */
    private Node getEditButton(Node cardNode) {
        Object button = cardNode.getProperties().get(CardUiFactory.EDIT_BUTTON_PROPERTY);
        return button instanceof Node node ? node : null;
    }

    /**
     * 播放「编辑」按钮的透明度动画。
     * 若该按钮已有动画正在运行则先停止，保证快速切换时从当前透明度继续。
     *
     * @param editButton    编辑按钮节点
     * @param targetOpacity 目标透明度（0 为渐隐，1 为渐显）
     */
    private void animateEditButtonOpacity(Node editButton, double targetOpacity) {
        Timeline running = (Timeline) editButton.getProperties().get(EDIT_BUTTON_ANIM_KEY);
        if (running != null) {
            running.stop();
        }

        Timeline animation = new Timeline(
            new KeyFrame(EDIT_BUTTON_FADE_DURATION,
                new KeyValue(editButton.opacityProperty(), targetOpacity, Interpolator.EASE_BOTH)
            )
        );
        // 动画结束后移除引用，避免长期占用节点属性
        animation.setOnFinished(event -> editButton.getProperties().remove(EDIT_BUTTON_ANIM_KEY));
        editButton.getProperties().put(EDIT_BUTTON_ANIM_KEY, animation);
        animation.play();
    }

    /**
     * 播放单张卡片按钮栏的展开或收起动画。
     * 若已有动画正在运行则先停止，保证快速切换时动画从当前状态继续。
     *
     * @param cardRoot  卡片根节点，与按钮栏同步做高度动画
     * @param buttonBar 卡片按钮栏
     * @param unlocked  {@code true} 表示展开，{@code false} 表示收起
     */
    private void animateButtonBar(Region cardRoot, Region buttonBar, boolean unlocked) {
        // 编辑态下旧按钮栏已脱离卡片，直接跳过，避免动画作用到无效节点
        if (buttonBar.getParent() == null || !isDescendantOf(buttonBar, cardRoot)) {
            return;
        }

        Timeline running = (Timeline) buttonBar.getProperties().get(BUTTON_BAR_ANIM_KEY);
        if (running != null) {
            running.stop();
        }

        Timeline animation = unlocked
            ? createButtonBarExpandAnimation(cardRoot, buttonBar)
            : createButtonBarCollapseAnimation(cardRoot, buttonBar);
        buttonBar.getProperties().put(BUTTON_BAR_ANIM_KEY, animation);
        animation.play();
    }

    /**
     * 创建按钮栏展开动画：按钮栏高度从 0 增长到目标高度，卡片根节点同步长高。
     * <p>
     * 仅动画按钮栏自身时，卡片高度依赖父容器重新布局；动画结束再把按钮栏移出布局，
     * 会丢掉最后一帧尚未布局的高度并产生跳变。因此卡片根节点也参与高度动画，
     * 保证任意时刻的卡片高度都与按钮栏状态一致。
     * </p>
     */
    private Timeline createButtonBarExpandAnimation(Region cardRoot, Region buttonBar) {
        // 先记录当前（锁定态）卡片与按钮栏状态，作为动画起点
        double startCardHeight = Math.max(cardRoot.getHeight(), 1);
        double startBarHeight = buttonBar.isManaged() ? Math.max(buttonBar.getHeight(), 0) : 0;
        double startOpacity = buttonBar.getOpacity();

        // 临时恢复自动尺寸，测量完全展开后的按钮栏与卡片目标高度
        buttonBar.setMinHeight(Region.USE_COMPUTED_SIZE);
        buttonBar.setPrefHeight(Region.USE_COMPUTED_SIZE);
        buttonBar.setMaxHeight(Region.USE_COMPUTED_SIZE);
        cardRoot.setMinHeight(Region.USE_COMPUTED_SIZE);
        cardRoot.setPrefHeight(Region.USE_COMPUTED_SIZE);
        cardRoot.setMaxHeight(Region.USE_COMPUTED_SIZE);
        buttonBar.setVisible(true);
        buttonBar.setManaged(true);
        buttonBar.applyCss();
        cardRoot.applyCss();
        double targetHeight = buttonBar.prefHeight(-1);
        double targetCardHeight = measureCardHeight(cardRoot);

        buttonBar.setMinHeight(0);
        // 首选高度与最大高度从当前状态同步动画，让弹簧过冲能真正体现在布局高度上
        buttonBar.setPrefHeight(startBarHeight);
        buttonBar.setMaxHeight(startBarHeight);
        buttonBar.setOpacity(startOpacity);
        // 卡片根节点从当前锁定高度同步长高，避免最后一帧跳变
        cardRoot.setMinHeight(0);
        cardRoot.setPrefHeight(startCardHeight);
        cardRoot.setMaxHeight(startCardHeight);

        Timeline expand = new Timeline(
            // 高度放慢一倍，透明度仍使用原有 200ms 节奏
            new KeyFrame(BUTTON_BAR_HEIGHT_ANIM_DURATION,
                // 高度使用类 iOS 弹簧曲线：缓慢展开并带轻微回弹
                new KeyValue(buttonBar.prefHeightProperty(), targetHeight, MotionEasing.SPRING),
                new KeyValue(buttonBar.maxHeightProperty(), targetHeight, MotionEasing.SPRING),
                new KeyValue(cardRoot.prefHeightProperty(), targetCardHeight, MotionEasing.SPRING),
                new KeyValue(cardRoot.maxHeightProperty(), targetCardHeight, MotionEasing.SPRING)
            ),
            new KeyFrame(BUTTON_BAR_FADE_DURATION,
                // 透明度保持线性渐变
                new KeyValue(buttonBar.opacityProperty(), 1, Interpolator.LINEAR)
            )
        );
        expand.setOnFinished(event -> finishButtonBarAnimation(cardRoot, buttonBar, true));
        return expand;
    }

    /**
     * 创建按钮栏收起动画：按钮栏高度从当前高度收缩到 0，卡片根节点同步缩回。
     * <p>
     * 收起前先测量按钮栏移出布局后的卡片目标高度（同时包含 VBox 间距的变化），
     * 再让卡片根节点直接动画到该高度，避免动画结束后卡片突然“顿”一下。
     * </p>
     */
    private Timeline createButtonBarCollapseAnimation(Region cardRoot, Region buttonBar) {
        double startCardHeight = Math.max(cardRoot.getHeight(), 1);
        double startHeight = buttonBar.getHeight();
        if (startHeight <= 0) {
            startHeight = Math.max(buttonBar.prefHeight(-1), 1);
        }

        // 临时把按钮栏移出布局，测量卡片收起后的真实目标高度
        buttonBar.setManaged(false);
        buttonBar.setVisible(false);
        cardRoot.setMinHeight(Region.USE_COMPUTED_SIZE);
        cardRoot.setPrefHeight(Region.USE_COMPUTED_SIZE);
        cardRoot.setMaxHeight(Region.USE_COMPUTED_SIZE);
        cardRoot.applyCss();
        double targetCardHeight = measureCardHeight(cardRoot);
        // 恢复按钮栏，随后立即改为显式动画起点
        buttonBar.setManaged(true);
        buttonBar.setVisible(true);

        buttonBar.setMinHeight(0);
        // 从当前高度同步收缩首选高度与最大高度，弹簧只做无过冲收束
        buttonBar.setPrefHeight(startHeight);
        buttonBar.setMaxHeight(startHeight);
        cardRoot.setMinHeight(0);
        cardRoot.setPrefHeight(startCardHeight);
        cardRoot.setMaxHeight(startCardHeight);

        Timeline collapse = new Timeline(
            // 高度放慢一倍，透明度仍使用原有 200ms 节奏
            new KeyFrame(BUTTON_BAR_HEIGHT_ANIM_DURATION,
                // 收起使用无过冲曲线，避免高度出现负值
                new KeyValue(buttonBar.prefHeightProperty(), 0, MotionEasing.SPRING_EXIT),
                new KeyValue(buttonBar.maxHeightProperty(), 0, MotionEasing.SPRING_EXIT),
                new KeyValue(cardRoot.prefHeightProperty(), targetCardHeight, MotionEasing.SPRING_EXIT),
                new KeyValue(cardRoot.maxHeightProperty(), targetCardHeight, MotionEasing.SPRING_EXIT)
            ),
            new KeyFrame(BUTTON_BAR_FADE_DURATION,
                // 透明度保持线性渐变
                new KeyValue(buttonBar.opacityProperty(), 0, Interpolator.LINEAR)
            )
        );
        collapse.setOnFinished(event -> finishButtonBarAnimation(cardRoot, buttonBar, false));
        return collapse;
    }

    /**
     * 判断节点是否位于指定祖先节点之下。
     * <p>
     * 卡片内容现在包裹在 StackPane 中，按钮栏与卡片根节点之间多了一层容器，
     * 因此不能再依赖固定的父子层级判断。
     * </p>
     *
     * @param node     待检查的节点
     * @param ancestor 期望的祖先节点
     * @return {@code true} 表示 node 是 ancestor 自身或其后代
     */
    private boolean isDescendantOf(Node node, Node ancestor) {
        for (Node current = node; current != null; current = current.getParent()) {
            if (current == ancestor) {
                return true;
            }
        }
        return false;
    }

    /**
     * 测量卡片根节点在给定宽度下的首选高度。
     *
     * @param cardRoot 卡片根节点
     * @return 至少为 1 的首选高度
     */
    private double measureCardHeight(Region cardRoot) {
        double width = cardRoot.getWidth();
        if (width <= 0) {
            width = cardList.getWidth();
        }
        double height = width > 0 ? cardRoot.prefHeight(width) : cardRoot.prefHeight(-1);
        return Math.max(height, 1);
    }

    /**
     * 按钮栏动画结束后的状态复位。
     *
     * @param cardRoot  卡片根节点
     * @param buttonBar 卡片按钮栏
     * @param expanded  {@code true} 表示展开动画结束，{@code false} 表示收起动画结束
     */
    private void finishButtonBarAnimation(Region cardRoot, Region buttonBar, boolean expanded) {
        if (!expanded) {
            // 先移出布局，再恢复卡片自动高度；此时卡片已收束到目标高度，不会跳变
            buttonBar.setVisible(false);
            buttonBar.setManaged(false);
        }
        // 恢复自动高度，避免限制后续字体/内容变化时的布局
        buttonBar.setMinHeight(Region.USE_COMPUTED_SIZE);
        buttonBar.setPrefHeight(Region.USE_COMPUTED_SIZE);
        buttonBar.setMaxHeight(Region.USE_COMPUTED_SIZE);
        cardRoot.setMinHeight(Region.USE_COMPUTED_SIZE);
        cardRoot.setPrefHeight(Region.USE_COMPUTED_SIZE);
        cardRoot.setMaxHeight(Region.USE_COMPUTED_SIZE);
        buttonBar.getProperties().remove(BUTTON_BAR_ANIM_KEY);
    }

    /**
     * 停止卡片按钮栏的展开/收起动画。
     * <p>
     * 进入编辑时卡片高度将交给编辑切换动画控制，必须先停掉可能仍在运行的
     * 按钮栏高度动画，避免两个 Timeline 同时修改同一个高度属性。
     * </p>
     *
     * @param cardRoot 卡片根节点
     */
    public void stopButtonBarAnimation(Region cardRoot) {
        Object buttonBar = cardRoot.getProperties().get(CardUiFactory.BUTTON_BAR_PROPERTY);
        if (buttonBar instanceof Region bar) {
            Object animation = bar.getProperties().remove(BUTTON_BAR_ANIM_KEY);
            if (animation instanceof Timeline timeline) {
                timeline.stop();
            }
        }
    }

    /**
     * 以淡出动画折叠「添加卡片」按钮，并更新空状态提示。
     * <p>
     * 锁定状态下不允许新增卡片，因此按钮需要淡出并从布局中移除。
     * </p>
     *
     * @param onEmptyStateChanged 空状态提示的刷新回调（列表为空时才需要）
     */
    public void collapseAddButton(Runnable onEmptyStateChanged) {
        addCardButton.setManaged(false);
        Timeline fadeOut = new Timeline(
            new KeyFrame(ADD_BUTTON_FADE_DURATION,
                new KeyValue(addCardButton.opacityProperty(), 0, Interpolator.EASE_OUT)
            )
        );
        fadeOut.setOnFinished(e -> {
            addCardButton.setVisible(false);
            // 无卡片时占位提示需要从「可添加」切换为「请先解锁」
            if (cardList.getChildren().isEmpty() && onEmptyStateChanged != null) {
                onEmptyStateChanged.run();
            }
        });
        fadeOut.play();
    }

    /**
     * 以淡入动画展开「添加卡片」按钮，并更新空状态提示。
     * <p>
     * 解锁后恢复新增卡片能力。
     * </p>
     *
     * @param onEmptyStateChanged 空状态提示的刷新回调（列表为空时才需要）
     */
    public void expandAddButton(Runnable onEmptyStateChanged) {
        addCardButton.setVisible(true);
        addCardButton.setManaged(true);
        Timeline fadeIn = new Timeline(
            new KeyFrame(ADD_BUTTON_FADE_DURATION,
                new KeyValue(addCardButton.opacityProperty(), 1, Interpolator.EASE_OUT)
            )
        );
        fadeIn.setOnFinished(e -> {
            if (cardList.getChildren().isEmpty() && onEmptyStateChanged != null) {
                onEmptyStateChanged.run();
            }
        });
        fadeIn.play();
    }

}
