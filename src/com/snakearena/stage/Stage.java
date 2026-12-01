package com.snakearena.stage;

import com.snakearena.entity.Boss;
import java.awt.Color;
import java.util.Set;

/**
 * Lớp trừu tượng đại diện cho MỘT MÀN CHƠI (map).
 *
 * Mỗi map là một lớp con (ForestStage, OceanStage, VolcanoStage, ...).
 * Mã nguồn game KHÔNG được viết thêm "if (stageId == ...)" nữa,
 * mà phải gọi các hàm của lớp này: stage.getBackgroundColor(), stage.isWaterWorld(), ...
 * (Đây chính là đa hình - polymorphism).
 *
 * Muốn thêm một map mới:
 *   1. Tạo lớp con extends Stage trong package này.
 *   2. Đăng ký nó trong StageRegistry.
 */
public abstract class Stage {

    // ===== Thông tin chung =====

    /** Số thứ tự màn (1, 2, 3, ...). Cũng là hạt giống sinh địa hình. */
    public abstract int getId();

    /** Tên ngắn của màn, ví dụ "Thảo Nguyên". */
    public abstract String getName();

    /** Mô tả ngắn gọn về đặc trưng của màn (hiện trên thẻ chọn map). */
    public abstract String getDescription();

    /** Nhãn độ khó, ví dụ: "Dễ", "Trung bình", "Khó". */
    public abstract String getDifficultyLabel();

    /** Số sao độ khó (1 đến 3) để UI vẽ biểu tượng sao. */
    public abstract int getDifficultyStars();

    /** Tóm tắt điều kiện thắng để người chơi biết mục tiêu ngay từ đầu. */
    public abstract String getObjectiveSummary();

    /** Cho phép chọn ở màn hình chọn map hay chưa (map chưa xong thì trả về false). */
    public boolean isPlayable() {
        return true;
    }

    // ===== Môi trường / sinh thái =====

    /** Hệ sinh thái của màn, dùng để lọc boss hợp lệ. */
    public abstract Boss.BiomeType getBiome();

    /** Màu nền dùng khi vẽ. */
    public abstract Color getBackgroundColor();

    /** Màu nhấn của màn (viền HUD, hiệu ứng chiến thắng). */
    public abstract Color getAccentColor();

    /** true nếu cả màn là thế giới nước (con mồi chỉ bơi dưới nước). */
    public abstract boolean isWaterWorld();

    /** true nếu màn có hồ nước xen kẽ đất liền (ví dụ Map 1). */
    public boolean hasLakes() {
        return false;
    }

    /** true nếu màn có thảm cỏ và hoa dại đồng nội (ví dụ Map 1). */
    public boolean hasMeadowVegetation() {
        return false;
    }

    /** true nếu màn có bụi rậm lớn che tầm nhìn (COVER_BUSH). */
    public boolean hasCoverBushes() {
        return false;
    }

    /** true nếu màn có vùng dòng chảy (CurrentZone). */
    public boolean hasCurrentZones() {
        return false;
    }

    /** true nếu màn có vũng/dải dung nham (VolcanoStage). */
    public boolean hasLava() {
        return false;
    }

    // ===== Sinh vật =====

    /** Số cá sấu có mặt lúc bắt đầu màn. */
    public abstract int getInitialCrocodiles();

    /** Số cá sấu tối đa được duy trì trong lúc chơi. */
    public abstract int getTargetCrocodiles();

    /** Cảnh báo hiện khi kẻ săn mồi trên không khóa mục tiêu. */
    public abstract String getAerialWarning();

    /** Màu của dòng cảnh báo trên. */
    public abstract Color getAerialWarningColor();

    // ===== Boss & điều kiện thắng =====

    /** Danh sách boss thuộc màn này (cũng là danh sách phải hạ gục để thắng). */
    public abstract Boss.Type[] getBosses();

    /** Boss xuất hiện khi người chơi đạt cấp level (null = chưa có boss). */
    public abstract Boss.Type getBossForLevel(int level);

    /** Dòng chữ hiện ra khi thắng màn. */
    public abstract String getVictoryMessage();

    /** Boss có được phép xuất hiện ở màn này không. */
    public boolean isBossAllowed(Boss.Type type) {
        return type != null && Boss.getBiomeForType(type) == getBiome();
    }

    /** Tổng số boss cần hạ gục để qua màn. */
    public int getTotalBossCount() {
        return getBosses().length;
    }

    /** Đếm số boss của màn này đã bị hạ gục. */
    public int getDefeatedBossCount(Set<Boss.Type> defeated) {
        if (defeated == null) return 0;
        int count = 0;
        for (Boss.Type t : getBosses()) {
            if (defeated.contains(t)) {
                count++;
            }
        }
        return count;
    }

    /** Tỷ lệ hoàn thành màn chơi từ 0.0 đến 1.0 (dùng để vẽ thanh tiến độ). */
    public double getProgressRatio(Set<Boss.Type> defeated) {
        int total = getTotalBossCount();
        if (total == 0) return 1.0;
        return (double) getDefeatedBossCount(defeated) / total;
    }

    /** Chuỗi hiển thị tiến độ ngắn gọn trên HUD, ví dụ: "Mục tiêu Boss: 1/2". */
    public String getProgressText(Set<Boss.Type> defeated) {
        return "Boss: " + getDefeatedBossCount(defeated) + "/" + getTotalBossCount();
    }

    /** Thắng màn khi tất cả boss của màn đã bị hạ gục. */
    public boolean isCleared(Set<Boss.Type> defeated) {
        if (defeated == null) return false;
        for (Boss.Type t : getBosses()) {
            if (!defeated.contains(t)) {
                return false;
            }
        }
        return true;
    }
    /** Đường dẫn nhạc nền của map. */
    public String getBackgroundMusicPath() {
        return null;
    }
    @Override
    public String toString() {
        return "Stage " + getId() + ": " + getName();
    }
}