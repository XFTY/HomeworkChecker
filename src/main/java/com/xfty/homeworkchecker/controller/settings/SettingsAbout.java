package com.xfty.homeworkchecker.controller.settings;

import com.xfty.homeworkchecker.Idf;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

/**
 * 设置-关于页控制器：显示版本号，并将开源许可入口交给右侧面板导航处理。
 */
public class SettingsAbout {

    @FXML
    private Label versionDisplayAboutPage;

    /** 打开开源许可页的回调，由 Index 注入 */
    private Runnable onOpenSourceLicense;

    /** 注入打开开源许可页的回调 */
    public void setOnOpenSourceLicense(Runnable onOpenSourceLicense) {
        this.onOpenSourceLicense = onOpenSourceLicense;
    }

    /** 点击「开源软件许可声明」 */
    @FXML
    private void onOpenSourceLicenseClicked() {
        if (onOpenSourceLicense != null) {
            onOpenSourceLicense.run();
        }
    }

    /** 初始化版本号文案 */
    @FXML
    public void initialize() {
        versionDisplayAboutPage.setText(Idf.userLanguageBundle.getString("controller.about.ver") + Idf.softwareVersion);
    }
}
