package com.xfty.homeworkchecker.service.ui.mainPage.card;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.model.CardItem;
import javafx.animation.Animation;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * CardListStore —— 卡片列表的数据视图。
 * <p>
 * 负责「内存卡片列表 ↔ 列表节点」的一致性维护，不涉及任何动效：
 * <ul>
 *   <li>{@link #reload()}：以磁盘数据为准重建整个列表（含关闭编辑态、空状态占位）；</li>
 *   <li>{@link #renderCard}：把单条数据渲染为可加入列表的节点（供列表重建与编辑退出动画复用）；</li>
 *   <li>启动清理：删除空的无效卡片、清空今日临时图片卡片。</li>
 * </ul>
 * 需要播放动画的场景由 {@link CardUiService} 在调用本类前后衔接相应的动画类。
 * </p>
 */
public class CardListStore {

    private static final Logger logger = LoggerFactory.getLogger(CardListStore.class);

    /** 卡片列表容器，每个子节点为一张卡片。 */
    private final VBox cardList;
    /** 无卡片时显示的占位面板。 */
    private final StackPane emptyPlaceholder;
    /** 占位面板中的提示文字。 */
    private final Label emptyHintLabel;
    /** 卡片数据持久化服务。 */
    private final ReminderCardService reminderCardService;
    /** 只读卡片渲染器。 */
    private final CardRenderer cardRenderer;
    /** 卡片字体配置。 */
    private final CardFontConfig fontConfig;
    /** 拖拽处理器，渲染卡片时用于绑定拖拽事件。 */
    private final CardDragHandler cardDragHandler;
    /** 编辑态会话，全量刷新时需要重置编辑状态与交互锁。 */
    private final CardEditSession editSession;

    /** 当前内存中的卡片数据，顺序与 {@link #cardList} 的子节点一一对应。 */
    private final List<CardItem> cards = new ArrayList<>();

    /** 锁定状态下点击卡片的回调（进入主编辑区）。 */
    private Runnable onEditMainClicked;
    /** 点击「编辑」按钮的回调。 */
    private Consumer<Integer> onEdit;
    /** 点击「删除」按钮的回调。 */
    private Consumer<Integer> onDelete;

    /**
     * @param cardList            卡片列表容器
     * @param emptyPlaceholder    空状态占位面板
     * @param emptyHintLabel      空状态提示文字
     * @param reminderCardService 卡片数据持久化服务
     * @param cardRenderer        只读卡片渲染器
     * @param fontConfig          卡片字体配置
     * @param cardDragHandler     拖拽处理器
     * @param editSession         编辑态会话
     */
    public CardListStore(VBox cardList, StackPane emptyPlaceholder, Label emptyHintLabel,
                         ReminderCardService reminderCardService, CardRenderer cardRenderer,
                         CardFontConfig fontConfig, CardDragHandler cardDragHandler,
                         CardEditSession editSession) {
        this.cardList = cardList;
        this.emptyPlaceholder = emptyPlaceholder;
        this.emptyHintLabel = emptyHintLabel;
        this.reminderCardService = reminderCardService;
        this.cardRenderer = cardRenderer;
        this.fontConfig = fontConfig;
        this.cardDragHandler = cardDragHandler;
        this.editSession = editSession;
    }

    /**
     * 注入卡片按钮的回调。
     * <p>
     * 回调依赖的动画类在本类之后创建，因此采用「构造后注入」的方式，避免构造顺序造成循环依赖。
     * </p>
     *
     * @param onEditMainClicked 锁定状态下点击卡片的回调
     * @param onEdit            点击「编辑」按钮的回调
     * @param onDelete          点击「删除」按钮的回调
     */
    public void setItemActions(Runnable onEditMainClicked, Consumer<Integer> onEdit, Consumer<Integer> onDelete) {
        this.onEditMainClicked = onEditMainClicked;
        this.onEdit = onEdit;
        this.onDelete = onDelete;
    }

    /** 返回内存中的卡片列表（实时引用，调用方可直接读取或就地修改）。 */
    public List<CardItem> cards() {
        return cards;
    }

    /**
     * 以磁盘数据为准重建卡片列表，但不播放编辑按钮渐显动画。
     * <p>
     * 供需要在刷新后立即恢复编辑态的场景使用（例如编辑期间删除其他卡片），
     * 避免按钮先渐显又立刻渐隐造成闪烁。
     * </p>
     */
    public void reload() {
        // 先停止所有编辑切换动画，避免回调继续操作即将被移除的节点
        for (Node card : cardList.getChildren()) {
            stopEditAnimation(card);
        }
        // 动画中断时可能仍处于交互禁用状态，统一恢复
        editSession.lockInteraction(false);

        // 任何一次全量刷新都会结束当前编辑态，避免输入框引用指向已被移除的节点
        editSession.clear();
        // 以磁盘数据为准重建内存列表，保证界面与持久化一致
        cards.clear();
        cards.addAll(reminderCardService.readCards());
        cardList.getChildren().clear();
        for (int i = 0; i < cards.size(); i++) {
            cardList.getChildren().add(renderCard(cards.get(i), i));
        }
        // 没有卡片时显示占位提示；有卡片时隐藏占位并释放布局空间
        boolean isEmpty = cards.isEmpty();
        emptyPlaceholder.setVisible(isEmpty);
        emptyPlaceholder.setManaged(isEmpty);
        if (isEmpty) {
            updateEmptyHint();
        }
    }

    /**
     * 将单条卡片数据渲染为可加入列表的 VBox 节点。
     * <p>
     * 把回调与当前字体配置一并传给 {@link CardRenderer}，使渲染器无需反向依赖本类。
     * </p>
     *
     * @param item  卡片数据
     * @param index 卡片下标
     * @return 卡片节点
     */
    public VBox renderCard(CardItem item, int index) {
        return cardRenderer.renderCard(
            item, index, fontConfig.family(), fontConfig.size(),
            onEditMainClicked,
            onEdit,
            onDelete,
            cardDragHandler
        );
    }

    /**
     * 计算下一张图片卡片的编号：以当前已有图片卡片数量 + 1 作为编号。
     */
    public int nextImageNumber() {
        int count = 0;
        for (CardItem item : cards) {
            if (item.getImagePath() != null && !item.getImagePath().isEmpty()) {
                count++;
            }
        }
        return count + 1;
    }

    /**
     * 启动时清理空卡片：删除标题与内容均为空白的卡片，并在有变更时回写持久化。
     */
    public void cleanupEmptyCardsOnStartup() {
        List<CardItem> diskCards = reminderCardService.readCards();
        // 标题与正文都为空（或只有空白字符）的卡片视为无效，启动时统一清理
        boolean removed = diskCards.removeIf(card ->
            (card.getTitle() == null || card.getTitle().trim().isEmpty())
            && (card.getContent() == null || card.getContent().trim().isEmpty())
        );
        // 只有确实删除了卡片才回写，避免无意义的磁盘 IO
        if (removed) {
            reminderCardService.writeCards(diskCards);
        }
    }

    /**
     * 移除今日生成的临时图片卡片（非持久化且带图片路径），同时删除对应图片文件。
     * <p>
     * 只处理数据与图片文件，列表刷新由调用方负责（需要同时触发编辑按钮渐显等 UI 收尾）。
     * </p>
     */
    public void removeTodayImageCards() {
        List<CardItem> diskCards = reminderCardService.readCards();
        boolean removed = false;
        // 用迭代器边遍历边删除，避免 ConcurrentModificationException
        var iterator = diskCards.iterator();
        while (iterator.hasNext()) {
            CardItem card = iterator.next();
            // 只清理「带图片且非持久化」的临时图片卡片；常驻图片卡片需要保留
            if (card.getImagePath() != null && !card.getImagePath().isEmpty() && !card.isPersistent()) {
                reminderCardService.deleteImageFile(card.getImagePath());
                iterator.remove();
                removed = true;
            }
        }
        if (removed) {
            reminderCardService.writeCards(diskCards);
        }
        logger.info("Removed today's temporary image cards, changed: {}", removed);
    }

    /**
     * 根据当前是否可编辑，设置空状态提示文案（可编辑/锁定两种）。
     * <p>
     * 锁定状态下提示用户先解锁，解锁状态下提示可以直接添加卡片。
     * </p>
     */
    public void updateEmptyHint() {
        if (Idf.isEditable) {
            emptyHintLabel.setText(Idf.userLanguageBundle.getString("card.empty.hint.unlocked"));
        } else {
            emptyHintLabel.setText(Idf.userLanguageBundle.getString("card.empty.hint.locked"));
        }
    }

    /**
     * 停止卡片上的编辑切换动画并清理节点属性。
     *
     * @param card 卡片根节点
     */
    private void stopEditAnimation(Node card) {
        Object animation = card.getProperties().remove(CardUiFactory.CARD_EDIT_ANIM_KEY);
        if (animation instanceof Animation playable) {
            playable.stop();
        }
    }
}
