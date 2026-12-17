package com.xfty.homeworkchecker.service.ui.theme;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.service.ui.settings.PersonalizationService;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Window;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * ThemeService — 主题（配色方案）装配、切换与取色入口。
 * <p>
 * 职责：
 * <ul>
 *   <li>{@link #apply(Scene)}：按当前配色方案给 Scene 挂上令牌表与语义样式表，并同步图标。</li>
 *   <li>{@link #applyTheme(String)}：切换配色方案——写配置、刷新所有已开窗口、通知订阅者，
 *       因此点击配色卡片会立刻生效，无需重启。</li>
 *   <li>{@link #palette()}：给需要在 Java 侧直接取色的场景提供调色板。</li>
 *   <li>{@link #loadIcon(String)} / {@link #iconResource(String)}：按主题选择
 *       {@code icon/darkness} 或 {@code icon/light} 下的同名图标。</li>
 * </ul>
 * 主题资源约定：{@code theme/<代码>/tokens.css} 定义 -c-* 令牌，
 * {@code theme/controls/app.css} 使用令牌实现语义类。
 * </p>
 */
public final class ThemeService {

    private static final Logger logger = LoggerFactory.getLogger(ThemeService.class);

    /** 主题资源根目录（classpath） */
    private static final String THEME_ROOT = "/com/xfty/homeworkchecker/theme/";
    /** 所有主题共用的语义样式表 */
    private static final String COMMON_STYLESHEET = THEME_ROOT + "controls/app.css";
    /** 图标资源根目录（classpath） */
    private static final String ICON_ROOT = "/com/xfty/homeworkchecker/icon/";

    /** 主题代码 → 调色板缓存，避免每次取色都解析文件 */
    private static final Map<String, ThemePalette> PALETTES = new ConcurrentHashMap<>();

    /** 主题切换订阅者；用弱引用避免已关闭窗口的控制器无法回收 */
    private static final List<WeakReference<Runnable>> LISTENERS = new CopyOnWriteArrayList<>();

    private ThemeService() {
    }

    /**
     * 读取当前配色方案代码。
     *
     * @return 主题代码，取值范围见 {@link Idf#THEME_CODES}
     */
    public static String currentThemeCode() {
        return new PersonalizationService().getThemeCode();
    }

    /**
     * 当前主题的调色板。
     *
     * @return 调色板
     */
    public static ThemePalette palette() {
        return palette(currentThemeCode());
    }

    /**
     * 指定主题的调色板。
     *
     * @param themeCode 主题代码，未知代码回落到经典
     * @return 调色板
     */
    public static ThemePalette palette(String themeCode) {
        String code = normalize(themeCode);
        return PALETTES.computeIfAbsent(code,
            key -> ThemePalette.parse(key, THEME_ROOT + key + "/tokens.css"));
    }

    /**
     * 切换配色方案：写入 config.json，刷新所有已打开窗口的令牌与图标，再通知订阅者重绘
     * Java 侧绘制的颜色（导航高亮、配色卡外圈等）。
     *
     * @param themeCode 目标主题代码
     */
    public static void applyTheme(String themeCode) {
        String code = normalize(themeCode);
        new PersonalizationService().saveThemeCode(code);
        refreshAllWindows();
        notifyListeners();
        logger.info("Theme applied: {}", code);
    }

    /**
     * 按当前主题重新装配所有已打开窗口。
     */
    public static void refreshAllWindows() {
        String code = currentThemeCode();
        for (Window window : Window.getWindows()) {
            Scene scene = window.getScene();
            if (scene == null) {
                continue;
            }
            applyTokens(scene, code);
            ThemeIcons.apply(scene.getRoot(), code);
            Parent root = scene.getRoot();
            if (root != null) {
                // 样式表替换后强制重算，保证同一帧内看到新配色
                root.applyCss();
                root.layout();
            }
        }
    }

    /**
     * 订阅主题切换。回调在本类线程（JavaFX 线程）内执行。
     *
     * @param listener 主题变化后的重绘逻辑
     */
    public static void addThemeChangeListener(Runnable listener) {
        if (listener != null) {
            LISTENERS.add(new WeakReference<>(listener));
        }
    }

    /**
     * 通知订阅者主题已切换，顺带清理已被回收的弱引用。
     */
    private static void notifyListeners() {
        // CopyOnWriteArrayList 的迭代器不支持 remove，先整体清理已回收的弱引用
        LISTENERS.removeIf(reference -> reference.get() == null);
        for (WeakReference<Runnable> reference : LISTENERS) {
            Runnable listener = reference.get();
            if (listener == null) {
                continue;
            }
            try {
                listener.run();
            } catch (Exception e) {
                logger.error("Theme change listener failed", e);
            }
        }
    }

    /**
     * 按当前主题装饰 Scene：挂上令牌表与通用语义样式表，并同步图标。
     *
     * @param scene 目标场景
     */
    public static void apply(Scene scene) {
        if (scene == null) {
            return;
        }
        String code = currentThemeCode();
        applyTokens(scene, code);
        // 首次遍历时容器（ScrollPane 等）的 skin 尚未构建，子节点还取不到；
        // 再排一次到下一帧，保证窗口显示后所有图标都已换成对应主题的那一套。
        ThemeIcons.apply(scene.getRoot(), code);
        Platform.runLater(() -> {
            Parent root = scene.getRoot();
            if (root != null) {
                ThemeIcons.apply(root, code);
            }
        });
    }

    /**
     * 装配令牌与语义样式表：先摘掉其它主题的令牌，再挂当前主题的。
     *
     * @param scene 目标场景
     * @param code  主题代码
     */
    private static void applyTokens(Scene scene, String code) {
        List<String> stale = new ArrayList<>();
        for (String stylesheet : scene.getStylesheets()) {
            if (stylesheet.contains("/theme/") && stylesheet.endsWith("/tokens.css")) {
                stale.add(stylesheet);
            }
        }
        scene.getStylesheets().removeAll(stale);

        addStylesheet(scene, THEME_ROOT + code + "/tokens.css");
        addStylesheet(scene, COMMON_STYLESHEET);
    }

    /**
     * 把 classpath 资源加入场景样式表，重复调用不会重复挂载。
     *
     * @param scene    目标场景
     * @param resource classpath 绝对路径
     */
    private static void addStylesheet(Scene scene, String resource) {
        URL url = ThemeService.class.getResource(resource);
        if (url == null) {
            logger.error("Stylesheet not found: {}", resource);
            return;
        }
        String external = url.toExternalForm();
        if (!scene.getStylesheets().contains(external)) {
            scene.getStylesheets().add(external);
        }
    }

    /**
     * 当前主题对应的图标目录名。
     *
     * @return 图标目录名，见 {@link #iconDirectory(String)}
     */
    public static String iconDirectory() {
        return iconDirectory(currentThemeCode());
    }

    /**
     * 指定主题对应的图标目录名。
     * <p>
     * 图标按底色深浅分两套：深色系（经典、暮色）用 {@code darkness} 的白色线性图标，
     * 浅色系（米白色、粉色系、薄荷绿、薰衣草）用 {@code light} 的深色线性图标。
     * </p>
     *
     * @param themeCode 主题代码
     * @return darkness（深色主题）或 light（浅色主题）
     */
    public static String iconDirectory(String themeCode) {
        String code = normalize(themeCode);
        // 深色主题清单：新增深色主题时在此追加
        boolean darkTheme = Idf.THEME_CLASSIC.equals(code) || Idf.THEME_DUSK.equals(code);
        return darkTheme ? "darkness" : "light";
    }

    /**
     * 按主题解析图标资源路径。
     *
     * @param relativePath 相对于图标主题目录的路径，如 {@code card/警告.png}
     * @return classpath 绝对路径
     */
    public static String iconResource(String relativePath) {
        return ICON_ROOT + iconDirectory() + "/" + relativePath;
    }

    /**
     * 按当前主题加载图标。
     *
     * @param relativePath 相对于图标主题目录的路径，如 {@code card/警告.png}
     * @return 图标；资源缺失时返回 null（调用方按需降级）
     */
    public static Image loadIcon(String relativePath) {
        String resource = iconResource(relativePath);
        try (InputStream in = ThemeService.class.getResourceAsStream(resource)) {
            if (in == null) {
                logger.error("Icon not found: {}", resource);
                return null;
            }
            return new Image(in);
        } catch (Exception e) {
            logger.error("Error loading icon: {}", resource, e);
            return null;
        }
    }

    /**
     * 归一化主题代码：仅接受 {@link Idf#THEME_CODES} 中登记的方案，其余回落到经典。
     *
     * @param themeCode 原始代码
     * @return 有效主题代码
     */
    private static String normalize(String themeCode) {
        if (themeCode != null && Idf.THEME_CODES.contains(themeCode)) {
            return themeCode;
        }
        return Idf.THEME_CLASSIC;
    }
}
