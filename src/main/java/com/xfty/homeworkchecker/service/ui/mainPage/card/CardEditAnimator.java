package com.xfty.homeworkchecker.service.ui.mainPage.card;

import com.xfty.homeworkchecker.model.CardItem;
import com.xfty.homeworkchecker.service.ui.motion.MotionEasing;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.Timeline;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.function.Consumer;

/**
 * CardEditAnimator —— 卡片内联编辑的进入/退出动画，以及警示程度的配色渐变。
 * <p>
 * 编辑态切换采用「高度弹簧 + 内容交叉淡入淡出」的组合动画：
 * <ul>
 *   <li><b>进入编辑</b>：卡片高度从只读高度弹簧展开到编辑高度，只读内容在前段淡出、
 *       编辑控件随后淡入；</li>
 *   <li><b>退出编辑</b>：反向执行，编辑控件淡出、卡片收缩到只读高度，再换上只读内容并渐显；</li>
 *   <li><b>警示程度切换</b>：编辑中切换严重性时，卡片背景色从旧主题色渐变到新主题色。</li>
 * </ul>
 * 编辑状态本身存放在 {@link CardEditSession}；本类不写盘，保存/取消的具体动作通过
 * 构造时注入的回调交回 {@link CardUiService}。
 * </p>
 */
public class CardEditAnimator {

    private static final Logger logger = LoggerFactory.getLogger(CardEditAnimator.class);

    /** 编辑态卡片展开/收缩的高度弹簧动画时长。 */
    private static final Duration CARD_EDIT_HEIGHT_ANIM_DURATION = Duration.millis(400);
    /** 内容渐隐时长：在弹簧前段快速淡出，避免线性拖到弹簧收束尾部。 */
    private static final Duration CARD_EDIT_FADE_OUT_DURATION = Duration.millis(180);
    /** 内容渐显时长：与高度动画剩余时间对齐，使淡入和弹簧收束同时结束。 */
    private static final Duration CARD_EDIT_FADE_IN_DURATION =
        CARD_EDIT_HEIGHT_ANIM_DURATION.subtract(CARD_EDIT_FADE_OUT_DURATION);
    /** 编辑中切换警示程度时，卡片背景色的渐变时长。 */
    private static final Duration SEVERITY_COLOR_FADE_DURATION = Duration.millis(220);
    /** 警示程度颜色渐变动画在节点属性中的键，用于快速切换时停止旧动画。 */
    private static final String SEVERITY_COLOR_ANIM_KEY = "cardSeverityColorAnim";

    /** 卡片列表容器。 */
    private final VBox cardList;
    /** 编辑态会话：记录正在编辑哪张卡片与输入框引用。 */
    private final CardEditSession editSession;
    /** 卡片字体配置。 */
    private final CardFontConfig fontConfig;
    /** 卡片列表数据视图，用于读取数据与渲染退出动画的目标卡片。 */
    private final CardListStore store;
    /** 列表装饰动效（编辑按钮渐隐/渐显、按钮栏动画）。 */
    private final CardListAnimator listAnimator;
    /** 保存回调，参数为卡片下标。 */
    private final Consumer<Integer> onSave;
    /** 取消回调。 */
    private final Runnable onCancel;
    /** 列表刷新回调（异常结构下退化为整表重建）。 */
    private final Runnable onReload;

    /**
     * @param cardList     卡片列表容器
     * @param editSession  编辑态会话
     * @param fontConfig   卡片字体配置
     * @param store        卡片列表数据视图
     * @param listAnimator 列表装饰动效
     * @param onSave       保存回调
     * @param onCancel     取消回调
     * @param onReload     列表刷新回调
     */
    public CardEditAnimator(VBox cardList, CardEditSession editSession, CardFontConfig fontConfig,
                            CardListStore store, CardListAnimator listAnimator,
                            Consumer<Integer> onSave, Runnable onCancel, Runnable onReload) {
        this.cardList = cardList;
        this.editSession = editSession;
        this.fontConfig = fontConfig;
        this.store = store;
        this.listAnimator = listAnimator;
        this.onSave = onSave;
        this.onCancel = onCancel;
        this.onReload = onReload;
    }

    /**
     * 将指定下标的卡片切换为内联编辑态（图片卡片不可编辑）。
     * 已有卡片会播放展开动画，新建卡片由插入动画结束后静默进入编辑。
     *
     * @param index 卡片下标
     */
    public void enterEdit(int index) {
        enterEdit(index, true);
    }

    /**
     * 将指定下标的卡片切换为内联编辑态。
     *
     * @param index   卡片下标
     * @param animate {@code true} 表示播放展开与渐隐/渐显动画；
     *                {@code false} 表示直接替换内容（新建卡片插入后使用）
     */
    public void enterEdit(int index, boolean animate) {
        List<CardItem> cards = store.cards();
        if (index < 0 || index >= cards.size() || index >= cardList.getChildren().size()) {
            return;
        }
        CardItem item = cards.get(index);
        // 图片卡片没有可编辑的文字内容，直接忽略编辑请求
        if (item.getImagePath() != null && !item.getImagePath().isEmpty()) return;

        Node cardNode = cardList.getChildren().get(index);
        if (!(cardNode instanceof VBox cardRoot) || cardRoot.getChildren().isEmpty()) return;
        // 同一张卡片已有切换动画时直接忽略，避免重复点击打乱状态
        if (cardRoot.getProperties().containsKey(CardUiFactory.CARD_EDIT_ANIM_KEY)) return;

        // 进入编辑前停止按钮栏展开/收起动画，避免两套高度动画同时修改卡片高度
        listAnimator.stopButtonBarAnimation(cardRoot);

        // 记录编辑状态：下标、当前严重性
        editSession.setIndex(index);
        editSession.setSeverity(item.getSeverity());

        // 编辑期间渐隐其他卡片的编辑按钮，避免用户同时进入多张卡片的编辑态
        listAnimator.fadeOutOtherEditButtons(index);

        // 严重性可能在编辑中被切换，移除旧的配色类后重新附加
        cardRoot.getStyleClass().removeAll("info", "warning", "critical");
        cardRoot.getStyleClass().add(CardUiFactory.severityStyleClass(item.getSeverity()));

        // 创建编辑控件，并把输入框/严重性回调登记到会话字段，供切换场景时读取
        VBox editBody = CardEditBodyFactory.create(
            item, index, fontConfig.family(), fontConfig.size(),
            () -> onSave.accept(index),
            onCancel,
            tf -> editSession.setTitleField(tf),
            ta -> editSession.setContentField(ta),
            sev -> {
                editSession.setSeverity(sev);
                // 立即切换卡片配色，并以渐变方式从旧颜色过渡到目标主题色
                fadeSeverity(cardRoot, sev);
            }
        );

        if (!animate) {
            // 静默路径：直接替换内容，并把可能残留的显式高度恢复为自动尺寸
            cardRoot.getChildren().setAll(editBody);
            resetCardRootHeight(cardRoot);
            return;
        }

        Region readOnlyBody = (Region) cardRoot.getChildren().get(0);
        readOnlyBody.setOpacity(1.0);
        // 编辑体先作为未托管子节点加入，仅用于 CSS 应用和高度测量
        editBody.setManaged(false);
        editBody.setVisible(true);
        editBody.setOpacity(0);
        cardRoot.getChildren().add(editBody);

        double targetHeight = measureCardBodyHeight(editBody, cardRoot);
        double startHeight = Math.max(cardRoot.getHeight(), 1);

        // 固定卡片高度，让父级 VBox 随动画平滑下移后续卡片
        cardRoot.setMinHeight(0);
        cardRoot.setPrefHeight(startHeight);
        cardRoot.setMaxHeight(startHeight);
        // 动画期间禁止卡片交互，避免保存/取消被重复触发
        editSession.lockInteraction(true);

        Timeline heightAnimation = new Timeline(
            new KeyFrame(CARD_EDIT_HEIGHT_ANIM_DURATION,
                // 高度使用弹簧曲线，允许轻微回弹
                new KeyValue(cardRoot.prefHeightProperty(), targetHeight, MotionEasing.SPRING),
                new KeyValue(cardRoot.maxHeightProperty(), targetHeight, MotionEasing.SPRING)
            )
        );
        Timeline fadeOut = new Timeline(
            new KeyFrame(CARD_EDIT_FADE_OUT_DURATION,
                event -> {
                    // 只读内容淡出后在弹簧前段完成切换，后续渐显与弹簧收束重叠
                    if (cardRoot.getParent() != cardList) return;
                    cardRoot.getChildren().remove(readOnlyBody);
                    readOnlyBody.setOpacity(1.0);
                    editBody.setManaged(true);
                    editBody.setOpacity(0);
                },
                // 淡出使用无过冲弹簧曲线，与高度动画的加速/减速节奏一致
                new KeyValue(readOnlyBody.opacityProperty(), 0.0, MotionEasing.SPRING_FADE)
            )
        );
        // 渐显紧接淡出，并恰好填满高度动画剩余时间
        ParallelTransition animation = new ParallelTransition(
            heightAnimation,
            new SequentialTransition(fadeOut, createFadeIn(editBody))
        );
        animation.setOnFinished(event -> {
            cardRoot.getProperties().remove(CardUiFactory.CARD_EDIT_ANIM_KEY);
            if (cardRoot.getParent() == cardList) {
                resetCardRootHeight(cardRoot);
            }
            editSession.lockInteraction(false);
        });
        cardRoot.getProperties().put(CardUiFactory.CARD_EDIT_ANIM_KEY, animation);
        animation.play();
    }

    /**
     * 播放编辑退出动画：编辑内容渐隐，卡片以弹簧曲线收缩到只读高度，
     * 随后切换到目标只读内容并渐显。
     *
     * @param index      卡片下标
     * @param targetItem 退出后的卡片数据（保存时为已更新对象，取消时为磁盘对象）
     */
    public void exitEdit(int index, CardItem targetItem) {
        if (index < 0 || index >= cardList.getChildren().size()) {
            onReload.run();
            return;
        }
        Node cardNode = cardList.getChildren().get(index);
        if (!(cardNode instanceof VBox cardRoot) || cardRoot.getChildren().isEmpty()) {
            onReload.run();
            return;
        }
        // 已有退出动画时忽略重复点击
        if (cardRoot.getProperties().containsKey(CardUiFactory.CARD_EDIT_ANIM_KEY)) return;

        VBox editBody = (VBox) cardRoot.getChildren().get(0);

        // 临时渲染目标只读卡片，从中取出内容体并复制交互所需属性
        VBox targetRoot = store.renderCard(targetItem, index);
        if (targetRoot.getChildren().isEmpty()) {
            onReload.run();
            return;
        }
        Region targetBody = (Region) targetRoot.getChildren().get(0);
        targetRoot.getChildren().remove(targetBody);
        targetBody.setManaged(false);
        targetBody.setVisible(true);
        targetBody.setOpacity(0);
        cardRoot.getChildren().add(targetBody);

        double targetHeight = measureCardBodyHeight(targetBody, cardRoot);
        double startHeight = Math.max(cardRoot.getHeight(), 1);

        // 收缩时编辑体可能高于卡片当前高度，用裁剪防止内容溢出到相邻卡片
        Rectangle editClip = new Rectangle();
        editClip.widthProperty().bind(cardRoot.widthProperty());
        editClip.heightProperty().bind(cardRoot.heightProperty());
        editBody.setClip(editClip);
        // 目标只读内容在弹簧前段就切换进来，同样需要裁剪到当前卡片高度
        Rectangle targetClip = new Rectangle();
        targetClip.widthProperty().bind(cardRoot.widthProperty());
        targetClip.heightProperty().bind(cardRoot.heightProperty());

        cardRoot.setMinHeight(0);
        cardRoot.setPrefHeight(startHeight);
        cardRoot.setMaxHeight(startHeight);
        editSession.lockInteraction(true);

        Timeline heightAnimation = new Timeline(
            new KeyFrame(CARD_EDIT_HEIGHT_ANIM_DURATION,
                // 收起使用无过冲曲线，避免高度越过目标值
                new KeyValue(cardRoot.prefHeightProperty(), targetHeight, MotionEasing.SPRING_EXIT),
                new KeyValue(cardRoot.maxHeightProperty(), targetHeight, MotionEasing.SPRING_EXIT)
            )
        );
        Timeline fadeOut = new Timeline(
            new KeyFrame(CARD_EDIT_FADE_OUT_DURATION,
                event -> {
                    // 编辑内容淡出后在弹簧前段切换只读内容，渐显与剩余收缩重叠
                    if (cardRoot.getParent() != cardList) return;

                    cardRoot.getChildren().remove(editBody);
                    editBody.setClip(null);
                    editBody.setOpacity(1.0);
                    targetBody.setManaged(true);
                    targetBody.setOpacity(0);
                    targetBody.setClip(targetClip);

                    // 把目标只读卡片的按钮栏/编辑按钮/删除确认层引用与严重性样式迁移到现有卡片根节点
                    copyCardProperty(targetRoot, cardRoot, CardUiFactory.BUTTON_BAR_PROPERTY);
                    copyCardProperty(targetRoot, cardRoot, CardUiFactory.EDIT_BUTTON_PROPERTY);
                    copyCardProperty(targetRoot, cardRoot, CardUiFactory.DELETE_CONFIRM_PROPERTY);
                    // 退出编辑前停止可能仍在播放的颜色渐变，避免它与最终配色冲突
                    stopSeverityAnimation(cardRoot);
                    cardRoot.getStyleClass().removeAll("info", "warning", "critical");
                    cardRoot.getStyleClass().add(CardUiFactory.severityStyleClass(targetItem.getSeverity()));

                    // 以目标数据替换内存对象；取消时即丢弃未保存修改
                    if (index < store.cards().size()) {
                        store.cards().set(index, targetItem);
                    }
                    editSession.clear();
                    // 目标卡片的编辑按钮包含在只读内容体里，随整体渐显，无需单独渐显
                    listAnimator.fadeInOtherEditButtons(index);
                },
                // 淡出使用无过冲弹簧曲线，与收缩动画的加速/减速节奏一致
                new KeyValue(editBody.opacityProperty(), 0.0, MotionEasing.SPRING_FADE)
            )
        );
        // 渐显紧接淡出，并恰好填满高度动画剩余时间
        ParallelTransition animation = new ParallelTransition(
            heightAnimation,
            new SequentialTransition(fadeOut, createFadeIn(targetBody))
        );
        animation.setOnFinished(event -> {
            cardRoot.getProperties().remove(CardUiFactory.CARD_EDIT_ANIM_KEY);
            if (cardRoot.getParent() == cardList) {
                resetCardRootHeight(cardRoot);
            }
            // 动画结束后移除只读内容裁剪，恢复由布局正常约束
            targetBody.setClip(null);
            editSession.lockInteraction(false);
        });
        cardRoot.getProperties().put(CardUiFactory.CARD_EDIT_ANIM_KEY, animation);
        animation.play();
        logger.debug("Played edit exit animation for card index {}", index);
    }

    /**
     * 切换卡片的警示程度，并让背景色从旧颜色平滑渐变到新主题色。
     * <p>
     * 颜色取自卡片当前的 CSS 计算背景色，因此 darkness/light/paper 三套主题都能得到
     * 各自的正确配色。动画结束后清除程序化设置的背景，让 CSS 重新接管
     * （包括悬停高亮等状态样式）。
     * </p>
     *
     * @param cardRoot 卡片根节点
     * @param severity 目标警示程度
     */
    private void fadeSeverity(VBox cardRoot, CardItem.Severity severity) {
        // 快速连续切换时先停止上一段渐变动画，避免多个动画同时改写背景色
        stopSeverityAnimation(cardRoot);

        // 渐变起点：切换样式类之前的当前背景色
        Color from = readBackgroundColor(cardRoot);

        // 先切换样式类并立即计算 CSS，取得目标主题下的最终背景色
        // 清除上一段动画可能残留的程序化背景，确保取到的是样式表计算值
        cardRoot.setBackground(null);
        cardRoot.getStyleClass().removeAll("info", "warning", "critical");
        cardRoot.getStyleClass().add(CardUiFactory.severityStyleClass(severity));
        cardRoot.applyCss();
        Color to = readBackgroundColor(cardRoot);

        // 无法读取颜色或颜色未变化时无需播放动画
        if (from == null || to == null || from.equals(to)) {
            return;
        }

        // 保留 CSS 定义的圆角与内边距，仅替换填充色
        BackgroundFill template = cardRoot.getBackground().getFills().get(0);
        ObjectProperty<Color> colorProp = new SimpleObjectProperty<>(from);
        colorProp.addListener((obs, oldColor, newColor) -> cardRoot.setBackground(
            new Background(new BackgroundFill(newColor, template.getRadii(), template.getInsets()))
        ));
        // 以旧色作为起始帧，避免动画启动前目标色短暂闪现
        cardRoot.setBackground(new Background(
            new BackgroundFill(from, template.getRadii(), template.getInsets())));

        Timeline timeline = new Timeline(
            new KeyFrame(Duration.ZERO, new KeyValue(colorProp, from, Interpolator.LINEAR)),
            new KeyFrame(SEVERITY_COLOR_FADE_DURATION,
                new KeyValue(colorProp, to, MotionEasing.EASE_OUT_CUBIC))
        );
        timeline.setOnFinished(event -> {
            // 清除程序化背景并重新标记样式类为脏，让样式表重新接管背景色（恢复 hover 等状态）
            cardRoot.getProperties().remove(SEVERITY_COLOR_ANIM_KEY);
            cardRoot.setBackground(null);
            cardRoot.getStyleClass().removeAll("info", "warning", "critical");
            cardRoot.getStyleClass().add(CardUiFactory.severityStyleClass(severity));
            cardRoot.applyCss();
        });
        cardRoot.getProperties().put(SEVERITY_COLOR_ANIM_KEY, timeline);
        timeline.play();
    }

    /**
     * 停止卡片上正在播放的警示程度颜色渐变动画。
     *
     * @param cardRoot 卡片根节点
     */
    private void stopSeverityAnimation(VBox cardRoot) {
        Object animation = cardRoot.getProperties().remove(SEVERITY_COLOR_ANIM_KEY);
        if (animation instanceof Timeline timeline) {
            timeline.stop();
        }
    }

    /**
     * 读取卡片根节点当前背景填充中的颜色。
     *
     * @param cardRoot 卡片根节点
     * @return 首个背景填充的颜色；不存在或非纯色时返回 {@code null}
     */
    private Color readBackgroundColor(Region cardRoot) {
        Background background = cardRoot.getBackground();
        if (background == null || background.getFills().isEmpty()) {
            return null;
        }
        Paint fill = background.getFills().get(0).getFill();
        return fill instanceof Color color ? color : null;
    }

    /**
     * 创建内容渐显动画。
     *
     * @param body 需要渐显的只读或编辑内容体
     * @return 从完全透明过渡到不透明的动画
     */
    private Timeline createFadeIn(Region body) {
        return new Timeline(
            new KeyFrame(CARD_EDIT_FADE_IN_DURATION,
                // 渐显同样使用无过冲弹簧曲线，与弹簧收束保持同一节奏
                new KeyValue(body.opacityProperty(), 1.0, MotionEasing.SPRING_FADE)
            )
        );
    }

    /**
     * 把卡片根节点的高度恢复为自动计算尺寸。
     *
     * @param cardRoot 卡片根节点
     */
    private void resetCardRootHeight(Region cardRoot) {
        cardRoot.setMinHeight(Region.USE_COMPUTED_SIZE);
        cardRoot.setPrefHeight(Region.USE_COMPUTED_SIZE);
        cardRoot.setMaxHeight(Region.USE_COMPUTED_SIZE);
    }

    /**
     * 测量卡片内容体在卡片当前宽度下的首选高度。
     *
     * @param body     卡片内容体（只读或编辑）
     * @param cardRoot 卡片根节点，用于获取可用宽度
     * @return 至少为 1 的首选高度
     */
    private double measureCardBodyHeight(Region body, Region cardRoot) {
        // 确保新增的未托管测量节点已经应用主题 CSS
        cardRoot.applyCss();
        body.applyCss();

        double width = cardRoot.getWidth();
        if (width <= 0) width = cardList.getWidth();
        if (width <= 0) width = cardList.getPrefWidth();
        // 扣掉卡片根节点内边距，得到内容体实际可用宽度
        width -= cardRoot.getInsets().getLeft() + cardRoot.getInsets().getRight();
        width = Math.max(width, 1);
        return Math.max(body.prefHeight(width), 1);
    }

    /**
     * 把源卡片根节点上的属性复制到目标卡片根节点。
     * 源节点没有该属性时同时移除目标节点上的旧引用。
     *
     * @param source 源卡片根节点
     * @param target 目标卡片根节点
     * @param key    属性键
     */
    private void copyCardProperty(Node source, Node target, String key) {
        Object value = source.getProperties().get(key);
        if (value == null) {
            target.getProperties().remove(key);
        } else {
            target.getProperties().put(key, value);
        }
    }
}
