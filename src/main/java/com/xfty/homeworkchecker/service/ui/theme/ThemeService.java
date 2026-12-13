package com.xfty.homeworkchecker.service.ui.theme;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.service.ui.settings.PersonalizationService;
import javafx.scene.Scene;

import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ThemeService — 主题（配色方案）装配与取色入口。
 * <p>
 * 职责：
 * <ul>
 *   <li>{@link #apply(Scene)}：按已保存的配色方案给 Scene 挂上令牌表与语义样式表，
 *       界面上的颜色因此全部来自 {@code theme/<主题>/tokens.css}。</li>
 *   <li>{@link #palette()}：给需要在 Java 侧直接取色的场景提供调色板
 *       （颜色动画、生成图片、拼接 HTML）。</li>
 * </ul>
 * 主题资源约定：{@code theme/<代码>/tokens.css} 定义 -c-* 令牌，
 * {@code theme/controls/app.css} 使用令牌实现语义类。
 * </p>
 */
public final class ThemeService {

    /** 主题资源根目录（classpath） */
    private static final String THEME_ROOT = "/com/xfty/homeworkchecker/theme/";
    /** 所有主题共用的语义样式表 */
    private static final String COMMON_STYLESHEET = THEME_ROOT + "controls/app.css";

    /** 主题代码 → 调色板缓存，避免每次取色都解析文件 */
    private static final Map<String, ThemePalette> PALETTES = new ConcurrentHashMap<>();

    private ThemeService() {
    }

    /**
     * 读取当前配色方案代码。
     *
     * @return 主题代码，见 {@link Idf#THEME_CLASSIC}、{@link Idf#THEME_CREAM}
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
     * 按当前主题装饰 Scene：挂上令牌表与通用语义样式表。
     *
     * @param scene 目标场景
     */
    public static void apply(Scene scene) {
        if (scene == null) {
            return;
        }
        String tokens = THEME_ROOT + currentThemeCode() + "/tokens.css";
        addStylesheet(scene, tokens);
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
            return;
        }
        String external = url.toExternalForm();
        if (!scene.getStylesheets().contains(external)) {
            scene.getStylesheets().add(external);
        }
    }

    /**
     * 归一化主题代码：仅接受已知方案，其余回落到经典。
     *
     * @param themeCode 原始代码
     * @return 有效主题代码
     */
    private static String normalize(String themeCode) {
        return Idf.THEME_CREAM.equals(themeCode) ? Idf.THEME_CREAM : Idf.THEME_CLASSIC;
    }
}
