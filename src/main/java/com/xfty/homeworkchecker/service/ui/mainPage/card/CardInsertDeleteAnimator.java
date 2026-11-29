package com.xfty.homeworkchecker.service.ui.mainPage.card;

import com.xfty.homeworkchecker.model.CardItem;
import com.xfty.homeworkchecker.service.ui.motion.MotionEasing;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Consumer;

/**
 * CardInsertDeleteAnimator —— 卡片列表的插入与删除动效。
 * <p>
 * 处理「卡片数量发生变化」时列表的空间让出与收回：
 * <ul>
 *   <li><b>插入</b>：在列表顶部插入高度为 0 的占位容器，高度与卡片缩放同步增长，
 *       已有卡片随布局平滑下移，动画结束后让新卡片进入编辑态；</li>
 *   <li><b>删除</b>：卡片高度与缩放同步收缩到 0，动画结束后才真正删除数据并刷新列表；</li>
 *   <li><b>取消新建</b>：按插入的反方向收起，动画结束后删除这张空卡片。</li>
 * </ul>
 * 动画结束后委托 {@code onReload}（刷新列表）与 {@code onDeleteCommit}（删除数据）完成状态落地。
 * </p>
 */
public class CardInsertDeleteAnimator {

    private static final Logger logger = LoggerFactory.getLogger(CardInsertDeleteAnimator.class);

    /** 新增卡片时「让出空间 + 新卡片放大」的动画时长（在原有节奏上放慢一倍）。 */
    private static final Duration CARD_INSERT_ANIM_DURATION = Duration.millis(560);
    /** 取消新建卡片时「卡片缩小 + 空间收回」的反向动画时长，与插入动画保持一致。 */
    private static final Duration CARD_REMOVE_ANIM_DURATION = CARD_INSERT_ANIM_DURATION;
    /** 删除已有卡片时的收起动画时长，保持操作轻快。 */
    private static final Duration CARD_DELETE_ANIM_DURATION = Duration.millis(300);
    /** 卡片移除动画在节点属性中的键，用于动画结束后清理引用。 */
    private static final String CARD_REMOVE_ANIM_KEY = "cardRemoveAnim";

    /** 卡片列表容器。 */
    private final VBox cardList;
    /** 「添加卡片」按钮。 */
    private final Button addCardButton;
    /** 无卡片时显示的占位面板。 */
    private final StackPane emptyPlaceholder;
    /** 卡片区域滚动面板。 */
    private final ScrollPane cardScrollPane;
    /** 卡片字体配置，用于构建与最终编辑态一致的临时卡片。 */
    private final CardFontConfig fontConfig;
    /** 编辑态会话，插入动画结束后需要标记「正在编辑新建卡片」。 */
    private final CardEditSession editSession;
    /** 编辑动画协调者，插入动画结束后静默进入编辑态。 */
    private final CardEditAnimator editAnimator;
    /** 列表刷新回调（重新读取数据并重建列表）。 */
    private final Runnable onReload;
    /** 删除数据回调，参数为卡片下标。 */
    private final Consumer<Integer> onDeleteCommit;

    /**
     * @param cardList        卡片列表容器
     * @param addCardButton   「添加卡片」按钮
     * @param emptyPlaceholder 空状态占位面板
     * @param cardScrollPane  卡片区域滚动面板
     * @param fontConfig      卡片字体配置
     * @param editSession     编辑态会话
     * @param editAnimator    编辑动画协调者
     * @param onReload        列表刷新回调
     * @param onDeleteCommit  删除数据回调
     */
    public CardInsertDeleteAnimator(VBox cardList, Button addCardButton, StackPane emptyPlaceholder,
                                    ScrollPane cardScrollPane, CardFontConfig fontConfig,
                                    CardEditSession editSession, CardEditAnimator editAnimator,
                                    Runnable onReload, Consumer<Integer> onDeleteCommit) {
        this.cardList = cardList;
        this.addCardButton = addCardButton;
        this.emptyPlaceholder = emptyPlaceholder;
        this.cardScrollPane = cardScrollPane;
        this.fontConfig = fontConfig;
        this.editSession = editSession;
        this.editAnimator = editAnimator;
        this.onReload = onReload;
        this.onDeleteCommit = onDeleteCommit;
    }

    /**
     * 播放新增卡片的插入动画。
     * <p>
     * 在列表顶部插入一个高度为 0 的占位容器，让已有卡片先保持原位；
     * 随后占位容器高度从 0 增长到新卡片高度，已有卡片随布局平滑下移。
     * 新卡片放在占位容器中央，缩放开销与容器高度同步，从中心由小变大，
     * 最终正好铺满让出的空间。
     * </p>
     *
     * @param item 已持久化的新卡片数据
     */
    public void playInsert(CardItem item) {
        // 动画期间禁止操作旧卡片节点：此时列表下标尚未加入新卡片，点击会导致索引错位
        cardList.setMouseTransparent(true);
        addCardButton.setDisable(true);
        // 空状态占位会与新卡片重叠，先隐藏；动画结束后由列表刷新恢复正确状态
        emptyPlaceholder.setVisible(false);
        emptyPlaceholder.setManaged(false);
        // 新卡片插入在顶部，确保动画在可视区域内
        cardScrollPane.setVvalue(0);

        // 构建与最终编辑态一致的临时卡片，保证动画结束后的高度不跳变
        VBox animatedCard = buildInsertAnimationCard(item, 0);

        // 插入占位容器：初始高度 0，已有卡片保持原位
        StackPane insertionSlot = new StackPane(animatedCard);
        insertionSlot.setMinHeight(0);
        insertionSlot.setPrefHeight(0);
        insertionSlot.setMaxHeight(0);
        cardList.getChildren().add(0, insertionSlot);

        // 先应用 CSS 并布局，才能测量编辑态卡片的真实高度
        cardList.applyCss();
        cardList.layout();
        double listWidth = cardList.getWidth();
        if (listWidth <= 0) {
            // 极端情况下尚未布局完成，退化为使用首选宽度避免测量为 0
            listWidth = cardList.getPrefWidth();
        }
        double contentWidth = Math.max(
            listWidth - cardList.getInsets().getLeft() - cardList.getInsets().getRight(), 1);
        double targetHeight = Math.max(animatedCard.prefHeight(contentWidth), 1);

        // 固定卡片布局高度，视觉尺寸完全交给 scale 控制，避免被占位容器压扁
        animatedCard.setMinHeight(targetHeight);
        animatedCard.setPrefHeight(targetHeight);
        animatedCard.setMaxHeight(targetHeight);
        animatedCard.setScaleX(0.0);
        animatedCard.setScaleY(0.0);

        Timeline animation = new Timeline(
            new KeyFrame(CARD_INSERT_ANIM_DURATION,
                // 首选高度与最大高度同步使用弹簧曲线，允许过冲并真实参与 VBox 布局
                new KeyValue(insertionSlot.prefHeightProperty(), targetHeight, MotionEasing.SPRING),
                new KeyValue(insertionSlot.maxHeightProperty(), targetHeight, MotionEasing.SPRING),
                // 缩放使用同一条弹簧曲线，保证任意时刻卡片视觉高度与预留空间一致
                new KeyValue(animatedCard.scaleXProperty(), 1.0, MotionEasing.SPRING),
                new KeyValue(animatedCard.scaleYProperty(), 1.0, MotionEasing.SPRING)
            )
        );
        animation.setOnFinished(event -> {
            // 恢复交互并重建列表：同步新卡片数据、修正所有卡片按钮的下标
            cardList.setMouseTransparent(false);
            addCardButton.setDisable(false);
            onReload.run();
            if (!cardList.getChildren().isEmpty()) {
                // 动画结束后让顶部新卡片进入编辑态
                editSession.setNewCard(true);
                editSession.setIndex(0);
                cardScrollPane.setVvalue(0);
                // 插入动画已经把卡片展开到编辑高度，这里静默替换内容即可
                editAnimator.enterEdit(0, false);
            }
        });
        animation.play();
        logger.debug("Played card insert animation for card {}", item.getId());
    }

    /**
     * 播放删除卡片时的收起动画，动画结束后再真正删除数据并刷新列表。
     *
     * @param index 要删除的卡片下标
     */
    public void deleteWithAnimation(int index) {
        // 索引失效时退化为直接删除，避免操作不存在的节点
        if (index < 0 || index >= cardList.getChildren().size()) {
            onDeleteCommit.accept(index);
            return;
        }
        // 节点已经在播放删除动画时忽略重复点击
        if (cardList.getChildren().get(index).getProperties().containsKey(CARD_REMOVE_ANIM_KEY)) {
            return;
        }
        playRemoveAnimation(index, CARD_DELETE_ANIM_DURATION);
    }

    /**
     * 播放新建卡片取消时的反向收起动画。
     * <p>
     * 插入动画是「顶部空间撑开 + 卡片放大」，取消时按相反方向执行：
     * 卡片高度收缩到 0、缩放回到 0，下方卡片随空间收回向上移动；
     * 动画结束后再删除数据并刷新列表，避免卡片瞬间消失造成跳变。
     * </p>
     *
     * @param index 要移除的卡片下标
     */
    public void removeNewCardWithAnimation(int index) {
        playRemoveAnimation(index, CARD_REMOVE_ANIM_DURATION);
    }

    /**
     * 播放卡片收起动画，动画结束后删除数据并刷新列表。
     *
     * @param index    要移除的卡片下标
     * @param duration 动画时长
     */
    private void playRemoveAnimation(int index, Duration duration) {
        // 索引失效时直接删除，避免访问不存在的节点
        if (index < 0 || index >= cardList.getChildren().size()) {
            onDeleteCommit.accept(index);
            return;
        }

        Region cardNode = (Region) cardList.getChildren().get(index);
        // 防止重复点击触发多个动画与多次删除
        if (cardNode.getProperties().containsKey(CARD_REMOVE_ANIM_KEY)) {
            return;
        }
        // 动画期间禁止继续点击卡片或新增按钮，避免重复触发删除
        cardList.setMouseTransparent(true);
        addCardButton.setDisable(true);

        // 先完成一次布局，拿到卡片当前真实高度；尚未布局时退化为按内容测量
        cardList.applyCss();
        cardList.layout();
        double startHeight = cardNode.getHeight();
        if (startHeight <= 0) {
            double listWidth = cardList.getWidth();
            if (listWidth <= 0) {
                listWidth = cardList.getPrefWidth();
            }
            double contentWidth = Math.max(
                listWidth - cardList.getInsets().getLeft() - cardList.getInsets().getRight(), 1);
            startHeight = Math.max(cardNode.prefHeight(contentWidth), 1);
        }

        // 固定初始高度，再同步收缩首选/最大高度，避免内容把卡片重新撑开
        cardNode.setMinHeight(0);
        cardNode.setPrefHeight(startHeight);
        cardNode.setMaxHeight(startHeight);
        cardNode.setScaleX(1.0);
        cardNode.setScaleY(1.0);

        Timeline animation = new Timeline(
            new KeyFrame(duration,
                // 高度与缩放使用同一条非线性减速曲线同步收缩，不使用弹簧回弹
                new KeyValue(cardNode.prefHeightProperty(), 0, MotionEasing.EASE_OUT_CUBIC),
                new KeyValue(cardNode.maxHeightProperty(), 0, MotionEasing.EASE_OUT_CUBIC),
                new KeyValue(cardNode.scaleXProperty(), 0.0, MotionEasing.EASE_OUT_CUBIC),
                new KeyValue(cardNode.scaleYProperty(), 0.0, MotionEasing.EASE_OUT_CUBIC)
            )
        );
        animation.setOnFinished(event -> {
            cardNode.getProperties().remove(CARD_REMOVE_ANIM_KEY);
            // 动画结束后删除数据并重建列表，交互状态由重建后的节点接管
            cardList.setMouseTransparent(false);
            addCardButton.setDisable(false);
            onDeleteCommit.accept(index);
        });
        cardNode.getProperties().put(CARD_REMOVE_ANIM_KEY, animation);
        animation.play();
    }

    /**
     * 构建插入动画使用的编辑态卡片节点。
     * <p>
     * 结构与 {@link CardEditAnimator#enterEdit(int)} 最终生成的节点一致，使测量高度准确；
     * 动画期间整张卡片不可操作，因此保存/取消回调使用空实现。
     * </p>
     *
     * @param item  新卡片数据
     * @param index 卡片下标
     * @return 含编辑控件的卡片根节点
     */
    private VBox buildInsertAnimationCard(CardItem item, int index) {
        VBox cardRoot = new VBox();
        cardRoot.getStyleClass().addAll("card-item", CardUiFactory.severityStyleClass(item.getSeverity()));
        cardRoot.setFillWidth(true);

        VBox editBody = CardEditBodyFactory.create(
            item, index, fontConfig.family(), fontConfig.size(),
            () -> { }, () -> { },
            null, null, severity -> { }
        );
        cardRoot.getChildren().add(editBody);
        return cardRoot;
    }
}
