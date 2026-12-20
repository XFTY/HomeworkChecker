package com.xfty.homeworkchecker.service.ui.mainPage.toolbar;
import com.xfty.homeworkchecker.service.ui.mainPage.popup.PopupService;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.service.HomeworkDatabase;
import com.xfty.homeworkchecker.service.ui.richtext.RichTextEditor;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.ResourceBundle;

public class SettingsService {

    private static final Logger logger = LoggerFactory.getLogger(SettingsService.class);

    private final PopupService popupService;
    private final HomeworkDatabase homeworkDatabase;
    private final RichTextEditor editMain;
    private final Runnable clearTodayHomeworkCallback;
    private Runnable onFontChanged;

    public SettingsService(PopupService popupService,
                          HomeworkDatabase homeworkDatabase,
                          RichTextEditor editMain,
                          Runnable clearTodayHomeworkCallback) {
        this.popupService = popupService;
        this.homeworkDatabase = homeworkDatabase;
        this.editMain = editMain;
        this.clearTodayHomeworkCallback = clearTodayHomeworkCallback;
    }

    public void setOnFontChanged(Runnable onFontChanged) {
        this.onFontChanged = onFontChanged;
    }

    public void openSettingsDialog() {
        logger.info("Opening settings window");

        try {
            logger.debug("Loading settings FXML from: /com/xfty/homeworkchecker/fxml/settings/index.fxml");
            FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/xfty/homeworkchecker/fxml/settings/index.fxml")
            );

            if (Idf.userLanguage != null && Idf.userLanguage.getString("language") != null) {
                String languageCode = Idf.userLanguage.getString("language");
                String[] languageParts = languageCode.split("_");
                Locale locale = (languageParts.length == 2) ?
                    new Locale.Builder().setLanguage(languageParts[0]).setRegion(languageParts[1]).build() :
                    new Locale.Builder().setLanguage(languageParts[0]).build();
                loader.setResources(ResourceBundle.getBundle(
                    "com/xfty/homeworkchecker/i18n/language", locale
                ));
                logger.debug("Applied language bundle for locale: {}", locale);
            }

            // 先把遮罩铺出来，FXML 延迟到下一帧再解析，避免点击后界面卡一下才出现遮罩
            popupService.showPopup(
                () -> loadSettingsRoot(loader),
                "#windowCloseButton",
                this::setupSettingsPopup
            );
            logger.debug("Settings popup requested with deferred content loading");

        } catch (Exception e) {
            logger.error("Error opening settings window", e);
        }

        logger.debug("Settings button click handler completed");
    }

    /**
     * 解析设置界面的 FXML：把受检异常包装成非受检异常，交给 PopupService 统一处理。
     *
     * @param loader 已配置好资源包的 FXMLLoader
     * @return 设置界面根节点
     */
    private Parent loadSettingsRoot(FXMLLoader loader) {
        try {
            return loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /**
     * 设置弹窗内容挂载完成后的初始化：绑定清除按钮、关闭按钮以及关闭时的收尾逻辑。
     *
     * @param root              设置界面根节点
     * @param windowCloseButton 设置弹窗的关闭按钮，可能为 null
     */
    private void setupSettingsPopup(Parent root, Circle windowCloseButton) {
        logger.info("Settings FXML loaded successfully");
        logger.debug("Popup with close handler created");

        Platform.runLater(() -> {
            try {
                logger.debug("Looking up clear button");
                Button clearButton = (Button) root.lookup("#clearAllHomeworkContentButton");
                if (clearButton != null) {
                    logger.debug("Clear button found");
                    clearButton.setOnAction(buttonEvent -> {
                        logger.info("Clear button clicked");
                        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                        alert.setTitle(Idf.userLanguageBundle.getString("mainpage.confirmReset.title"));
                        alert.setHeaderText(Idf.userLanguageBundle.getString("mainpage.confirmReset.header"));
                        alert.setContentText(Idf.userLanguageBundle.getString("mainpage.confirmReset.content"));

                        alert.showAndWait().ifPresent(response -> {
                            if (response == javafx.scene.control.ButtonType.OK) {
                                logger.info("User confirmed clear operation");
                                clearTodayHomeworkCallback.run();
                                logger.info("Today's homework content has been cleared");
                            } else {
                                logger.debug("User cancelled clear operation");
                            }
                        });
                    });
                } else {
                    logger.debug("Clear button not found in settings window");
                }
            } catch (Exception e) {
                logger.error("Error setting up clear button listener", e);
            }
        });

        if (windowCloseButton == null) {
            logger.warn("Settings popup close button not found");
            return;
        }

        windowCloseButton.setOnMouseClicked(mouseEvent -> {
            logger.info("Settings window close button clicked");
            homeworkDatabase.updateConfig(Idf.userConfig);
            logger.info("User closed settings window");

            AnchorPane centerShowingArea = (AnchorPane) root.getScene().lookup("#centerShowingArea");
            HBox centerHighControl = (HBox) root.getScene().lookup("#centerHighControl");
            if (centerShowingArea != null) {
                centerShowingArea.setPrefSize(364.0, 306.0);
                centerShowingArea.setMaxWidth(-1);
                centerShowingArea.setMaxHeight(-1);
                HBox.setHgrow(centerShowingArea, null);
            }
            if (centerHighControl != null) {
                centerHighControl.setMaxHeight(-1);
                VBox.setVgrow(centerHighControl, null);
            }

            if (Idf.userConfig != null) {
                logger.debug("Updating font after settings closed");
                editMain.setFont(new Font(
                    Idf.userConfig.getJSONObject("font")
                        .getJSONObject("fontFamily")
                        .getString("defaultFontFamily"),
                    Idf.userConfig.getJSONObject("font")
                        .getJSONObject("textSize")
                        .getInteger("editMain")));
                logger.debug("Font updated after settings closed");
                if (onFontChanged != null) {
                    onFontChanged.run();
                }
            }

            if (Idf.needHomeworkShowingAreaClear) {
                logger.info("Need to clear homework showing area after settings");
                clearTodayHomeworkCallback.run();
                logger.info("Today's homework content has been cleared [v2]");
                Idf.needHomeworkShowingAreaClear = false;
            }

            popupService.closePopup();
            logger.debug("Popup closed");

            Idf.isPreviewWindowShowing = false;
            logger.debug("Set isPreviewWindowShowing to false");
        });
    }
}
