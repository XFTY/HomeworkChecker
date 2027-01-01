package com.xfty.homeworkchecker.service.ui.mainPage.editor;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.service.ui.richtext.RichTextEditor;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.image.Image;
import javafx.scene.input.Clipboard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.Function;

/**
 * ContextMenuHelper —— 主编辑区右键菜单助手。
 * <p>
 * 负责构建剪切/复制/粘贴/粘贴图片/删除/全选菜单项，并按当前锁定状态与剪贴板内容
 * 动态启用或禁用菜单项。图片粘贴回调同时注入 {@link RichTextEditor}，
 * 由编辑器在 Ctrl+V 与右键“粘贴图片”时统一触发。
 * </p>
 * <p>
 * 右键菜单通过 RichTextFX 的 {@code setContextMenu} 注册：ContextMenuEvent 不冒泡，
 * 由内部编辑区的键盘/鼠标行为直接在右键位置弹出，弹层样式表随内部编辑区继承。
 * </p>
 */
public class ContextMenuHelper {

    private static final Logger logger = LoggerFactory.getLogger(ContextMenuHelper.class);

    /** 主编辑区（RichTextEditor 封装控件） */
    private final RichTextEditor editMain;
    /** 自定义右键菜单 */
    private ContextMenu contextMenu;

    /**
     * 构造右键菜单助手。
     *
     * @param editMain          主编辑区控件
     * @param imagePasteHandler 图片粘贴回调
     */
    public ContextMenuHelper(RichTextEditor editMain, Function<Image, Integer> imagePasteHandler) {
        this.editMain = editMain;
        if (editMain != null) {
            // Ctrl+V 的图片粘贴由 RichTextEditor 统一登记回调，避免菜单与快捷键各写一套
            editMain.setImagePasteHandler(imagePasteHandler);
        }
    }

    /**
     * 创建并注册右键菜单；菜单即将弹出时按当前状态刷新各项可用性。
     */
    public void setupContextMenu() {
        if (editMain == null) {
            logger.warn("Cannot setup context menu: editMain is null");
            return;
        }

        contextMenu = new ContextMenu();
        contextMenu.getStyleClass().add("edit-main-context-menu");
        contextMenu.setAutoHide(true);

        MenuItem cutItem = new MenuItem();
        MenuItem copyItem = new MenuItem();
        MenuItem pasteItem = new MenuItem();
        MenuItem pasteImageItem = new MenuItem();
        MenuItem deleteItem = new MenuItem();
        MenuItem selectAllItem = new MenuItem();

        cutItem.setText(ctxMenuText("editmain.contextmenu.cut", "剪切") + "\tCtrl+X");
        copyItem.setText(ctxMenuText("editmain.contextmenu.copy", "复制") + "\tCtrl+C");
        pasteItem.setText(ctxMenuText("editmain.contextmenu.paste", "粘贴") + "\tCtrl+V");
        pasteImageItem.setText(ctxMenuText("editmain.contextmenu.pasteImage", "粘贴图片") + "\tCtrl+V");
        deleteItem.setText(ctxMenuText("editmain.contextmenu.delete", "删除"));
        selectAllItem.setText(ctxMenuText("editmain.contextmenu.selectAll", "全选") + "\tCtrl+A");

        cutItem.setOnAction(e -> editMain.cut());
        copyItem.setOnAction(e -> editMain.copy());
        pasteItem.setOnAction(e -> editMain.paste());
        pasteImageItem.setOnAction(e -> editMain.pasteImageFromClipboard());
        deleteItem.setOnAction(e -> editMain.replaceSelection(""));
        selectAllItem.setOnAction(e -> editMain.selectAll());

        contextMenu.getItems().addAll(
            cutItem, copyItem, pasteItem, pasteImageItem,
            new SeparatorMenuItem(), deleteItem, selectAllItem
        );

        // 每次弹出前根据锁定状态、选区与剪贴板内容刷新菜单项可用性
        contextMenu.setOnShowing(event -> {
            boolean hasSelection = !editMain.getSelectedText().isEmpty();
            boolean editable = Idf.isEditable;
            Clipboard clipboard = Clipboard.getSystemClipboard();
            boolean hasString = clipboard.hasString();
            boolean hasImage = hasClipboardImage(clipboard);

            cutItem.setDisable(!editable || !hasSelection);
            copyItem.setDisable(!hasSelection);
            pasteItem.setDisable(!editable || !hasString);
            pasteImageItem.setDisable(!editable || !hasImage);
            deleteItem.setDisable(!editable || !hasSelection);
            selectAllItem.setDisable(editMain.getText().isEmpty());
        });

        // 交给 RichTextFX 的编辑区行为在右键位置自动弹出（同时会请求编辑区焦点）
        editMain.setContextMenu(contextMenu);
        logger.debug("Context menu initialized for editMain");
    }

    /**
     * 读取右键菜单文案：优先使用当前语言包，缺失时使用中文回退值。
     *
     * @param key      语言包键
     * @param fallback 回退文案
     * @return 菜单项显示文本
     */
    private String ctxMenuText(String key, String fallback) {
        if (Idf.userLanguageBundle != null && Idf.userLanguageBundle.containsKey(key)) {
            return Idf.userLanguageBundle.getString(key);
        }
        return fallback;
    }

    /**
     * 判断剪贴板是否包含有效图片。
     *
     * @param clipboard 系统剪贴板
     * @return true 表示存在宽高大于 0 的图片
     */
    private boolean hasClipboardImage(Clipboard clipboard) {
        if (clipboard.hasImage()) {
            return true;
        }
        Image image = clipboard.getImage();
        return image != null && image.getWidth() > 0 && image.getHeight() > 0;
    }
}
