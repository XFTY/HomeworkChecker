package com.xfty.homeworkchecker.service.ui.mainPage.card;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.model.CardItem;
import com.xfty.homeworkchecker.service.ui.mainPage.popup.PopupService;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.List;

/**
 * CardUiService —— 主界面右侧警示卡片区域的编排入口。
 * <p>
 * 本类只做「状态归属 + 流程编排」，具体能力按下表拆分到同包的协作类：
 *
 * <pre>
 * 职责                          协作类                       说明
 * ------------------------------------------------------------------------------------
 * 列表数据与刷新                {@link CardListStore}        内存列表 ↔ 节点一致性、启动清理
 * 编辑态状态                    {@link CardEditSession}      正在编辑哪张卡片、草稿、交互封锁
 * 编辑进入/退出动效             {@link CardEditAnimator}     高度弹簧 + 内容交叉淡变、警示色渐变
 * 按钮栏/编辑按钮/新增按钮动效   {@link CardListAnimator}     锁定态同步与装饰性动画
 * 插入/删除动效                 {@link CardInsertDeleteAnimator} 列表空间让出与收回
 * 未保存编辑确认                {@link CardEditConfirmFlow}  切换场景前的保存/丢弃询问
 * 只读卡片渲染                  {@link CardRenderer}         图片滑杆、按钮栏、确认层装配
 * </pre>
 *
 * <p>本类在 {@code MainPage} 构造时被创建，并通过构造函数注入所需的 JavaFX 控件引用。
 * 典型调用链：</p>
 * <pre>
 * MainPage.onAddCard()            → onAddCard() → 插入动画 → 进入编辑态
 * MainPage.onscreenShotButtonPressed()
 *                                 → checkActiveCardEditing(截图)
 * 卡片「保存」按钮                 → saveEditCard() → 退出编辑动画
 * 卡片「删除」按钮                 → 卡片内确认层 → 删除收起动画 → 删除数据 → 刷新列表
 * 卡片拖放结束                     → commitReorderSilent() → 刷新列表
 * </pre>
 */
public class CardUiService {

    /** SplitPane 分隔条比例达到该值时折叠卡片区域。 */
    private static final double CARD_COLLAPSE_THRESHOLD = 0.90;

    // ==================== UI 组件引用 ====================

    /** 卡片列表容器，每个子节点为一张卡片。 */
    private final VBox cardList;
    /** 「添加卡片」按钮。 */
    private final Button addCardButton;
    /** 包裹卡片区域的整体容器（用于折叠/展开）。 */
    private final VBox cardContainer;
    /** 卡片区域的滚动面板。 */
    private final ScrollPane cardScrollPane;
    /** 分隔主显示区与卡片区的 SplitPane。 */
    private final SplitPane mainSplitPane;

    // ==================== 协作对象 ====================

    /** 卡片数据持久化服务。 */
    private final ReminderCardService reminderCardService;
    /** 卡片字体配置。 */
    private final CardFontConfig fontConfig;
    /** 编辑态会话。 */
    private final CardEditSession editSession;
    /** 卡片列表数据视图。 */
    private final CardListStore cardStore;
    /** 列表装饰动效。 */
    private final CardListAnimator listAnimator;
    /** 编辑进入/退出动效。 */
    private final CardEditAnimator editAnimator;
    /** 插入/删除动效。 */
    private final CardInsertDeleteAnimator insertDeleteAnimator;
    /** 未保存编辑确认流程。 */
    private final CardEditConfirmFlow confirmFlow;

    // ==================== SplitPane 状态 ====================

    /** 折叠前分隔条的最后一个位置，用于恢复。 */
    private double lastDividerPosition = 0.65;
    /** 卡片区域当前是否展开。 */
    private boolean isCardExpanded = true;

    /**
     * 构造卡片 UI 服务。
     *
     * @param cardList            卡片列表容器
     * @param addCardButton       "添加卡片"按钮
     * @param emptyPlaceholder    空状态占位面板
     * @param emptyHintLabel      空状态提示文字
     * @param cardContainer       卡片区域整体容器
     * @param cardScrollPane      卡片区域滚动面板
     * @param showingMainArea     主显示区域
     * @param centerShowingArea   中央弹层承载区域
     * @param centerOutBox        弹层外部容器
     * @param blackPane           弹层背景遮罩
     * @param mainSplitPane       主分隔面板
     * @param popupService        弹层服务
     * @param reminderCardService 卡片数据持久化服务
     * @param onEditMainClicked   编辑主区域按钮的回调
     */
    public CardUiService(
            VBox cardList, Button addCardButton, StackPane emptyPlaceholder, Label emptyHintLabel,
            VBox cardContainer, ScrollPane cardScrollPane,
            AnchorPane showingMainArea, AnchorPane centerShowingArea,
            VBox centerOutBox, Pane blackPane,
            SplitPane mainSplitPane,
            PopupService popupService,
            ReminderCardService reminderCardService,
            Runnable onEditMainClicked) {
        this.cardList = cardList;
        this.addCardButton = addCardButton;
        this.cardContainer = cardContainer;
        this.cardScrollPane = cardScrollPane;
        this.mainSplitPane = mainSplitPane;
        this.reminderCardService = reminderCardService;
        this.fontConfig = new CardFontConfig();
        this.editSession = new CardEditSession(cardList, addCardButton);

        // 确认界面：删除确认层在卡片内展示，保存确认框复用主界面的弹层容器
        CardConfirmViews confirmViews = new CardConfirmViews(
            popupService, showingMainArea, centerShowingArea, centerOutBox, blackPane
        );
        // 渲染器只负责只读卡片，编辑控件与确认界面由各自工厂/组件提供
        CardRenderer cardRenderer = new CardRenderer(reminderCardService, confirmViews);

        // 拖拽处理器在拖放结束时提交排序并刷新列表；编辑任意卡片期间禁止拖拽
        CardDragHandler cardDragHandler = new CardDragHandler(
            cardList, this::commitReorderSilent, this::loadCards, editSession::isEditing
        );
        cardDragHandler.setupDropTarget();

        this.listAnimator = new CardListAnimator(cardList, addCardButton, confirmViews);
        this.cardStore = new CardListStore(
            cardList, emptyPlaceholder, emptyHintLabel,
            reminderCardService, cardRenderer, fontConfig, cardDragHandler, editSession
        );
        this.editAnimator = new CardEditAnimator(
            cardList, editSession, fontConfig, cardStore, listAnimator,
            this::saveEditCard, this::cancelEditCard, this::loadCards
        );
        this.insertDeleteAnimator = new CardInsertDeleteAnimator(
            cardList, addCardButton, emptyPlaceholder, cardScrollPane,
            fontConfig, editSession, editAnimator, this::loadCards, this::deleteCard
        );
        this.confirmFlow = new CardEditConfirmFlow(
            editSession, cardStore, reminderCardService, confirmViews,
            popupService, this::deleteCard, this::loadCards
        );

        // 卡片按钮的回调依赖上面创建的动画类，因此在装配完成后一次性注入
        cardStore.setItemActions(
            onEditMainClicked,
            editAnimator::enterEdit,
            insertDeleteAnimator::deleteWithAnimation
        );

        // 锁定/解锁时同步卡片的悬停样式，并播放按钮栏展开/收起动画
        Idf.editableProperty.addListener((obs, oldVal, unlocked) -> listAnimator.updateLockState(unlocked));
    }

    /**
     * 更新卡片字体/字号配置，并重置当前编辑状态（配置变更后重新渲染卡片）。
     *
     * @param fontFamily 字体族
     * @param fontSize   卡片字号（像素）
     */
    public void setFontConfig(String fontFamily, double fontSize) {
        fontConfig.update(fontFamily, fontSize);
        editSession.clear();
    }

    /** 判断当前是否有卡片处于编辑态。 */
    public boolean isEditingCard() {
        return editSession.isEditing();
    }

    /** 返回正在编辑的卡片下标，无编辑时为 -1。 */
    public int getEditingCardIndex() {
        return editSession.index();
    }

    /**
     * 从持久化服务重新读取卡片数据并刷新整个卡片列表 UI。
     * 同时重置所有编辑状态，并根据卡片数量切换空状态占位面板。
     */
    public void loadCards() {
        // 先记录刷新前是否处于编辑态：若刚结束编辑，重建列表后需要让编辑按钮渐显
        boolean wasEditing = editSession.isEditing();
        cardStore.reload();
        // 编辑结束后重建的按钮默认不透明，统一从透明渐显，形成平滑的恢复效果
        if (wasEditing) {
            listAnimator.fadeInAllEditButtons();
        }
    }

    /**
     * 计算下一张图片卡片的编号：以当前已有图片卡片数量 + 1 作为编号。
     */
    public int getNextImageNumber() {
        return cardStore.nextImageNumber();
    }

    /**
     * 启动时清理空卡片：删除标题与内容均为空白的卡片，并在有变更时回写持久化。
     */
    public void cleanupEmptyCardsOnStartup() {
        cardStore.cleanupEmptyCardsOnStartup();
    }

    /**
     * 清理正在编辑的新卡片：若新建卡片标题与内容均为空，则将其删除。
     */
    public void cleanupEditingCard() {
        // 仅处理「正在编辑的新建卡片」；编辑已有卡片时不应在退出时删除原卡片
        if (editSession.isNewCard() && editSession.isEditing()) {
            // 新建卡片完全没填内容 → 退出时静默删除，避免留下空卡片
            if (editSession.draftTitle().isEmpty() && editSession.draftContent().isEmpty()) {
                deleteCard(editSession.index());
            }
        }
    }

    /**
     * 移除今日生成的临时图片卡片（非持久化且带图片路径），
     * 同时删除对应图片文件，最后刷新卡片列表。
     */
    public void removeTodayImageCards() {
        cardStore.removeTodayImageCards();
        loadCards();
    }

    /**
     * 在切换到其他操作前处理当前正在编辑的卡片（详见 {@link CardEditConfirmFlow#proceed}）。
     *
     * @param onProceed 编辑状态处理完成后要执行的回调
     * @return {@code true} 表示 {@code onProceed} 已同步执行完成
     */
    public boolean checkActiveCardEditing(Runnable onProceed) {
        return confirmFlow.proceed(onProceed);
    }

    /**
     * 新增卡片：先处理当前编辑状态，再创建一条空卡片并播放插入动画，动画结束后进入编辑。
     */
    public void onAddCard() {
        // 先处理可能存在的编辑态；处理完成（同步或弹框确认后）再执行闭包
        checkActiveCardEditing(() -> {
            // 创建一张空的 INFO 卡片，时间戳为今天，创建日期用于「是否属于今天」判断
            CardItem newItem = new CardItem(
                CardItem.Severity.INFO, "", "", ReminderCardService.generateTimestamp()
            );
            newItem.setCreatedDate(Idf.year + Idf.month + Idf.day);
            // 先落盘再播放动画，动画结束后统一刷新列表
            reminderCardService.addCardAtTop(newItem);
            insertDeleteAnimator.playInsert(newItem);
        });
    }

    /**
     * 保存指定卡片的编辑内容。标题或内容为空时不保存，直接返回。
     * <p>
     * 写盘完成后播放编辑退出动画，动画结束后才把只读内容换回卡片。
     * </p>
     */
    private void saveEditCard(int index) {
        List<CardItem> cards = cardStore.cards();
        if (index < 0 || index >= cards.size()) return;
        CardItem item = cards.get(index);
        String title = editSession.draftTitle();
        String content = editSession.draftContent();
        // 标题或正文为空时视为无效输入：不写盘，也不退出编辑态
        if (title.isEmpty() || content.isEmpty()) return;
        item.setTitle(title);
        item.setContent(content);
        // 注意：严重性已由编辑控件直接写到 item 上，这里无需再次设置
        reminderCardService.updateCard(index, item);
        editAnimator.exitEdit(index, item);
    }

    /**
     * 取消卡片编辑：若取消的是新建卡片则将其删除，否则播放退出动画还原只读卡片。
     * <p>
     * 编辑已有卡片时，输入过程中只修改了内存对象；退出动画结束后会用磁盘数据
     * 替换内存对象，因此未保存的修改会被自然丢弃。
     * </p>
     */
    private void cancelEditCard() {
        // 新建卡片取消 = 播反向收起动画，动画结束后再删除这张卡片
        if (editSession.isNewCard() && editSession.isEditing()) {
            insertDeleteAnimator.removeNewCardWithAnimation(editSession.index());
            return;
        }
        if (!editSession.isEditing()) return;
        int index = editSession.index();
        List<CardItem> diskCards = reminderCardService.readCards();
        // 防御性检查：磁盘列表异常时退化为直接刷新
        if (index < 0 || index >= diskCards.size()) {
            loadCards();
            return;
        }
        editAnimator.exitEdit(index, diskCards.get(index));
    }

    /**
     * 删除指定下标的卡片并刷新列表，同时重置编辑状态。
     * <p>
     * 注意：本方法只删除卡片数据，不负责删除图片文件；
     * 图片卡片的文件清理在 {@link #removeTodayImageCards()} 中统一处理。
     * </p>
     */
    private void deleteCard(int index) {
        // 编辑某张卡片时删除的是另一张卡片：保留当前编辑态与未保存输入
        if (editSession.isEditing() && index != editSession.index()) {
            deleteCardPreservingEdit(index);
            return;
        }
        reminderCardService.deleteCard(index);
        // 删除后编辑对象已失效；刷新列表会重置编辑态，
        // 并在删除前处于编辑态时触发其他卡片编辑按钮渐显
        loadCards();
    }

    /**
     * 删除一张非编辑中的卡片，同时保留当前卡片的编辑状态和未保存输入。
     * <p>
     * 先捕获编辑框中的草稿内容与严重性，删除目标卡片后重建列表，
     * 再把草稿写回对应的内存对象并重新进入编辑态。草稿只存在于内存中，
     * 不会因为这次删除而落盘。
     * </p>
     *
     * @param index 要删除的卡片下标（不等于正在编辑的卡片下标）
     */
    private void deleteCardPreservingEdit(int index) {
        List<CardItem> cards = cardStore.cards();
        // 防御性检查：下标非法时直接忽略
        if (index < 0 || index >= cards.size()) return;

        int editingIndex = editSession.index();
        CardItem editingItem = cards.get(editingIndex);

        // 捕获编辑中的草稿：标题/正文尚未写盘，严重性与持久化开关也只在内存中
        String draftTitle = editSession.rawDraftTitle();
        String draftContent = editSession.rawDraftContent();
        CardItem.Severity draftSeverity = editSession.severity() != null
            ? editSession.severity() : editingItem.getSeverity();
        boolean draftPersistent = editingItem.isPersistent();
        boolean draftIsNewCard = editSession.isNewCard();

        // 从磁盘删除目标卡片；随后重建列表，使所有节点的按钮下标重新对应
        reminderCardService.deleteCard(index);

        // 被删除的卡片位于编辑卡片之前时，编辑卡片的列表下标需要前移一位
        int newEditingIndex = index < editingIndex ? editingIndex - 1 : editingIndex;
        cardStore.reload();

        // 把草稿写回重建后的内存对象（不落盘），再重新进入编辑态
        CardItem restoredItem = cardStore.cards().get(newEditingIndex);
        restoredItem.setTitle(draftTitle);
        restoredItem.setContent(draftContent);
        restoredItem.setSeverity(draftSeverity);
        restoredItem.setPersistent(draftPersistent);

        editSession.setNewCard(draftIsNewCard);
        // 列表刚重建完成，直接恢复编辑界面，避免重复播放展开动画
        editAnimator.enterEdit(newEditingIndex, false);
    }

    /**
     * 提交卡片排序结果（静默，不弹出提示）。
     * 在内存与持久化中同步移动卡片位置后刷新列表，越界或位置未变时不做处理。
     *
     * @param fromIndex 被移动卡片的原下标
     * @param toIndex   目标下标
     */
    private void commitReorderSilent(int fromIndex, int toIndex) {
        List<CardItem> cards = cardStore.cards();
        // 位置未变或下标越界时直接返回，避免无意义的写盘与刷新
        if (fromIndex == toIndex) return;
        if (fromIndex < 0 || fromIndex >= cards.size()) return;
        if (toIndex < 0 || toIndex >= cards.size()) return;

        // 先在内存列表完成移动，再让持久化层做同样的移动，保证两者顺序一致
        CardItem moved = cards.remove(fromIndex);
        cards.add(toIndex, moved);
        reminderCardService.moveCard(fromIndex, toIndex);
        loadCards();
    }

    /**
     * 以淡出动画折叠「添加卡片」按钮（锁定态）。
     */
    public void collapseAddCardBox() {
        listAnimator.collapseAddButton(cardStore::updateEmptyHint);
    }

    /**
     * 以淡入动画展开「添加卡片」按钮（解锁态）。
     */
    public void expandAddCardBox() {
        listAnimator.expandAddButton(cardStore::updateEmptyHint);
    }

    /**
     * 为 SplitPane 分隔条注册监听：当拖动位置比例达到 {@link #CARD_COLLAPSE_THRESHOLD}
     * 及以上时折叠卡片区域，回到阈值以下时恢复展开，并记录折叠前的位置。
     * <p>
     * 折叠通过同时设置 {@code managed=false} 和 {@code visible=false} 实现，
     * 这样卡片区域既不显示也不占用布局空间，主区可获得全部宽度。
     * </p>
     */
    public void setupSplitPaneListener() {
        mainSplitPane.getDividers().get(0).positionProperty().addListener((obs, old, val) -> {
            double pos = val.doubleValue();

            if (pos >= CARD_COLLAPSE_THRESHOLD && isCardExpanded) {
                // 折叠：记录折叠前位置，便于理论上恢复（当前实现仅保存）
                lastDividerPosition = old.doubleValue();
                isCardExpanded = false;
                cardContainer.setManaged(false);
                cardContainer.setVisible(false);
            } else if (pos < CARD_COLLAPSE_THRESHOLD && !isCardExpanded) {
                // 恢复展开
                isCardExpanded = true;
                cardContainer.setManaged(true);
                cardContainer.setVisible(true);
            }
        });
    }
}
