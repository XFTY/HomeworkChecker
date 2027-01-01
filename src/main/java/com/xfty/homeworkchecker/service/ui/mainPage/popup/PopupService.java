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
import javafx.beans.value.ChangeListener;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.effect.GaussianBlur;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * PopupService — 弹窗管理服务（完整模态）。
 * <p>
 * 弹窗显示时先立即铺开背景遮罩并开启全窗模态拦截，再延迟解析并挂载内容面板，
 * 形成「遮罩先行、面板随后」的层次；内容挂载后弹窗内部立即可操作，下层鼠标、滚轮、
 * 键盘与焦点全程被拦截。关闭统一走 {@link #closePopup()}：入场动画期间收到的
 * 关闭请求顺延到动画结束后执行，期间同时禁用弹窗内部交互；关闭按钮被禁用时
 * （例如更新下载中）忽略 ESC、点击外部等关闭入口。退场动画结束前持续拦截下层，
 * 结束后才清理遮罩、释放键盘过滤与焦点并执行业务关闭回调；需要同步关闭时使用
 * {@link #hidePopupNow()}。
 * 背景模糊使用固定半径，不逐帧重算，避免弹出时的整窗模糊动画造成卡顿。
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
    /** 当前播放的退场内容时间线 */
    private Timeline hideContentTimeline;
    /** 当前播放的退场遮罩时间线 */
    private Timeline hideScrimTimeline;
    /** 是否正在执行退场动画，用于忽略重复关闭并保持退场期间的拦截 */
    private boolean closing;
    /** 入场动画是否进行中（含内容加载阶段）：内部可操作、下层被拦截，关闭请求顺延 */
    private boolean showing;
    /** 入场动画期间是否收到过关闭请求，动画结束后立即开始退场 */
    private boolean pendingClose;

    /** 模态期间的场景，键盘过滤器挂在此场景上 */
    private Scene modalScene;
    /** 模态期间消费下层键盘事件的过滤器 */
    private EventHandler<KeyEvent> modalKeyFilter;
    /** 打开弹窗前持有焦点的节点，退场结束后恢复 */
    private Node previousFocusOwner;
    /** 当前弹窗内容根节点，用于判断焦点/点击是否位于弹窗内部 */
    private Parent currentPopupRoot;
    /** 是否处于模态拦截状态（含入场与退场动画） */
    private boolean modalActive;
    /** 关闭完成后执行的业务收尾回调（如设置页保存配置），各关闭入口统一只执行一次 */
    private Runnable onClosedCallback;
    /** 当前弹窗绑定的关闭按钮，用于判断关闭入口是否允许关闭（如更新下载中禁用） */
    private Circle currentCloseButton;
    /** 模态期间监听场景焦点，防止方向键等默认遍历把焦点带出弹窗 */
    private ChangeListener<Node> modalFocusListener;
    /** 弹窗内部最后一次获得焦点的节点，焦点意外逃逸时用于恢复 */
    private Node lastPopupFocusOwner;
    /** 正在把逃逸的焦点拉回弹窗，避免焦点监听器递归触发 */
    private boolean restoringFocus;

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
        // 全窗容器必须按边界命中，才能在任何空白处拦截下层鼠标事件
        centerOutBox.setPickOnBounds(true);
        // 默认不参与主界面 Tab 遍历，仅在模态期间临时开启，避免关闭后留下不可见焦点停靠点
        centerOutBox.setFocusTraversable(false);
        logger.debug("PopupService initialized with centerShowingArea, blackPane, centerOutBox, and showingMainArea");
    }

    /**
     * 展示弹窗：先立即播放背景遮罩与模态拦截，再让内容面板延迟入场。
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
            beginShow(null);
            return attachContent(root, closeButtonId, true);
        } catch (Exception e) {
            logger.error("Error showing popup window", e);
            abortShow();
            return null;
        }
    }

    /**
     * 延迟解析内容的弹窗展示：立即铺开遮罩并拦截下层，等遮罩先渲染出一帧后再调用加载器解析内容。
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
        showPopup(contentLoader, closeButtonId, onReady, null);
    }

    /**
     * 延迟解析内容的弹窗展示，并支持在关闭完成后执行统一收尾回调。
     *
     * @param contentLoader 内容加载器（例如 FXML 的 {@code loader.load()}）
     * @param closeButtonId 关闭按钮的选择器；为空时仅支持点击外部关闭
     * @param onReady       内容挂载完成后的回调，参数为内容根节点与关闭按钮；可为 null
     * @param onClosed      关闭动画结束并释放拦截后执行的收尾回调；可为 null
     */
    public void showPopup(Supplier<Parent> contentLoader, String closeButtonId,
                          BiConsumer<Parent, Circle> onReady, Runnable onClosed) {
        if (contentLoader == null) {
            logger.error("Cannot show popup: contentLoader is null");
            return;
        }
        logger.info("Showing popup window with deferred content");

        try {
            beginShow(onClosed);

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
                    abortShow();
                    return;
                }
                if (root == null) {
                    logger.error("Popup content loader returned null");
                    abortShow();
                    return;
                }

                try {
                    Circle closeButton = attachContent(root, closeButtonId, false);
                    if (onReady != null) {
                        onReady.accept(root, closeButton);
                    }
                } catch (Exception e) {
                    logger.error("Error showing popup content", e);
                    abortShow();
                }
            });
            showLoadTransition = loadTransition;
            loadTransition.play();
            logger.debug("Popup show started: scrim first, content load deferred by {}ms",
                CONTENT_LOAD_DELAY.toMillis());
        } catch (Exception e) {
            logger.error("Error showing popup window", e);
            abortShow();
        }
    }

    /**
     * 入场准备：重置面板状态、开启全窗拦截并立即开始遮罩淡入。
     * <p>
     * 这里只启动遮罩，不先套用背景模糊：加载内容期间界面只需要渲染遮罩这一层，
     * 模糊等内容挂载完成后再一次性套用；键盘/焦点拦截则从第一帧起生效。
     * </p>
     *
     * @param onClosed 关闭收尾回调，可为 null
     */
    private void beginShow(Runnable onClosed) {
        // 旧弹窗尚未完成收尾时先同步完成关闭，避免收尾回调丢失
        if (modalActive || closing || showing || !centerShowingArea.getChildren().isEmpty()) {
            hidePopupNow();
        }
        // 快速重复打开时先终止上一轮动画，避免旧时间线继续修改透明度与缩放
        stopActiveAnimations();
        closing = false;
        showing = true;
        pendingClose = false;
        currentPopupRoot = null;
        currentCloseButton = null;
        onClosedCallback = onClosed;

        // 第一帧起拦截全窗；内容挂载后弹窗内部立即可交互
        centerOutBox.setPickOnBounds(true);
        centerOutBox.setMouseTransparent(false);
        centerShowingArea.setMouseTransparent(false);
        // 点击弹窗外的空白区域请求关闭；入场动画期间请求顺延到动画结束
        centerOutBox.setOnMouseClicked(clickEvent -> {
            if (closing) {
                clickEvent.consume();
                return;
            }
            Node target = clickEvent.getTarget() instanceof Node node ? node : null;
            if (isInsidePopupContent(target)) {
                return;
            }
            clickEvent.consume();
            logger.info("Closing popup by clicking outside area");
            closePopup();
        });

        // 先重置遮罩与面板状态，再启动时间线，保证每次入场都从透明/缩小状态开始
        blackPane.setOpacity(0);
        centerShowingArea.getChildren().clear();
        centerShowingArea.setOpacity(0);
        centerShowingArea.setScaleX(CONTENT_START_SCALE);
        centerShowingArea.setScaleY(CONTENT_START_SCALE);
        // 背景模糊推迟到内容挂载时再套用，加载期间只渲染遮罩，保证遮罩最先出现
        showingMainArea.setEffect(null);

        // 模态拦截与焦点转移从遮罩出现时即生效，下层不能响应任何输入
        activateModal();
        Idf.isPreviewWindowShowing = true;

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
        currentPopupRoot = root;
        centerShowingArea.getChildren().add(root);
        centerShowingArea.setMouseTransparent(false);
        // 静态高斯模糊：固定半径只渲染一次，不随动画逐帧重算，避免整窗模糊拖慢弹出
        showingMainArea.setEffect(overlayBlur);
        // 弹窗内容是运行中才解析的，图标需要按当前配色方案再刷一次
        ThemeIcons.applyToCurrentTheme(root);

        // 绑定关闭按钮：点击后走统一关闭流程（含退场动画与收尾回调）
        Circle windowCloseButton = null;
        if (closeButtonId != null && !closeButtonId.trim().isEmpty()) {
            windowCloseButton = (Circle) root.lookup(closeButtonId);
            currentCloseButton = windowCloseButton;
        }
        if (windowCloseButton == null) {
            if (closeButtonId != null) {
                logger.warn("Close button not found with id: {}", closeButtonId);
            }
        } else {
            logger.debug("Close button found: {}", closeButtonId);
            windowCloseButton.setOnMouseClicked(event -> {
                event.consume();
                logger.info("Closing popup window by close button");
                closePopup();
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
        // 入场动画结束后才允许关闭；期间收到的关闭请求在此统一执行
        contentTimeline.setOnFinished(event -> onShowAnimationFinished(contentTimeline));

        showContentTimeline = contentTimeline;
        contentTimeline.play();
        logger.debug("Popup content attached, delayContent={}", delayContent);
        return windowCloseButton;
    }

    /**
     * 入场动画结束回调：解除关闭限制，若期间收到过关闭请求则立即开始退场。
     *
     * @param timeline 结束的入场内容时间线，用于确认未被新的入场动画替换
     */
    private void onShowAnimationFinished(Timeline timeline) {
        if (showContentTimeline != timeline) {
            return;
        }
        showContentTimeline = null;
        showing = false;
        if (pendingClose) {
            pendingClose = false;
            logger.debug("Entrance animation finished, executing deferred close");
            // 该关闭请求在入场期间已获准，不再受关闭按钮后续禁用状态影响
            startClose();
        }
    }

    /**
     * 关闭弹窗：先判断关闭按钮是否允许关闭，再根据入场状态立即或顺延退场。
     */
    public void closePopup() {
        // 退场动画进行中不重复启动，避免连续点击生成多条退场时间线
        if (closing) {
            return;
        }
        // 关闭按钮被禁用时（如更新下载中），ESC 与点击外部等入口同样不能关闭
        if (!isCloseAllowed()) {
            logger.debug("Ignoring close request: close button is disabled");
            return;
        }
        startClose();
    }

    /**
     * 执行关闭流程：先让内容面板淡出，再延迟释放遮罩与背景模糊；退场结束前持续拦截下层。
     * 调用方需自行确认是否允许关闭（ESC/点击外部等外部入口走 {@link #closePopup()}）。
     */
    private void startClose() {
        logger.info("Closing popup with fade-out animation");

        try {
            if (closing) {
                return;
            }
            // 入场动画期间弹窗内部可操作，但关闭必须等入场动画结束后再执行
            if (showing) {
                requestDeferredClose();
                return;
            }
            // 已经处于无弹窗状态时释放可能残留的拦截与回调，避免空跑退场动画
            if (centerShowingArea.getChildren().isEmpty()
                    && showingMainArea.getEffect() == null
                    && blackPane.getOpacity() == 0) {
                onClosedCallback = null;
                releaseModal();
                return;
            }
            // 内容还没挂上就要求关闭（加载阶段被打断），直接清理，避免空跑退场动画
            if (centerShowingArea.getChildren().isEmpty()) {
                hidePopupNow();
                return;
            }

            stopActiveAnimations();
            closing = true;
            // 退场全程继续保持全窗拦截；只屏蔽弹窗内部交互，下层仍然不可点击
            centerOutBox.setMouseTransparent(false);
            centerOutBox.setPickOnBounds(true);
            centerShowingArea.setMouseTransparent(true);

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
                // 如果关闭被新的弹窗打断，旧回调不再清理新内容
                if (!closing || scrimTimeline != hideScrimTimeline) {
                    return;
                }
                logger.debug("Fade-out animation finished, clearing popup content");
                hideContentTimeline = null;
                hideScrimTimeline = null;
                completeClose();
            });

            hideContentTimeline = contentTimeline;
            hideScrimTimeline = scrimTimeline;
            contentTimeline.play();
            scrimTimeline.play();
            logger.debug("Fade-out timeline started with duration {}ms",
                CONTENT_SCALE_OUT_DURATION.toMillis());
        } catch (Exception e) {
            // 动画异常时也确保退出弹窗并执行收尾，避免界面停留在半透明状态或被拦截层卡住
            logger.error("Error closing popup window", e);
            stopActiveAnimations();
            hideContentTimeline = null;
            hideScrimTimeline = null;
            completeClose();
        }
    }

    /**
     * 入场动画期间登记关闭请求：动画结束前禁止弹窗内部继续响应鼠标与键盘，
     * 避免已经点击外部请求关闭后仍能触发保存、丢弃等业务操作。
     */
    private void requestDeferredClose() {
        if (pendingClose) {
            return;
        }
        pendingClose = true;
        centerShowingArea.setMouseTransparent(true);
        logger.debug("Close requested during entrance animation, deferred until it finishes");
    }

    /**
     * 判断当前是否允许关闭：当前弹窗绑定了关闭按钮且按钮被禁用时不允许关闭。
     *
     * @return true 表示允许关闭
     */
    private boolean isCloseAllowed() {
        return currentCloseButton == null
            || (!currentCloseButton.isDisabled() && !currentCloseButton.isMouseTransparent());
    }

    /**
     * 同步立即关闭弹窗（不播放退场动画）：停止所有动画并统一清理遮罩、模糊、面板、
     * 模态拦截与焦点状态，同时执行业务关闭回调。
     * <p>
     * 用于确认框按钮回调等需要马上继续后续操作的场景，避免残留的入场时间线或键盘过滤器
     * 在弹窗隐藏后继续影响界面。
     * </p>
     */
    public void hidePopupNow() {
        logger.info("Closing popup immediately");
        try {
            stopActiveAnimations();
            closing = true;
            completeClose();
        } catch (Exception e) {
            logger.error("Error closing popup immediately", e);
            stopActiveAnimations();
            hideContentTimeline = null;
            hideScrimTimeline = null;
            try {
                clearPopupVisuals();
            } catch (Exception ignored) {
                // 视觉清理失败时继续释放拦截，避免界面卡死
            }
            onClosedCallback = null;
            releaseModal();
        }
    }

    /**
     * 所有关闭路径的统一收尾：清理弹窗视觉、解除拦截并恢复焦点，最后执行业务回调一次。
     */
    private void completeClose() {
        clearPopupVisuals();
        // 先取走回调并清空，保证正常关闭、同步关闭与异常路径都只执行一次
        Runnable callback = onClosedCallback;
        onClosedCallback = null;
        releaseModal();
        if (callback != null) {
            try {
                callback.run();
            } catch (Exception e) {
                logger.error("Error in popup close callback", e);
            }
        }
    }

    /** 清空弹窗内容、移除背景模糊与遮罩，并复位内容区透明度/缩放 */
    private void clearPopupVisuals() {
        centerShowingArea.getChildren().clear();
        centerShowingArea.setOpacity(0);
        centerShowingArea.setScaleX(CONTENT_START_SCALE);
        centerShowingArea.setScaleY(CONTENT_START_SCALE);
        showingMainArea.setEffect(null);
        blackPane.setOpacity(0);
    }

    /** 打开失败时清理半成品并释放模态拦截，避免界面永久无法点击；不触发关闭回调 */
    private void abortShow() {
        stopActiveAnimations();
        // 清理内容期间按关闭态处理，避免焦点监听器把焦点拉回即将移除的弹窗
        closing = true;
        hideContentTimeline = null;
        hideScrimTimeline = null;
        onClosedCallback = null;
        clearPopupVisuals();
        releaseModal();
    }

    /**
     * 开启模态拦截：鼠标由 centerOutBox 拦截，键盘由场景事件过滤器拦住下层输入，
     * 场景焦点监听约束焦点不离开弹窗，并把焦点暂存到弹窗容器，避免原焦点控件继续响应按键。
     */
    private void activateModal() {
        Scene scene = centerOutBox.getScene();
        if (scene == null) {
            return;
        }
        if (!modalActive || modalScene != scene) {
            detachFocusListener();
            detachKeyFilter();
            modalScene = scene;
            previousFocusOwner = scene.getFocusOwner();
            lastPopupFocusOwner = null;
            modalActive = true;
            modalKeyFilter = this::handleModalKeyEvent;
            scene.addEventFilter(KeyEvent.KEY_PRESSED, modalKeyFilter);
            scene.addEventFilter(KeyEvent.KEY_RELEASED, modalKeyFilter);
            scene.addEventFilter(KeyEvent.KEY_TYPED, modalKeyFilter);
            modalFocusListener = (observable, oldFocus, newFocus) -> keepFocusInPopup(newFocus);
            scene.focusOwnerProperty().addListener(modalFocusListener);
        }
        // 仅模态期间允许容器接收焦点，关闭后由 releaseModal 恢复为不可遍历
        centerOutBox.setFocusTraversable(true);
        centerOutBox.requestFocus();
    }

    /**
     * 模态键盘过滤：退场或已登记关闭请求时全部消费；ESC 关闭弹窗；Tab 在弹窗内循环；
     * 焦点不在弹窗内时吞掉按键，阻止下层控件收到键盘输入，弹窗内控件正常放行。
     */
    private void handleModalKeyEvent(KeyEvent event) {
        if (!modalActive) {
            return;
        }
        if (closing || pendingClose) {
            event.consume();
            return;
        }
        // ESC 统一走带退场动画的关闭流程，与关闭按钮/点击外部保持一致
        if (event.getEventType() == KeyEvent.KEY_PRESSED && event.getCode() == KeyCode.ESCAPE) {
            event.consume();
            logger.info("Closing popup by ESC key");
            closePopup();
            return;
        }
        if (event.getEventType() == KeyEvent.KEY_PRESSED
                && event.getCode() == KeyCode.TAB
                && !event.isControlDown() && !event.isAltDown() && !event.isMetaDown()) {
            event.consume();
            moveFocusInPopup(event.isShiftDown());
            return;
        }
        Node focusOwner = modalScene != null ? modalScene.getFocusOwner() : null;
        if (isInsidePopupContent(focusOwner)) {
            return;
        }
        event.consume();
    }

    /**
     * 模态期间保持焦点位于弹窗内：方向键等 JavaFX 默认焦点遍历或程序化聚焦
     * 把焦点移到下层控件时，将焦点拉回弹窗内最后聚焦的节点或弹窗容器。
     *
     * @param newFocus 场景新的焦点持有者，可为 null
     */
    private void keepFocusInPopup(Node newFocus) {
        if (!modalActive || closing || newFocus == null) {
            return;
        }
        if (newFocus == centerOutBox) {
            return;
        }
        if (isInsidePopupContent(newFocus)) {
            lastPopupFocusOwner = newFocus;
            return;
        }
        // 弹窗内容尚未挂载或正在被清理时不接管焦点，避免误操作已移除的节点
        if (currentPopupRoot == null || centerShowingArea.getChildren().isEmpty()) {
            return;
        }
        if (restoringFocus) {
            return;
        }
        Node restoreTarget = lastPopupFocusOwner;
        if (restoreTarget == null
                || restoreTarget.getScene() != modalScene
                || !restoreTarget.isVisible()
                || restoreTarget.isDisabled()
                || !isInsidePopupContent(restoreTarget)) {
            restoreTarget = centerOutBox;
        }
        restoringFocus = true;
        try {
            restoreTarget.requestFocus();
        } finally {
            restoringFocus = false;
        }
    }

    /** Tab / Shift+Tab 只在弹窗内部的可聚焦控件之间循环 */
    private void moveFocusInPopup(boolean backward) {
        Parent root = currentPopupRoot;
        if (root == null) {
            centerOutBox.requestFocus();
            return;
        }
        List<Node> candidates = new ArrayList<>();
        collectFocusableNodes(root, candidates);
        if (candidates.isEmpty()) {
            centerOutBox.requestFocus();
            return;
        }
        Node focusOwner = modalScene != null ? modalScene.getFocusOwner() : null;
        int index = candidates.indexOf(focusOwner);
        int next = index >= 0
            ? (index + (backward ? -1 : 1) + candidates.size()) % candidates.size()
            : (backward ? candidates.size() - 1 : 0);
        candidates.get(next).requestFocus();
    }

    /** 按场景树顺序收集可见、可用且可聚焦的节点 */
    private void collectFocusableNodes(Node node, List<Node> result) {
        if (!node.isVisible()) {
            return;
        }
        if (node.isFocusTraversable() && !node.isDisabled()) {
            result.add(node);
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                collectFocusableNodes(child, result);
            }
        }
    }

    /** 判断节点是否位于当前弹窗内容区（兼容点击 centerShowingArea 空白处） */
    private boolean isInsidePopupContent(Node node) {
        if (node == null) {
            return false;
        }
        for (Node current = node; current != null; current = current.getParent()) {
            if (current == currentPopupRoot || current == centerShowingArea) {
                return true;
            }
        }
        return false;
    }

    /** 移除挂在场景上的键盘过滤器 */
    private void detachKeyFilter() {
        if (modalScene != null && modalKeyFilter != null) {
            modalScene.removeEventFilter(KeyEvent.KEY_PRESSED, modalKeyFilter);
            modalScene.removeEventFilter(KeyEvent.KEY_RELEASED, modalKeyFilter);
            modalScene.removeEventFilter(KeyEvent.KEY_TYPED, modalKeyFilter);
        }
        modalKeyFilter = null;
    }

    /** 移除挂在场景上的焦点监听器 */
    private void detachFocusListener() {
        if (modalScene != null && modalFocusListener != null) {
            modalScene.focusOwnerProperty().removeListener(modalFocusListener);
        }
        modalFocusListener = null;
    }

    /** 释放模态拦截、恢复下层鼠标响应与快捷键标记，并把焦点还给打开前的控件 */
    private void releaseModal() {
        closing = false;
        showing = false;
        pendingClose = false;
        detachKeyFilter();
        detachFocusListener();
        modalScene = null;
        modalActive = false;
        currentPopupRoot = null;
        currentCloseButton = null;
        lastPopupFocusOwner = null;
        restoringFocus = false;
        Idf.isPreviewWindowShowing = false;
        centerOutBox.setOnMouseClicked(null);
        centerOutBox.setMouseTransparent(true);
        // 恢复为不可遍历，避免弹窗关闭后主界面 Tab 顺序多出不可见停靠点
        centerOutBox.setFocusTraversable(false);
        centerShowingArea.setMouseTransparent(false);
        Node focusTarget = previousFocusOwner;
        previousFocusOwner = null;
        if (focusTarget != null && focusTarget.getScene() != null
                && focusTarget.isVisible() && !focusTarget.isDisabled()) {
            focusTarget.requestFocus();
        }
    }

    /**
     * 停止所有正在播放的弹窗动画，避免快速重复开关时旧动画回写状态。
     */
    private void stopActiveAnimations() {
        stopAnimation(showScrimTimeline);
        stopAnimation(showContentTimeline);
        stopAnimation(showLoadTransition);
        stopAnimation(hideContentTimeline);
        stopAnimation(hideScrimTimeline);
        showScrimTimeline = null;
        showContentTimeline = null;
        showLoadTransition = null;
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
