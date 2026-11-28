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

    /** Thắng màn khi tất cả boss của màn đã bị hạ gục. */
    public boolean isCleared(Set<Boss.Type> defeated) {
        for (Boss.Type t : getBosses()) {
            if (!defeated.contains(t)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        return "Stage " + getId() + ": " + getName();
    }
}
