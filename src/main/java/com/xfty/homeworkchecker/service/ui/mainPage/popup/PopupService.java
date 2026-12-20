package com.xfty.homeworkchecker.service.ui.mainPage.popup;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.service.ui.motion.MotionEasing;
import com.xfty.homeworkchecker.service.ui.theme.ThemeIcons;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * PopupService — 弹窗管理服务
 * <p>
 * 弹窗显示时先立即铺开背景遮罩，再延迟解析并挂载内容面板，形成「遮罩先行、
 * 面板随后」的层次；关闭时先让面板淡出，再释放遮罩，避免面板还悬在明亮背景上。
 * 面板本身带弹性缩放淡入/淡出动画。背景模糊使用固定半径，不逐帧重算，
 * 避免弹出时的整窗模糊动画造成卡顿。
 * </p>
 */
public class PopupService {

    /** 弹窗动画提速倍数：1.15 倍速（在原来 1.1 的基础上再快约 5%，取整便于维护） */
    private static final double SPEED_FACTOR = 1.15;

    /**
     * 按提速倍数换算动画时长，保证所有弹窗的动画节奏一致。
     *
     * @param millis 原始时长（毫秒）
     * @return 换算后的动画时长
     */
    private static Duration scaled(long millis) {
        return Duration.millis(millis / SPEED_FACTOR);
    }

    /** 遮罩淡入完成后的不透明度：半透明遮罩既能压暗背景，又不完全吞掉主界面 */
    private static final double SCRIM_OPACITY = 0.5;

    /** 弹窗内容面板初始缩放比例：略小于 1，配合弹簧曲线产生弹出感 */
    private static final double CONTENT_START_SCALE = 0.8;

    /** 主界面模糊的固定半径：值越大越虚化，30 在 500px 窗口内足够突出弹窗 */
    private static final double BLUR_RADIUS = 30;

    /** 遮罩淡入时长：先快速压暗背景，让点击操作获得即时反馈 */
    private static final Duration SCRIM_FADE_IN_DURATION = scaled(180);

    /** 延迟解析内容前的等待时长：至少留出一帧把遮罩画出来，避免解析 FXML 阻塞首帧 */
    private static final Duration CONTENT_LOAD_DELAY = Duration.millis(32);

    /** 直接传入已构建内容时，面板相对遮罩的延迟入场时长 */
    private static final Duration CONTENT_SHOW_DELAY = scaled(100);

    /** 面板透明度淡入时长 */
    private static final Duration CONTENT_FADE_IN_DURATION = scaled(320);

    /** 面板弹簧缩放入场时长：保持原有缓慢回弹节奏 */
    private static final Duration CONTENT_SCALE_IN_DURATION = scaled(1000);

    /** 面板透明度退场时长 */
    private static final Duration CONTENT_FADE_OUT_DURATION = scaled(200);

    /** 面板弹簧缩放退场时长：与遮罩退场结束时间对齐，避免内容被提前截断 */
    private static final Duration CONTENT_SCALE_OUT_DURATION = scaled(500);

    /** 关闭时遮罩延迟退场时长：先让面板淡出，再开始释放遮罩 */
    private static final Duration SCRIM_HIDE_DELAY = scaled(260);

    /** 遮罩退场时长 */
    private static final Duration SCRIM_FADE_OUT_DURATION = scaled(240);

    /** 直接传入内容时，面板可见并开放外部点击的时间点：延迟入场 + 透明度淡入 */
    private static final Duration CONTENT_INTERACTIVE_DELAY =
        Duration.millis(CONTENT_SHOW_DELAY.toMillis() + CONTENT_FADE_IN_DURATION.toMillis());

    private static final Logger logger = LoggerFactory.getLogger(PopupService.class);

    private final AnchorPane centerShowingArea;
    private final Pane blackPane;
    private final VBox centerOutBox;
    private final AnchorPane showingMainArea;

    /** 复用的背景模糊效果：只在弹窗显示期间挂到主界面，关闭时摘除 */
    private final GaussianBlur overlayBlur = new GaussianBlur(BLUR_RADIUS);

    /** 当前播放的入场遮罩时间线，重复打开或关闭时用于先停止旧动画 */
    private Timeline showScrimTimeline;
    /** 当前播放的入场内容时间线 */
    private Timeline showContentTimeline;
    /** 延迟解析内容的过渡，关闭或重新打开时用于取消未执行的加载 */
    private PauseTransition showLoadTransition;
    /** 入场完成后开放鼠标交互的延迟过渡 */
    private PauseTransition showInteractiveTransition;
    /** 当前播放的退场内容时间线 */
    private Timeline hideContentTimeline;
    /** 当前播放的退场遮罩时间线 */
    private Timeline hideScrimTimeline;
    /** 是否正在执行关闭流程，用于阻止重复关闭以及跳过已失效的入场回调 */
    private boolean closing;

    public PopupService(AnchorPane centerShowingArea,
                      Pane blackPane,
                      VBox centerOutBox,
                      AnchorPane showingMainArea) {
        if (centerShowingArea == null || blackPane == null || centerOutBox == null || showingMainArea == null) {
            logger.error("Cannot initialize PopupService: one or more parameters are null");
            throw new IllegalArgumentException("All AnchorPane and Pane parameters cannot be null");
        }
        
        this.centerShowingArea = centerShowingArea;
        this.blackPane = blackPane;
        this.centerOutBox = centerOutBox;
        this.showingMainArea = showingMainArea;
        logger.debug("PopupService initialized with centerShowingArea, blackPane, centerOutBox, and showingMainArea");
    }
    
    /**
     * 展示弹窗：先立即播放背景遮罩，再让内容面板延迟入场。
     *
     * @param root          已构建好的弹窗内容根节点
     * @param closeButtonId 关闭按钮的选择器；为空时仅支持点击外部关闭
     * @return 关闭按钮对象，未找到或失败时返回 null
     */
    public Circle showPopup(Parent root, String closeButtonId) {
        if (root == null) {
            logger.error("Cannot show popup: root is null");
            return null;
        }
        logger.info("Showing popup window");

        try {
            beginShow();
            return attachContent(root, closeButtonId, true);
        } catch (Exception e) {
            logger.error("Error showing popup window", e);
            hidePopupNow();
            return null;
        }
    }

    /**
     * 延迟解析内容的弹窗展示：立即铺开遮罩，等遮罩先渲染出一帧后再调用加载器解析内容。
     * <p>
     * 用于 FXML 加载等耗时操作：遮罩先出现在屏幕上，内容解析期间界面不会看起来像没反应，
     * 内容挂载完成后直接从当前遮罩状态弹出面板，不再额外等待。
     * </p>
     *
     * @param contentLoader 内容加载器（例如 FXML 的 {@code loader.load()}）
     * @param closeButtonId 关闭按钮的选择器；为空时仅支持点击外部关闭
     * @param onReady       内容挂载完成后的回调，参数为内容根节点与关闭按钮；可为 null
     */
    public void showPopup(Supplier<Parent> contentLoader, String closeButtonId,
                          BiConsumer<Parent, Circle> onReady) {
        if (contentLoader == null) {
            logger.error("Cannot show popup: contentLoader is null");
            return;
        }
        logger.info("Showing popup window with deferred content");

        try {
            beginShow();

            // 至少留出一帧给遮罩渲染，再开始解析内容，保证「遮罩最先出现」
            PauseTransition loadTransition = new PauseTransition(CONTENT_LOAD_DELAY);
            loadTransition.setOnFinished(event -> {
                // 加载被关闭或新的弹窗打断时不再继续
                if (closing || loadTransition != showLoadTransition) {
                    return;
                }
                showLoadTransition = null;

                Parent root;
                try {
                    root = contentLoader.get();
                } catch (Exception e) {
                    logger.error("Error loading popup content", e);
                    hidePopupNow();
                    return;
                }
                if (root == null) {
                    logger.error("Popup content loader returned null");
                    hidePopupNow();
                    return;
                }

                try {
                    Circle closeButton = attachContent(root, closeButtonId, false);
                    if (onReady != null) {
                        onReady.accept(root, closeButton);
                    }
                } catch (Exception e) {
                    logger.error("Error showing popup content", e);
                    hidePopupNow();
                }
            });
            showLoadTransition = loadTransition;
            loadTransition.play();
            logger.debug("Popup show started: scrim first, content load deferred by {}ms",
                CONTENT_LOAD_DELAY.toMillis());
        } catch (Exception e) {
            logger.error("Error showing popup window", e);
            hidePopupNow();
        }
    }

    /**
     * 入场准备：重置面板状态并立即开始遮罩淡入。
     * <p>
     * 这里只启动遮罩，不先套用背景模糊：加载内容期间界面只需要渲染遮罩这一层，
     * 模糊等内容挂载完成后再一次性套用。
     * </p>
     */
    private void beginShow() {
        // 快速重复打开时先终止上一轮动画，避免旧时间线继续修改透明度与缩放
        stopActiveAnimations();
        closing = false;

        // 入场期间暂不响应外部点击，避免弹窗尚未完全出现就被误关闭
        centerOutBox.setMouseTransparent(true);
        // 先重置遮罩与面板状态，再启动时间线，保证每次入场都从透明/缩小状态开始
        blackPane.setOpacity(0);
        centerShowingArea.getChildren().clear();
        centerShowingArea.setOpacity(0);
        centerShowingArea.setScaleX(CONTENT_START_SCALE);
        centerShowingArea.setScaleY(CONTENT_START_SCALE);
        // 背景模糊推迟到内容挂载时再套用，加载期间只渲染遮罩，保证遮罩最先出现
        showingMainArea.setEffect(null);

        Timeline scrimTimeline = new Timeline(
            new KeyFrame(SCRIM_FADE_IN_DURATION,
                new KeyValue(blackPane.opacityProperty(), SCRIM_OPACITY, Interpolator.EASE_OUT))
        );
        scrimTimeline.setOnFinished(event -> {
            // 动画自然结束后释放引用，避免残留时间线
            if (scrimTimeline == showScrimTimeline) {
                showScrimTimeline = null;
            }
        });
        showScrimTimeline = scrimTimeline;
        scrimTimeline.play();
    }

    /**
     * 把内容面板挂到弹窗容器并启动面板入场动画。
     *
     * @param root          弹窗内容根节点
     * @param closeButtonId 关闭按钮的选择器；为空时不绑定
     * @param delayContent  是否额外延迟面板入场（直接传入内容时为 true）
     * @return 关闭按钮对象，未找到时返回 null
     */
    private Circle attachContent(Parent root, String closeButtonId, boolean delayContent) {
        centerShowingArea.getChildren().add(root);
        // 静态高斯模糊：固定半径只渲染一次，不随动画逐帧重算，避免整窗模糊拖慢弹出
        showingMainArea.setEffect(overlayBlur);
        // 弹窗内容是运行中才解析的，图标需要按当前配色方案再刷一次
        ThemeIcons.applyToCurrentTheme(root);

        // 绑定关闭按钮：点击后播放退场动画并复位预览标记
        Circle windowCloseButton = null;
        if (closeButtonId != null && !closeButtonId.trim().isEmpty()) {
            windowCloseButton = (Circle) root.lookup(closeButtonId);
        }
        if (windowCloseButton == null) {
            if (closeButtonId != null) {
                logger.warn("Close button not found with id: {}", closeButtonId);
            }
        } else {
            logger.debug("Close button found: {}", closeButtonId);
            final Circle closeButton = windowCloseButton;
            closeButton.setOnMouseClicked(event -> {
                logger.info("Closing popup window");
                closePopup();
                Idf.isPreviewWindowShowing = false;
            });
        }

        Interpolator easeOut = Interpolator.EASE_OUT;
        // 面板入场：透明度快速显现，缩放继续使用单段弹簧曲线产生轻微过冲
        Timeline contentTimeline = new Timeline(
            new KeyFrame(CONTENT_FADE_IN_DURATION,
                new KeyValue(centerShowingArea.opacityProperty(), 1, easeOut)),
            new KeyFrame(CONTENT_SCALE_IN_DURATION,
                new KeyValue(centerShowingArea.scaleXProperty(), 1.0, MotionEasing.SPRING),
                new KeyValue(centerShowingArea.scaleYProperty(), 1.0, MotionEasing.SPRING))
        );
        if (delayContent) {
            contentTimeline.setDelay(CONTENT_SHOW_DELAY);
        }
        contentTimeline.setOnFinished(event -> {
            if (contentTimeline == showContentTimeline) {
                showContentTimeline = null;
            }
        });

        // 面板显现后即可响应外部点击，无需等待弹簧完全收束
        final Circle finalCloseButton = windowCloseButton;
        Duration interactiveDelay = delayContent
            ? CONTENT_INTERACTIVE_DELAY
            : CONTENT_FADE_IN_DURATION;
        PauseTransition interactiveTransition = new PauseTransition(interactiveDelay);
        interactiveTransition.setOnFinished(event -> {
            // 入场期间若已触发关闭，不再恢复外层点击响应
            if (closing || interactiveTransition != showInteractiveTransition) {
                return;
            }
            centerOutBox.setMouseTransparent(false);
            centerOutBox.setOnMouseClicked(clickEvent -> {
                Node target = (Node) clickEvent.getTarget();
                boolean insidePopup = false;
                for (Node node = target; node != null; node = node.getParent()) {
                    if (node == centerShowingArea) {
                        insidePopup = true;
                        break;
                    }
                }
                if (!insidePopup) {
                    logger.info("Closing popup by clicking outside area");
                    if (finalCloseButton != null) {
                        finalCloseButton.fireEvent(new MouseEvent(
                                MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.PRIMARY,
                                1, false, false, false, false, false, false, false, false, false, false, null
                        ));
                    } else {
                        closePopup();
                        Idf.isPreviewWindowShowing = false;
                    }
                }
            });
        });

        showContentTimeline = contentTimeline;
        showInteractiveTransition = interactiveTransition;
        contentTimeline.play();
        interactiveTransition.play();
        logger.debug("Popup content attached, delayContent={}", delayContent);
        return windowCloseButton;
    }
    
    /**
     * 关闭弹窗：先让内容面板淡出，再延迟释放遮罩与背景模糊。
     */
    public void closePopup() {
        logger.info("Closing popup with fade-out animation");

        try {
            // 关闭动画进行中不重复启动，避免连续点击生成多条退场时间线
            if (closing) {
                return;
            }
            // 已经处于无弹窗状态时直接返回，避免空跑退场动画
            if (centerShowingArea.getChildren().isEmpty()
                    && showingMainArea.getEffect() == null
                    && blackPane.getOpacity() == 0) {
                return;
            }
            // 内容还没挂上就要求关闭（加载阶段被打断），直接清理，避免空跑退场动画
            if (centerShowingArea.getChildren().isEmpty()) {
                hidePopupNow();
                return;
            }

            stopActiveAnimations();
            closing = true;
            // 关闭期间屏蔽外层鼠标事件，避免点击穿透到后台界面或重复触发关闭
            centerOutBox.setMouseTransparent(true);

            Interpolator easeOut = Interpolator.EASE_OUT;
            // 面板先淡出：透明度先归零，缩放继续用无过冲弹簧收束
            Timeline contentTimeline = new Timeline(
                new KeyFrame(CONTENT_FADE_OUT_DURATION,
                    new KeyValue(centerShowingArea.opacityProperty(), 0, easeOut)),
                new KeyFrame(CONTENT_SCALE_OUT_DURATION,
                    new KeyValue(centerShowingArea.scaleXProperty(), CONTENT_START_SCALE, MotionEasing.SPRING_EXIT),
                    new KeyValue(centerShowingArea.scaleYProperty(), CONTENT_START_SCALE, MotionEasing.SPRING_EXIT))
            );

            // 遮罩延迟退场：等面板淡出后再释放暗场，背景模糊保持静态直到结束再摘除
            Timeline scrimTimeline = new Timeline(
                new KeyFrame(SCRIM_FADE_OUT_DURATION,
                    new KeyValue(blackPane.opacityProperty(), 0, easeOut))
            );
            scrimTimeline.setDelay(SCRIM_HIDE_DELAY);
            scrimTimeline.setOnFinished(event -> {
                // 如果关闭被新的 showPopup 打断，旧回调不再清理新内容
                if (!closing || scrimTimeline != hideScrimTimeline) {
                    return;
                }
                logger.debug("Fade-out animation finished, clearing popup content");
                centerShowingArea.getChildren().clear();
                centerShowingArea.setOpacity(0);
                centerShowingArea.setScaleX(CONTENT_START_SCALE);
                centerShowingArea.setScaleY(CONTENT_START_SCALE);
                showingMainArea.setEffect(null);
                centerOutBox.setMouseTransparent(true);
                closing = false;
                hideContentTimeline = null;
                hideScrimTimeline = null;
            });

            hideContentTimeline = contentTimeline;
            hideScrimTimeline = scrimTimeline;
            contentTimeline.play();
            scrimTimeline.play();
            logger.debug("Fade-out timeline started with duration {}ms",
                CONTENT_SCALE_OUT_DURATION.toMillis());
        } catch (Exception e) {
            // 动画异常时也确保退出弹窗，避免界面停留在半透明状态
            logger.error("Error closing popup window", e);
            hidePopupNow();
        }
    }

    /**
     * 立即关闭弹窗（不播放退场动画）：停止所有动画并复位遮罩、模糊与面板。
     * <p>
     * 用于确认框按钮回调等需要马上继续后续操作的场景，同时避免残留的入场时间线
     * 在弹窗隐藏后继续修改透明度与缩放。
     * </p>
     */
    public void hidePopupNow() {
        stopActiveAnimations();
        closing = false;
        centerShowingArea.getChildren().clear();
        centerShowingArea.setOpacity(0);
        centerShowingArea.setScaleX(CONTENT_START_SCALE);
        centerShowingArea.setScaleY(CONTENT_START_SCALE);
        showingMainArea.setEffect(null);
        blackPane.setOpacity(0);
        centerOutBox.setMouseTransparent(true);
    }

    /**
     * 停止所有正在播放的弹窗动画，避免快速重复开关时旧动画回写状态。
     */
    private void stopActiveAnimations() {
        stopAnimation(showScrimTimeline);
        stopAnimation(showContentTimeline);
        stopAnimation(showLoadTransition);
        stopAnimation(showInteractiveTransition);
        stopAnimation(hideContentTimeline);
        stopAnimation(hideScrimTimeline);
        showScrimTimeline = null;
        showContentTimeline = null;
        showLoadTransition = null;
        showInteractiveTransition = null;
        hideContentTimeline = null;
        hideScrimTimeline = null;
    }

    /**
     * 停止单个动画，对 null 安全。
     *
     * @param animation 待停止的动画
     */
    private void stopAnimation(Animation animation) {
        if (animation != null) {
            animation.stop();
        }
    }
}
