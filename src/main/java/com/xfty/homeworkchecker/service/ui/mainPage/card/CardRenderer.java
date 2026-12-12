package com.xfty.homeworkchecker.service.ui.mainPage.card;

import com.alibaba.fastjson2.JSONObject;
import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.model.CardItem;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.Slider;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.function.Consumer;

/**
 * CardRenderer —— 提醒卡片的只读界面构建器。
 * <p>
 * 该类只负责「把数据画成只读卡片」，不负责持久化和列表状态管理：
 * <ul>
 *   <li>{@link #renderCard}：把一张 {@link CardItem} 渲染成只读卡片节点；</li>
 *   <li>图片卡片额外提供宽度调节滑杆，拖动结束才持久化宽度。</li>
 * </ul>
 * 编辑控件由 {@link CardEditBodyFactory} 构建，删除确认层由 {@link CardConfirmViews} 提供，
 * 图标与样式映射来自 {@link CardUiFactory}。本类不直接操作窗口。
 * </p>
 */
public class CardRenderer {

    /** 卡片数据与图片读写服务，用于读取图片、保存图片宽度等。 */
    private final ReminderCardService reminderCardService;
    /** 确认界面（删除确认层），渲染卡片时用于构建卡片内确认层。 */
    private final CardConfirmViews confirmViews;

    /**
     * @param reminderCardService 卡片数据与图片读写服务
     * @param confirmViews        卡片确认界面（删除确认层）
     */
    public CardRenderer(ReminderCardService reminderCardService, CardConfirmViews confirmViews) {
        this.reminderCardService = reminderCardService;
        this.confirmViews = confirmViews;
    }

    /**
     * 把一张卡片渲染成只读的卡片节点（预览态，不含输入框）。
     * <p>
     * 布局结构：
     * <pre>
     * card-item（根节点，按严重性附加 info/warning/critical 样式）
     *   └─ StackPane（卡片内容 + 删除确认层的叠放容器）
     *        ├─ card-body
     *        │    ├─ topRow（严重性图标 + 内容区）
     *        │    ├─ sliderBox（仅图片卡片：图片宽度调节滑杆）
     *        │    └─ buttonBar（编辑/删除按钮，锁定状态下隐藏）
     *        └─ card-delete-confirm（删除确认层，初始隐藏）
     * </pre>
     * 图片卡片不显示正文，只显示图片；普通卡片显示标题、正文和时间戳。
     * </p>
     *
     * @param item              卡片数据
     * @param index             卡片在列表中的下标，点击按钮时回传给回调
     * @param cardFontFamily    卡片字体家族
     * @param cardFontSize      卡片基础字号（标题字号）
     * @param onEditMainClicked 锁定状态下点击卡片的回调（通常进入主编辑区）
     * @param onEdit            点击「编辑」按钮的回调，参数为卡片下标
     * @param onDelete          点击「删除」按钮的回调，参数为卡片下标
     * @param dragHandler       拖拽处理器；为 null 时不启用拖拽
     * @return 可直接加入卡片列表的根节点
     */
    public VBox renderCard(CardItem item, int index,
                           String cardFontFamily, double cardFontSize,
                           Runnable onEditMainClicked,
                           Consumer<Integer> onEdit,
                           Consumer<Integer> onDelete,
                           CardDragHandler dragHandler) {
        // 严重性图标比正文略大，视觉上作为卡片的「状态标识」
        double iconSize = cardFontSize * 1.3;

        VBox cardRoot = new VBox();
        // 同时附加通用卡片样式和严重性样式（info/warning/critical 决定配色）
        cardRoot.getStyleClass().addAll("card-item", CardUiFactory.severityStyleClass(item.getSeverity()));
        // 锁定状态下追加 locked 样式类，使卡片悬停时保持原样（不高亮）
        if (!Idf.isEditable) {
            cardRoot.getStyleClass().add("locked");
        }
        cardRoot.setFillWidth(true);

        // 用局部变量捕获下标，供各按钮的事件闭包使用（避免后续 index 变化影响闭包）
        int currentIndex = index;

        VBox cardBody = new VBox();
        cardBody.getStyleClass().add("card-body");

        // 顶部一行：左侧严重性图标，右侧标题/正文/时间戳
        HBox topRow = new HBox(8);
        topRow.setAlignment(Pos.TOP_LEFT);

        ImageView iconView = CardUiFactory.buildSeverityIcon(item.getSeverity(), iconSize);

        // 内容区纵向排列：标题 → 正文或图片 → 时间戳行
        VBox contentArea = new VBox(3);
        contentArea.getStyleClass().add("card-content-area");
        // 内容区占据 topRow 的剩余宽度，保证长文本可以撑满卡片
        HBox.setHgrow(contentArea, Priority.ALWAYS);

        Label titleLabel = new Label(item.getTitle());
        titleLabel.getStyleClass().add("card-title");
        titleLabel.setFont(Font.font(cardFontFamily, FontWeight.BOLD, cardFontSize));

        // 正文字号比标题小 2px，但最小不低于 11px，避免缩小时无法阅读
        Label contentLabel = new Label(item.getContent());
        contentLabel.getStyleClass().add("card-content");
        contentLabel.setFont(Font.font(cardFontFamily, FontWeight.NORMAL, Math.max(cardFontSize - 2, 11)));

        // 时间戳显示卡片创建时间（yyyy-MM-dd）
        Label timeLabel = new Label(item.getTimestamp());
        timeLabel.getStyleClass().add("card-timestamp");

        // 时间戳行：时间图标 + 时间文本，持久化卡片再追加「常驻」标签
        HBox timeRow = new HBox(4);
        timeRow.setAlignment(Pos.CENTER_LEFT);
        timeRow.getStyleClass().add("card-timestamp-row");

        ImageView timeIcon = CardUiFactory.buildIcon("icon/darkness/card/时间.png", cardFontSize * 0.8);
        timeRow.getChildren().addAll(timeIcon, timeLabel);

        // persistent 表示该卡片跨日期保留，界面上用额外标签提示用户
        if (item.isPersistent()) {
            timeRow.getStyleClass().add("persistent");
            String persistentText = Idf.userLanguageBundle.getString("card.persistent.label");
            Label persistentLabel = new Label(persistentText);
            persistentLabel.getStyleClass().add("card-persistent-label");
            timeRow.getChildren().add(persistentLabel);
        }

        contentArea.getChildren().add(titleLabel);

        // sliderControls 非空表示这是一张图片卡片，需要在按钮栏上方插入图片宽度滑杆
        Node sliderControls = null;
        String imgPath = item.getImagePath();
        if (imgPath != null && !imgPath.isEmpty()) {
            // 图片卡片：加载磁盘图片，显示图片本身
            Image img = reminderCardService.loadImageForCard(imgPath);
            if (img != null) {
                // 使用卡片保存的显示宽度，并保持等比缩放，避免图片变形
                double savedWidth = item.getImageWidth();
                ImageView imageView = new ImageView(img);
                imageView.setPreserveRatio(true);
                imageView.setFitWidth(savedWidth);
                imageView.setPickOnBounds(true);
                imageView.getStyleClass().add("card-image");

                VBox imageBox = new VBox(imageView);
                imageBox.getStyleClass().add("card-image-container");
                imageBox.setFillWidth(true);
                contentArea.getChildren().add(imageBox);

                Separator separator = new Separator();
                separator.getStyleClass().add("card-image-separator");

                Label resizeLabel = new Label(
                    Idf.userLanguageBundle.getString("card.image.resize")
                );
                resizeLabel.getStyleClass().add("card-image-resize-label");

                // 滑杆范围：默认 50~800 像素，可由 config.json 的 imageCard.sliderMin/sliderMax 覆盖
                double sMin = 50, sMax = 800;
                try {
                    JSONObject ic = Idf.userConfig.getJSONObject("imageCard");
                    if (ic != null) {
                        Double v = ic.getDouble("sliderMin");
                        if (v != null) sMin = v;
                        v = ic.getDouble("sliderMax");
                        if (v != null) sMax = v;
                    }
                } catch (Exception e) { /* 配置缺失或格式错误时使用默认范围 */ }
                Slider sizeSlider = new Slider(sMin, sMax, savedWidth);
                sizeSlider.setShowTickLabels(false);
                sizeSlider.setShowTickMarks(false);
                // 主刻度间隔 50px，每个主刻度再分 4 个小刻度（即每格 10px）
                sizeSlider.setMajorTickUnit(50);
                sizeSlider.setMinorTickCount(4);
                sizeSlider.setPrefWidth(Double.MAX_VALUE);
                sizeSlider.getStyleClass().add("card-image-slider");
                // 锁定时禁用滑杆，防止误改
                sizeSlider.disableProperty().bind(Idf.editableProperty.not());
                // 拖动过程中实时缩放图片（只改界面，不写磁盘）
                sizeSlider.valueProperty().addListener((obs, old, val) ->
                    imageView.setFitWidth(val.doubleValue())
                );
                // 拖动结束时才持久化宽度，避免拖动过程中频繁写文件
                sizeSlider.valueChangingProperty().addListener((obs, wasChanging, isChanging) -> {
                    if (!isChanging) {
                        double val = sizeSlider.getValue();
                        // 重新从磁盘读取最新卡片，避免使用可能已过期的内存对象
                        CardItem cardItem = reminderCardService.readCards().get(currentIndex);
                        cardItem.setImageWidth(val);
                        reminderCardService.updateCard(currentIndex, cardItem);
                    }
                });

                VBox sliderBox = new VBox(4, separator, resizeLabel, sizeSlider);
                sliderBox.setPadding(new Insets(0, 10, 0, 10));
                sliderBox.setFillWidth(true);
                sliderControls = sliderBox;
            }
        } else {
            // 普通文字卡片：显示正文
            contentArea.getChildren().add(contentLabel);
        }

        // 时间戳始终放在内容区末尾（标题/正文之后）
        contentArea.getChildren().add(timeRow);

        topRow.getChildren().addAll(iconView, contentArea);

        // 按钮栏：解锁时显示编辑/删除按钮，锁定状态下隐藏
        HBox buttonBar = new HBox(4);
        buttonBar.getStyleClass().add("card-button-bar");
        buttonBar.setMaxWidth(Double.MAX_VALUE);
        // 初始按当前锁定状态决定按钮栏是否显示；后续状态切换由 CardListAnimator 播放动画
        boolean unlocked = Idf.editableProperty.get();
        buttonBar.setVisible(unlocked);
        buttonBar.setManaged(unlocked);
        buttonBar.setOpacity(unlocked ? 1.0 : 0.0);

        // 展开/收起动画期间高度可能小于按钮栏内容高度，用裁剪避免按钮溢出到相邻卡片
        Rectangle buttonBarClip = new Rectangle();
        buttonBarClip.widthProperty().bind(buttonBar.widthProperty());
        buttonBarClip.heightProperty().bind(buttonBar.heightProperty());
        buttonBar.setClip(buttonBarClip);

        // 登记按钮栏引用，便于 CardListAnimator 在锁定状态变化时找到并播放动画
        cardRoot.getProperties().put(CardUiFactory.BUTTON_BAR_PROPERTY, buttonBar);

        // 删除确认层：覆盖在卡片内容上方，点击删除按钮时渐显
        StackPane deleteConfirm = confirmViews.buildDeleteOverlay(
            currentIndex, cardFontFamily, cardFontSize, onDelete
        );

        // 按钮图标略小于正文基础字号
        double btnIconSize = cardFontSize * 0.9;
        Button deleteBtn = CardUiFactory.buildIconButton("icon/darkness/card/删除.png", btnIconSize, "card-action-button", "danger");
        // 解锁状态下点击删除按钮先展示卡片内确认层，确认后才真正删除
        deleteBtn.setOnAction(e -> {
            if (!Idf.editableProperty.get()) {
                return;
            }
            confirmViews.showDeleteConfirm(cardBody, deleteConfirm);
        });

        // 图片卡片只允许删除（图片内容本身无法内联编辑），普通卡片提供编辑 + 删除
        boolean isImageCard = imgPath != null && !imgPath.isEmpty();
        if (isImageCard) {
            buttonBar.getChildren().add(deleteBtn);
        } else {
            Button editBtn = CardUiFactory.buildIconButton("icon/darkness/card/编辑.png", btnIconSize, "card-action-button");
            editBtn.setOnAction(e -> onEdit.accept(currentIndex));
            // 登记编辑按钮引用：某张卡片进入编辑态时，CardListAnimator 会渐隐其他卡片的编辑按钮
            cardRoot.getProperties().put(CardUiFactory.EDIT_BUTTON_PROPERTY, editBtn);
            buttonBar.getChildren().addAll(editBtn, deleteBtn);
        }

        // 图片卡片把滑杆插在内容和按钮栏之间；普通卡片只有内容和按钮栏
        if (sliderControls != null) {
            cardBody.getChildren().addAll(topRow, sliderControls, buttonBar);
        } else {
            cardBody.getChildren().addAll(topRow, buttonBar);
        }

        // 用 StackPane 把卡片内容与删除确认层叠放，才能只模糊卡片内容而不模糊确认文字
        StackPane cardSurface = new StackPane(cardBody);
        cardSurface.setMaxWidth(Double.MAX_VALUE);
        cardBody.setMaxWidth(Double.MAX_VALUE);
        cardSurface.getChildren().add(deleteConfirm);

        // 确认层裁剪到卡片可视区域，卡片矮小时避免文字溢出到相邻卡片
        Rectangle confirmClip = new Rectangle();
        confirmClip.widthProperty().bind(cardSurface.widthProperty());
        confirmClip.heightProperty().bind(cardSurface.heightProperty());
        deleteConfirm.setClip(confirmClip);

        // 登记确认层引用，锁定时由 CardListAnimator 调用来关闭
        cardRoot.getProperties().put(CardUiFactory.DELETE_CONFIRM_PROPERTY, deleteConfirm);
        cardRoot.getChildren().add(cardSurface);

        // 锁定状态下点击整张卡片，等同于点击主编辑区进入编辑（方便教师直接改作业）
        cardRoot.setOnMouseClicked(e -> {
            if (!Idf.isEditable && onEditMainClicked != null) {
                onEditMainClicked.run();
            }
        });

        // 解锁时启用拖拽排序；拖放结束由 CardDragHandler 回调提交新顺序
        if (dragHandler != null) {
            dragHandler.setupDragHandlers(cardRoot, index);
        }

        return cardRoot;
    }

}
