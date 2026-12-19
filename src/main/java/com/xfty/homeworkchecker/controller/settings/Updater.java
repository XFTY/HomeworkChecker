package com.xfty.homeworkchecker.controller.settings;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.service.ui.settings.UpdaterService;
import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.AnchorPane;
import javafx.scene.web.WebView;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.text.MessageFormat;
import java.util.ResourceBundle;

/**
 * Updater — 更新页面控制器。
 * 更新说明的 HTML 在后台线程生成，WebView 延迟到需要时创建并异步加载。
 */
public class Updater {

    private static final Logger logger = LoggerFactory.getLogger(Updater.class);

    @FXML
    private Label updaterTitle;

    @FXML
    private Label updaterSubTitle;

    @FXML
    private ProgressBar updaterProcess;

    @FXML
    private AnchorPane updaterBody;

    @FXML
    private Button updaterInstallNow;

    @FXML
    private Button updaterCheckUpdate;

    private ResourceBundle resourceBundle;
    private UpdaterService updaterService;
    /** 首次展示更新说明时才创建，避免进入页面即初始化浏览器内核 */
    private WebView updaterWebView;
    /** 延迟到下一帧创建 WebView，先让状态文案完成绘制 */
    private PauseTransition pendingRender;
    /** 是否正在等待本次 WebView 加载完成，避免旧加载回调误显示 */
    private boolean awaitingNotes;
    /** 上次渲染的 HTML，内容相同时直接复用 */
    private String renderedHtml;

    /** 初始化：绑定按钮并进入空闲状态 */
    @FXML
    public void initialize() {
        if (Idf.userLanguageBundle != null) {
            this.resourceBundle = Idf.userLanguageBundle;
        }
        updaterCheckUpdate.setOnAction(event -> checkForUpdates());
        updaterInstallNow.setOnAction(event -> installUpdate());
        updaterInstallNow.setDisable(true);
        resetToIdleState();
        logger.info("Updater controller initialized");
    }

    /** 延迟初始化更新服务，减少首次进入页面的耗时 */
    private UpdaterService service() {
        if (updaterService == null) {
            updaterService = new UpdaterService();
        }
        return updaterService;
    }

    /** 延迟创建 WebView 并挂入内容区底层，加载完成后淡入 */
    private WebView ensureWebView() {
        if (updaterWebView == null) {
            updaterWebView = new WebView();
            updaterWebView.setContextMenuEnabled(false);
            updaterWebView.setOpacity(0.0);
            AnchorPane.setTopAnchor(updaterWebView, 23.0);
            AnchorPane.setBottomAnchor(updaterWebView, 55.0);
            AnchorPane.setLeftAnchor(updaterWebView, 14.0);
            AnchorPane.setRightAnchor(updaterWebView, 14.0);
            // 加载完成后再显示，避免渲染中途出现白屏/跳动
            updaterWebView.getEngine().getLoadWorker().stateProperty().addListener((obs, old, state) -> {
                if (state == Worker.State.SUCCEEDED && awaitingNotes) {
                    awaitingNotes = false;
                    setSubtitle(getString("updater.details"), false);
                    FadeTransition fade = new FadeTransition(Duration.millis(140), updaterWebView);
                    fade.setToValue(1.0);
                    fade.play();
                } else if (state == Worker.State.FAILED && awaitingNotes) {
                    awaitingNotes = false;
                    setSubtitle(getString("updater.error.parse"), true);
                }
            });
            updaterBody.getChildren().add(0, updaterWebView);
        }
        return updaterWebView;
    }

    /** 检查更新 */
    private void checkForUpdates() {
        service().checkForUpdates(new UpdaterService.UpdateCheckCallback() {
            @Override
            public void onChecking() {
                updateUIStateChecking();
            }

            @Override
            public void onUpToDate(String version) {
                cancelPendingRender();
                hideWebView();
                updaterTitle.setText(getString("updater.upToDate.title"));
                setSubtitle(MessageFormat.format(getString("updater.upToDate.content"), version), false);
                updaterProcess.setProgress(1.0);
                updaterInstallNow.setDisable(true);
            }

            @Override
            public void onUpdateAvailable(String version, String updateInfoHtml) {
                cancelPendingRender();
                hideWebView();
                updaterTitle.setText(version);
                setSubtitle(getString("updater.loadingDetails"), false);
                updaterProcess.setProgress(1.0);
                updaterInstallNow.setDisable(false);
                // 让标题先绘制一帧，再创建/加载 WebView
                pendingRender = new PauseTransition(Duration.millis(40));
                pendingRender.setOnFinished(event -> {
                    pendingRender = null;
                    renderUpdateNotes(updateInfoHtml);
                });
                pendingRender.play();
            }

            @Override
            public void onError(String errorMessage) {
                showInlineError(getString("updater.error.title"), errorMessage, false);
            }
        });
    }

    /** 异步加载更新说明 HTML；WebView 已存在时直接复用 */
    private void renderUpdateNotes(String html) {
        if (updaterBody.getScene() == null) {
            return;
        }
        if (html.equals(renderedHtml) && updaterWebView != null) {
            setSubtitle(getString("updater.details"), false);
            updaterWebView.setOpacity(1.0);
            return;
        }
        renderedHtml = html;
        WebView webView = ensureWebView();
        webView.setOpacity(0.0);
        awaitingNotes = true;
        webView.getEngine().loadContent(html);
    }

    /** 隐藏已有 WebView 并取消待执行渲染 */
    private void cancelPendingRender() {
        if (pendingRender != null) {
            pendingRender.stop();
            pendingRender = null;
        }
        awaitingNotes = false;
    }

    /** 隐藏 WebView（不销毁，便于复用） */
    private void hideWebView() {
        if (updaterWebView != null) {
            updaterWebView.setOpacity(0.0);
        }
    }

    /** 检查中状态 */
    private void updateUIStateChecking() {
        cancelPendingRender();
        hideWebView();
        updaterTitle.setText(getString("updater.checking"));
        setSubtitle(getString("updater.connecting"), false);
        updaterProcess.setProgress(-1);
        updaterInstallNow.setDisable(true);
        updaterCheckUpdate.setDisable(true);
    }

    /** 空闲状态 */
    private void resetToIdleState() {
        cancelPendingRender();
        updaterTitle.setText(getString("updater.ready"));
        setSubtitle(getString("updater.ready.description"), false);
        updaterProcess.setProgress(0.0);
        updaterCheckUpdate.setDisable(false);
    }

    /** 安装更新 */
    private void installUpdate() {
        logger.info("Install update button clicked");
        service().installUpdate(new UpdaterService.InstallCallback() {
            @Override
            public void onDownloadStarted() {
                updaterInstallNow.setDisable(true);
                updaterCheckUpdate.setDisable(true);
                disableSettingsCloseButton(true);
                updaterTitle.setText(getString("updater.downloading"));
                setSubtitle(getString("updater.calculatingTime"), false);
                updaterProcess.setProgress(0.0);
            }

            @Override
            public void onDownloadProgress(double progress, String remainingTimeText) {
                updaterProcess.setProgress(progress);
                if (remainingTimeText != null) {
                    setSubtitle(remainingTimeText, false);
                }
            }

            @Override
            public void onDownloadCompleted(File installerFile) {
                updaterTitle.setText(getString("updater.downloadComplete"));
                setSubtitle(getString("updater.startingInstaller"), false);
                updaterProcess.setProgress(1.0);
                disableSettingsCloseButton(false);
                updaterCheckUpdate.setDisable(false);
                updaterService.runInstallerAndExit(installerFile);
            }

            @Override
            public void onFileExists(File installerFile) {
                updaterTitle.setText(getString("updater.fileExists"));
                setSubtitle(getString("updater.startingInstaller"), false);
                updaterService.runInstallerAndExit(installerFile);
            }

            @Override
            public void onUnsupportedPlatform() {
                showUnsupportedPlatformAlert();
            }

            @Override
            public void onError(String errorMessage) {
                showInlineError(getString("updater.error.installTitle"), errorMessage, true);
            }
        });
    }

    /** 在页面内显示失败原因，替代弹出式提示 */
    private void showInlineError(String title, String detail, boolean keepInstallEnabled) {
        cancelPendingRender();
        hideWebView();
        updaterTitle.setText(title);
        setSubtitle(detail, true);
        updaterProcess.setProgress(0.0);
        updaterCheckUpdate.setDisable(false);
        updaterInstallNow.setDisable(!keepInstallEnabled);
        disableSettingsCloseButton(false);
    }

    /** 设置副标题并切换错误/普通配色 */
    private void setSubtitle(String text, boolean error) {
        updaterSubTitle.setText(text);
        updaterSubTitle.getStyleClass().removeAll("text-muted", "text-danger");
        updaterSubTitle.getStyleClass().add(error ? "text-danger" : "text-muted");
    }

    /** 禁用/启用设置窗口关闭按钮 */
    private void disableSettingsCloseButton(boolean disable) {
        if (Idf.settingsWindowCloseButton != null) {
            Platform.runLater(() -> {
                Idf.settingsWindowCloseButton.setMouseTransparent(disable);
                Idf.settingsWindowCloseButton.setOpacity(disable ? 0.3 : 1.0);
                logger.info("Settings close button {}", disable ? "disabled" : "enabled");
            });
        }
    }

    /** 不支持平台的系统提示（含手动下载链接，保留弹窗） */
    private void showUnsupportedPlatformAlert() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(getString("updater.unsupported.title"));
        alert.setHeaderText(getString("updater.unsupported.header"));
        alert.setContentText(getString("updater.unsupported.content"));
        alert.showAndWait();
    }

    /** 读取资源文案，缺失时返回 key 便于排查 */
    private String getString(String key) {
        if (resourceBundle != null && resourceBundle.containsKey(key)) {
            return resourceBundle.getString(key);
        }
        logger.warn("Resource bundle key not found: {}", key);
        return key;
    }
}
