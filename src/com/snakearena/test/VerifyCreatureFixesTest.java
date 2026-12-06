package com.snakearena.test;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.core.GamePanel;
import com.snakearena.entity.AISnake;
import com.snakearena.entity.Boss;
import com.snakearena.entity.Crocodile;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.entity.PoisonBolt;
import com.snakearena.render.AssetManager;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.LayeredRenderer;
import com.snakearena.render.OceanEcosystemRenderer;
import com.snakearena.render.ParticleSystem;
import com.snakearena.render.VoidDragonAnimations;
import com.snakearena.stage.Stage;
import com.snakearena.stage.StageRegistry;
import com.snakearena.world.Chunk;
import com.snakearena.world.ChunkManager;
import com.snakearena.world.MeteorManager;
import com.snakearena.world.WorldProp;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Kiểm thử các bản sửa lỗi Giai đoạn 1 và nâng cấp Quái/Boss Giai đoạn 2 (Phương án A).
 */
public class VerifyCreatureFixesTest {

    private static void check(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("FAILED: " + msg);
        }
    }

    private static void setField(Object target, String name, Object val) throws Exception {
        Class<?> c = target.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                f.set(target, val);
                return;
            } catch (NoSuchFieldException ignored) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static Object getField(Object target, String name) throws Exception {
        Class<?> c = target.getClass();
        while (c != null) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(target);
            } catch (NoSuchFieldException ignored) {
                c = c.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static void testVolcanoStageOptionAAndVictory() throws Exception {
        Stage volcano = StageRegistry.get(3);
        check(volcano.getBossForLevel(2) == null, "Option A: VolcanoStage Lv.2 must not spawn VOID_DRAGON");
        check(volcano.getBossForLevel(3) == Boss.Type.VOID_DRAGON, "Option A: VolcanoStage Lv.3 must spawn VOID_DRAGON");
        check(Boss.getBossForStageLevel(3, 2) == null, "Option A: Boss.getBossForStageLevel(3, 2) == null");
        check(Boss.getBossForStageLevel(3, 3) == Boss.Type.VOID_DRAGON, "Option A: Boss.getBossForStageLevel(3, 3) == VOID_DRAGON");

        Boss dragon = new Boss(Boss.Type.VOID_DRAGON, 0, 0);
        check(dragon.getMaxHealth() == Config.BossConfig.VOID_DRAGON_MAX_HP,
                "Option A: VOID_DRAGON HP should match Config, got " + dragon.getMaxHealth());
        check(Config.BossConfig.VOID_DRAGON_DAMAGE == 40, "Option A: VOID_DRAGON damage should be 40");
        check(volcano.isCleared(EnumSet.of(Boss.Type.VOID_DRAGON)), "VolcanoStage cleared when VOID_DRAGON defeated");

        GamePanel gp = new GamePanel();
        try {
            gp.startStage(3);
            Method getDefeated = GamePanel.class.getDeclaredMethod("getDefeatedBosses");
            getDefeated.setAccessible(true);
            Method isDefOrActive = GamePanel.class.getDeclaredMethod("isBossDefeatedOrActive", Boss.Type.class);
            isDefOrActive.setAccessible(true);

            setField(gp, "voidDragonDefeated", true);
            @SuppressWarnings("unchecked")
            Set<Boss.Type> defeated = (Set<Boss.Type>) getDefeated.invoke(gp);
            check(defeated.contains(Boss.Type.VOID_DRAGON), "GamePanel.getDefeatedBosses must track VOID_DRAGON");
            check(volcano.isCleared(defeated), "VolcanoStage.isCleared must pass with GamePanel defeated set");
            check((Boolean) isDefOrActive.invoke(gp, Boss.Type.VOID_DRAGON), "VOID_DRAGON must not respawn after defeat");
        } finally {
            gp.stopGameLoop();
        }
        System.out.println("[PASS] Test 1: VolcanoStage Option A & VOID_DRAGON victory tracking");
    }

    private static void testDashHitsOncePerDash() {
        PlayerSnake player = new PlayerSnake(0, 0);
        player.setEvolutionLevel(2);
        Boss bear = new Boss(Boss.Type.BEAR, 10, 0);
        Crocodile croc = new Crocodile(15, 0);

        check(player.activateDash(), "Player Lv.2 must be able to Dash");
        check(player.tryRegisterDashHit(bear), "First dash hit against Boss must register");
        check(!player.tryRegisterDashHit(bear), "Second frame in same Dash must NOT hit Boss again");
        check(player.tryRegisterDashHit(croc), "Same Dash can still hit a different Crocodile once");
        check(!player.tryRegisterDashHit(croc), "Second frame in same Dash must NOT hit same Crocodile again");

        player.setDashing(false);
        check(!player.tryRegisterDashHit(bear), "Cannot register dash hit when not dashing");
        System.out.println("[PASS] Test 2: Dash registers hit once per target per Dash");
    }

    private static void testCrocodileDotKillAndWallCollision() throws Exception {
        Crocodile scorp = new Crocodile(0, 0, Crocodile.Species.MAGMA_SCORPION);
        check(scorp.getMaxHealth() == Config.CreatureBalance.MAGMA_SCORPION_MAX_HP,
                "MAGMA_SCORPION HP must match Config.CreatureBalance");
        check(!scorp.isExpAwarded(), "New Crocodile/Scorpion expAwarded starts false");

        PlayerSnake dummy = new PlayerSnake(900, 900);
        Camera cam = new Camera(800, 600);
        ParticleSystem ps = new ParticleSystem();
        FloatingTextManager ft = new FloatingTextManager();
        scorp.takeDamage(scorp.getMaxHealth() - 5, ft, ps);
        scorp.inflictPoison(2.0, 10);
        for (int i = 0; i < 20 && scorp.isAlive(); i++) {
            scorp.update(0.1, dummy, null, cam, ps, ft);
        }
        check(!scorp.isAlive(), "Crocodile/Scorpion dies from Poison DoT");
        check(!scorp.isExpAwarded(), "expAwarded remains false until GamePanel awards kill reward");
        scorp.setExpAwarded(true);
        check(scorp.isExpAwarded(), "expAwarded setter works");

        // Kiểm tra SWAMP_CROCODILE bị tường chặn khi truy đuổi
        ChunkManager world = new ChunkManager(1);
        Chunk chunk = world.getOrCreateChunk(0, 0);
        chunk.getProps().clear();
        chunk.getProps().add(new WorldProp(WorldProp.Type.WALL, 100.0, 0.0, 24.0, 48, 48));
        Crocodile swampCroc = new Crocodile(40.0, 0.0, Crocodile.Species.SWAMP_CROCODILE);
        setField(swampCroc, "angle", 0.0);
        setField(swampCroc, "targetAngle", 0.0);
        PlayerSnake target = new PlayerSnake(200.0, 0.0);
        for (int i = 0; i < 40; i++) {
            swampCroc.update(0.05, target, world, cam, ps, ft);
        }
        double distToWall = Math.hypot(swampCroc.getX() - 100.0, swampCroc.getY() - 0.0);
        check(swampCroc.getX() > 40.0 && swampCroc.getX() < 62.0 && distToWall >= 24.0 + 18.0 - 1.5,
                "SWAMP_CROCODILE must stop at WALL while stalking (x=" + swampCroc.getX() + ", dist=" + distToWall + ")");
        System.out.println("[PASS] Test 3: Crocodile DoT kill flag & wall collision");
    }

    private static void testOceanBossTelegraphSlowAndSurge() {
        Camera cam = new Camera(800, 600);
        ParticleSystem ps = new ParticleSystem();
        FloatingTextManager ft = new FloatingTextManager();

        // 1. Kiểm tra Slow trên PlayerSnake
        PlayerSnake normalP = new PlayerSnake(0, 0);
        PlayerSnake slowedP = new PlayerSnake(0, 0);
        slowedP.applySlow(1.5, Config.CreatureBalance.OCTOPUS_INK_SLOW_MULT);
        check(slowedP.isSlowed(), "PlayerSnake must report isSlowed() == true");
        ChunkManager emptyWorld = new ChunkManager(2);
        emptyWorld.getOrCreateChunk(0, 0).getProps().clear();
        for (int i = 0; i < 10; i++) {
            normalP.update(0.05, emptyWorld, ps);
            slowedP.update(0.05, emptyWorld, ps);
        }
        check(slowedP.getX() < normalP.getX() * 0.85,
                "Slowed player must move noticeably slower (slowedX=" + slowedP.getX() + ", normalX=" + normalP.getX() + ")");

        // 2. SWAMP_KING windup -> volley -> SURGE -> 2.0s recovery
        PlayerSnake p = new PlayerSnake(240.0, 0.0);
        Boss swamp = new Boss(Boss.Type.SWAMP_KING, 0.0, 0.0);
        List<PoisonBolt> bolts = new ArrayList<>();
        swamp.update(0.02, p, null, bolts, cam, ps, ft);
        check(swamp.isOceanWindup(), "SWAMP_KING enters windup first");

        boolean sawSurge = false;
        for (int i = 0; i < 80; i++) {
            swamp.update(0.02, p, null, bolts, cam, ps, ft);
            if (swamp.isOceanSurging()) {
                sawSurge = true;
            }
            if (swamp.isRecovering()) {
                break;
            }
        }
        check(sawSurge, "SWAMP_KING must perform Hydro Surge dash after windup");
        check(bolts.size() == 3, "SWAMP_KING fires 3 wave bolts");
        check(swamp.isRecovering(), "SWAMP_KING enters 2.0s recovery after surge");
        System.out.println("[PASS] Test 4: Ocean Boss windup, ink slow, surge & recovery");
    }

    @SuppressWarnings("unchecked")
    private static void testVoidDragonMeteorRainAndText() throws Exception {
        Camera cam = new Camera(800, 600);
        ParticleSystem ps = new ParticleSystem();
        FloatingTextManager ft = new FloatingTextManager();
        MeteorManager mm = new MeteorManager();
        PlayerSnake p = new PlayerSnake(260.0, 0.0);
        Boss dragon = new Boss(Boss.Type.VOID_DRAGON, 0.0, 0.0);
        List<PoisonBolt> bolts = new ArrayList<>();

        // Chu kỳ kỹ năng 2 là METEOR_RAIN
        setField(dragon, "snakeSkillCycle", 2);
        dragon.setMana(100.0);
        dragon.update(0.02, p, null, bolts, mm, cam, ps, ft);
        check(dragon.getSnakeSkillType() == Boss.SnakeSkillType.METEOR_RAIN,
                "VOID_DRAGON selects METEOR_RAIN on cycle 2");

        for (int i = 0; i < 50 && !dragon.isRecovering(); i++) {
            dragon.update(0.02, p, null, bolts, mm, cam, ps, ft);
        }
        check(mm.getMeteors().size() >= 3,
                "VOID_DRAGON METEOR_RAIN must spawn >= 3 meteors, got " + mm.getMeteors().size());
        check(dragon.isRecovering(), "VOID_DRAGON enters 2.0s recovery after METEOR_RAIN");

        List<FloatingTextManager.FloatingText> spawnedTexts =
                (List<FloatingTextManager.FloatingText>) getField(ft, "texts");
        Field textField = FloatingTextManager.FloatingText.class.getDeclaredField("text");
        textField.setAccessible(true);
        for (FloatingTextManager.FloatingText t : spawnedTexts) {
            String msg = (String) textField.get(t);
            check(!msg.contains("CU TRAN") && !msg.contains("CỰ TRĂN"),
                    "VOID_DRAGON floating text must not say CU TRAN / CỰ TRĂN: " + msg);
        }
        System.out.println("[PASS] Test 5: VOID_DRAGON Meteor Rain & clean dragon labels");
    }

    private static void testVoidDragonSkillCycleWaitAndRattleTailSegments() throws Exception {
        Camera cam = new Camera(800, 600);
        ParticleSystem ps = new ParticleSystem();
        FloatingTextManager ft = new FloatingTextManager();
        MeteorManager mm = new MeteorManager();
        PlayerSnake p = new PlayerSnake(250.0, 0.0);
        Boss dragon = new Boss(Boss.Type.VOID_DRAGON, 0.0, 0.0);
        List<PoisonBolt> bolts = new ArrayList<>();

        // 1. Khi cycle % 3 == 2 và Mana = 38 (< 45 nhưng >= 35): KHÔNG được bắn Phun Độc làm kẹt cycle
        setField(dragon, "snakeSkillCycle", 2);
        dragon.setMana(38.0);
        dragon.update(0.02, p, null, bolts, mm, cam, ps, ft);
        check(dragon.getSnakeState() == Boss.SnakeBossState.CHASE,
                "VOID_DRAGON at cycle 2 with 38 MP must stay in CHASE waiting for 45 MP");
        check(bolts.isEmpty(), "VOID_DRAGON must not waste Mana on Venom when saving for Meteor Rain");

        // Khi đủ 45 MP: tự động kích hoạt METEOR_RAIN
        dragon.setMana(46.0);
        dragon.update(0.02, p, null, bolts, mm, cam, ps, ft);
        check(dragon.getSnakeSkillType() == Boss.SnakeSkillType.METEOR_RAIN,
                "VOID_DRAGON must cast METEOR_RAIN once Mana reaches 45");

        // 2. Rung Đuôi (E) trúng đốt thân/đuôi Boss Rắn dài khi đầu Boss ở xa > 250px
        Boss longBoss = new Boss(Boss.Type.VOID_DRAGON, 300.0, 0.0);
        // Đặt đốt đuôi cuối gần vị trí người chơi (0, 0)
        longBoss.getSegments().get(longBoss.getSegments().size() - 1).x = 40.0;
        longBoss.getSegments().get(longBoss.getSegments().size() - 1).y = 0.0;
        PlayerSnake rPlayer = new PlayerSnake(0.0, 0.0);
        rPlayer.setEvolutionLevel(2);
        rPlayer.restoreMana(100.0);
        int hpBeforeRattle = longBoss.getHealth();
        boolean rattled = rPlayer.rattleTail(java.util.Collections.emptyList(),
                java.util.Collections.singletonList(longBoss),
                java.util.Collections.emptyList(), null, ps, ft, cam);
        check(rattled, "rattleTail must activate");
        check(longBoss.getHealth() < hpBeforeRattle && longBoss.getStunTimer() > 0.0,
                "rattleTail must hit & stun long snake Boss via body/tail segments");

        // 3. Kiểm tra kill count & healOnKill từ OceanEcosystem / VolcanoEcosystem
        com.snakearena.stage.OceanStage ocean = (com.snakearena.stage.OceanStage) StageRegistry.get(2);
        ocean.resetEcosystem();
        PlayerSnake oPlayer = new PlayerSnake(0.0, 0.0);
        oPlayer.takeDamage(30, null);
        int oHpBefore = oPlayer.getHealth();
        com.snakearena.entity.OceanEcosystem.ElectricJellyfish jelly =
                new com.snakearena.entity.OceanEcosystem.ElectricJellyfish(200.0, 0.0);
        jelly.takeDamage(999, ft, ps);
        ocean.getEcosystem().getJellyfishes().add(jelly);
        int oKills = ocean.updateEcosystem(0.016, oPlayer, null, bolts, null, cam, ps, ft);
        check(oKills == 1, "OceanEcosystem must return 1 kill when ElectricJellyfish dies");
        check(oPlayer.getHealth() >= oHpBefore + 8, "Killing ElectricJellyfish must heal +8 HP");
        ocean.resetEcosystem();

        System.out.println("[PASS] Test 7: VOID_DRAGON Mana hold, rattleTail segments & ecosystem kill count verified");
    }

    private static void testVolcanoHealingShelter() {
        Stage volcanoStage = StageRegistry.get(3);
        check(volcanoStage.hasVolcanoShelters(), "VolcanoStage.hasVolcanoShelters() must be true");

        ChunkManager volcano = new ChunkManager(3);
        WorldProp foundShelter = null;
        outer:
        for (int cx = -4; cx <= 4; cx++) {
            for (int cy = -4; cy <= 4; cy++) {
                Chunk c = volcano.getOrCreateChunk(cx, cy);
                for (WorldProp p : c.getProps()) {
                    if (p.getType() == WorldProp.Type.VOLCANO_SHELTER) {
                        foundShelter = p;
                        break outer;
                    }
                }
            }
        }
        check(foundShelter != null, "Map 3 must generate VOLCANO_SHELTER healing zones");
        check(!volcano.isOnLava(foundShelter.getX(), foundShelter.getY()),
                "VOLCANO_SHELTER must not spawn on lava");
        check(!volcano.checkCollision(foundShelter.getX(), foundShelter.getY(), 10.0).collided,
                "VOLCANO_SHELTER must not block snake movement");
        check(volcano.isInsideBush(foundShelter.getX(), foundShelter.getY()),
                "VOLCANO_SHELTER must trigger isInsideBush() == true for hiding & +4 HP/s regen");

        PlayerSnake p = new PlayerSnake(foundShelter.getX(), foundShelter.getY());
        p.takeDamage(40, null);
        int hpBefore = p.getHealth();
        for (int i = 0; i < 20; i++) {
            p.update(0.05, volcano, null); // 1.0s standing inside shelter
            p.teleportTo(foundShelter.getX(), foundShelter.getY());
        }
        check(p.isHidden(), "Player inside VOLCANO_SHELTER must be hidden");
        check(p.getHealth() >= hpBefore + 4,
                "Player inside VOLCANO_SHELTER must heal at least +4 HP/s (before=" + hpBefore + ", after=" + p.getHealth() + ")");
        volcano.clear();
        System.out.println("[PASS] Test 6: Map 3 VOLCANO_SHELTER hiding & +4 HP/s healing verified");
    }

    private static void testVoidDragonSpritesAndRender() {
        AssetManager.loadAssets();
        check(VoidDragonAnimations.isAvailable(), "VoidDragonAnimations must be available after AssetManager.loadAssets()");

        for (int i = 0; i < 6; i++) {
            BufferedImage flyR = VoidDragonAnimations.getFlyingFrame(i, true);
            BufferedImage flyL = VoidDragonAnimations.getFlyingFrame(i, false);
            BufferedImage crawlR = VoidDragonAnimations.getCrawlFrame(i, true);
            BufferedImage crawlL = VoidDragonAnimations.getCrawlFrame(i, false);
            check(flyR != null && flyR.getWidth() > 40 && flyR.getHeight() > 40, "flyR frame " + i + " must be non-null");
            check(flyL != null && flyL.getWidth() == flyR.getWidth(), "flyL frame " + i + " must match width");
            check(crawlR != null && crawlR.getWidth() > 40 && crawlR.getHeight() > 40, "crawlR frame " + i + " must be non-null");
            check(crawlL != null && crawlL.getWidth() == crawlR.getWidth(), "crawlL frame " + i + " must match width");
        }
        check(VoidDragonAnimations.getIdleFrame() != null, "idleFrame must be non-null");
        check(VoidDragonAnimations.getChargeFrame() != null, "chargeFrame must be non-null");
        check(VoidDragonAnimations.getAttackFrame() != null, "attackFrame must be non-null");
        check(VoidDragonAnimations.getUltFrame() != null, "ultFrame must be non-null");
        check(VoidDragonAnimations.getExhaustedFrame() != null, "exhaustedFrame must be non-null");

        ChunkManager volcano = new ChunkManager(3);
        Boss dragon = volcano.createBossForStage(Boss.Type.VOID_DRAGON, 0.0, 0.0);
        check(dragon != null && dragon.getType() == Boss.Type.VOID_DRAGON, "ChunkManager(3) must spawn VOID_DRAGON");

        PlayerSnake player = new PlayerSnake(dragon.getX() + 260.0, dragon.getY());
        List<PoisonBolt> bolts = new ArrayList<>();
        MeteorManager mm = new MeteorManager();
        Camera cam = new Camera(1280, 720);
        cam.follow(dragon.getX(), dragon.getY(), 0.0, 1.0);
        ParticleSystem ps = new ParticleSystem();
        FloatingTextManager ft = new FloatingTextManager();

        BufferedImage canvas = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();
        LayeredRenderer renderer = new LayeredRenderer();

        for (int step = 0; step < 180; step++) {
            dragon.update(0.05, player, volcano, bolts, mm, cam, ps, ft);
            mm.update(0.05, StageRegistry.get(3), player, List.of(player), cam, ps, ft);
            BufferedImage frameR = VoidDragonAnimations.getCurrentFrame(dragon);
            check(frameR != null, "VoidDragonAnimations.getCurrentFrame must never return null at step " + step);
            renderer.drawBoss(g, cam, dragon);
        }

        // Verify left-facing flip works without null
        dragon.setAngle(Math.PI);
        check(VoidDragonAnimations.getCurrentFrame(dragon) != null, "Left-facing VoidDragon frame must be non-null");
        renderer.drawBoss(g, cam, dragon);

        g.dispose();
        volcano.clear();
        System.out.println("[PASS] Test 8: VOID_DRAGON sprites, left/right flip & LayeredRenderer drawBoss verified");
    }

    private static void testFanShotAndTailDamageReduction() {
        // 1. Test chiêu W (Phun Quạt 3 cầu): khóa ở Lv.1-2, mở ở Lv.3, tốn 35 MP, bắn 3 cầu hình quạt
        PlayerSnake p = new PlayerSnake(0.0, 0.0);
        List<PoisonBolt> bolts = new ArrayList<>();
        FloatingTextManager ft = new FloatingTextManager();
        ParticleSystem ps = new ParticleSystem();

        check(!p.shootFanVolley(bolts, ft, ps), "Fan volley [W] must be locked at Lv.1");
        check(bolts.isEmpty(), "No bolts spawned when [W] locked");

        p.addExp(Config.SnakeConfig.EXP_TO_LV2, 0, null, null);
        check(p.getEvolutionLevel() == 2, "Player should be Lv.2");
        check(!p.shootFanVolley(bolts, ft, ps), "Fan volley [W] must be locked at Lv.2");

        p.addExp(Config.SnakeConfig.EXP_TO_LV3 - Config.SnakeConfig.EXP_TO_LV2, 0, null, null);
        check(p.getEvolutionLevel() == 3, "Player should be Lv.3");

        double mpBefore = p.getMana();
        boolean fired = p.shootFanVolley(bolts, ft, ps);
        check(fired, "Fan volley [W] must succeed at Lv.3 with full mana");
        check(Math.abs((mpBefore - p.getMana()) - Config.SnakeConfig.FAN_SPIT_MANA) < 1e-6,
                "Fan volley [W] must consume 35 MP");
        check(bolts.size() == 3, "Fan volley [W] must spawn 3 PoisonBolts, got " + bolts.size());
        check(p.getFanCooldownTimer() > 0.0, "Fan volley [W] must start cooldown timer");

        // 2. Test giảm sát thương càng xa đầu rắn (100% ở đầu -> 35% ở chóp đuôi, rồi nhân Da Dày nếu Lv.3+)
        PlayerSnake headVictim = new PlayerSnake(0.0, 0.0);
        PlayerSnake tailVictim = new PlayerSnake(0.0, 0.0);
        int headHp0 = headVictim.getHealth();
        int tailHp0 = tailVictim.getHealth();
        var tailSeg = tailVictim.getSegments().get(tailVictim.getSegments().size() - 1);

        check(headVictim.takeDamageAt(100, headVictim.getX(), headVictim.getY(), null), "Head hit must apply");
        check(tailVictim.takeDamageAt(100, tailSeg.x, tailSeg.y, null), "Tail hit must apply");

        int headDmgTaken = headHp0 - headVictim.getHealth();
        int tailDmgTaken = tailHp0 - tailVictim.getHealth();
        check(headDmgTaken == 100, "Head hit at Lv.1 must take 100% (100), got " + headDmgTaken);
        check(tailDmgTaken == 35, "Tail tip hit at Lv.1 must take 35% (35), got " + tailDmgTaken);
        check(tailDmgTaken < headDmgTaken, "Tail damage must be significantly lower than head damage");

        System.out.println("[PASS] Test 9: Fan volley [W] (Lv.3, 35MP, 3 bolts) & tail-distance damage reduction verified");
    }

    private static void testSharkAIAndRender() {
        ChunkManager ocean = new ChunkManager(2);
        AISnake shark = new AISnake(0.0, 0.0, AISnake.Role.HUNTER);
        PlayerSnake p = new PlayerSnake(220.0, 0.0);
        ParticleSystem ps = new ParticleSystem();
        List<com.snakearena.entity.Prey> preys = new ArrayList<>();

        check(shark.getSharkState() == AISnake.SharkState.PATROL, "Shark must start in PATROL");

        // Bước đầu phát hiện player -> STALK
        shark.updateAI(0.05, ocean, preys, p, ps);
        check(shark.getSharkState() == AISnake.SharkState.STALK, "Shark must enter STALK when player in aggro radius");

        // Đưa player vào tầm gần -> LUNGE (windup -> dash) -> COOLDOWN
        p.teleportTo(shark.getX() + 95.0, shark.getY());
        boolean sawWindup = false, sawDash = false, sawCooldown = false;
        Camera cam = new Camera(1280, 720);
        cam.follow(shark.getX(), shark.getY(), 0.0, 1.0);
        BufferedImage canvas = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = canvas.createGraphics();

        for (int i = 0; i < 45; i++) {
            shark.updateAI(0.05, ocean, preys, p, ps);
            if (shark.isSharkLungeWindup()) sawWindup = true;
            if (shark.isSharkLungeDashing()) sawDash = true;
            if (shark.getSharkState() == AISnake.SharkState.COOLDOWN) sawCooldown = true;
            OceanEcosystemRenderer.drawShark(g, cam, shark);
        }
        g.dispose();
        ocean.clear();

        check(sawWindup, "Shark must enter LUNGE windup (~0.35s)");
        check(sawDash, "Shark must enter LUNGE dash");
        check(sawCooldown, "Shark must enter COOLDOWN (~0.9s) after lunge");
        System.out.println("[PASS] Test 10: Shark 4-state AI (PATROL -> STALK -> LUNGE -> COOLDOWN) & articulated drawShark verified");
    }

    public static void main(String[] args) throws Exception {
        testVolcanoStageOptionAAndVictory();
        testDashHitsOncePerDash();
        testCrocodileDotKillAndWallCollision();
        testOceanBossTelegraphSlowAndSurge();
        testVoidDragonMeteorRainAndText();
        testVolcanoHealingShelter();
        testVoidDragonSkillCycleWaitAndRattleTailSegments();
        testVoidDragonSpritesAndRender();
        testFanShotAndTailDamageReduction();
        testSharkAIAndRender();
        System.out.println("ALL CREATURE FIXES TESTS PASSED!");
        System.exit(0);
    }
}
