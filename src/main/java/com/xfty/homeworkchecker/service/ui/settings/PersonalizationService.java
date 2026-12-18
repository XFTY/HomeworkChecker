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
     * <p>
     * 配置缺失、为空或不是已知方案时都回落到经典配色，兼容 v1 版本配置文件。
     * </p>
     *
     * @return 配色方案代码，见 {@link Idf#THEME_CLASSIC}、{@link Idf#THEME_CREAM}、{@link Idf#THEME_PINK}
     */
    public String getThemeCode() {
        try {
            if (Idf.userConfig != null) {
                String code = Idf.userConfig.getString("theme");
                if (Idf.THEME_CREAM.equals(code)) {
                    return Idf.THEME_CREAM;
                }
                if (Idf.THEME_PINK.equals(code)) {
                    return Idf.THEME_PINK;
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
        // 只接受已知方案，避免写入拼错的代码导致下次启动回落到默认值
        if (!Idf.THEME_CLASSIC.equals(themeCode)
            && !Idf.THEME_CREAM.equals(themeCode)
            && !Idf.THEME_PINK.equals(themeCode)) {
            logger.warn("Unknown theme code: {}", themeCode);
            return;
        }

        Idf.userConfig.put("theme", themeCode);
        homeworkDatabase.updateConfig(Idf.userConfig);
        logger.info("Saved theme code: {}", themeCode);
    }
}
