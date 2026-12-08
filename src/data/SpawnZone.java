package data;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Định nghĩa một khu vực sinh quái cố định trên bản đồ: tâm {@code (centerX, centerY)},
 * bán kính khu vực {@code zoneRadius}, tầm phát hiện {@code aggroRadius}, tầm quay về
 * {@code leashRadius}, mốc {@code triggerWave} và số lượng cố định cho từng {@link MonsterType}.
 */
public final class SpawnZone {

    private final String zoneName;
    private final double centerX;
    private final double centerY;
    private final double zoneRadius;
    private final double aggroRadius;
    private final double leashRadius;
    private final int triggerWave;
    private final Map<MonsterType, Integer> quotas;

    public SpawnZone(
            String zoneName,
            double centerX,
            double centerY,
            double zoneRadius,
            double aggroRadius,
            double leashRadius,
            int triggerWave,
            Map<MonsterType, Integer> quotas) {
        if (zoneRadius <= 0.0) {
            throw new IllegalArgumentException("zoneRadius phai duong: " + zoneRadius);
        }
        if (aggroRadius < 0.0) {
            throw new IllegalArgumentException("aggroRadius khong duoc am: " + aggroRadius);
        }
        if (triggerWave < 1) {
            throw new IllegalArgumentException("triggerWave phai >= 1: " + triggerWave);
        }
        if (quotas == null || quotas.isEmpty()) {
            throw new IllegalArgumentException("quotas cua SpawnZone khong duoc rong");
        }

        EnumMap<MonsterType, Integer> copy = new EnumMap<>(MonsterType.class);
        for (Map.Entry<MonsterType, Integer> entry : quotas.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null || entry.getValue() <= 0) {
                throw new IllegalArgumentException("Quota khong hop le trong SpawnZone: " + entry);
            }
            copy.put(entry.getKey(), entry.getValue());
        }

        this.zoneName = (zoneName == null || zoneName.trim().isEmpty()) ? "Zone" : zoneName;
        this.centerX = centerX;
        this.centerY = centerY;
        this.zoneRadius = zoneRadius;
        this.aggroRadius = aggroRadius;
        this.leashRadius = Math.max(0.0, leashRadius);
        this.triggerWave = triggerWave;
        this.quotas = Collections.unmodifiableMap(copy);
    }

    /**
     * Tạo Builder để khai báo khu vực sinh quái theo chuỗi.
     */
    public static Builder builder(String zoneName, double centerX, double centerY, double zoneRadius) {
        return new Builder(zoneName, centerX, centerY, zoneRadius);
    }

    public static final class Builder {
        private final String zoneName;
        private final double centerX;
        private final double centerY;
        private final double zoneRadius;
        private double aggroRadius = 220.0;
        private double leashRadius = 0.0;
        private int triggerWave = 1;
        private final EnumMap<MonsterType, Integer> quotas = new EnumMap<>(MonsterType.class);

        private Builder(String zoneName, double centerX, double centerY, double zoneRadius) {
            this.zoneName = zoneName;
            this.centerX = centerX;
            this.centerY = centerY;
            this.zoneRadius = zoneRadius;
        }

        /** Tầm phát hiện nhân vật của quái canh khu vực này (pixel). */
        public Builder aggroRadius(double aggroRadius) {
            this.aggroRadius = aggroRadius;
            return this;
        }

        /** Tầm truy đuổi tối đa tính từ chốt ({@code 0.0} = đã phát hiện thì đuổi mãi). */
        public Builder leashRadius(double leashRadius) {
            this.leashRadius = leashRadius;
            return this;
        }

        /** Số Wave kích hoạt khu vực này (mặc định Wave 1). */
        public Builder triggerWave(int triggerWave) {
            this.triggerWave = triggerWave;
            return this;
        }

        /** Thêm số lượng cố định của một loại quái vào khu vực. */
        public Builder add(MonsterType type, int count) {
            if (type != null && count > 0) {
                int current = quotas.containsKey(type) ? quotas.get(type) : 0;
                quotas.put(type, current + count);
            }
            return this;
        }

        public SpawnZone build() {
            return new SpawnZone(
                    zoneName, centerX, centerY, zoneRadius,
                    aggroRadius, leashRadius, triggerWave, quotas
            );
        }
    }

    public String getZoneName() {
        return zoneName;
    }

    public double getCenterX() {
        return centerX;
    }

    public double getCenterY() {
        return centerY;
    }

    public double getZoneRadius() {
        return zoneRadius;
    }

    public double getAggroRadius() {
        return aggroRadius;
    }

    public double getLeashRadius() {
        return leashRadius;
    }

    public int getTriggerWave() {
        return triggerWave;
    }

    public Map<MonsterType, Integer> getQuotas() {
        return quotas;
    }

    /**
     * @return tổng số lượng quái cố định thuộc khu vực này
     */
    public int getTotalMonsterCount() {
        int total = 0;
        for (int count : quotas.values()) {
            total += count;
        }
        return total;
    }
}
