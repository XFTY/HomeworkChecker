package com.xfty.homeworkchecker.service.ui.richtext;

import javafx.beans.value.ObservableValue;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.text.Font;
import org.fxmisc.flowless.VirtualizedScrollPane;
import org.fxmisc.richtext.StyleClassedTextArea;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URL;
import java.util.Locale;
import java.util.function.Function;

/**
 * RichTextEditor —— 全应用统一的富文本编辑控件封装。
 * <p>
 * 对外是一个可直接放入 FXML 的复合节点：{@link VirtualizedScrollPane} 包裹
 * RichTextFX 的 {@link StyleClassedTextArea}，负责滚动、虚拟化渲染、主题样式、
 * 标准编辑快捷键、占位符与字体字号的应用，业务侧不再直接依赖 RichTextFX API。
 * </p>
 * <p>
 * 选型说明（面向后续扩展）：
 * <ul>
 *   <li>采用 {@link StyleClassedTextArea} 而非纯文本的 {@code CodeArea}：文本片段支持
 *       样式类集合，后续可在不更换控件的前提下增加粗体、斜体等行内样式；</li>
 *   <li>父类 {@code GenericStyledArea} 支持以自定义节点替换文本区间（嵌入式对象），
 *       可作为后续数学/物理公式渲染节点的承载方式；</li>
 *   <li>内容读写统一经 {@link #getText()} / {@link #setText(String)} 与
 *       {@link #getPlainText()} / {@link #setPlainText(String)}，当前保持旧版
 *       {@code TextArea} 的纯文本语义：数据库、模板、历史记录里已有的纯文本数据可直接读取，
 *       新保存的内容仍为纯文本，旧版客户端同样可以读取；将来升级富文本存储格式时，
 *       应在此类内集中做带版本标记的编解码（旧纯文本格式自动回退为纯文本读取），
 *       避免把序列化逻辑散落到业务服务中。</li>
 * </ul>
 * </p>
 */
public class RichTextEditor extends VirtualizedScrollPane<StyleClassedTextArea> {

    private static final Logger logger = LoggerFactory.getLogger(RichTextEditor.class);

    /** 编辑器专用样式表（引用主题令牌 -c-*），随控件自动挂载 */
    private static final String STYLESHEET_RESOURCE =
            "/com/xfty/homeworkchecker/theme/controls/richtext/rich-text-editor.css";

    /** 焦点位于内部文本区时加在封装节点上的伪类，用于实现“聚焦”外框样式 */
    private static final PseudoClass FOCUS_WITHIN = PseudoClass.getPseudoClass("focus-within");

    /** 图片粘贴后插入正文的占位文本格式，与旧版右键菜单行为保持一致 */
    private static final String IMAGE_PLACEHOLDER_FORMAT = "【详见图片(%d)】";

    /**
     * 内边距基准（px）：旧 TextArea 在本项目 text-area.css 下为 1px 边框 + 6px 外层内边距
     * + 约 1px skin 偏移，合 8px 固定基准；Modena 的 .content 再叠加按字号缩放的
     * 0.583em（横向）/ 0.25em（纵向）内边距。
     */
    private static final double STANDARD_PADDING_BASE = 8.0;
    /** 未加 text-area.css 的旧 TextArea（field-surface / 云同步公钥框）只有 1px 固定偏移 */
    private static final double PLAIN_PADDING_BASE = 1.0;
    /** 卡片正文编辑框：旧样式固定 padding 6 8 + content 2 0（含 skin 偏移实测约 10px） */
    private static final double CARD_PADDING = 10.0;
    /** Modena .content 横向内边距（em） */
    private static final double CONTENT_PADDING_HORIZONTAL_EM = 0.583;
    /** Modena .content 纵向内边距（em） */
    private static final double CONTENT_PADDING_VERTICAL_EM = 0.25;

    /** 内部实际承载文本编辑的 RichTextFX 控件 */
    private final StyleClassedTextArea area;

    /** 占位提示标签（RichTextFX 通过替换节点展示 placeholder） */
    private final Label placeholderLabel = new Label();

    /** 当前应用的字体，供截屏服务按编辑区实际字体绘制 */
    private Font font = Font.getDefault();

    /** 当前占位提示文本（供 FXML 属性/编程式读取） */
    private String promptText;

    /** 当前文本内边距（横向 / 纵向，px），按旧 TextArea 的等效内边距与字号换算 */
    private double horizontalPadding;
    private double verticalPadding;

    /** 剪贴板图片粘贴回调：接收图片，返回图片卡片编号；未设置时仅按普通文本粘贴 */
    private Function<Image, Integer> imagePasteHandler;

    /**
     * FXML 使用的无参构造：创建默认单文档编辑区。
     */
    public RichTextEditor() {
        this(new StyleClassedTextArea());
    }

    /**
     * 内部构造：把 RichTextFX 编辑区放入虚拟化滚动容器并完成统一初始化。
     *
     * @param area 内部编辑区实例，不能为 null
     */
    private RichTextEditor(StyleClassedTextArea area) {
        super(area);
        this.area = area;
        initStyleAndBehavior();
    }

    /**
     * 初始化样式、占位符、焦点伪类与标准编辑快捷键。
     */
    private void initStyleAndBehavior() {
        getStyleClass().add("rich-text-editor");
        area.getStyleClass().add("rich-editor-area");
        // 需求明确所有编辑区均自动换行，创建时统一开启（FXML 无需重复声明）
        area.setWrapText(true);

        // 挂载控件自带样式表：主题令牌由场景根节点提供，所有窗口共用同一份样式规则
        URL stylesheet = RichTextEditor.class.getResource(STYLESHEET_RESOURCE);
        if (stylesheet != null) {
            String url = stylesheet.toExternalForm();
            getStylesheets().add(url);
            // RichTextFX 以内部编辑区为 owner 弹出右键菜单，样式表需同时挂到内部区域才能被弹层继承
            area.getStylesheets().add(url);
        } else {
            logger.warn("RichTextEditor stylesheet not found: {}", STYLESHEET_RESOURCE);
        }

        // 占位提示：RichTextFX 在文档为空时展示该节点
        placeholderLabel.getStyleClass().add("rich-text-placeholder");
        placeholderLabel.setMouseTransparent(true);

        // 内部区域获得/失去焦点时，把焦点态同步到外层封装节点，供 CSS 绘制聚焦描边
        area.focusedProperty().addListener((obs, wasFocused, isFocused) ->
                pseudoClassStateChanged(FOCUS_WITHIN, Boolean.TRUE.equals(isFocused)));

        // 样式类决定内边距方案（普通正文 / 无边框预览 / 卡片编辑等），FXML 与代码会在构造后再追加样式类
        getStyleClass().addListener((javafx.collections.ListChangeListener<String>) change -> updateTextInsets());

        // 安装跨编辑器统一的标准编辑快捷键
        installShortcutHandler();
        // 初始化默认字体与内边距
        updateTextInsets();
    }

    /**
     * 按当前字号与样式类计算并应用内边距，使其与旧版 TextArea 的实测文字边距一致：
     * <ul>
     *   <li>普通编辑区（旧 text-area.css）：固定 8px + 0.583em / 0.25em；</li>
     *   <li>field-surface / plain-surface（旧无 text-area.css 的 TextArea）：固定 1px + 同比例 em；</li>
     *   <li>card-edit-input：固定 10px（旧卡片编辑框 px 内边距）。</li>
     * </ul>
     * RichTextFX 的编辑区支持 -fx-padding，但 CSS 无法表达「固定 px + em」的组合，
     * 因此随字体字号在 Java 侧计算并写入内联样式。
     */
    private void updateTextInsets() {
        double fontSize = font.getSize();
        if (getStyleClass().contains("card-edit-input")) {
            horizontalPadding = CARD_PADDING;
            verticalPadding = CARD_PADDING;
        } else if (getStyleClass().contains("field-surface")
                || getStyleClass().contains("plain-surface")) {
            horizontalPadding = PLAIN_PADDING_BASE + CONTENT_PADDING_HORIZONTAL_EM * fontSize;
            verticalPadding = PLAIN_PADDING_BASE + CONTENT_PADDING_VERTICAL_EM * fontSize;
        } else {
            horizontalPadding = STANDARD_PADDING_BASE + CONTENT_PADDING_HORIZONTAL_EM * fontSize;
            verticalPadding = STANDARD_PADDING_BASE + CONTENT_PADDING_VERTICAL_EM * fontSize;
        }
        applyAreaStyle();
    }

    /**
     * 将当前字体与内边距写入内部编辑区和占位提示标签的内联样式。
     */
    private void applyAreaStyle() {
        // 字体族用引号包裹并转义，避免含空格或引号的字体名导致样式解析失败
        String family = font.getFamily().replace("\\", "\\\\").replace("\"", "\\\"");
        String paddingStyle = String.format(Locale.ROOT,
                "-fx-padding: %.2fpx %.2fpx %.2fpx %.2fpx;",
                verticalPadding, horizontalPadding, verticalPadding, horizontalPadding);
        area.setStyle(String.format(Locale.ROOT,
                "-fx-font-family: \"%s\"; -fx-font-size: %spx; %s",
                family, font.getSize(), paddingStyle));
        // 占位提示节点由 RichTextFX 按编辑区 padding 定位，无需再叠加内边距
    }

    /**
     * 安装标准编辑快捷键：Ctrl/Cmd + C/X/V/A/Z/Y（含 Shift+Z 重做）。
     * <p>
     * RichTextFX 不自动绑定这些系统级快捷键，需由封装层补齐，保证所有编辑控件
     * 与旧版 TextArea 操作习惯一致。Ctrl+V 优先走图片粘贴回调，未命中时再按文本粘贴。
     * </p>
     */
    private void installShortcutHandler() {
        area.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.isConsumed() || !isShortcutDown(event)) {
                return;
            }
            switch (event.getCode()) {
                case C -> {
                    copy();
                    event.consume();
                }
                case X -> {
                    if (area.isEditable()) {
                        cut();
                        event.consume();
                    }
                }
                case V -> {
                    pasteFromClipboard();
                    event.consume();
                }
                case A -> {
                    selectAll();
                    event.consume();
                }
                case Z -> {
                    if (event.isShiftDown()) {
                        redo();
                    } else {
                        undo();
                    }
                    event.consume();
                }
                case Y -> {
                    redo();
                    event.consume();
                }
                default -> {
                    // 其它按键交给 RichTextFX 默认行为处理
                }
            }
        });
    }

    /**
     * 判断事件是否按下了系统通用快捷键修饰键（Windows/Linux 的 Ctrl，macOS 的 Command）。
     *
     * @param event 键盘事件
     * @return true 表示按下了 Ctrl 或 Meta
     */
    private boolean isShortcutDown(KeyEvent event) {
        return event.isControlDown() || event.isMetaDown();
    }

    /**
     * 设置图片粘贴回调。设置后，Ctrl+V 与右键“粘贴图片”在剪贴板含图片时调用该回调，
     * 成功返回卡片编号后向光标处插入占位文本。
     *
     * @param imagePasteHandler 接收剪贴板图片并返回卡片编号的回调，可为 null
     */
    public void setImagePasteHandler(Function<Image, Integer> imagePasteHandler) {
        this.imagePasteHandler = imagePasteHandler;
    }

    /**
     * 尝试从剪贴板粘贴图片：仅当可编辑、回调已设置且剪贴板含有效图片时插入占位文本。
     *
     * @return true 表示已处理并插入图片占位文本；false 表示未命中图片粘贴
     */
    public boolean pasteImageFromClipboard() {
        if (!area.isEditable() || imagePasteHandler == null) {
            return false;
        }
        Clipboard clipboard = Clipboard.getSystemClipboard();
        Image image = clipboard.getImage();
        if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
            return false;
        }
        Integer number = imagePasteHandler.apply(image);
        if (number == null) {
            return false;
        }
        // 与旧版一致：在光标位置插入占位文本并把光标移到占位文本之后
        int pos = area.getCaretPosition();
        String text = String.format(IMAGE_PLACEHOLDER_FORMAT, number);
        area.insertText(pos, text);
        area.moveTo(pos + text.length());
        area.requestFocus();
        logger.info("Image pasted as card #{}, inserted placeholder at position {}", number, pos);
        return true;
    }

    /**
     * 处理 Ctrl+V：优先尝试图片粘贴，否则按文本粘贴（仅可编辑时）。
     */
    private void pasteFromClipboard() {
        if (!area.isEditable()) {
            return;
        }
        if (pasteImageFromClipboard()) {
            return;
        }
        area.paste();
    }

    /**
     * 取得当前存储文本（与旧版 TextArea 的纯文本语义保持一致）。
     * <p>
     * 当前返回编辑区纯文本；未来引入富文本存储格式时在此集中编码，旧纯文本数据仍可兼容读取。
     * </p>
     *
     * @return 文本内容，不会为 null
     */
    public String getText() {
        return area.getText();
    }

    /**
     * 载入存储文本（兼容旧版纯文本数据）。
     * <p>
     * 当前把入参直接作为纯文本渲染，null 视为空串；未来富文本格式的解析在此集中处理。
     * </p>
     *
     * @param text 待载入的文本，可为 null
     */
    public void setText(String text) {
        area.replaceText(text == null ? "" : text);
        // 载入内容属于程序化操作，清空撤销历史，避免用户按 Ctrl+Z 时误把已载入的作业清空
        area.getUndoManager().forgetHistory();
    }

    /**
     * 取得纯文本内容（用于截屏等只关心文字的场景，避免未来富文本编码影响输出）。
     *
     * @return 纯文本内容
     */
    public String getPlainText() {
        return area.getText();
    }

    /**
     * 以纯文本方式覆盖编辑区内容。
     *
     * @param text 纯文本，可为 null
     */
    public void setPlainText(String text) {
        area.replaceText(text == null ? "" : text);
        area.getUndoManager().forgetHistory();
    }

    /**
     * 文本变化可观察值：内容变化时发出最新纯文本。
     * <p>
     * 与 {@code text} 属性区分命名，避免 FXML 的 {@code text} 属性解析歧义。
     * </p>
     *
     * @return 可监听文本变化的 ObservableValue
     */
    public ObservableValue<String> plainTextProperty() {
        return area.textProperty();
    }

    /**
     * 取得内部 RichTextFX 编辑区，供后续样式/嵌入对象等富文本扩展功能使用。
     *
     * @return 内部 StyleClassedTextArea
     */
    public StyleClassedTextArea getArea() {
        return area;
    }

    /**
     * 设置右键菜单：交由 RichTextFX 内部行为在右键位置自动弹出，
     * 避免外层容器收不到不冒泡的 ContextMenuEvent。
     *
     * @param contextMenu 右键菜单，可为 null
     */
    public void setContextMenu(ContextMenu contextMenu) {
        area.setContextMenu(contextMenu);
    }

    /**
     * 取得当前右键菜单。
     *
     * @return 右键菜单，未设置时为 null
     */
    public ContextMenu getContextMenu() {
        return area.getContextMenu();
    }

    /**
     * 设置占位提示文本（文档为空时显示）。
     *
     * @param promptText 提示文本，null 或空串表示不显示
     */
    public void setPromptText(String promptText) {
        this.promptText = promptText;
        if (promptText == null || promptText.isEmpty()) {
            area.setPlaceholder(null);
            return;
        }
        placeholderLabel.setText(promptText);
        area.setPlaceholder(placeholderLabel, Pos.TOP_LEFT);
    }

    /**
     * 取得当前占位提示文本（FXML 属性反射需要成对读写方法）。
     *
     * @return 占位提示文本，未设置时为 null
     */
    public String getPromptText() {
        return promptText;
    }

    /**
     * 设置是否自动换行（保留 FXML 的 wrapText 属性兼容；创建时已默认开启）。
     *
     * @param wrapText true 自动换行
     */
    public void setWrapText(boolean wrapText) {
        area.setWrapText(wrapText);
    }

    /**
     * 是否自动换行。
     *
     * @return true 表示自动换行
     */
    public boolean isWrapText() {
        return area.isWrapText();
    }

    /**
     * 应用字体（通过内联 CSS 下发给内部文本节点，替代旧版 TextArea.setFont）。
     *
     * @param font 字体，null 时忽略
     */
    public void setFont(Font font) {
        if (font == null) {
            return;
        }
        this.font = font;
        // 占位提示标签与正文使用同一字体
        placeholderLabel.setFont(font);
        // 字体变化会同时改变按 em 换算的内边距，统一重算
        updateTextInsets();
    }

    /**
     * 取得当前应用的字体（供截图等需要按编辑区字体绘制内容的服务使用）。
     *
     * @return 当前字体
     */
    public Font getFont() {
        return font;
    }

    /**
     * 是否可编辑。
     *
     * @return true 表示可编辑
     */
    public boolean isEditable() {
        return area.isEditable();
    }

    /**
     * 设置是否可编辑（锁定/解锁功能使用）。
     *
     * @param editable true 可编辑，false 只读
     */
    public void setEditable(boolean editable) {
        area.setEditable(editable);
    }

    /**
     * 请求编辑区获得焦点（把焦点转发给内部文本区）。
     */
    @Override
    public void requestFocus() {
        area.requestFocus();
    }

    /**
     * 复制当前选中文本到剪贴板。
     */
    public void copy() {
        area.copy();
    }

    /**
     * 剪切当前选中文本（仅可编辑时）。
     */
    public void cut() {
        if (area.isEditable()) {
            area.cut();
        }
    }

    /**
     * 粘贴剪贴板中的纯文本（仅可编辑时）。
     */
    public void paste() {
        if (area.isEditable()) {
            area.paste();
        }
    }

    /**
     * 用新文本替换当前选区（仅可编辑时；传入空串等价于删除选区）。
     *
     * @param replacement 替换文本
     */
    public void replaceSelection(String replacement) {
        if (area.isEditable()) {
            area.replaceSelection(replacement == null ? "" : replacement);
        }
    }

    /**
     * 取得当前选中的文本。
     *
     * @return 选中文本，不会为 null
     */
    public String getSelectedText() {
        return area.getSelectedText();
    }

    /**
     * 全选编辑区内容。
     */
    public void selectAll() {
        area.selectAll();
    }

    /**
     * 取得当前光标位置（字符下标）。
     *
     * @return 光标位置
     */
    public int getCaretPosition() {
        return area.getCaretPosition();
    }

    /**
     * 将光标移动到指定位置。
     *
     * @param position 目标字符下标
     */
    public void positionCaret(int position) {
        area.moveTo(position);
    }

    /**
     * 在指定位置插入文本（仅可编辑时）。
     *
     * @param position 插入位置
     * @param text     插入文本
     */
    public void insertText(int position, String text) {
        if (area.isEditable()) {
            area.insertText(position, text == null ? "" : text);
        }
    }

    /**
     * 撤销上一步编辑。
     */
    public void undo() {
        if (area.isUndoAvailable()) {
            area.undo();
        }
    }

    /**
     * 重做上一步撤销。
     */
    public void redo() {
        if (area.isRedoAvailable()) {
            area.redo();
        }
    }
}
