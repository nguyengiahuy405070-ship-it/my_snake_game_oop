package com.snakearena.stage;

import com.snakearena.core.Camera;
import com.snakearena.entity.Boss;
import com.snakearena.render.atmosphere.AtmosphereEffect;
import com.snakearena.render.atmosphere.NoAtmosphere;
import com.snakearena.entity.Crocodile;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.PoisonBolt;
import com.snakearena.entity.Prey;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.ChunkManager;
import com.snakearena.world.MeteorManager;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.List;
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

    /** true nếu màn có ốc đảo tinh thể / bụi rêu hồi máu ẩn nấp đặc trưng Núi Lửa (VOLCANO_SHELTER). */
    public boolean hasVolcanoShelters() {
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

    /** true nếu màn có thiên thạch rơi theo chu kỳ (VolcanoStage). */
    public boolean hasMeteors() {
        return false;
    }

    /** true nếu màn có kẻ săn mồi trên không (Đại bàng / Hải âu). */
    public boolean hasAerialPredator() {
        return !hasMeteors();
    }

    /** true nếu sinh vật bản địa của màn miễn nhiễm sát thương dung nham. */
    public boolean areNativeCreaturesLavaImmune() {
        return false;
    }

    /** Hệ số nhân EXP con mồi của màn chơi. */
    public double getPreyExpMultiplier() {
        return 1.0;
    }

    /** PHẦN 3: hiệu ứng thời tiết / bầu không khí của màn. Mặc định: không có. */
    public AtmosphereEffect createAtmosphere() {
        return new NoAtmosphere();
    }
    // ===== Sinh vật =====

    /** Danh sách loài con mồi hợp lệ của màn chơi. */
    public Prey.Type[] getPreyTypes() {
        return new Prey.Type[] {
            Prey.Type.MOUSE,
            Prey.Type.FROG,
            Prey.Type.BUTTERFLY,
            Prey.Type.RABBIT
        };
    }

    /** Tạo một con mồi phù hợp với sinh thái của màn tại tọa độ (x, y). */
    public Prey createPrey(double x, double y) {
        double roll = Math.random();
        Prey.Type type;
        int foodVal, energyVal;
        double speed, fleeR;

        if (roll < 0.35) {
            type = Prey.Type.MOUSE; foodVal = 10; energyVal = 3; speed = 55.0; fleeR = 140.0;
        } else if (roll < 0.65) {
            type = Prey.Type.FROG; foodVal = 15; energyVal = 3; speed = 40.0; fleeR = 120.0;
        } else if (roll < 0.85) {
            type = Prey.Type.BUTTERFLY; foodVal = 12; energyVal = 3; speed = 45.0; fleeR = 100.0;
        } else {
            type = Prey.Type.RABBIT; foodVal = 20; energyVal = 4; speed = 75.0; fleeR = 180.0;
        }

        Prey prey = new Prey(x, y, type, foodVal, energyVal, speed, fleeR);
        if (isWaterWorld()) {
            prey.setWaterOnly(true);
        }
        return prey;
    }

    /** Loài quái săn mồi tầm trung đặc trưng của màn chơi. */
    public Crocodile.Species getPredatorSpecies() {
        return Crocodile.Species.SWAMP_CROCODILE;
    }

    /** true nếu quái săn mồi tầm trung spawn trong nước (Cá sấu); false nếu đi trên cạn/dung nham (Bọ cạp lửa). */
    public boolean isPredatorAquatic() {
        return true;
    }

    /** Tạo quái săn mồi tầm trung tại tọa độ (x, y). */
    public Crocodile createPredator(double x, double y) {
        return new Crocodile(x, y, getPredatorSpecies());
    }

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
    /** Hook sinh thái đặc trưng theo màn chơi (Sứa/Cá nóc/Rùa ở Map 2; Sâu/Cua/Bọ ở Map 3). */
    public void resetEcosystem() {}

    public int updateEcosystem(double dt, PlayerSnake player, ChunkManager world,
                               List<PoisonBolt> projectiles, MeteorManager meteorManager,
                               Camera camera, ParticleSystem particles, FloatingTextManager texts) {
        return 0;
    }

    public void renderEcosystem(Graphics2D g, Camera camera, PlayerSnake player, double time) {}

    public void onPlayerRattleTail(PlayerSnake player, double originX, double originY, double radius,
                                   ParticleSystem particles, FloatingTextManager texts) {}

    public double getAerialDamageMultiplier(PlayerSnake player) {
        return 1.0;
    }

    public boolean blocksHostileProjectile(double x, double y) {
        return false;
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