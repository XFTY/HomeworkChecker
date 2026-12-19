package com.xfty.homeworkchecker.service.ui.motion;

import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 窗口圆角动画：最大化时四角 20px → 0，还原时 0 → 20px。
 */
public final class WindowCornerAnimator {

    /** .window-root / .window-titlebar 的默认圆角 */
    private static final double CORNER_RADIUS = 20;
    /** 圆角渐变时长 */
    private static final Duration DURATION = Duration.millis(240);
    private static final String RADIUS_KEY = "windowCornerRadius";
    private static final String TIMELINE_KEY = "windowCornerTimeline";

    private WindowCornerAnimator() {
    }

    /** 绑定独立窗口：随 Stage 最大化状态渐变圆角。 */
    public static void bindStage(Stage stage) {
        if (stage == null || stage.getScene() == null) {
            return;
        }
        Parent root = stage.getScene().getRoot();
        if (root == null) {
            return;
        }
        applyRadius(root, stage.isMaximized() ? 0 : CORNER_RADIUS);
        stage.maximizedProperty().addListener((obs, old, max) -> animate(root, max ? 0 : CORNER_RADIUS));
    }

    /** 面板内自定义最大化/还原时调用。 */
    public static void animateMaximized(Parent root, boolean maximized) {
        if (root != null) {
            animate(root, maximized ? 0 : CORNER_RADIUS);
        }
    }

    /** 以当前圆角为起点，向目标半径渐变。 */
    private static void animate(Parent root, double target) {
        if (root.getProperties().get(TIMELINE_KEY) instanceof Timeline old) {
            old.stop();
        }
        double from = root.getProperties().get(RADIUS_KEY) instanceof Double value ? value : CORNER_RADIUS;
        if (Math.abs(from - target) < 0.01) {
            applyRadius(root, target);
            return;
        }
        DoubleProperty radius = new SimpleDoubleProperty(from);
        radius.addListener((obs, old, value) -> applyRadius(root, value.doubleValue()));
        Timeline timeline = new Timeline(
            new KeyFrame(DURATION, new KeyValue(radius, target, MotionEasing.EASE_OUT_CUBIC)));
        timeline.setOnFinished(e -> applyRadius(root, target));
        root.getProperties().put(TIMELINE_KEY, timeline);
        timeline.play();
    }

    /** 把半径写入根节点与所有标题栏的内联样式。 */
    private static void applyRadius(Parent root, double radius) {
        root.getProperties().put(RADIUS_KEY, radius);
        String value = String.format(Locale.ROOT, "%.2f", radius);
        if (root.getStyleClass().contains("window-root")) {
            root.setStyle("-fx-background-radius: " + value + ";");
        }
        List<Node> titlebars = new ArrayList<>();
        collectTitlebars(root, titlebars);
        for (Node node : titlebars) {
            node.setStyle("-fx-background-radius: " + value + " " + value + " 0 0;");
        }
    }

    /** 递归查找标题栏节点（不依赖 CSS 皮肤是否已构建）。 */
    private static void collectTitlebars(Parent parent, List<Node> out) {
        for (Node child : parent.getChildrenUnmodifiable()) {
            if (child.getStyleClass().contains("window-titlebar")) {
                out.add(child);
            }
            if (child instanceof Parent sub) {
                collectTitlebars(sub, out);
            }
        }
    }
}
