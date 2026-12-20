package com.xfty.homeworkchecker.service.ui.theme;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Labeled;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

/**
 * ThemeIcons — 让场景里的图标跟随配色方案。
 * <p>
 * 图标目录约定：{@code icon/darkness/**}（深色主题，白色线性图标）与
 * {@code icon/light/**}（浅色主题，深色线性图标），两者文件名与子目录一一对应。
 * 本类遍历场景树，把图标换成当前主题对应的那一套：
 * <ul>
 *   <li>Java 侧创建的图标通过 {@link #setIcon(ImageView, String)} 记录逻辑路径，
 *       切换主题时按逻辑路径重新加载；</li>
 *   <li>FXML 里 {@code <Image url="..."/>} 创建的图标带有 URL，直接替换路径中的
 *       {@code icon/darkness} 与 {@code icon/light} 目录。</li>
 * </ul>
 * </p>
 */
public final class ThemeIcons {

    /** ImageView 上记录图标逻辑路径（相对图标主题目录）的属性键 */
    public static final String ICON_PATH_KEY = "themeIconPath";

    /** 经典主题目录名 */
    private static final String DIR_DARKNESS = "darkness";
    /** 浅色主题目录名 */
    private static final String DIR_LIGHT = "light";

    private ThemeIcons() {
    }

    /**
     * 给 ImageView 设置当前主题的图标，并记录逻辑路径以便切换主题时刷新。
     *
     * @param view        目标 ImageView
     * @param relativePath 相对于图标主题目录的路径，如 {@code card/警告.png}
     */
    public static void setIcon(ImageView view, String relativePath) {
        view.getProperties().put(ICON_PATH_KEY, relativePath);
        Image image = ThemeService.loadIcon(relativePath);
        if (image != null) {
            view.setImage(image);
        }
    }

    /**
     * 按当前主题给动态加载的子树换图标。
     * <p>
     * 设置弹窗、设置子页、向导步骤等都是在运行中才解析的，解析时图标一定是
     * FXML 里写的那一套（darkness），因此每次动态挂载后都要调用本方法。
     * </p>
     *
     * @param root 新挂载的子树根节点
     */
    public static void applyToCurrentTheme(Parent root) {
        if (root == null) {
            return;
        }
        String code = ThemeService.currentThemeCode();
        String dir = ThemeService.iconDirectory(code);
        // FXML 里的图标默认就是 darkness，深色主题无需强制 CSS 与遍历，省去一次无谓的开销
        if (DIR_DARKNESS.equals(dir)) {
            return;
        }
        // 先跑一次 CSS，让 ScrollPane 等容器把 skin 建出来，否则遍历不到内部图标
        root.applyCss();
        apply(root, code);
        // 部分容器要等下一帧才完成布局，再补一次
        Platform.runLater(() -> apply(root, code));
    }

    /**
     * 把整棵场景树上的图标切换到指定主题。
     *
     * @param root      场景根节点
     * @param themeCode 主题代码
     */
    public static void apply(Parent root, String themeCode) {
        if (root == null) {
            return;
        }
        // 目录映射集中在 ThemeService.iconDirectory：深色主题走 darkness，浅色主题走 light
        applyNode(root, ThemeService.iconDirectory(themeCode));
    }

    /**
     * 递归处理单个节点：自身图标、graphic 图标与子节点。
     *
     * @param node 节点
     * @param dir  目标主题图标目录名
     */
    private static void applyNode(Node node, String dir) {
        if (node instanceof ImageView view) {
            applyImageView(view, dir);
        }
        // Button/ToggleButton 等把图标挂在 graphic 上，不在 children 里
        if (node instanceof Labeled labeled && labeled.getGraphic() != null) {
            applyNode(labeled.getGraphic(), dir);
        }
        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                applyNode(child, dir);
            }
        }
    }

    /**
     * 替换单个 ImageView 的图标：优先按记录的逻辑路径重新加载，其次改写 URL 中的主题目录。
     *
     * @param view 目标 ImageView
     * @param dir  目标主题图标目录名
     */
    private static void applyImageView(ImageView view, String dir) {
        Object relativePath = view.getProperties().get(ICON_PATH_KEY);
        if (relativePath instanceof String path) {
            // 目录一致时直接返回，避免重复读取图标文件创建 Image 对象
            if (matchesDirectory(view.getImage(), dir)) {
                return;
            }
            Image expected = ThemeService.loadIcon(path);
            if (expected != null) {
                view.setImage(expected);
            }
            return;
        }

        Image image = view.getImage();
        if (image == null) {
            return;
        }
        String url = image.getUrl();
        if (url == null || (!url.contains("/icon/" + DIR_DARKNESS + "/") && !url.contains("/icon/" + DIR_LIGHT + "/"))) {
            return;
        }
        String target = url.replace("/icon/" + DIR_DARKNESS + "/", "/icon/" + dir + "/")
            .replace("/icon/" + DIR_LIGHT + "/", "/icon/" + dir + "/");
        if (!target.equals(url)) {
            view.setImage(new Image(target));
        }
    }

    /**
     * 判断当前图片是否已来自指定主题目录。
     *
     * @param image 当前图片，可能为 null
     * @param dir   主题图标目录名
     * @return true 表示无需替换
     */
    private static boolean matchesDirectory(Image image, String dir) {
        if (image == null) {
            return false;
        }
        String url = image.getUrl();
        // 由 InputStream 加载的图片没有 URL，无法判断，按需重新加载
        return url != null && url.contains("/icon/" + dir + "/");
    }
}
