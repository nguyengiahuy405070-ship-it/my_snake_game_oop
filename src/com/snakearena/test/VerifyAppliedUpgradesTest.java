package com.snakearena.test;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.core.EnvironmentHazards;
import com.snakearena.core.FastNoise;
import com.snakearena.entity.*;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.BubbleVent;
import com.snakearena.world.ChunkManager;
import com.snakearena.world.CurrentField;
import com.snakearena.world.CurrentZone;
import com.snakearena.world.ThermalVent;
import java.util.ArrayList;
import java.util.List;

/**
 * Kiểm chứng các nâng cấp mới áp dụng:
 * 1. PlayerSnake.revealFor(2.5) chống exploit núp bụi + bắn độc
 * 2. AISnake scale HP theo level + thể lực truy đuổi + bodyHitCooldown
 * 3. BubbleVent (tăng tốc + hồi Stamina) & ThermalVent (chu kỳ cảnh báo/phun nhiệt)
 * 4. Whirlpool (xoáy nước) trong CurrentField
 * 5. VOID_DRAGON Wing Gust Knockback
 */
public class VerifyAppliedUpgradesTest {
    public static void main(String[] args) {
        ParticleSystem particles = new ParticleSystem();
        FloatingTextManager texts = new FloatingTextManager();
        Camera cam = new Camera(800, 600);

        // 1. PlayerSnake revealFor(2.5)
        ChunkManager bushWorld = new ChunkManager(1) {
            @Override public boolean isInsideBush(double x, double y) { return true; }
        };
        PlayerSnake player = new PlayerSnake(100, 100);
        player.update(1.0 / 60.0, bushWorld, particles);
        assert player.isHidden() : "Player trong bui phai an nap";
        List<PoisonBolt> bolts = new ArrayList<>();
        assert player.shootVenomSpit(bolts, texts, particles) : "Phun doc phai thanh cong";
        assert !player.isHidden() : "Phun doc phai lo dien ngay lap tuc";
        player.update(1.0, bushWorld, particles);
        assert !player.isHidden() : "Van phai lo dien trong 2.5s";
        player.update(1.6, bushWorld, particles);
        assert player.isHidden() : "Sau 2.5s trong bui phai an lai";
        System.out.println("[PASS] 1. PlayerSnake: revealFor(2.5) chong exploit bui + venom");

        // 2. AISnake scale HP theo level
        AISnake ai1 = new AISnake(0, 0, 1);
        AISnake ai5 = new AISnake(0, 0, 5);
        assert ai1.getMaxHealth() == Config.SnakeConfig.AI_SNAKE_MAX_HP : "AI Lv1 phai la 85 HP";
        assert ai5.getMaxHealth() == Config.SnakeConfig.AI_SNAKE_MAX_HP + 100 : "AI Lv5 phai la 185 HP";
        assert ai1.canTakeBodyHit() : "BodyHitCooldown ban dau phai san sang";
        ai1.triggerBodyHitCooldown();
        assert !ai1.canTakeBodyHit() : "Sau triggerBodyHitCooldown phai co cooldown";
        System.out.println("[PASS] 2. AISnake: HP scale (85 -> 185) & bodyHitCooldown");

        // 3. BubbleVent & ThermalVent
        BubbleVent bv = new BubbleVent(200, 200, 0.0);
        assert bv.contains(210, 200) : "BubbleVent phai chua diem trong ban kinh 32px";
        assert !bv.contains(250, 200) : "BubbleVent khong chua diem ngoai ban kinh";

        ThermalVent tv = new ThermalVent(300, 300, 0.0);
        assert !tv.isTelegraphing() && !tv.isErupting() : "0s phai o trang thai nghi";
        tv.update(3.6);
        assert tv.isTelegraphing() && !tv.isErupting() : "3.6s phai o trang thai canh bao";
        tv.update(1.0);
        assert tv.isErupting() : "4.6s phai o trang thai phun nhiet";

        ChunkManager ventWorld = new ChunkManager(3) {
            @Override public boolean isOnLava(double x, double y) { return false; }
            @Override public boolean isOnActiveThermalVent(double x, double y) { return true; }
        };
        PlayerSnake burnTarget = new PlayerSnake(300, 300);
        int hpBefore = burnTarget.getHealth();
        EnvironmentHazards.applyLavaHazard(burnTarget, Config.Terrain.THERMAL_VENT_TICK_INTERVAL + 0.01,
                true, ventWorld, particles, texts);
        assert burnTarget.getHealth() == hpBefore - Config.Terrain.THERMAL_VENT_DAMAGE
                : "ThermalVent phun nhiet phai gay sat thuong";
        System.out.println("[PASS] 3. BubbleVent & ThermalVent hoat dong chuan");

        // 4. Whirlpool trong CurrentField
        FastNoise noise = new FastNoise(Config.World.SEED);
        boolean foundWhirlpool = false;
        for (int gx = -2000; gx <= 2000 && !foundWhirlpool; gx += 128) {
            for (int gy = -2000; gy <= 2000 && !foundWhirlpool; gy += 128) {
                CurrentZone z = CurrentField.sampleAt(gx + 30.0, gy + 30.0, noise);
                if (z != null && z.isWhirlpool()) {
                    foundWhirlpool = true;
                }
            }
        }
        assert foundWhirlpool : "CurrentField phai sinh duoc it nhat 1 xoáy nước (Whirlpool)";
        System.out.println("[PASS] 4. CurrentField: Whirlpool duoc sinh & nhan dien");

        // 5. VOID_DRAGON Wing Gust Knockback
        Boss dragon = new Boss(Boss.Type.VOID_DRAGON, 100, 100);
        PlayerSnake closePlayer = new PlayerSnake(160, 100);
        VolcanoBossSkills.State vState = new VolcanoBossSkills.State();
        int pHp = closePlayer.getHealth();
        boolean gusted = VolcanoBossSkills.tryCastWingGust(dragon, closePlayer, vState, 0.016, false, cam, particles, texts);
        assert gusted : "Wing Gust phai kich hoat khi ap sat < 115px";
        assert closePlayer.getHealth() == pHp - 22 : "Wing Gust phai gay 22 sat thuong";
        assert closePlayer.getX() > 160.0 : "Wing Gust phai day lui nguoi choi ra xa";
        System.out.println("[PASS] 5. VOID_DRAGON: Wing Gust Knockback hoat dong chuan");

        System.out.println("ALL APPLIED UPGRADES TESTS PASSED!");
    }
}
