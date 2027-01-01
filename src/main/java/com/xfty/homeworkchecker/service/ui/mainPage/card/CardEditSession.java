package com.xfty.homeworkchecker.service.ui.mainPage.card;

import com.xfty.homeworkchecker.model.CardItem;
import com.xfty.homeworkchecker.service.ui.richtext.RichTextEditor;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

/**
 * CardEditSession —— 卡片内联编辑的会话状态。
 * <p>
 * 把原先散落在 {@code CardUiService} 中的编辑态字段收敛到一处，并统一提供两项能力：
 * <ul>
 *   <li><b>状态</b>：正在编辑哪张卡片、是否新建、编辑控件引用、当前警示程度；</li>
 *   <li><b>交互封锁</b>：编辑切换动画期间禁用卡片列表与「添加卡片」按钮，避免重复触发保存/取消。</li>
 * </ul>
 * 状态由 {@link CardUiService} 拥有，{@link CardEditAnimator}、
 * {@link CardEditConfirmFlow} 只读取或更新它，因此这三个类之间无需互相依赖。
 * </p>
 */
public class CardEditSession {

    /** 卡片列表容器，切换动画期间对其设置鼠标穿透。 */
    private final VBox cardList;
    /** 「添加卡片」按钮，切换动画期间禁用。 */
    private final Button addCardButton;

    /** 正在编辑的卡片下标，-1 表示没有卡片处于编辑态。 */
    private int editingIndex = -1;
    /** 是否正在编辑一张尚未保存过的新建卡片。 */
    private boolean editingNewCard = false;
    /** 编辑中的标题输入框。 */
    private TextField titleField;
    /** 编辑中的内容输入框。 */
    private RichTextEditor contentField;
    /** 编辑中选中的警示程度。 */
    private CardItem.Severity severity;

    /**
     * @param cardList      卡片列表容器
     * @param addCardButton 「添加卡片」按钮
     */
    public CardEditSession(VBox cardList, Button addCardButton) {
        this.cardList = cardList;
        this.addCardButton = addCardButton;
    }

    /** 判断当前是否有卡片处于编辑态。 */
    public boolean isEditing() {
        return editingIndex >= 0;
    }

    /** 返回正在编辑的卡片下标，无编辑时为 -1。 */
    public int index() {
        return editingIndex;
    }

    /** 设置正在编辑的卡片下标。 */
    public void setIndex(int index) {
        this.editingIndex = index;
    }

    /** 是否正在编辑一张新建卡片。 */
    public boolean isNewCard() {
        return editingNewCard;
    }

    /** 设置「新建卡片」标记。 */
    public void setNewCard(boolean newCard) {
        this.editingNewCard = newCard;
    }

    /** 登记标题输入框引用，供切换场景时读取草稿。 */
    public void setTitleField(TextField titleField) {
        this.titleField = titleField;
    }

    /** 登记正文输入框引用，供切换场景时读取草稿。 */
    public void setContentField(RichTextEditor contentField) {
        this.contentField = contentField;
    }

    /** 返回标题草稿（去除首尾空白），控件缺失时返回空串。 */
    public String draftTitle() {
        return titleField != null ? titleField.getText().trim() : "";
    }

    /** 返回正文草稿（去除首尾空白），控件缺失时返回空串。 */
    public String draftContent() {
        return contentField != null ? contentField.getText().trim() : "";
    }

    /** 返回未经修剪的标题草稿，控件缺失时返回空串。 */
    public String rawDraftTitle() {
        return titleField != null ? titleField.getText() : "";
    }

    /** 返回未经修剪的正文草稿，控件缺失时返回空串。 */
    public String rawDraftContent() {
        return contentField != null ? contentField.getText() : "";
    }

    /** 设置当前选中的警示程度。 */
    public void setSeverity(CardItem.Severity severity) {
        this.severity = severity;
    }

    /** 返回当前选中的警示程度，未设置时为 null。 */
    public CardItem.Severity severity() {
        return severity;
    }

    /**
     * 统一重置编辑态：清空下标、新建标记、输入框引用与警示程度。
     * <p>
     * 全量刷新与退出编辑动画结束时都要调用，避免后续逻辑读取到已移除节点中的数据。
     * </p>
     */
    public void clear() {
        editingIndex = -1;
        editingNewCard = false;
        titleField = null;
        contentField = null;
        severity = null;
    }

    /**
     * 设置编辑切换动画期间的卡片交互状态。
     * <p>
     * 高度动画过程中卡片节点仍在重新布局，暂时禁止点击可以避免重复保存、取消或删除导致索引错位。
     * </p>
     *
     * @param locked {@code true} 表示禁用卡片点击与新增按钮
     */
    public void lockInteraction(boolean locked) {
        cardList.setMouseTransparent(locked);
        addCardButton.setDisable(locked);
    }
}
