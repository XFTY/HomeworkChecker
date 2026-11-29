package com.xfty.homeworkchecker.service.ui.mainPage.card;

import com.xfty.homeworkchecker.model.CardItem;
import com.xfty.homeworkchecker.service.ui.mainPage.popup.PopupService;

import java.util.function.Consumer;

/**
 * CardEditConfirmFlow —— 切换场景前的「未保存编辑」处理流程。
 * <p>
 * 主界面在截屏、锁定、打开历史/设置等操作前调用 {@link #proceed(Runnable)}，
 * 按当前编辑态决定是直接放行还是先弹确认框：
 * <ul>
 *   <li>没有卡片在编辑 → 直接执行后续操作；</li>
 *   <li>编辑新建卡片且标题/正文都为空 → 删除空卡片后放行；</li>
 *   <li>编辑新建卡片且内容完整 → 弹框询问「保存」或「丢弃」；</li>
 *   <li>编辑新建卡片但内容不完整 → 只能丢弃（按钮文案改为「返回编辑」）；</li>
 *   <li>编辑已有卡片 → 弹框询问「保存」/「丢弃」/「取消」。</li>
 * </ul>
 * 弹框为异步交互，因此返回值用于告知调用方 {@code onProceed} 是否已同步执行。
 * </p>
 */
public class CardEditConfirmFlow {

    /** 编辑态会话：读取正在编辑的卡片、草稿内容与选中严重性。 */
    private final CardEditSession editSession;
    /** 卡片列表数据视图。 */
    private final CardListStore store;
    /** 卡片数据持久化服务，保存时写回磁盘。 */
    private final ReminderCardService reminderCardService;
    /** 确认界面，展示保存确认弹窗。 */
    private final CardConfirmViews confirmViews;
    /** 弹窗服务，取消时关闭弹窗。 */
    private final PopupService popupService;
    /** 删除卡片回调，参数为卡片下标。 */
    private final Consumer<Integer> onDelete;
    /** 列表刷新回调。 */
    private final Runnable onReload;

    /**
     * @param editSession         编辑态会话
     * @param store               卡片列表数据视图
     * @param reminderCardService 卡片数据持久化服务
     * @param confirmViews        确认界面
     * @param popupService        弹窗服务
     * @param onDelete            删除卡片回调
     * @param onReload            列表刷新回调
     */
    public CardEditConfirmFlow(CardEditSession editSession, CardListStore store,
                               ReminderCardService reminderCardService, CardConfirmViews confirmViews,
                               PopupService popupService, Consumer<Integer> onDelete, Runnable onReload) {
        this.editSession = editSession;
        this.store = store;
        this.reminderCardService = reminderCardService;
        this.confirmViews = confirmViews;
        this.popupService = popupService;
        this.onDelete = onDelete;
        this.onReload = onReload;
    }

    /**
     * 在切换到其他操作前处理当前正在编辑的卡片。
     *
     * @param onProceed 编辑状态处理完成后要执行的回调
     * @return {@code true} 表示 {@code onProceed} 已同步执行完成；
     *         {@code false} 表示已弹出确认框，需等待用户选择后再异步继续
     */
    public boolean proceed(Runnable onProceed) {
        // 没有卡片在编辑：直接继续后续操作
        if (!editSession.isEditing()) {
            onProceed.run();
            return true;
        }

        // 读取编辑框当前内容（可能为 null，故做空值兜底）
        String title = editSession.draftTitle();
        String content = editSession.draftContent();
        int editingIndex = editSession.index();

        if (editSession.isNewCard()) {
            // ========== 情况 A：正在编辑一张新建的卡片 ==========
            if (title.isEmpty() && content.isEmpty()) {
                // A1：完全没填 → 直接删除空卡片，继续操作
                onDelete.accept(editingIndex);
                onProceed.run();
                return true;
            } else if (!title.isEmpty() && !content.isEmpty()) {
                // A2：标题和正文都填了 → 弹框让用户选择「保存」或「丢弃」
                confirmViews.showSaveConfirm(
                    () -> {
                        // 保存：写回卡片 → 持久化 → 刷新列表 → 关闭弹框 → 继续操作
                        CardItem item = store.cards().get(editingIndex);
                        item.setTitle(title);
                        item.setContent(content);
                        if (editSession.severity() != null) {
                            item.setSeverity(editSession.severity());
                        }
                        reminderCardService.updateCard(editingIndex, item);
                        // 不在这里提前清空编辑状态：刷新列表会统一重置并触发编辑按钮渐显
                        onReload.run();
                        confirmViews.hideSaveConfirmSync();
                        onProceed.run();
                    },
                    () -> {
                        // 丢弃：删除这张新建卡片 → 关闭弹框 → 继续操作
                        onDelete.accept(editingIndex);
                        confirmViews.hideSaveConfirmSync();
                        onProceed.run();
                    },
                    () -> popupService.closePopup(),
                    true
                );
                return false;
            } else {
                // A3：只填了标题或正文之一 → 内容不完整，只能丢弃（保存按钮改为「返回编辑」）
                confirmViews.showSaveConfirm(
                    () -> popupService.closePopup(),
                    () -> {
                        onDelete.accept(editingIndex);
                        confirmViews.hideSaveConfirmSync();
                        onProceed.run();
                    },
                    () -> popupService.closePopup(),
                    false
                );
                return false;
            }
        } else {
            // ========== 情况 B：正在编辑一张已有卡片 ==========
            final int idx = editingIndex;
            final CardItem item = store.cards().get(idx);

            // 丢弃修改并继续：从磁盘重载（还原原内容并结束编辑态）、关闭弹框、继续操作
            Runnable resetAndProceed = () -> {
                // 编辑状态由列表刷新统一重置，同时触发其他卡片编辑按钮渐显
                onReload.run();
                confirmViews.hideSaveConfirmSync();
                onProceed.run();
            };
            // 保存修改并继续：内容完整才写回，否则等同于丢弃
            Runnable saveAndProceed = () -> {
                if (!title.isEmpty() && !content.isEmpty()) {
                    item.setTitle(title);
                    item.setContent(content);
                    if (editSession.severity() != null) {
                        item.setSeverity(editSession.severity());
                    }
                    reminderCardService.updateCard(idx, item);
                }
                resetAndProceed.run();
            };

            if (!title.isEmpty() && !content.isEmpty()) {
                // B1：内容完整 → 提供保存 / 丢弃 / 取消三个选项
                confirmViews.showSaveConfirm(
                    saveAndProceed,
                    resetAndProceed,
                    () -> popupService.closePopup(),
                    true
                );
            } else {
                // B2：内容不完整 → 没有可保存内容，只提供「丢弃」
                confirmViews.showSaveConfirm(
                    () -> popupService.closePopup(),
                    resetAndProceed,
                    () -> popupService.closePopup(),
                    false
                );
            }
            return false;
        }
    }

    /**
     * 同步关闭保存确认框（不做淡出动画），供需要立即收尾的调用方使用。
     */
    public void hideConfirmDialogSync() {
        confirmViews.hideSaveConfirmSync();
    }

}
