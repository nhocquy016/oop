package data;

// Các loại quái vật trong game, kèm tên hiển thị và tên file ảnh ở assets/sprites/
public enum MonsterType {
    CHASER("Frost Walker", "chaser.png"),       // Quái cận chiến thường: đuổi thẳng theo người chơi
    RUNNER("Ice Wolf", "runner.png"),           // Quái chạy nhanh, máu mỏng: đi theo bầy ép góc
    TANK("Snow Golem", "tank.png"),             // Quái trâu bò: máu nhiều, đi chậm, đánh đau
    RANGED("Ice Mage", "ranged.png"),           // Quái đánh xa: giữ khoảng cách và bắn đạn
    FROST_BOSS("Winter Lord", "frost_boss.png");// Boss mùa đông: máu to, đổi pha khi mất máu và gọi đệ

    private final String displayName;
    private final String spriteFileName;

    MonsterType(String displayName, String spriteFileName) {
        this.displayName = displayName;
        this.spriteFileName = spriteFileName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getSpriteFileName() {
        return spriteFileName;
    }
}
