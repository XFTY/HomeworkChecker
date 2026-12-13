package com.xfty.homeworkchecker.service.ui.theme;

import javafx.scene.paint.Color;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ThemePalette — 单个主题的调色板。
 * <p>
 * 颜色唯一来源是 {@code theme/<主题>/tokens.css} 中的 {@code -c-*} 令牌；本类在加载时解析该文件，
 * 供需要在 Java 侧直接取色的场景使用（颜色动画、生成图片、拼接 HTML 等）。
 * 这样 CSS 与 Java 不会各存一份色值。
 * </p>
 */
public final class ThemePalette {

    private static final Logger logger = LoggerFactory.getLogger(ThemePalette.class);

    /** 令牌定义行：-c-name: value; */
    private static final Pattern TOKEN_PATTERN = Pattern.compile("(-c-[a-z0-9-]+)\\s*:\\s*([^;]+);");

    private final String themeCode;
    /** 令牌名（不含 -c- 前缀）→ 颜色 */
    private final Map<String, Color> colors;

    ThemePalette(String themeCode, Map<String, Color> colors) {
        this.themeCode = themeCode;
        this.colors = colors;
    }

    /**
     * 应用的主题代码。
     *
     * @return 如 classic、cream
     */
    public String themeCode() {
        return themeCode;
    }

    /**
     * 按令牌名取颜色。
     *
     * @param token 令牌名，省略 -c- 前缀，如 bg、surface、accent
     * @return 颜色；令牌缺失或解析失败时返回不透明黑，便于在界面上立即发现问题
     */
    public Color color(String token) {
        Color color = colors.get(token);
        if (color == null) {
            logger.warn("Theme token missing: -c-{} in theme {}", token, themeCode);
            return Color.BLACK;
        }
        return color;
    }

    /**
     * 取颜色的 #rrggbb 字符串，供拼接内联样式或 HTML 使用。
     *
     * @param token 令牌名
     * @return 形如 #1e1e1e 的字符串
     */
    public String hex(String token) {
        return toHex(color(token));
    }

    /**
     * 颜色转 #rrggbb。
     *
     * @param color 颜色
     * @return 十六进制字符串
     */
    public static String toHex(Color color) {
        return String.format("#%02x%02x%02x",
            Math.round(color.getRed() * 255),
            Math.round(color.getGreen() * 255),
            Math.round(color.getBlue() * 255));
    }

    /**
     * 解析 tokens.css 生成调色板。
     *
     * @param themeCode   主题代码
     * @param cssResource 令牌文件路径（classpath 绝对路径）
     * @return 调色板；文件缺失时返回空调色板
     */
    static ThemePalette parse(String themeCode, String cssResource) {
        Map<String, Color> map = new HashMap<>();
        try (InputStream in = ThemePalette.class.getResourceAsStream(cssResource)) {
            if (in == null) {
                logger.error("Theme tokens not found: {}", cssResource);
                return new ThemePalette(themeCode, map);
            }
            String css = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            // 去掉块注释，避免注释里的示例值被误当作令牌
            css = css.replaceAll("(?s)/\\*.*?\\*/", "");
            Matcher matcher = TOKEN_PATTERN.matcher(css);
            while (matcher.find()) {
                String name = matcher.group(1).substring("-c-".length());
                try {
                    map.put(name, Color.web(matcher.group(2).trim()));
                } catch (IllegalArgumentException e) {
                    logger.warn("Invalid theme color for -c-{}: {}", name, matcher.group(2).trim());
                }
            }
            logger.debug("Loaded {} theme tokens from {}", map.size(), cssResource);
        } catch (Exception e) {
            logger.error("Error reading theme tokens: {}", cssResource, e);
        }
        return new ThemePalette(themeCode, map);
    }
}
