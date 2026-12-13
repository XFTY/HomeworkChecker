package com.xfty.homeworkchecker.controller.settings;

import com.xfty.homeworkchecker.service.ui.theme.ThemePalette;
import com.xfty.homeworkchecker.service.ui.theme.ThemeService;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.animation.Transition;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.AnchorPane;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 设置窗口左侧导航的选中/悬停效果。
 * <p>
 * 背景色来自当前主题令牌（{@link ThemeService#palette()}），不在此处写死色值；
 * 颜色过渡仍由 Timeline 完成，因此需要 Java 侧直接取色。
 * </p>
 */
public class IndexNavigationHelper {

    private static final Logger logger = LoggerFactory.getLogger(IndexNavigationHelper.class);

    /** 常态底色（-c-bg） */
    private final String defaultBackground;
    /** 选中底色（-c-selected） */
    private final String highlightBackground;
    /** 悬停底色（-c-surface） */
    private final String hoverBackground;
    /** 按下底色（-c-hover） */
    private final String pressedBackground;

    private final ScrollPane rightShowingArea;
    private AnchorPane currentSelectedButton;

    public IndexNavigationHelper(ScrollPane rightShowingArea) {
        this.rightShowingArea = rightShowingArea;

        ThemePalette palette = ThemeService.palette();
        this.defaultBackground = palette.hex("bg");
        this.highlightBackground = palette.hex("selected");
        this.hoverBackground = palette.hex("surface");
        this.pressedBackground = palette.hex("hover");
    }

    public void applyFadeAnimation(Parent newContent) {
        logger.debug("Starting fade animation for new content");

        Node currentContent = rightShowingArea.getContent();
        Interpolator easeInOutInterpolator = Interpolator.SPLINE(0.42, 0, 0.58, 1.0);

        if (currentContent != null) {
            logger.debug("Fading out current content");
            Timeline fadeOutTimeline = new Timeline();
            KeyValue fadeOutOpacity = new KeyValue(currentContent.opacityProperty(), 0, easeInOutInterpolator);
            KeyFrame fadeOutFrame = new KeyFrame(Duration.millis(150), fadeOutOpacity);
            fadeOutTimeline.getKeyFrames().add(fadeOutFrame);

            fadeOutTimeline.setOnFinished(event -> {
                logger.debug("Fade out completed, setting new content");
                rightShowingArea.setContent(newContent);
                newContent.setOpacity(0);

                Timeline fadeInTimeline = new Timeline();
                KeyValue fadeInOpacity = new KeyValue(newContent.opacityProperty(), 1, easeInOutInterpolator);
                KeyFrame fadeInFrame = new KeyFrame(Duration.millis(200), fadeInOpacity);
                fadeInTimeline.getKeyFrames().add(fadeInFrame);
                fadeInTimeline.play();
                logger.debug("Started fade in animation for new content");
            });
            fadeOutTimeline.play();
        } else {
            logger.debug("No current content, setting new content and starting fade in");
            rightShowingArea.setContent(newContent);
            newContent.setOpacity(0);

            Timeline fadeInTimeline = new Timeline();
            KeyValue fadeInOpacity = new KeyValue(newContent.opacityProperty(), 1, easeInOutInterpolator);
            KeyFrame fadeInFrame = new KeyFrame(Duration.millis(200), fadeInOpacity);
            fadeInTimeline.getKeyFrames().add(fadeInFrame);
            fadeInTimeline.play();
            logger.debug("Started fade in animation for new content");
        }
        logger.debug("Fade animation process initiated");
    }

    public void highlightButton(AnchorPane selectedButton) {
        logger.debug("Highlighting button: {}", selectedButton);

        if (currentSelectedButton != null) {
            animateBackgroundColor(currentSelectedButton, defaultBackground, null);
        }

        if (selectedButton != null) {
            animateBackgroundColor(selectedButton, highlightBackground, null);
            currentSelectedButton = selectedButton;
        }
        logger.debug("Button highlighted successfully");
    }

    public void setupButtonHoverEffect(AnchorPane button) {
        final Timeline[] currentAnimation = {null};

        button.setOnMouseEntered(event -> {
            if (button != currentSelectedButton) {
                animateBackgroundColor(button, hoverBackground, currentAnimation);
            }
        });

        button.setOnMouseExited(event -> {
            if (button != currentSelectedButton) {
                animateBackgroundColor(button, defaultBackground, currentAnimation);
            }
        });

        button.setOnMousePressed(event -> {
            animateBackgroundColor(button, pressedBackground, currentAnimation);
        });

        button.setOnMouseReleased(event -> {
            if (button == currentSelectedButton) {
                animateBackgroundColor(button, highlightBackground, currentAnimation);
            } else {
                animateBackgroundColor(button, defaultBackground, currentAnimation);
            }
        });
    }

    public void animateBackgroundColor(AnchorPane button, String targetColorHex, Timeline[] currentAnimation) {
        if (currentAnimation != null && currentAnimation[0] != null) {
            currentAnimation[0].stop();
        }

        Color targetColor = Color.web(targetColorHex);
        Color startColor;
        try {
            String currentStyle = button.getStyle();
            if (currentStyle != null && currentStyle.contains("-fx-background-color:")) {
                int start = currentStyle.indexOf("#");
                if (start != -1) {
                    int end = Math.min(start + 7, currentStyle.length());
                    String hexColor = currentStyle.substring(start, end);
                    startColor = Color.web(hexColor);
                } else {
                    startColor = Color.web(defaultBackground);
                }
            } else {
                startColor = Color.web(defaultBackground);
            }
        } catch (Exception e) {
            startColor = Color.web(defaultBackground);
        }

        final Color finalStartColor = startColor;
        Transition colorTransition = new Transition() {
            {
                setCycleDuration(Duration.millis(150));
                setInterpolator(Interpolator.EASE_BOTH);
            }

            @Override
            protected void interpolate(double frac) {
                double red = finalStartColor.getRed() + (targetColor.getRed() - finalStartColor.getRed()) * frac;
                double green = finalStartColor.getGreen() + (targetColor.getGreen() - finalStartColor.getGreen()) * frac;
                double blue = finalStartColor.getBlue() + (targetColor.getBlue() - finalStartColor.getBlue()) * frac;

                Color currentColor = Color.color(red, green, blue);
                String hexColor = toHexColor(currentColor);
                button.setStyle("-fx-background-color: " + hexColor + "; -fx-background-radius: 10;");
            }
        };
        colorTransition.play();

        if (currentAnimation != null) {
            currentAnimation[0] = new Timeline(new KeyFrame(Duration.millis(150)));
        }
    }

    private static String toHexColor(Color color) {
        int r = (int) Math.round(color.getRed() * 255);
        int g = (int) Math.round(color.getGreen() * 255);
        int b = (int) Math.round(color.getBlue() * 255);
        return String.format("#%02x%02x%02x", r, g, b);
    }
}
