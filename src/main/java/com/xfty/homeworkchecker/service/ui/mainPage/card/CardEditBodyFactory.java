package com.xfty.homeworkchecker.service.ui.mainPage.card;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.model.CardItem;
import com.xfty.homeworkchecker.service.ui.richtext.RichTextEditor;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;

import java.util.function.Consumer;

/**
 * CardEditBodyFactory —— 卡片内联编辑控件的构建器。
 * <p>
 * 只负责「编辑界面怎么画、事件怎么转发」，不持久化任何数据：
 * 点击「保存」时先把输入内容写回传入的 {@link CardItem}，再触发 {@code onSave}，
 * 由调用方（{@link CardEditAnimator} → {@link CardUiService}）负责写盘。
 * </p>
 * <p>控件结构：严重性选择栏 → 标题输入框 → 正文输入框 → 按钮栏（持久化开关/保存/取消）。</p>
 */
public final class CardEditBodyFactory {

    /** 工具类不允许实例化。 */
    private CardEditBodyFactory() {
    }

    /**
     * 创建卡片的内联编辑控件（替换只读卡片节点，用于编辑标题、正文、严重性和持久化标记）。
     *
     * @param item                 被编辑的卡片数据（控件会直接修改其字段）
     * @param index                卡片下标（保留参数，便于后续扩展）
     * @param cardFontFamily       卡片字体家族
     * @param cardFontSize         卡片基础字号
     * @param onSave               保存回调（标题与内容都非空时才会触发）
     * @param onCancel             取消回调
     * @param titleFieldConsumer   把标题输入框回传给调用方，便于切换场景时读取内容
     * @param contentFieldConsumer 把正文输入框回传给调用方，便于切换场景时读取内容
     * @param severityConsumer     严重性切换回调，参数为最新选中的严重性
     * @return 可直接替换原卡片内容的编辑节点
     */
    public static VBox create(CardItem item, int index,
                              String cardFontFamily, double cardFontSize,
                              Runnable onSave, Runnable onCancel,
                              Consumer<TextField> titleFieldConsumer,
                              Consumer<RichTextEditor> contentFieldConsumer,
                              Consumer<CardItem.Severity> severityConsumer) {
        // 编辑态同样使用略大的严重性图标，保持与只读卡片一致的视觉结构
        double iconSize = cardFontSize * 1.3;
        VBox editBody = new VBox(4);
        editBody.getStyleClass().add("card-body");

        HBox topRow = new HBox(8);

        ImageView iconView = CardUiFactory.buildSeverityIcon(item.getSeverity(), iconSize);

        // 编辑区纵向排列：严重性选择栏 → 标题输入框 → 正文输入框
        VBox editArea = new VBox(4);
        editArea.getStyleClass().add("card-content-area");
        HBox.setHgrow(editArea, Priority.ALWAYS);

        // 三个严重性按钮互斥，同一时刻只能选中一个
        ToggleGroup severityGroup = new ToggleGroup();
        HBox severityBar = new HBox(6);
        severityBar.getStyleClass().add("card-severity-bar");

        ToggleButton infoBtn = CardUiFactory.buildSeverityToggle("card/提示.png", iconSize * 0.85, severityGroup);
        infoBtn.setUserData(CardItem.Severity.INFO);
        ToggleButton warningBtn = CardUiFactory.buildSeverityToggle("card/警告.png", iconSize * 0.75, severityGroup);
        warningBtn.setUserData(CardItem.Severity.WARNING);
        ToggleButton criticalBtn = CardUiFactory.buildSeverityToggle("card/严重.png", iconSize * 0.75, severityGroup);
        criticalBtn.setUserData(CardItem.Severity.CRITICAL);

        switch (item.getSeverity()) {
            case WARNING -> warningBtn.setSelected(true);
            case CRITICAL -> criticalBtn.setSelected(true);
            default -> infoBtn.setSelected(true);
        }

        severityGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            if (newToggle != null
                    && newToggle.getUserData() instanceof CardItem.Severity severity) {
                // 编辑中切换警示程度时，立即同步左侧状态图标，避免图标与配色不一致
                iconView.setImage(CardUiFactory.buildSeverityIcon(severity, iconSize).getImage());
                // 卡片整体配色由调用方处理（需要播放颜色渐变），这里只负责通知
                if (severityConsumer != null) {
                    severityConsumer.accept(severity);
                }
            }
        });

        severityBar.getChildren().addAll(infoBtn, warningBtn, criticalBtn);

        // 标题输入框：单行，预填当前标题
        TextField titleField = new TextField(item.getTitle());
        titleField.getStyleClass().add("card-edit-input");
        titleField.setPromptText(Idf.userLanguageBundle.getString("card.title.placeholder"));
        titleField.setFont(Font.font(cardFontFamily, cardFontSize));

        // 正文输入框：多行、自动换行，字号与只读正文保持一致（ReadWrite 富文本控件，当前按纯文本读写）
        RichTextEditor contentField = new RichTextEditor();
        contentField.setText(item.getContent());
        contentField.getStyleClass().add("card-edit-input");
        contentField.setPromptText(Idf.userLanguageBundle.getString("card.content.placeholder"));
        contentField.setFont(Font.font(cardFontFamily, Math.max(cardFontSize - 2, 11)));
        // 让正文输入框占满编辑区的剩余高度
        VBox.setVgrow(contentField, Priority.ALWAYS);

        // 把输入框引用交给调用方，供「切换场景前检查未保存内容」时读取
        if (titleFieldConsumer != null) titleFieldConsumer.accept(titleField);
        if (contentFieldConsumer != null) contentFieldConsumer.accept(contentField);

        editArea.getChildren().addAll(severityBar, titleField, contentField);

        // 编辑态按钮栏始终可见（编辑只会在解锁状态下发生）
        HBox buttonBar = new HBox(4);
        buttonBar.getStyleClass().add("card-button-bar");
        buttonBar.setManaged(true);
        buttonBar.setVisible(true);

        // 持久化开关：按钮文案随当前状态切换，点击立即翻转内存标记
        // 注意：这里只改内存，真正落盘发生在点击「保存」时（或取消后由重新加载丢弃）
        Button persistentBtn = new Button(
            item.isPersistent()
                ? Idf.userLanguageBundle.getString("card.cancel.persistent")
                : Idf.userLanguageBundle.getString("card.set.persistent")
        );
        persistentBtn.getStyleClass().addAll("card-edit-text-button", "persistent-toggle");
        persistentBtn.setOnAction(e -> {
            item.setPersistent(!item.isPersistent());
            persistentBtn.setText(
                item.isPersistent()
                    ? Idf.userLanguageBundle.getString("card.cancel.persistent")
                    : Idf.userLanguageBundle.getString("card.set.persistent")
            );
        });

        Button saveBtn = new Button(Idf.userLanguageBundle.getString("card.save"));
        saveBtn.getStyleClass().addAll("card-edit-text-button", "primary");
        Button cancelBtn = new Button(Idf.userLanguageBundle.getString("card.cancel"));
        cancelBtn.getStyleClass().addAll("card-edit-text-button", "danger");

        // 保存：把输入框内容写回卡片对象，然后交给调用方持久化。
        // 标题或正文为空时视为无效输入，不触发保存（也不提示，保持静默）。
        saveBtn.setOnAction(e -> {
            item.setTitle(titleField.getText().trim());
            item.setContent(contentField.getText().trim());
            CardItem.Severity newSeverity = CardItem.Severity.INFO;
            Toggle sel = severityGroup.getSelectedToggle();
            if (sel != null && sel.getUserData() instanceof CardItem.Severity sev) {
                newSeverity = sev;
            }
            item.setSeverity(newSeverity);
            if (!item.getTitle().isEmpty() && !item.getContent().isEmpty()) {
                onSave.run();
            }
        });
        cancelBtn.setOnAction(e -> onCancel.run());

        // 按钮顺序：持久化开关（左） → 保存 → 取消（右）
        buttonBar.getChildren().addAll(persistentBtn, saveBtn, cancelBtn);

        topRow.getChildren().addAll(iconView, editArea);
        buttonBar.setMaxWidth(Double.MAX_VALUE);
        editBody.getChildren().addAll(topRow, buttonBar);

        return editBody;
    }
}
