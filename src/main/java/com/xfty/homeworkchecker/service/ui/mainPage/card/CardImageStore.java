package com.xfty.homeworkchecker.service.ui.mainPage.card;

import javafx.scene.image.Image;
import javafx.scene.image.PixelReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.UUID;

/**
 * CardImageStore —— 卡片图片文件的读写。
 * <p>
 * 图片统一存放在 {@code homeworkDatabase/images/} 下，卡片数据里只保存相对路径
 * （如 {@code images/uuid.png}），便于数据库整体迁移。
 * 本类只操作文件，不读写卡片 JSON（见 {@link CardStorage}）。
 * </p>
 */
public class CardImageStore {

    private static final Logger logger = LoggerFactory.getLogger(CardImageStore.class);

    /**
     * 将 JavaFX Image 保存为 PNG 文件到 {@code homeworkDatabase/images/} 目录。
     * <p>
     * 由于 JavaFX 的 {@link Image} 不能直接交给 ImageIO，这里通过 {@link PixelReader}
     * 逐像素读取 ARGB 值并复制到 {@link BufferedImage}，再写出 PNG。
     * 文件名使用 UUID，避免并发或重复粘贴时互相覆盖。
     * </p>
     *
     * @param image 要保存的图片
     * @return 相对路径（如 {@code "images/uuid.png"}），失败返回 null
     */
    public String saveImageToDisk(Image image) {
        try {
            File imageDir = new File(CardStorage.databaseDir(), "images");
            // 目录不存在时递归创建
            if (!imageDir.exists()) {
                imageDir.mkdirs();
            }

            // 使用 UUID 作为文件名，保证唯一
            String fileName = UUID.randomUUID().toString() + ".png";
            File imageFile = new File(imageDir, fileName);

            int width = (int) image.getWidth();
            int height = (int) image.getHeight();
            PixelReader reader = image.getPixelReader();

            // 以 ARGB 格式创建 BufferedImage，保留透明通道
            BufferedImage bImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    bImage.setRGB(x, y, reader.getArgb(x, y));
                }
            }

            ImageIO.write(bImage, "png", imageFile);
            logger.info("Image saved: {}", imageFile.getAbsolutePath());
            // 返回相对 homeworkDatabase 的路径，便于数据库迁移/移动
            return "images/" + fileName;
        } catch (Exception e) {
            logger.error("Error saving image to disk", e);
            return null;
        }
    }

    /**
     * 删除磁盘上指定路径的图片文件。
     * <p>
     * 仅删除文件，不修改卡片数据；通常由「删除图片卡片」或「清空今日图片」流程调用。
     * 路径为空或文件不存在时静默返回。
     * </p>
     *
     * @param imagePath 相对路径（如 {@code "images/uuid.png"}）
     */
    public void deleteImageFile(String imagePath) {
        // 空路径直接忽略，避免删除数据库目录本身
        if (imagePath == null || imagePath.isEmpty()) return;
        try {
            File imageFile = new File(CardStorage.databaseDir(), imagePath);
            if (imageFile.exists() && imageFile.delete()) {
                logger.info("Deleted image file: {}", imageFile.getAbsolutePath());
            }
        } catch (Exception e) {
            logger.error("Error deleting image file: {}", imagePath, e);
        }
    }

    /**
     * 根据相对路径加载图片，用于卡片展示。
     *
     * @param imagePath 相对路径（如 {@code "images/uuid.png"}）
     * @return JavaFX Image 对象；路径为空、文件不存在或加载失败时返回 null
     */
    public Image loadImageForCard(String imagePath) {
        if (imagePath == null || imagePath.isEmpty()) return null;
        try {
            File imageFile = new File(CardStorage.databaseDir(), imagePath);
            if (!imageFile.exists()) {
                logger.warn("Image file not found: {}", imageFile.getAbsolutePath());
                return null;
            }
            return new Image(imageFile.toURI().toString());
        } catch (Exception e) {
            logger.error("Error loading image from path: {}", imagePath, e);
            return null;
        }
    }
}
