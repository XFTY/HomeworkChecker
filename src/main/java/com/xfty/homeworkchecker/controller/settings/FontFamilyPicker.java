package com.xfty.homeworkchecker.controller.settings;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Skin;
import javafx.scene.control.skin.ComboBoxListViewSkin;
import javafx.scene.input.KeyEvent;
import javafx.util.Duration;

import java.util.Locale;

/**
 * FontFamilyPicker — 字体选择器控件。
 * <p>
 * 继承 {@link ComboBox} 以复用现有控制器对 {@code items}、{@code selectionModel}
 * 与 {@code valueProperty} 的用法，同时把下拉层从 ChoiceBox 的菜单翻页改为列表滚动：
 * <ul>
 *   <li>选项列表最多显示 {@value #MAX_VISIBLE_ROWS} 行，超出后由 {@code ListView}
 *       内置滚动条滚动，不出现旧式上下翻页箭头；</li>
 *   <li>收起按钮与列表单元格统一为单行左对齐字体名称，保证名称清晰不换行；</li>
 *   <li>支持方向键、回车、Esc（ComboBox 原生行为）以及键入首字母快速定位；</li>
 *   <li>外观由 {@code theme/controls/choicebox.css} 控制，颜色全部引用主题令牌。</li>
 * </ul>
 * </p>
 */
public class FontFamilyPicker extends ComboBox<String> {

    /** 下拉列表最多显示的行数，超过后出现内置滚动条 */
    private static final int MAX_VISIBLE_ROWS = 8;

    /** 连续键入字母组成搜索前缀的有效时间（毫秒），超时后重新累计 */
    private static final long TYPE_AHEAD_RESET_MILLIS = 900L;

    /** 键入字母累计出的搜索前缀 */
    private final StringBuilder typeAheadPrefix = new StringBuilder();

    /** 超时后清空搜索前缀，避免久置后仍沿用上一次输入 */
    private final PauseTransition typeAheadReset =
        new PauseTransition(Duration.millis(TYPE_AHEAD_RESET_MILLIS));

    /**
     * 构造字体选择器：配置最大可见行数、统一单元格渲染与键入定位。
     */
    public FontFamilyPicker() {
        // 样式类用于 choicebox.css 中限定作用域，避免影响其他下拉控件
        getStyleClass().add("font-picker");
        setEditable(false);
        // 限制下拉可见行数：ListView 高度随行数封顶，剩余选项通过内置滚动条查看
        setVisibleRowCount(MAX_VISIBLE_ROWS);
        // 允许在表单中横向铺满，完整展示较长的字体名称
        setMaxWidth(Double.MAX_VALUE);

        // 收起按钮与下拉列表共用同一套单元格，保证选中项与列表项显示一致
        setButtonCell(createFontCell());
        setCellFactory(listView -> createFontCell());

        // 键入可打印字符时按前缀在字体列表中定位（不拦截方向键、回车、Esc 等原生按键）
        addEventHandler(KeyEvent.KEY_TYPED, this::jumpByTypedCharacter);
        typeAheadReset.setOnFinished(event -> typeAheadPrefix.setLength(0));

        // 列表展开后把当前选中字体滚动到可见区域，避免长字体列表打开时停在顶部看不到当前值
        showingProperty().addListener((observable, wasShowing, isShowing) -> {
            if (isShowing) {
                // 等弹层完成首次布局后再滚动，保证 scrollTo 作用于可见列表
                Platform.runLater(this::scrollPopupToSelected);
            }
        });
    }

    /**
     * 将弹出列表滚动到当前选中字体附近并同步列表选中项。
     */
    private void scrollPopupToSelected() {
        int selectedIndex = getSelectionModel().getSelectedIndex();
        if (selectedIndex < 0) {
            return;
        }
        Skin<?> skin = getSkin();
        if (!(skin instanceof ComboBoxListViewSkin<?> listSkin)) {
            return;
        }
        Node popupContent = listSkin.getPopupContent();
        if (!(popupContent instanceof ListView<?> listView)) {
            return;
        }
        // 让选中项大致位于列表中部，上下都保留上下文选项
        int visibleRows = Math.max(getVisibleRowCount(), 1);
        int topIndex = Math.max(0, selectedIndex - visibleRows / 2);
        listView.scrollTo(topIndex);
        listView.getSelectionModel().select(selectedIndex);
    }

    /**
     * 创建字体名称单元格：只显示纯文本字体名称，单行左对齐。
     * <p>
     * 不把条目本身渲染成对应字体，避免符号字体或手写字体导致名称难以辨认。
     * </p>
     *
     * @return 单元格实例
     */
    private ListCell<String> createFontCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                setText(item);
                setGraphic(null);
            }
        };
    }

    /**
     * 处理字母键入：累计前缀并循环查找下一个以该前缀开头的字体。
     *
     * @param event 键盘字符事件
     */
    private void jumpByTypedCharacter(KeyEvent event) {
        // 带修饰键的组合键交给系统/其他快捷键处理
        if (event.isControlDown() || event.isAltDown() || event.isMetaDown()) {
            return;
        }
        String character = event.getCharacter();
        if (character == null || character.isEmpty()) {
            return;
        }
        char firstChar = character.charAt(0);
        // 忽略回车、Esc、Tab、退格等控制字符
        if (Character.isISOControl(firstChar)) {
            return;
        }

        typeAheadPrefix.append(firstChar);
        typeAheadReset.playFromStart();
        String prefix = typeAheadPrefix.toString().toLowerCase(Locale.ROOT);

        int itemCount = getItems().size();
        if (itemCount == 0) {
            return;
        }
        // 从当前选中项的下一个开始查找，找不到再从头循环，方便连续切换同首字母字体
        int start = Math.max(getSelectionModel().getSelectedIndex(), -1) + 1;
        for (int offset = 0; offset < itemCount; offset++) {
            int index = (start + offset) % itemCount;
            String item = getItems().get(index);
            if (item != null && item.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                getSelectionModel().select(index);
                event.consume();
                return;
            }
        }
    }
}
