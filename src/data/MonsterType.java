package data;

/**
 * Định danh tất cả các chủng loại quái vật trong Winter Survivors,
 * kèm tên hiển thị và tên file sprite tương ứng trong {@code assets/sprites/}.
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
