package com.xfty.homeworkchecker.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.xfty.homeworkchecker.Idf;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * FileInitManager — 文件系统初始化服务
 * <p>
 * 负责首次运行的目录结构创建、config.json/initTemple.txt/language.json 生成，
 * 以及运行时的目录完整性检查与缺失文件恢复。
 * </p>
 */
public class FileInitManager {
    private static final Logger logger = LoggerFactory.getLogger(FileInitManager.class);

    /**
     * 程序当前支持的 config.json 版本。
     * 升级时同步修改：modelConfig.json 的 configVersion、本常量、{@link #migrateConfig} 内的升级步骤。
     */
    private static final int CURRENT_CONFIG_VERSION = 2;

    /**
     * 检测是否为首次运行（判断 ~/homeworkChecker/ 目录是否存在）
     *
     * @return true 表示首次运行
     */
    public boolean isFirstRun() {
        File userDir = FileUtils.getUserDirectory();
        File homeworkCheckerDir = new File(userDir, "homeworkChecker");
        return !homeworkCheckerDir.exists();
    }

    /**
     * 首次运行完整初始化：创建目录结构、写入 config.json/initTemple.txt/language.json
     *
     * @param languageCode 语言代码
     * @param fontFamily   字体族
     * @param fontSize     字号
     * @param initTemplate 初始作业模板
     */
    public void initializeFirstRun(String languageCode, String fontFamily, double fontSize, String initTemplate) {
        try {
            File userDir = FileUtils.getUserDirectory();
            File homeworkCheckerDir = new File(userDir, "homeworkChecker");
            logger.info("First run initialization, creating directory: {}", homeworkCheckerDir.getAbsolutePath());

            FileUtils.forceMkdir(homeworkCheckerDir);

            File homeworkDatabaseDir = new File(homeworkCheckerDir, "homeworkDatabase");
            FileUtils.forceMkdir(homeworkDatabaseDir);

            File configDir = new File(homeworkCheckerDir, "config");
            FileUtils.forceMkdir(configDir);

            String modelConfigContent = getResourceFileContent("/modelConfig.json");
            JSONObject configJson = JSON.parseObject(modelConfigContent);
            configJson.getJSONObject("font").getJSONObject("fontFamily").put("defaultFontFamily", fontFamily);
            configJson.getJSONObject("font").getJSONObject("textSize").put("ui", 20.0);
            configJson.getJSONObject("font").getJSONObject("textSize").put("editMain", fontSize);
            FileUtils.writeStringToFile(new File(homeworkCheckerDir, "config.json"), configJson.toJSONString(), StandardCharsets.UTF_8);

            File initTempleFile = new File(homeworkCheckerDir, "initTemple.txt");
            FileUtils.writeStringToFile(initTempleFile, initTemplate != null ? initTemplate : "", StandardCharsets.UTF_8);

            JSONObject languageJson = new JSONObject();
            languageJson.put("language", languageCode);
            FileUtils.writeStringToFile(new File(configDir, "language.json"), languageJson.toJSONString(), StandardCharsets.UTF_8);

            loadUserConfig(homeworkCheckerDir);
            loadInitTemple(homeworkCheckerDir);
            loadUserLanguage(homeworkCheckerDir);

            logger.info("First run initialization completed");
        } catch (Exception e) {
            logger.error("Error during first run initialization", e);
        }
    }

    public void initializeUserDirectories() {
        try {
            // 获取用户文档目录
            File userDir = FileUtils.getUserDirectory();
            logger.info("User directory: {}", userDir.getAbsolutePath());

            // 构建 homeworkChecker 目录路径
            File homeworkCheckerDir = new File(userDir, "homeworkChecker");

            // 检查 homeworkChecker 目录是否存在，如果不存在则创建
            if (!homeworkCheckerDir.exists()) {
                logger.info("homeworkChecker directory does not exist, creating...");
                FileUtils.forceMkdir(homeworkCheckerDir);

                // 创建 homeworkDatabase 目录
                File homeworkDatabaseDir = new File(homeworkCheckerDir, "homeworkDatabase");
                FileUtils.forceMkdir(homeworkDatabaseDir);
                logger.info("Created homeworkDatabase directory");

                // 创建 config.json 文件
                File configFile = new File(homeworkCheckerDir, "config.json");
                // 从classpath中读取资源文件
                String modelConfigContent = getResourceFileContent("/modelConfig.json");
                FileUtils.writeStringToFile(configFile, modelConfigContent, StandardCharsets.UTF_8);
                logger.info("Created config.json with default content");
                
                // 创建 config 目录
                File configDir = new File(homeworkCheckerDir, "config");
                FileUtils.forceMkdir(configDir);
                logger.info("Created config directory");

                // 创建 initTemple.txt 文件
                File initTempleFile = new File(homeworkCheckerDir, "initTemple.txt");
                String initTempleContent = getResourceFileContent("/initTemple.txt");
                FileUtils.writeStringToFile(initTempleFile, initTempleContent, StandardCharsets.UTF_8);
                logger.info("Created initTemple.txt with default content");

                // 创建 config/language.json 文件
                File languageDir = new File(configDir, "language.json");
                String languageContent = getResourceFileContent("/language.json");
                FileUtils.writeStringToFile(languageDir, languageContent, StandardCharsets.UTF_8);
                logger.info("Created config/language.json with default content");
            } else {
                logger.info("homeworkChecker directory already exists");

                // 检查 homeworkDatabase 目录是否存在，如果不存在则创建
                File homeworkDatabaseDir = new File(homeworkCheckerDir, "homeworkDatabase");
                if (!homeworkDatabaseDir.exists()) {
                    FileUtils.forceMkdir(homeworkDatabaseDir);
                    logger.info("Created missing homeworkDatabase directory");
                }

                // 检查 config.json 是否有所有必需的键
                checkConfigFile(homeworkCheckerDir);
                
                // 检查 config 目录是否存在，如果不存在则创建
                checkAndCreateConfigDir(homeworkCheckerDir);
                
                // 检查 initTemple.txt 是否存在，如果不存在则创建
                checkAndCreateInitTempleFile(homeworkCheckerDir);
                
                // 检查 config/language.json 是否存在，如果不存在则创建
                checkAndCreateLanguageFile(homeworkCheckerDir);
            }

            // 读取 config.json 并存入 Idf.userConfig
            loadUserConfig(homeworkCheckerDir);
            
            // 读取 initTemple.txt 并存入 Idf.initTemple
            loadInitTemple(homeworkCheckerDir);
            
            // 读取 config/language.json 并存入 Idf.userLanguage
            loadUserLanguage(homeworkCheckerDir);
        } catch (Exception e) {
            logger.error("Error initializing user directories", e);
        }
    }

    private void checkConfigFile(File homeworkCheckerDir) {
        try {
            File configFile = new File(homeworkCheckerDir, "config.json");

            if (!configFile.exists()) {
                // 如果 config.json 不存在，创建它
                String modelConfigContent = getResourceFileContent("/modelConfig.json");
                FileUtils.writeStringToFile(configFile, modelConfigContent, StandardCharsets.UTF_8);
                logger.info("Created missing config.json with default content");
                return;
            }

            // 读取两个配置文件
            String configContent = FileUtils.readFileToString(configFile, StandardCharsets.UTF_8);
            String modelConfigContent = getResourceFileContent("/modelConfig.json");

            // 解析为 JSON 对象
            JSONObject configJson = JSON.parseObject(configContent);
            JSONObject modelConfigJson = JSON.parseObject(modelConfigContent);

            // 低版本配置升级到当前版本（仅追加新键，不删除用户已有设置）
            migrateConfig(configJson, configFile);

            // 检查 config.json 是否包含 modelConfig.json 中的所有键（迁移后检查，避免误报新增键）
            checkKeys(modelConfigJson, configJson, "");

            logger.info("Configuration file check completed");
        } catch (Exception e) {
            logger.error("Error checking config file", e);
        }
    }

    /**
     * 将低版本 config.json 升级到 {@link #CURRENT_CONFIG_VERSION}，并把结果写回文件。
     * <p>
     * 各版本变更：
     * <ul>
     *   <li>v1 → v2：新增 {@code theme} 配色方案字段，缺失时写入默认的经典配色。</li>
     * </ul>
     * 升级只追加键，用户原有的字体、数据库路径等设置保持不变；已是当前版本时直接返回。
     * </p>
     *
     * @param configJson 已解析的用户配置
     * @param configFile 用户 config.json 文件
     */
    private void migrateConfig(JSONObject configJson, File configFile) {
        try {
            // 旧版配置可能没有 configVersion 字段，按 v1 处理
            int version = configJson.getIntValue("configVersion", 1);
            if (version >= CURRENT_CONFIG_VERSION) {
                return;
            }

            // v1 → v2：补上配色方案字段，默认沿用经典（深色）配色
            if (version < 2) {
                String theme = configJson.getString("theme");
                if (theme == null || theme.isBlank()) {
                    configJson.put("theme", Idf.THEME_CLASSIC);
                }
            }

            configJson.put("configVersion", CURRENT_CONFIG_VERSION);
            FileUtils.writeStringToFile(configFile, configJson.toJSONString(), StandardCharsets.UTF_8);
            logger.info("Migrated config.json from version {} to {}", version, CURRENT_CONFIG_VERSION);
        } catch (Exception e) {
            // 升级失败时不阻塞启动：读取侧对缺失的 theme 有默认值兜底
            logger.error("Error migrating config.json", e);
        }
    }

    private void checkKeys(JSONObject modelJson, JSONObject targetJson, String path) {
        for (String key : modelJson.keySet()) {
            String currentPath = path.isEmpty() ? key : path + "." + key;

            if (!targetJson.containsKey(key)) {
                logger.warn("Missing key in config.json: {}", currentPath);
                continue;
            }

            // 如果值是嵌套对象，递归检查
            if (modelJson.get(key) instanceof JSONObject) {
                Object targetValue = targetJson.get(key);
                if (targetValue instanceof JSONObject) {
                    checkKeys((JSONObject) modelJson.get(key), (JSONObject) targetValue, currentPath);
                } else {
                    logger.warn("Expected object for key: {}", currentPath);
                }
            }
        }
    }

    private void loadUserConfig(File homeworkCheckerDir) {
        try {
            File configFile = new File(homeworkCheckerDir, "config.json");
            if (configFile.exists()) {
                String configContent = FileUtils.readFileToString(configFile, StandardCharsets.UTF_8);
                Idf.userConfig = JSON.parseObject(configContent);
                logger.info("Loaded user configuration into Idf.userConfig");
            } else {
                logger.warn("config.json not found when trying to load user configuration");
            }
        } catch (Exception e) {
            logger.error("Error loading user configuration", e);
        }
    }
    
    /**
     * 检查并创建 config 目录
     * @param homeworkCheckerDir homeworkChecker 目录
     */
    private void checkAndCreateConfigDir(File homeworkCheckerDir) {
        try {
            File configDir = new File(homeworkCheckerDir, "config");
            if (!configDir.exists()) {
                FileUtils.forceMkdir(configDir);
                logger.info("Created missing config directory");
            }
        } catch (Exception e) {
            logger.error("Error checking or creating config directory", e);
        }
    }
    
    /**
     * 检查并创建 initTemple.txt 文件
     * @param homeworkCheckerDir homeworkChecker 目录
     */
    private void checkAndCreateInitTempleFile(File homeworkCheckerDir) {
        try {
            File initTempleFile = new File(homeworkCheckerDir, "initTemple.txt");
            if (!initTempleFile.exists()) {
                String initTempleContent = getResourceFileContent("/initTemple.txt");
                FileUtils.writeStringToFile(initTempleFile, initTempleContent, StandardCharsets.UTF_8);
                logger.info("Created missing initTemple.txt with default content");
            }
        } catch (Exception e) {
            logger.error("Error checking or creating initTemple.txt", e);
        }
    }
    
    /**
     * 检查并创建 config/language.json 文件
     * @param homeworkCheckerDir homeworkChecker 目录
     */
    private void checkAndCreateLanguageFile(File homeworkCheckerDir) {
        try {
            File languageFile = new File(homeworkCheckerDir, "config/language.json");
            if (!languageFile.exists()) {
                String languageContent = getResourceFileContent("/language.json");
                FileUtils.writeStringToFile(languageFile, languageContent, StandardCharsets.UTF_8);
                logger.info("Created missing config/language.json with default content");
            }
        } catch (Exception e) {
            logger.error("Error checking or creating config/language.json", e);
        }
    }
    
    /**
     * 加载 initTemple.txt 内容到 Idf.initTemple
     * @param homeworkCheckerDir homeworkChecker 目录
     */
    private void loadInitTemple(File homeworkCheckerDir) {
        try {
            File initTempleFile = new File(homeworkCheckerDir, "initTemple.txt");
            if (initTempleFile.exists()) {
                Idf.initTemple = FileUtils.readFileToString(initTempleFile, StandardCharsets.UTF_8);
                logger.info("Loaded init temple content into Idf.initTemple");
            } else {
                logger.warn("initTemple.txt not found when trying to load init temple content");
            }
        } catch (Exception e) {
            logger.error("Error loading init temple content", e);
        }
    }
    
    /**
     * 加载 config/language.json 内容到 Idf.userLanguage
     * @param homeworkCheckerDir homeworkChecker 目录
     */
    private void loadUserLanguage(File homeworkCheckerDir) {
        try {
            File languageFile = new File(homeworkCheckerDir, "config/language.json");
            if (languageFile.exists()) {
                String languageContent = FileUtils.readFileToString(languageFile, StandardCharsets.UTF_8);
                Idf.userLanguage = JSON.parseObject(languageContent);
                logger.info("Loaded user language configuration into Idf.userLanguage");
            } else {
                logger.warn("config/language.json not found when trying to load user language configuration");
            }
        } catch (Exception e) {
            logger.error("Error loading user language configuration", e);
        }
    }
    
    /**
     * 从classpath中读取资源文件内容
     * @param resourcePath 资源文件路径
     * @return 文件内容字符串
     */
    private String getResourceFileContent(String resourcePath) throws IOException {
        try (InputStream inputStream = getClass().getResourceAsStream(resourcePath)) {
            if (inputStream == null) {
                throw new IOException("Resource not found: " + resourcePath);
            }
            return IOUtils.toString(inputStream, StandardCharsets.UTF_8);
        }
    }
}