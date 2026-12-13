package com.xfty.homeworkchecker.service.ui.loadHistoryHomework;

import com.xfty.homeworkchecker.service.ui.theme.ThemeIcons;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;

/**
 * ButtonStateManagerService — 按钮状态管理服务
 * <p>
 * 管理历史作业查询按钮的状态：有数据→绿灯可用，无数据→红灯禁用。
 * 预加载 green.png / red.png 图标资源。
 * </p>
 */
public class ButtonStateManagerService {
    
    private static final Logger logger = LoggerFactory.getLogger(ButtonStateManagerService.class);
    
    /**
     * 设置按钮的状态（启用/禁用）和对应的 ImageView 图标（绿灯/红灯）
     * @param button 按钮对象
     * @param imageView ImageView 对象
     * @param hasData 是否有数据
     */
    public void setButtonState(Button button, ImageView imageView, boolean hasData) {
        if (button == null || imageView == null) {
            logger.warn("Cannot set button state: button or imageView is null");
            return;
        }
        
        logger.debug("Setting button state: enabled={}", hasData);
        try {
            if (hasData) {
                enableButton(button, imageView);
            } else {
                disableButton(button, imageView);
            }
        } catch (Exception e) {
            logger.error("Error setting button state", e);
        }
    }
    
    /**
     * 启用按钮并设置绿灯图标
     * @param button 按钮对象
     * @param imageView ImageView 对象
     */
    public void enableButton(Button button, ImageView imageView) {
        logger.trace("Enabling button with green light");
        try {
            // 绿灯图标按当前配色方案加载，主题切换后由 ThemeIcons 负责刷新
            ThemeIcons.setIcon(imageView, "green.png");
            button.setDisable(false);
        } catch (Exception e) {
            logger.error("Failed to enable button", e);
        }
    }
    
    /**
     * 禁用按钮并设置红灯图标
     * @param button 按钮对象
     * @param imageView ImageView 对象
     */
    public void disableButton(Button button, ImageView imageView) {
        logger.trace("Disabling button with red light");
        try {
            // 红灯图标按当前配色方案加载
            ThemeIcons.setIcon(imageView, "red.png");
            button.setDisable(true);
        } catch (Exception e) {
            logger.error("Failed to disable button", e);
        }
    }
    
    /**
     * 批量设置多个按钮的状态
     * @param buttons 按钮列表
     * @param imageViews ImageView 列表
     * @param hasDataList 数据存在状态列表
     */
    public void setButtonsState(java.util.List<Button> buttons, 
                                java.util.List<ImageView> imageViews, 
                                java.util.List<Boolean> hasDataList) {
        if (buttons == null || imageViews == null || hasDataList == null) {
            logger.error("Cannot set buttons state: one or more input lists are null");
            return;
        }
        
        logger.debug("Batch setting {} buttons state", buttons.size());
        try {
            int size = Math.min(buttons.size(), Math.min(imageViews.size(), hasDataList.size()));
            for (int i = 0; i < size; i++) {
                setButtonState(buttons.get(i), imageViews.get(i), hasDataList.get(i));
            }
            logger.debug("Batch button state setting completed");
        } catch (IndexOutOfBoundsException e) {
            logger.error("Index out of bounds while setting button states", e);
        } catch (Exception e) {
            logger.error("Unexpected error in batch button state setting", e);
        }
    }
}
