package com.xfty.homeworkchecker.controller.settings;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.service.ui.settings.UpdaterService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.AnchorPane;
import javafx.scene.web.WebView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.text.MessageFormat;
import java.util.ResourceBundle;

/**
 * Updater — 更新页面控制器
 * <p>
 * 管理检查更新与安装交互；WebView 在首次展示更新说明时懒创建。
 * </p>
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
    /** 首次展示更新内容时才创建，避免进入页面即初始化浏览器内核 */
    private WebView updaterWebView;
    
    /**
     * 初始化方法，设置按钮事件监听器
     */
    @FXML
    public void initialize() {
        // 获取资源束
        if (Idf.userLanguageBundle != null) {
            this.resourceBundle = Idf.userLanguageBundle;
        }
        
        // 设置检查更新按钮点击事件
        updaterCheckUpdate.setOnAction(event -> checkForUpdates());
        
        // 设置安装更新按钮点击事件
        updaterInstallNow.setOnAction(event -> installUpdate());
        
        // 初始状态：禁用安装按钮
        updaterInstallNow.setDisable(true);
        
        // 设置初始空闲状态文本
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

    /** 延迟创建 WebView 并挂入内容区底层 */
    private WebView ensureWebView() {
        if (updaterWebView == null) {
            updaterWebView = new WebView();
            updaterWebView.setOpacity(0.0);
            AnchorPane.setTopAnchor(updaterWebView, 23.0);
            AnchorPane.setBottomAnchor(updaterWebView, 55.0);
            AnchorPane.setLeftAnchor(updaterWebView, 14.0);
            AnchorPane.setRightAnchor(updaterWebView, 14.0);
            updaterBody.getChildren().add(0, updaterWebView);
        }
        return updaterWebView;
    }

    /**
     * 检查更新的主方法
     */
    private void checkForUpdates() {
        service().checkForUpdates(new UpdaterService.UpdateCheckCallback() {
            @Override
            public void onChecking() {
                updateUIStateChecking();
            }
            
            @Override
            public void onUpToDate(String version) {
                updaterTitle.setText(getString("updater.upToDate.title"));
                updaterSubTitle.setText(MessageFormat.format(getString("updater.upToDate.content"), version));
                updaterProcess.setProgress(1.0);
                updaterInstallNow.setDisable(true);
                
                // 隐藏已有更新说明
                if (updaterWebView != null) {
                    updaterWebView.setOpacity(0.0);
                }
            }
            
            @Override
            public void onUpdateAvailable(String version, String updateInfoHtml) {
                updaterTitle.setText(version);
                updaterSubTitle.setText(getString("updater.details"));
                updaterProcess.setProgress(1.0);
                updaterInstallNow.setDisable(false); // 启用安装按钮
                
                // 首次需要时再创建 WebView 并加载更新说明
                WebView webView = ensureWebView();
                webView.getEngine().loadContent(updateInfoHtml);
                webView.setOpacity(1.0);
            }
            
            @Override
            public void onError(String errorMessage) {
                showErrorMessage(errorMessage);
                resetToIdleState();
            }
        });
    }
    
    /**
     * 更新UI状态为检查中
     */
    private void updateUIStateChecking() {
        updaterTitle.setText(getString("updater.checking"));
        updaterSubTitle.setText(getString("updater.connecting"));
        updaterProcess.setProgress(-1); // 不确定进度
        updaterInstallNow.setDisable(true);
        updaterCheckUpdate.setDisable(true);
    }
    
    /**
     * 重置为空闲状态
     */
    private void resetToIdleState() {
        updaterTitle.setText(getString("updater.ready"));
        updaterSubTitle.setText(getString("updater.ready.description"));
        updaterProcess.setProgress(0.0);
        updaterCheckUpdate.setDisable(false);
    }
    
    /**
     * 安装更新
     */
    private void installUpdate() {
        logger.info("Install update button clicked");
        
        service().installUpdate(new UpdaterService.InstallCallback() {
            @Override
            public void onDownloadStarted() {
                // 禁用按钮和关闭按钮
                updaterInstallNow.setDisable(true);
                updaterCheckUpdate.setDisable(true);
                disableSettingsCloseButton(true);
                
                // 更新UI状态
                updaterTitle.setText(getString("updater.downloading"));
                updaterSubTitle.setText(getString("updater.calculatingTime"));
                updaterProcess.setProgress(0.0);
            }
            
            @Override
            public void onDownloadProgress(double progress, String remainingTimeText) {
                updaterProcess.setProgress(progress);
                if (remainingTimeText != null) {
                    updaterSubTitle.setText(remainingTimeText);
                }
            }
            
            @Override
            public void onDownloadCompleted(File installerFile) {
                updaterTitle.setText(getString("updater.downloadComplete"));
                updaterSubTitle.setText(getString("updater.startingInstaller"));
                updaterProcess.setProgress(1.0);
                
                // 启用关闭按钮
                disableSettingsCloseButton(false);
                updaterCheckUpdate.setDisable(false);
                
                // 运行下载的安装包（Windows 上为 .exe 或 .msi）并退出程序
                updaterService.runInstallerAndExit(installerFile);
            }
            
            @Override
            public void onFileExists(File installerFile) {
                updaterTitle.setText(getString("updater.fileExists"));
                updaterSubTitle.setText(getString("updater.startingInstaller"));
                updaterService.runInstallerAndExit(installerFile);
            }
            
            @Override
            public void onUnsupportedPlatform() {
                showUnsupportedPlatformAlert();
            }
            
            @Override
            public void onError(String errorMessage) {
                showErrorMessage(errorMessage);
                resetDownloadState();
            }
        });
    }
    
    /**
     * 禁用/启用设置窗口关闭按钮
     * @param disable true为禁用，false为启用
     */
    private void disableSettingsCloseButton(boolean disable) {
        if (Idf.settingsWindowCloseButton != null) {
            Platform.runLater(() -> {
                Idf.settingsWindowCloseButton.setMouseTransparent(disable);
                Idf.settingsWindowCloseButton.setOpacity(disable ? 0.3 : 1.0);
                logger.info("Settings close button {}", disable ? "disabled" : "enabled");
            });
        }
    }
    
    /**
     * 重置下载状态
     */
    private void resetDownloadState() {
        updaterInstallNow.setDisable(false);
        updaterCheckUpdate.setDisable(false);
        disableSettingsCloseButton(false);
        updaterProcess.setProgress(0.0);
    }
    
    /**
     * 显示不支持平台的提示
     */
    private void showUnsupportedPlatformAlert() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(getString("updater.unsupported.title"));
        alert.setHeaderText(getString("updater.unsupported.header"));
        alert.setContentText(getString("updater.unsupported.content"));
        alert.showAndWait();
    }
    
    /**
     * 显示错误消息
     * @param message 错误消息内容
     */
    private void showErrorMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(getString("updater.error.title"));
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
    
    /**
     * 从ResourceBundle获取字符串
     * @param key 键名
     * @return 对应的字符串值
     */
    private String getString(String key) {
        if (resourceBundle != null && resourceBundle.containsKey(key)) {
            return resourceBundle.getString(key);
        }
        // 如果找不到资源束或键，返回key本身
        logger.warn("Resource bundle key not found: {}", key);
        return key;
    }
}
