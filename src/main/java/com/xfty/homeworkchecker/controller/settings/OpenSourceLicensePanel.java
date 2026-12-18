package com.xfty.homeworkchecker.controller.settings;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.stage.Stage;

/**
 * 开源许可页控制器：在设置右侧面板中提供返回上一页。
 */
public class OpenSourceLicensePanel {

    /** 返回上一页的回调，由 Index 注入 */
    private Runnable onBack;

    /** 注入返回回调 */
    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    /** 点击返回：面板内切换回关于页；独立窗口打开时直接关闭窗口 */
    @FXML
    private void onBackClicked(ActionEvent event) {
        if (onBack != null) {
            onBack.run();
            return;
        }
        if (event.getSource() instanceof Node node && node.getScene() != null
            && node.getScene().getWindow() instanceof Stage stage) {
            stage.close();
        }
    }
}
