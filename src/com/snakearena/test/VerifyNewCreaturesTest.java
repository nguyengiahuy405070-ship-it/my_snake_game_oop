package com.snakearena.test;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.entity.Eagle;
import com.snakearena.entity.OceanEcosystem;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.PoisonBolt;
import com.snakearena.entity.VolcanoEcosystem;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.stage.OceanStage;
import com.snakearena.stage.StageRegistry;
import com.snakearena.stage.VolcanoStage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Kiểm thử 6 sinh vật mới:
 * - Map 2 (Đại Dương): ElectricJellyfish, Pufferfish, ReefTurtle
 * - Map 3 (Núi Lửa): MagmaWorm, ObsidianCrab, EmberScarab
 */
public class VerifyNewCreaturesTest {

    private static void check(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("FAILED: " + msg);
        }
    }

    private static void testOceanJellyfishPufferTurtle() {
        OceanStage ocean = (OceanStage) StageRegistry.get(2);
        ocean.resetEcosystem();
        OceanEcosystem eco = ocean.getEcosystem();
        Camera cam = new Camera(800, 600);
        ParticleSystem ps = new ParticleSystem();
        FloatingTextManager ft = new FloatingTextManager();
        List<PoisonBolt> bolts = new ArrayList<>();

        // 1. Sứa Điện: va chạm đốt thân + chống giật đúp + phá giáp suy yếu x1.25 + healOnKill(+8 HP)
        PlayerSnake p = new PlayerSnake(200.0, 0.0);
        p.setEvolutionLevel(2);
        p.activateDash();
        // Đặt một đốt thân chạm vào Sứa (0, 0) trong khi đầu rắn ở xa 200px
        p.getSegments().get(p.getSegments().size() - 1).x = 12.0;
        p.getSegments().get(p.getSegments().size() - 1).y = 0.0;

        OceanEcosystem.ElectricJellyfish jelly = new OceanEcosystem.ElectricJellyfish(0.0, 0.0);
        jelly.setPhaseForTest(OceanEcosystem.ElectricJellyfish.Phase.CHARGING, 0.95);
        eco.getJellyfishes().add(jelly);

        double manaBefore = p.getMana();
        int hpBefore = p.getHealth();
        eco.update(0.016, p, null, bolts, cam, ps, ft);
        check(!p.isDashing(), "Charging ElectricJellyfish must interrupt player Dash even on body segment");
        int expectedShockDmg = p.calcPositionalDamage(Config.OceanCreatures.JELLYFISH_DAMAGE, p.getSegments().size() - 1);
        check(p.getHealth() == hpBefore - expectedShockDmg,
                "Jellyfish shock must deal " + expectedShockDmg + " dmg");
        check(p.getMana() <= manaBefore - Config.OceanCreatures.JELLYFISH_MANA_DRAIN + 1e-6,
                "Jellyfish shock must drain " + Config.OceanCreatures.JELLYFISH_MANA_DRAIN + " mana");
        check(p.getStunTimer() > 0.0, "Jellyfish shock must stun player");

        // Chống giật điện kép khi chuyển sang SHOCKING ngay sau đó trong cùng 1 chu kỳ
        p.update(0.60, new com.snakearena.world.ChunkManager(2), ps); // hết stun, vẫn còn invuln/contactCooldown
        p.getSegments().get(p.getSegments().size() - 1).x = jelly.getX() + 10.0;
        p.getSegments().get(p.getSegments().size() - 1).y = jelly.getY();
        int hpAfterFirstShock = p.getHealth();
        eco.update(0.05, p, null, bolts, cam, ps, ft); // chuyển từ CHARGING -> SHOCKING
        check(p.getHealth() == hpAfterFirstShock,
                "Anti-double-shock must prevent a second shock in the same cycle");

        // Phá giáp bằng Rung Đuôi -> suy yếu 2.2s, không tích điện & nhận sát thương x1.25
        p.teleportTo(jelly.getX() + 20.0, jelly.getY());
        ocean.onPlayerRattleTail(p, p.getX(), p.getY(), 180.0, ps, ft);
        check(!jelly.isShieldActive(), "Rattle tail must break Jellyfish electric shield");
        check(jelly.isWeakened() && Math.abs(jelly.getWeakenedTimer() - 2.2) < 0.05,
                "Jellyfish must enter 2.2s weakened state after Rattle tail");
        check(Math.hypot(jelly.getX(), jelly.getY()) > 80.0, "Rattle tail must knock Jellyfish back");

        int jHpBefore = jelly.getHealth();
        jelly.takeDamage(20, ft, ps);
        check(jHpBefore - jelly.getHealth() == 25,
                "Weakened Jellyfish must take 1.25x damage (20 -> 25), got " + (jHpBefore - jelly.getHealth()));

        jelly.takeDamage(999, ft, ps);
        p.takeEnvironmentalDamage(30);
        int hpPreKill = p.getHealth();
        double manaPreKill = p.getMana();
        int expPreKill = p.getEnergy();
        int kills = eco.update(0.016, p, null, bolts, cam, ps, ft);
        check(kills == 1, "Killing Jellyfish must report 1 kill");
        check(p.getEnergy() == expPreKill + Config.OceanCreatures.JELLYFISH_EXP,
                "Killing Jellyfish must award +" + Config.OceanCreatures.JELLYFISH_EXP + " EXP");
        check(p.getMana() > manaPreKill, "Killing Jellyfish must restore Mana");
        check(p.getHealth() >= hpPreKill + 8, "Killing Jellyfish must heal +8 HP");

        // 2. Cá Nóc Gai: phồng gai phản sát thương + độc
        ocean.resetEcosystem();
        PlayerSnake p2 = new PlayerSnake(60.0, 0.0);
        OceanEcosystem.Pufferfish puff = new OceanEcosystem.Pufferfish(0.0, 0.0);
        eco.getPufferfishes().add(puff);
        eco.update(0.016, p2, null, bolts, cam, ps, ft);
        check(puff.getState() == OceanEcosystem.Pufferfish.State.PUFFING, "Pufferfish starts PUFFING when player < 85px");
        for (int i = 0; i < 40; i++) {
            eco.update(0.02, p2, null, bolts, cam, ps, ft);
        }
        check(puff.getState() == OceanEcosystem.Pufferfish.State.PUFFED, "Pufferfish transitions to PUFFED");
        p2.teleportTo(puff.getX() + 10.0, puff.getY());
        int p2HpBefore = p2.getHealth();
        eco.update(0.016, p2, null, bolts, cam, ps, ft);
        check(p2.getHealth() == p2HpBefore - Config.OceanCreatures.PUFFERFISH_DAMAGE,
                "Puffed Pufferfish reflects spine damage");
        check(p2.isPoisoned(), "Puffed Pufferfish inflicts poison");

        // 3. Rùa Biển Giáp San Hô: bán kính 115px, bảo vệ cả đốt thân rắn khỏi Hải Âu & kháng 50% dòng chảy
        ocean.resetEcosystem();
        check(Math.abs(Config.OceanCreatures.TURTLE_AURA_RADIUS - 115.0) < 1e-6,
                "TURTLE_AURA_RADIUS must be 115.0");
        PlayerSnake p3 = new PlayerSnake(140.0, 0.0); // Đầu rắn ở cách Rùa 140px (> 115px)
        p3.useMana(50.0);
        p3.takeDamage(30, null);
        // Reset miễn thương 1.2s để test Eagle rồi đặt lại vị trí + đốt đuôi nằm trong bán kính 115px
        p3.update(1.3, new com.snakearena.world.ChunkManager(2), ps);
        p3.teleportTo(140.0, 0.0);
        p3.getSegments().get(p3.getSegments().size() - 1).x = 95.0; // Đốt thân nằm trong 115px!
        p3.getSegments().get(p3.getSegments().size() - 1).y = 0.0;
        OceanEcosystem.ReefTurtle turtle = new OceanEcosystem.ReefTurtle(0.0, 0.0);
        eco.getTurtles().add(turtle);

        double m3Before = p3.getMana();
        eco.update(0.5, p3, null, bolts, cam, ps, ft);
        check(turtle.isPlayerInAura(), "Turtle aura (115px) must detect snake body segment at 95px");
        check(p3.getMana() >= m3Before + 4.5, "ReefTurtle must boost Mana regen (+10 MP/s)");
        check(p3.hasTurtleCurrentResist(), "ReefTurtle aura must grant 50% current resistance");
        check(Math.abs(ocean.getAerialDamageMultiplier(p3) - Config.OceanCreatures.TURTLE_AERIAL_DAMAGE_MULT) < 1e-6,
                "ReefTurtle aura must reduce aerial damage by 25% even when only body segment is inside");

        Eagle seagull = new Eagle(p3.getX(), p3.getY(), 2);
        int hpPreEagle = p3.getHealth();
        for (int i = 0; i < 180 && seagull.isAlive(); i++) {
            seagull.update(0.02, Collections.singletonList(p3), Collections.emptyList(), p3, cam, ps, ft);
        }
        int expectedDmg = (int) Math.round(Config.Ecosystem.EAGLE_DAMAGE * Config.OceanCreatures.TURTLE_AERIAL_DAMAGE_MULT);
        check(p3.getHealth() == hpPreEagle - expectedDmg,
                "Seagull damage inside Turtle aura must be " + expectedDmg + " (got diff=" + (hpPreEagle - p3.getHealth()) + ")");

        ocean.resetEcosystem();
        System.out.println("[PASS] Test 1: OceanEcosystem (Jellyfish, Pufferfish, ReefTurtle) verified");
    }

    private static void testVolcanoWormCrabScarab() {
        VolcanoStage volcano = (VolcanoStage) StageRegistry.get(3);
        volcano.resetEcosystem();
        VolcanoEcosystem eco = volcano.getEcosystem();
        Camera cam = new Camera(800, 600);
        ParticleSystem ps = new ParticleSystem();
        FloatingTextManager ft = new FloatingTextManager();
        List<PoisonBolt> bolts = new ArrayList<>();

        // 1. Sâu Dung Nham: HIDDEN -> TELEGRAPH -> bắn lửa -> EXPOSED -> bị hạ bởi Q
        PlayerSnake p = new PlayerSnake(100.0, 0.0);
        VolcanoEcosystem.MagmaWorm worm = new VolcanoEcosystem.MagmaWorm(0.0, 0.0);
        eco.getWorms().add(worm);
        eco.update(0.016, p, null, bolts, null, cam, ps, ft);
        check(worm.getPhase() == VolcanoEcosystem.MagmaWorm.Phase.TELEGRAPH, "MagmaWorm enters TELEGRAPH when player < 160px");
        for (int i = 0; i < 50; i++) {
            eco.update(0.02, p, null, bolts, null, cam, ps, ft);
            if (worm.getPhase() == VolcanoEcosystem.MagmaWorm.Phase.EXPOSED) break;
        }
        check(worm.getPhase() == VolcanoEcosystem.MagmaWorm.Phase.EXPOSED, "MagmaWorm surfaces to EXPOSED");
        check(bolts.size() == 1 && bolts.get(0).isHostileToPlayer(), "MagmaWorm fires 1 hostile fireball");

        // 2. Cua Đá Hắc Diện: giáp trước giảm 55% + GUARD chặn đạn Boss; đánh sau lưng 1.25x; Rung Đuôi lật ngửa
        volcano.resetEcosystem();
        VolcanoEcosystem.ObsidianCrab crab = new VolcanoEcosystem.ObsidianCrab(0.0, 0.0);
        crab.setAngle(0.0); // Quay mặt về hướng +X
        eco.getCrabs().add(crab);

        int frontDmg = crab.takeDirectionalDamage(40, 50.0, 0.0, false, ft, ps);
        check(frontDmg == 18, "ObsidianCrab front armor must reduce 40 dmg by 55% to 18, got " + frontDmg);
        check(crab.isGuarding(), "Front hit puts ObsidianCrab into GUARD state");
        check(volcano.blocksHostileProjectile(10.0, 0.0), "Guarding ObsidianCrab blocks hostile Boss projectiles");

        crab.setStateForTest(VolcanoEcosystem.ObsidianCrab.State.CHASE, 0.0);
        int backDmg = crab.takeDirectionalDamage(40, -50.0, 0.0, false, ft, ps);
        check(backDmg == 50, "ObsidianCrab back hit must deal 1.25x (50 dmg), got " + backDmg);

        volcano.onPlayerRattleTail(p, 20.0, 0.0, 180.0, ps, ft);
        check(crab.isFlipped(), "Rattle tail must flip ObsidianCrab upside down");

        // 3. Bọ Cánh Cứng Lửa quanh hố thiên thạch
        volcano.resetEcosystem();
        PlayerSnake pScarab = new PlayerSnake(0.0, 0.0);
        pScarab.takeDamage(20, null);
        pScarab.useMana(40.0);
        eco.spawnScarabClusterAt(0.0, 0.0, 2);
        check(eco.getScarabs().size() == 2, "spawnScarabClusterAt spawns 2 EmberScarabs");
        pScarab.teleportTo(eco.getScarabs().get(0).getX(), eco.getScarabs().get(0).getY());

        int hpPre = pScarab.getHealth();
        double mpPre = pScarab.getMana();
        int expPre = pScarab.getEnergy();
        eco.update(0.016, pScarab, null, bolts, null, cam, ps, ft);
        check(pScarab.getHealth() > hpPre && pScarab.getMana() > mpPre && pScarab.getEnergy() > expPre,
                "Eating EmberScarab must restore HP, Mana and grant EXP");

        volcano.resetEcosystem();
        System.out.println("[PASS] Test 2: VolcanoEcosystem (MagmaWorm, ObsidianCrab, EmberScarab) verified");
    }

    public static void main(String[] args) {
        testOceanJellyfishPufferTurtle();
        testVolcanoWormCrabScarab();
        System.out.println("ALL NEW CREATURES TESTS PASSED!");
        System.exit(0);
    }
}
