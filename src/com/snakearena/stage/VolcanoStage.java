package com.snakearena.stage;

import com.snakearena.entity.Boss;
import java.awt.Color;

/**
 * Màn 3: Núi Lửa.
 * TRẠNG THÁI: KHUNG RỖNG (chưa chơi được). isPlayable() = false nên chưa hiện ở màn chọn map.
 * Cả nhóm sẽ hoàn thiện dần: địa hình, hiệu ứng, sinh vật, giao diện.
 * Khi xong, đổi isPlayable() thành true.
 */
public class VolcanoStage extends Stage {

    @Override public int getId() { return 3; }
    @Override
    public String getBackgroundMusicPath() {
        return "/audio/volcano.wav";
    }
    @Override public String getName() { return "Núi Lửa"; }
    @Override public String getDescription() {
        return "Vùng đất dung nham rực lửa và sào huyệt của Rồng Hư Không.";
    }
    @Override public String getDifficultyLabel() { return "Khó"; }
    @Override public int getDifficultyStars() { return 3; }
    @Override public String getObjectiveSummary() {
        return "Sống sót qua dung nham & hạ Rồng Hư Không (Lv2+)";
    }
    @Override public boolean isPlayable() { return true; }

    @Override public Boss.BiomeType getBiome() { return Boss.BiomeType.VOLCANO; }
    @Override public Color getBackgroundColor() { return new Color(69, 26, 3); }
    @Override public Color getAccentColor() { return new Color(249, 115, 22); }
    @Override public boolean isWaterWorld() { return false; }
    @Override public boolean hasLava() { return true; }

    @Override public int getInitialCrocodiles() { return 0; }
    @Override public int getTargetCrocodiles() { return 0; }

    @Override public String getAerialWarning() { return "⚠ THIÊN THẠCH ĐANG LAO XUỐNG!"; }
    @Override public Color getAerialWarningColor() { return new Color(239, 68, 68); }

    @Override public Boss.Type[] getBosses() {
        return new Boss.Type[] { Boss.Type.VOID_DRAGON };
    }

    @Override public Boss.Type getBossForLevel(int level) {
        return (level >= 2) ? Boss.Type.VOID_DRAGON : null;
    }

    @Override public String getVictoryMessage() {
        return "★ CHIẾN THẮNG MÀN 3! BÁ CHỦ NÚI LỬA! ★";
    }
}