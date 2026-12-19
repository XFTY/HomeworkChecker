package com.xfty.homeworkchecker.service.ui.settings;

import com.xfty.homeworkchecker.Idf;
import com.xfty.homeworkchecker.service.HomeworkDatabase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * PersonalizationService — 个性化（配色方案）设置业务逻辑层。
 * <p>
 * 负责配色方案代码在 config.json 中的读取与持久化，与界面分离，供
 * {@link com.xfty.homeworkchecker.controller.settings.Personalization} 调用。
 * </p>
 */
public class PersonalizationService {

    private static final Logger logger = LoggerFactory.getLogger(PersonalizationService.class);

    private final HomeworkDatabase homeworkDatabase = new HomeworkDatabase();

    /**
     * 读取当前配色方案代码。
     *
     * @return 主题代码，未知或缺失时回落到经典
     */
    public String getThemeCode() {
        try {
            if (Idf.userConfig != null) {
                String code = Idf.userConfig.getString("theme");
                // 仅接受已登记主题
                if (code != null && Idf.THEME_CODES.contains(code)) {
                    return code;
                }
            }
        } catch (Exception e) {
            logger.warn("Error reading theme from config", e);
        }
        return Idf.THEME_CLASSIC;
    }

    /**
     * 将配色方案代码写入 config.json。
     *
     * @param themeCode 配色方案代码
     */
    public void saveThemeCode(String themeCode) {
        if (Idf.userConfig == null) {
            logger.error("Cannot save theme: userConfig is null");
            return;
        }
        // 拒绝未登记主题，避免拼错后回落
        if (themeCode == null || !Idf.THEME_CODES.contains(themeCode)) {
            logger.warn("Unknown theme code: {}", themeCode);
            return;
        }

        Idf.userConfig.put("theme", themeCode);
        homeworkDatabase.updateConfig(Idf.userConfig);
        logger.info("Saved theme code: {}", themeCode);
    }
}
