package com.xfty.homeworkchecker.service.ui.mainPage.card;

import com.xfty.homeworkchecker.model.CardItem;
import javafx.scene.image.Image;

import java.util.List;

/**
 * ReminderCardService —— 提醒卡片数据服务（对外门面）。
 * <p>
 * 对上层（主界面、截屏、卡片 UI）提供统一的卡片读写入口，内部按存储介质拆分：
 * <ul>
 *   <li>{@link CardStorage}：当日文件 {@code homeworkDatabase/YYYYMMDD}（{@code warnings} + SHA-256）
 *       与常驻文件 {@code persistentCards.json} 的 JSON 读写、校验；</li>
 *   <li>{@link CardImageStore}：卡片图片文件 {@code homeworkDatabase/images/} 的保存、删除、加载。</li>
 * </ul>
 * 本类不持有 UI 状态，所有方法都直接操作磁盘，因此调用方每次修改后需重新读取。
 * </p>
 */
public class ReminderCardService {

    /** JSON 落盘与校验。 */
    private final CardStorage storage = new CardStorage();
    /** 图片文件读写。 */
    private final CardImageStore imageStore = new CardImageStore();

    /**
     * 读取所有卡片：当日数据库中的 {@code warnings} + 常驻卡片（详见 {@link CardStorage#readCards()}）。
     *
     * @return 合并后的卡片列表（当日卡片在前，常驻卡片在后）
     */
    public List<CardItem> readCards() {
        return storage.readCards();
    }

    /**
     * 写入所有卡片（详见 {@link CardStorage#writeCards(List)}）。
     *
     * @param cards 完整的卡片列表
     */
    public void writeCards(List<CardItem> cards) {
        storage.writeCards(cards);
    }

    /**
     * 在列表末尾添加一张新卡片。
     * <p>
     * 采用「读取完整列表 → 追加 → 整体写回」的方式，
     * 因此列表中的其他卡片也会随之重新落盘。
     * </p>
     *
     * @param item 卡片对象
     */
    public void addCard(CardItem item) {
        List<CardItem> cards = readCards();
        cards.add(item);
        writeCards(cards);
    }

    /**
     * 在列表最上方添加一张新卡片（用于新建警示卡片时置顶显示）。
     * <p>
     * 与 {@link #addCard(CardItem)} 一样采用「读取完整列表 → 插入 → 整体写回」，
     * 区别是插入到下标 0，使新卡片在界面和持久化数据中都排在最前面。
     * </p>
     *
     * @param item 卡片对象
     */
    public void addCardAtTop(CardItem item) {
        List<CardItem> cards = readCards();
        // 插入到列表头部：写盘按列表顺序落盘，因此重启后仍保持置顶
        cards.add(0, item);
        writeCards(cards);
    }

    /**
     * 用新数据替换指定下标的卡片。
     * <p>
     * 下标越界时静默忽略，不抛异常，方便 UI 层在列表变化后安全调用。
     * </p>
     *
     * @param index 卡片索引
     * @param item  新的卡片数据
     */
    public void updateCard(int index, CardItem item) {
        List<CardItem> cards = readCards();
        if (index >= 0 && index < cards.size()) {
            cards.set(index, item);
            writeCards(cards);
        }
    }

    /**
     * 删除指定下标的卡片。
     * <p>
     * 只从数据中移除；若该卡片带图片，调用方需额外调用
     * {@link #deleteImageFile(String)} 清理图片文件。
     * </p>
     *
     * @param index 卡片索引
     */
    public void deleteCard(int index) {
        List<CardItem> cards = readCards();
        if (index >= 0 && index < cards.size()) {
            cards.remove(index);
            writeCards(cards);
        }
    }

    /**
     * 将卡片从 {@code fromIndex} 移动到 {@code toIndex}（拖拽排序）。
     * <p>
     * 先把卡片从原位置移除，再插入目标位置；两个下标都做越界检查。
     * 若两者相同则直接返回，避免无意义的写盘。
     * </p>
     *
     * @param fromIndex 源位置
     * @param toIndex   目标位置
     */
    public void moveCard(int fromIndex, int toIndex) {
        if (fromIndex == toIndex) return;
        List<CardItem> cards = readCards();
        if (fromIndex >= 0 && fromIndex < cards.size()
            && toIndex >= 0 && toIndex < cards.size()) {
            CardItem item = cards.remove(fromIndex);
            cards.add(toIndex, item);
            writeCards(cards);
        }
    }

    /**
     * 保存图片到磁盘（详见 {@link CardImageStore#saveImageToDisk(Image)}）。
     *
     * @param image 要保存的图片
     * @return 相对路径；失败返回 null
     */
    public String saveImageToDisk(Image image) {
        return imageStore.saveImageToDisk(image);
    }

    /**
     * 删除磁盘上的图片文件（详见 {@link CardImageStore#deleteImageFile(String)}）。
     *
     * @param imagePath 相对路径
     */
    public void deleteImageFile(String imagePath) {
        imageStore.deleteImageFile(imagePath);
    }

    /**
     * 按相对路径加载图片（详见 {@link CardImageStore#loadImageForCard(String)}）。
     *
     * @param imagePath 相对路径
     * @return JavaFX Image；加载失败返回 null
     */
    public Image loadImageForCard(String imagePath) {
        return imageStore.loadImageForCard(imagePath);
    }

    /**
     * 生成当前日期字符串（{@code yyyy-MM-dd}），用作卡片显示时间戳。
     *
     * @return 日期字符串
     */
    public static String generateTimestamp() {
        return CardStorage.generateTimestamp();
    }

    /**
     * 计算作业正文与卡片数组的联合 SHA-256 校验值。
     *
     * @param context      作业内容
     * @param warningsJson 卡片数据 JSON 字符串
     * @return 十六进制校验值
     */
    public static String calculateCombinedSHA256(String context, String warningsJson) {
        return CardStorage.calculateCombinedSHA256(context, warningsJson);
    }
}
