package com.snakearena.test;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.entity.*;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.stage.OceanStage;
import com.snakearena.stage.VolcanoStage;
import com.snakearena.world.ChunkManager;
import java.util.ArrayList;
import java.util.List;

/**
 * Kiểm chứng 5 file trọng điểm: PlayerSnake, AISnake, VoidDragonSkills, OceanStage, VolcanoStage.
 */
public class VerifyBalanceAndFixesTest {
    public static void main(String[] args) {
        System.out.println("=== KIEM CHUNG 5 FILE TRONG DIEM ===");

        // 1. PlayerSnake: phun venom / rattle / dash phá ẩn bụi 2.5s
        ChunkManager bushWorld = new ChunkManager(1) {
            @Override public boolean isInsideBush(double x, double y) { return true; }
        };
        ParticleSystem particles = new ParticleSystem();
        FloatingTextManager texts = new FloatingTextManager();
        PlayerSnake player = new PlayerSnake(100, 100);
        player.update(1.0 / 60.0, bushWorld, particles);
        assert player.isHidden() : "Player trong bui phai an nap";
        List<PoisonBolt> bolts = new ArrayList<>();
        boolean shot = player.shootVenomSpit(bolts, texts, particles);
        assert shot : "Phun doc phai thanh cong";
        assert !player.isHidden() : "Phun doc phai mat an ngay lap tuc";
        player.update(1.0, bushWorld, particles);
        assert !player.isHidden() : "Van phai lo dien trong 2.5s";
        player.update(1.6, bushWorld, particles);
        assert player.isHidden() : "Sau 2.5s trong bui phai an lai";
        System.out.println("[PASS] 1. PlayerSnake: Khong con exploit bui + venom");

        // 2. AISnake: scale HP theo level (85 + 25 * (Lv - 1))
        AISnake aiLv1 = new AISnake(0, 0, 1);
        AISnake aiLv5 = new AISnake(0, 0, 5);
        assert aiLv1.getMaxHealth() == 85 : "AI Lv1 phai la 85 HP, got " + aiLv1.getMaxHealth();
        assert aiLv5.getMaxHealth() == 185 : "AI Lv5 phai la 185 HP, got " + aiLv5.getMaxHealth();
        System.out.println("[PASS] 2. AISnake: HP scale chuan 85 (Lv1) -> 185 (Lv5)");

        // 3. VoidDragonSkills: kick hoat skill khi giao tranh
        VoidDragonSkills dragonSkills = new VoidDragonSkills();
        PlayerSnake target = new PlayerSnake(300, 100);
        List<PoisonBolt> bossBolts = new ArrayList<>();
        Camera cam = new Camera(800, 600);
        // Gan (< 115px) -> Wing Gust Knockback
        PlayerSnake closeTarget = new PlayerSnake(180, 100);
        dragonSkills.update(0.1, 100, 100, 0, false, closeTarget, bossBolts, cam, particles, texts);
        assert closeTarget.getHealth() < closeTarget.getMaxHealth() : "Wing Gust phai gay sat thuong khi ap sat";
        // Tam trung -> Breath / Meteor telegraph + fire
        for (int i = 0; i < 60; i++) {
            dragonSkills.update(0.1, 100, 100, 0, false, target, bossBolts, cam, particles, texts);
        }
        assert !bossBolts.isEmpty() : "VoidDragonSkills phai ban ra dan lua sau khi tich luc";
        System.out.println("[PASS] 3. VoidDragonSkills: Wing Gust + Fire Breath / Meteor hoat dong");

        // 4. OceanStage: Map 2 croc count = 5 / 6
        OceanStage ocean = new OceanStage();
        assert ocean.getInitialCrocodiles() == 5 : "Ocean initial crocs phai la 5";
        assert ocean.getTargetCrocodiles() == 6 : "Ocean target crocs phai la 6";
        System.out.println("[PASS] 4. OceanStage: So ca sau Map 2 = 5 (khoi tao) / 6 (toi da)");

        // 5. VolcanoStage: Void Dragon chi unlock o Lv5
        VolcanoStage volcano = new VolcanoStage();
        assert volcano.getBossForLevel(2) == null : "Volcano Lv2 khong duoc spawn Void Dragon";
        assert volcano.getBossForLevel(4) == null : "Volcano Lv4 khong duoc spawn Void Dragon";
        assert volcano.getBossForLevel(5) == Boss.Type.VOID_DRAGON : "Volcano Lv5 phai spawn Void Dragon";
        System.out.println("[PASS] 5. VolcanoStage: Void Dragon chi mo khoa o Lv5");

        System.out.println("=== TAT CA 5 FILE DAT 100% ===");
    }
}
