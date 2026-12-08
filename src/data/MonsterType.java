package data;

/**
 * Liệt kê tất cả các chủng loại quái vật (archetypes) trong game Winter Survivors.
 *
 * <p><b>1. Tác dụng:</b>
 * Định danh rõ ràng từng loại quái vật thay vì dùng chuỗi String dễ gõ sai
 * (như {@code "chaser"} hay {@code "Chaser"}) hoặc số nguyên khó nhớ ({@code 1, 2, 3}).
 * Mỗi hằng enum gắn kèm tên hiển thị và tên file ảnh sprite dự kiến trong {@code assets/sprites/}.
 *
 * <p><b>2. Nguyên lý OOP / Design Pattern áp dụng:</b>
 * <ul>
 *   <li><b>Type Safety & Encapsulation (Đóng gói trong Enum):</b> Thuộc tính {@code displayName}
 *       và {@code spriteFileName} được đóng gói làm {@code private final}, chỉ đọc qua getter.</li>
 * </ul>
 *
 * <p><b>3. Cách sửa / mở rộng code sau này:</b>
 * <ul>
 *   <li>Muốn thêm loại quái mới (ví dụ {@code BOMBER("Frost Bomber", "bomber.png")}):
 *       (1) Thêm dòng enum ở đây, (2) Thêm bộ chỉ số trong {@link MonsterStats#defaultsFor(MonsterType)},
 *       (3) Thêm nhánh xử lý trong {@link entities.MonsterFactory#create(MonsterType, double, double, int)},
 *       (4) (Tùy chọn) Thêm màu vẽ fallback trong {@link ui.MonsterRenderer}.</li>
 *   <li>Khi bạn chọn được hình ảnh PNG cho quái, đặt file đúng tên vào thư mục {@code assets/sprites/}.</li>
 * </ul>
 */
public enum MonsterType {
    /** Quái cận chiến cơ bản: đuổi thẳng theo người chơi và đánh gần. */
    CHASER("Frost Walker", "chaser.png"),

    /** Quái tốc độ cao, máu mỏng: áp sát nhanh theo bầy để ép góc người chơi. */
    RUNNER("Ice Wolf", "runner.png"),

    /** Quái đỡ đòn: máu rất nhiều, kích thước lớn, đi chậm nhưng đánh đau. */
    TANK("Snow Golem", "tank.png"),

    /** Quái đánh xa: giữ khoảng cách an toàn và bắn đạn băng về phía người chơi. */
    RANGED("Ice Mage", "ranged.png"),

    /** Boss mùa đông: máu cực lớn, có nhiều giai đoạn (Phase) và triệu hồi đệ tử. */
    FROST_BOSS("Winter Lord", "frost_boss.png");

    private final String displayName;
    private final String spriteFileName;

    MonsterType(String displayName, String spriteFileName) {
        this.displayName = displayName;
        this.spriteFileName = spriteFileName;
    }

    /**
     * @return tên hiển thị của quái vật (ví dụ dùng vẽ nhãn trên đầu quái hoặc log)
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * @return tên file ảnh trong thư mục {@code assets/sprites/} (ví dụ {@code "chaser.png"})
     */
    public String getSpriteFileName() {
        return spriteFileName;
    }
}
