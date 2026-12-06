package com.snakearena.entity;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.core.SoundManager;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.ChunkManager;
import com.snakearena.world.CurrentZone;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Hệ sinh thái sinh vật đặc trưng Map 2 (Đại Dương):
 * - ElectricJellyfish (Sứa Điện): Bẫy sống trôi nổi, phóng điện & khắc chế Dash khi đang tích điện.
 * - Pufferfish (Cá Nóc Gai): Con mồi rủi ro cao, phồng gai phản sát thương + độc nếu không dứt điểm kịp.
 * - ReefTurtle (Rùa Biển Giáp San Hô): Hỗ trợ di động (+10 MP/s, +1.5 HP/s, giảm 25% sát thương Hải Âu).
 */
public class OceanEcosystem {
    private static final Color COLOR_SHOCK = new Color(56, 189, 248);
    private static final Color COLOR_PUFFER = new Color(250, 204, 21);
    private static final Color COLOR_TURTLE = new Color(74, 222, 128);

    public static class ElectricJellyfish {
        public enum Phase { IDLE, CHARGING, SHOCKING }

        private double x, y, angle;
        private int health;
        private final int maxHealth;
        private boolean alive = true;
        private boolean expAwarded = false;
        private Phase phase = Phase.IDLE;
        private double phaseTimer = 0.0;
        private double animTimer = Math.random() * 6.0;
        private boolean shockHitPlayer = false;
        private double contactCooldown = 0.0;
        private double weakenedTimer = 0.0;
        private double poisonTimer = 0.0;
        private double poisonTickTimer = 0.0;
        private int poisonDmgPerTick = 0;

        public ElectricJellyfish(double x, double y) {
            this.x = x;
            this.y = y;
            this.angle = Math.random() * Math.PI * 2.0;
            this.maxHealth = Config.OceanCreatures.JELLYFISH_HP;
            this.health = this.maxHealth;
            this.phaseTimer = Math.random() * 2.0;
        }

        public double getX() { return x; }
        public double getY() { return y; }
        public int getHealth() { return health; }
        public int getMaxHealth() { return maxHealth; }
        public boolean isAlive() { return alive; }
        public Phase getPhase() { return phase; }
        public double getAnimTimer() { return animTimer; }
        public double getPhaseTimer() { return phaseTimer; }
        public boolean isShieldActive() { return phase == Phase.CHARGING || phase == Phase.SHOCKING; }
        public double getWeakenedTimer() { return weakenedTimer; }
        public boolean isWeakened() { return weakenedTimer > 0.0; }
        public double getContactCooldown() { return contactCooldown; }

        public void setPhaseForTest(Phase p, double timer) {
            this.phase = p;
            this.phaseTimer = timer;
            this.shockHitPlayer = false;
            this.contactCooldown = 0.0;
        }

        public void takeDamage(int dmg, FloatingTextManager texts, ParticleSystem particles) {
            if (!alive) return;
            if (weakenedTimer > 0.0) {
                dmg = Math.max(1, (int) Math.round(dmg * 1.25));
            }
            health = Math.max(0, health - dmg);
            if (texts != null) {
                texts.spawn(x, y - 22, "-" + dmg, new Color(248, 113, 113), 1.0, 13);
            }
            if (particles != null) {
                particles.spawnWaterBubble(x, y);
            }
            if (health <= 0) {
                alive = false;
            }
        }

        public void inflictPoison(double duration, int dmgPerTick) {
            this.poisonTimer = Math.max(this.poisonTimer, duration);
            this.poisonDmgPerTick = dmgPerTick;
            this.poisonTickTimer = 0.5;
        }

        public void breakShieldAndKnockback(double pushX, double pushY, int dmg,
                                            FloatingTextManager texts, ParticleSystem particles) {
            this.phase = Phase.IDLE;
            this.phaseTimer = 0.0;
            this.shockHitPlayer = false;
            this.weakenedTimer = 2.2;
            this.x += pushX;
            this.y += pushY;
            takeDamage(dmg, texts, particles);
        }
    }

    public static class Pufferfish {
        public enum State { CALM, PUFFING, PUFFED }

        private double x, y, angle;
        private int health;
        private final int maxHealth;
        private boolean alive = true;
        private boolean expAwarded = false;
        private State state = State.CALM;
        private double stateTimer = 0.0;
        private double animTimer = Math.random() * 5.0;
        private double contactCooldown = 0.0;
        private double poisonTimer = 0.0;
        private double poisonTickTimer = 0.0;
        private int poisonDmgPerTick = 0;

        public Pufferfish(double x, double y) {
            this.x = x;
            this.y = y;
            this.angle = Math.random() * Math.PI * 2.0;
            this.maxHealth = Config.OceanCreatures.PUFFERFISH_HP;
            this.health = this.maxHealth;
        }

        public double getX() { return x; }
        public double getY() { return y; }
        public double getAngle() { return angle; }
        public int getHealth() { return health; }
        public int getMaxHealth() { return maxHealth; }
        public boolean isAlive() { return alive; }
        public State getState() { return state; }
        public double getStateTimer() { return stateTimer; }
        public double getAnimTimer() { return animTimer; }

        public void setStateForTest(State s, double timer) {
            this.state = s;
            this.stateTimer = timer;
        }

        public void takeDamage(int dmg, FloatingTextManager texts, ParticleSystem particles) {
            if (!alive) return;
            health = Math.max(0, health - dmg);
            if (texts != null) {
                texts.spawn(x, y - 18, "-" + dmg, COLOR_PUFFER, 0.9, 13);
            }
            if (particles != null) {
                particles.spawnWaterBubble(x, y);
            }
            if (health <= 0) {
                alive = false;
            }
        }

        public void inflictPoison(double duration, int dmgPerTick) {
            this.poisonTimer = Math.max(this.poisonTimer, duration);
            this.poisonDmgPerTick = dmgPerTick;
            this.poisonTickTimer = 0.5;
        }
    }

    public static class ReefTurtle {
        private double x, y, angle;
        private double animTimer = Math.random() * 5.0;
        private boolean playerInAura = false;

        public ReefTurtle(double x, double y) {
            this.x = x;
            this.y = y;
            this.angle = Math.random() * Math.PI * 2.0;
        }

        public double getX() { return x; }
        public double getY() { return y; }
        public double getAngle() { return angle; }
        public double getAnimTimer() { return animTimer; }
        public boolean isPlayerInAura() { return playerInAura; }
    }

    private final List<ElectricJellyfish> jellyfishes = new ArrayList<>();
    private final List<Pufferfish> pufferfishes = new ArrayList<>();
    private final List<ReefTurtle> turtles = new ArrayList<>();

    public void reset() {
        jellyfishes.clear();
        pufferfishes.clear();
        turtles.clear();
    }

    public List<ElectricJellyfish> getJellyfishes() { return jellyfishes; }
    public List<Pufferfish> getPufferfishes() { return pufferfishes; }
    public List<ReefTurtle> getTurtles() { return turtles; }

    public int update(double dt, PlayerSnake player, ChunkManager world,
                      List<PoisonBolt> projectiles, Camera camera,
                      ParticleSystem particles, FloatingTextManager texts) {
        if (player == null) return 0;

        maintainSpawns(player, world);
        int kills = updateJellyfishes(dt, player, world, projectiles, camera, particles, texts);
        updatePufferfishes(dt, player, world, projectiles, camera, particles, texts);
        updateTurtles(dt, player, world);
        return kills;
    }

    private void maintainSpawns(PlayerSnake player, ChunkManager world) {
        if (world == null) return;
        while (jellyfishes.size() < Config.OceanCreatures.JELLYFISH_TARGET) {
            double[] pt = findWaterSpawn(player, world, 380.0, 920.0);
            if (pt == null) break;
            jellyfishes.add(new ElectricJellyfish(pt[0], pt[1]));
        }
        while (pufferfishes.size() < Config.OceanCreatures.PUFFERFISH_TARGET) {
            double[] pt = findWaterSpawn(player, world, 280.0, 820.0);
            if (pt == null) break;
            pufferfishes.add(new Pufferfish(pt[0], pt[1]));
        }
        while (turtles.size() < Config.OceanCreatures.TURTLE_TARGET) {
            double[] pt = findWaterSpawn(player, world, 320.0, 880.0);
            if (pt == null) break;
            turtles.add(new ReefTurtle(pt[0], pt[1]));
        }
    }

    private double[] findWaterSpawn(PlayerSnake player, ChunkManager world, double minD, double maxD) {
        for (int attempt = 0; attempt < 16; attempt++) {
            double ang = Math.random() * Math.PI * 2.0;
            double dist = minD + Math.random() * (maxD - minD);
            double sx = player.getX() + Math.cos(ang) * dist;
            double sy = player.getY() + Math.sin(ang) * dist;
            if (world.isInWater(sx, sy) && !world.checkCollision(sx, sy, 20.0).collided) {
                return new double[]{sx, sy};
            }
        }
        return null;
    }

    private int updateJellyfishes(double dt, PlayerSnake player, ChunkManager world,
                                  List<PoisonBolt> projectiles, Camera camera,
                                  ParticleSystem particles, FloatingTextManager texts) {
        int kills = 0;
        double idleDur = Config.OceanCreatures.JELLYFISH_PULSE_CYCLE - Config.OceanCreatures.JELLYFISH_CHARGE_TIME;
        for (Iterator<ElectricJellyfish> it = jellyfishes.iterator(); it.hasNext(); ) {
            ElectricJellyfish j = it.next();
            double distToPlayer = Math.hypot(player.getX() - j.x, player.getY() - j.y);

            if (!j.alive) {
                if (!j.expAwarded) {
                    j.expAwarded = true;
                    kills++;
                    player.addExp(Config.OceanCreatures.JELLYFISH_EXP, Config.OceanCreatures.JELLYFISH_SCORE, particles, texts);
                    player.restoreMana(Config.OceanCreatures.JELLYFISH_MANA_REWARD);
                    player.healOnKill(8, particles, texts);
                    if (texts != null) {
                        texts.spawn(j.x, j.y - 26,
                                "★ DIỆT SỨA ĐIỆN (+" + Config.OceanCreatures.JELLYFISH_EXP + " EXP | +"
                                        + (int) Config.OceanCreatures.JELLYFISH_MANA_REWARD + " MP)!",
                                COLOR_SHOCK, 2.0, 15);
                    }
                }
                it.remove();
                continue;
            }
            if (world != null && distToPlayer > Config.Ecosystem.DESPAWN_DIST) {
                it.remove();
                continue;
            }

            j.animTimer += dt;
            if (j.contactCooldown > 0.0) {
                j.contactCooldown = Math.max(0.0, j.contactCooldown - dt);
            }
            if (j.weakenedTimer > 0.0) {
                j.weakenedTimer = Math.max(0.0, j.weakenedTimer - dt);
            }
            if (j.poisonTimer > 0.0) {
                j.poisonTimer -= dt;
                j.poisonTickTimer -= dt;
                if (j.poisonTickTimer <= 0.0) {
                    j.poisonTickTimer = 0.5;
                    j.takeDamage(j.poisonDmgPerTick, texts, particles);
                }
            }

            // Trôi nhẹ theo nhịp co bóp & dòng chảy biển
            double pulseSpeed = Config.OceanCreatures.JELLYFISH_SPEED * (0.65 + 0.55 * Math.max(0.0, Math.sin(j.animTimer * 2.4)));
            if (Math.random() < 0.02) {
                j.angle += (Math.random() - 0.5) * 1.1;
            }
            double vx = Math.cos(j.angle) * pulseSpeed;
            double vy = Math.sin(j.angle) * pulseSpeed;
            if (world != null) {
                CurrentZone cz = world.getCurrentZoneAt(j.x, j.y);
                if (cz != null) {
                    vx += cz.getDx() * cz.getPushSpeed() * 0.7;
                    vy += cz.getDy() * cz.getPushSpeed() * 0.7;
                }
                double nx = j.x + vx * dt;
                double ny = j.y + vy * dt;
                if (!world.checkCollision(nx, ny, 16.0).collided) {
                    j.x = nx;
                    j.y = ny;
                } else {
                    j.angle += Math.PI * 0.7;
                }
            } else {
                j.x += vx * dt;
                j.y += vy * dt;
            }

            // Khoảng cách nhỏ nhất tới cả đầu và toàn bộ đốt thân rắn
            double minSnakeDist = getMinSnakeDistance(player, j.x, j.y);

            // Chu kỳ tích điện -> phóng vòng điện (không tích điện khi đang suy yếu)
            if (j.weakenedTimer > 0.0) {
                j.phase = ElectricJellyfish.Phase.IDLE;
                j.phaseTimer = 0.0;
            } else {
                j.phaseTimer += dt;
                switch (j.phase) {
                    case IDLE -> {
                        if (j.phaseTimer >= idleDur) {
                            j.phase = ElectricJellyfish.Phase.CHARGING;
                            j.phaseTimer = 0.0;
                            j.shockHitPlayer = false;
                        }
                    }
                    case CHARGING -> {
                        if (j.phaseTimer >= Config.OceanCreatures.JELLYFISH_CHARGE_TIME) {
                            j.phase = ElectricJellyfish.Phase.SHOCKING;
                            j.phaseTimer = 0.0;
                            if (particles != null) particles.spawnTrapSparks(j.x, j.y);
                        }
                    }
                    case SHOCKING -> {
                        if (!j.shockHitPlayer && j.contactCooldown <= 0.0
                                && player.isAlive() && !player.isHidden()
                                && minSnakeDist <= Config.OceanCreatures.JELLYFISH_SHOCK_RADIUS) {
                            j.shockHitPlayer = true;
                            j.contactCooldown = 0.9;
                            applyElectricShock(j, player, camera, particles, texts);
                        }
                        if (j.phaseTimer >= Config.OceanCreatures.JELLYFISH_SHOCK_TIME) {
                            j.phase = ElectricJellyfish.Phase.IDLE;
                            j.phaseTimer = 0.0;
                            j.shockHitPlayer = false;
                        }
                    }
                }
            }

            // Va chạm trực tiếp (đầu hoặc đốt thân) hoặc Dash vào Sứa
            if (player.isAlive() && !player.isHidden() && minSnakeDist < 26.0) {
                if (j.isShieldActive()) {
                    if (player.isDashing()) {
                        player.setDashing(false);
                        if (texts != null) {
                            texts.spawn(player.getX(), player.getY() - 48, "⚡ BỊ SỨA ĐIỆN NGẮT LƯỚT!", COLOR_SHOCK, 1.4, 15);
                        }
                    }
                    if (!j.shockHitPlayer && j.contactCooldown <= 0.0) {
                        j.shockHitPlayer = true;
                        j.contactCooldown = 0.9;
                        applyElectricShock(j, player, camera, particles, texts);
                        double pushAng = Math.atan2(player.getY() - j.y, player.getX() - j.x);
                        player.knockback(Math.cos(pushAng) * 28.0, Math.sin(pushAng) * 28.0);
                    }
                } else if (player.isDashing() && player.tryRegisterDashHit(j)) {
                    int dashDmg = 45 + player.getSkillDamageBonus();
                    j.takeDamage(dashDmg, texts, particles);
                    if (camera != null) camera.shake(6.0);
                }
            }

            // Đạn độc Q của người chơi trúng Sứa
            if (projectiles != null && j.alive) {
                for (PoisonBolt bolt : projectiles) {
                    if (!bolt.isAlive() || bolt.isHostileToPlayer()) continue;
                    if (Math.hypot(bolt.getX() - j.x, bolt.getY() - j.y) < 30.0) {
                        int imp = Config.SnakeConfig.VENOM_IMPACT_DMG + player.getSkillDamageBonus();
                        int dot = Config.SnakeConfig.VENOM_DOT_DMG + (player.getSkillDamageBonus() / 3);
                        j.takeDamage(imp, texts, particles);
                        j.inflictPoison(Config.SnakeConfig.VENOM_DOT_DURATION, dot);
                        bolt.setAlive(false);
                        if (particles != null) particles.spawnPoisonSplash(bolt.getX(), bolt.getY());
                        break;
                    }
                }
            }
        }
        return kills;
    }

    private void applyElectricShock(ElectricJellyfish j, PlayerSnake player, Camera camera,
                                    ParticleSystem particles, FloatingTextManager texts) {
        if (player.takeDamageAt(Config.OceanCreatures.JELLYFISH_DAMAGE, j.x, j.y, camera)) {
            player.stun(Config.OceanCreatures.JELLYFISH_STUN);
            player.useMana(Config.OceanCreatures.JELLYFISH_MANA_DRAIN);
            if (particles != null) particles.spawnTrapSparks(player.getX(), player.getY());
            if (texts != null) {
                texts.spawn(player.getX(), player.getY() - 30,
                        "⚡ GIẬT ĐIỆN (-" + Config.OceanCreatures.JELLYFISH_DAMAGE + " HP | -"
                                + (int) Config.OceanCreatures.JELLYFISH_MANA_DRAIN + " MP)!",
                        COLOR_SHOCK, 1.5, 14);
            }
            SoundManager.playHit();
        }
    }

    private void updatePufferfishes(double dt, PlayerSnake player, ChunkManager world,
                                    List<PoisonBolt> projectiles, Camera camera,
                                    ParticleSystem particles, FloatingTextManager texts) {
        for (Iterator<Pufferfish> it = pufferfishes.iterator(); it.hasNext(); ) {
            Pufferfish pf = it.next();
            double distToPlayer = Math.hypot(player.getX() - pf.x, player.getY() - pf.y);

            if (!pf.alive) {
                if (!pf.expAwarded) {
                    pf.expAwarded = true;
                    player.addExp(Config.OceanCreatures.PUFFERFISH_EXP, Config.OceanCreatures.PUFFERFISH_SCORE, particles, texts);
                    player.healOnKill(Config.OceanCreatures.PUFFERFISH_HEAL, particles, texts);
                    if (texts != null) {
                        texts.spawn(pf.x, pf.y - 22,
                                "★ ĂN CÁ NÓC GAI (+" + Config.OceanCreatures.PUFFERFISH_EXP + " EXP)!",
                                COLOR_PUFFER, 1.6, 14);
                    }
                }
                it.remove();
                continue;
            }
            if (world != null && distToPlayer > Config.Ecosystem.DESPAWN_DIST) {
                it.remove();
                continue;
            }

            pf.animTimer += dt;
            if (pf.contactCooldown > 0.0) pf.contactCooldown -= dt;

            if (pf.poisonTimer > 0.0) {
                pf.poisonTimer -= dt;
                pf.poisonTickTimer -= dt;
                if (pf.poisonTickTimer <= 0.0) {
                    pf.poisonTickTimer = 0.5;
                    pf.takeDamage(pf.poisonDmgPerTick, texts, particles);
                }
            }

            // Di chuyển
            if (Math.random() < 0.03) {
                pf.angle += (Math.random() - 0.5) * 1.3;
            }
            double spd = (pf.state == Pufferfish.State.PUFFED)
                    ? Config.OceanCreatures.PUFFERFISH_SPEED * 0.45
                    : Config.OceanCreatures.PUFFERFISH_SPEED;
            double nx = pf.x + Math.cos(pf.angle) * spd * dt;
            double ny = pf.y + Math.sin(pf.angle) * spd * dt;
            if (world == null || (!world.checkCollision(nx, ny, 14.0).collided && world.isInWater(nx, ny))) {
                pf.x = nx;
                pf.y = ny;
            } else {
                pf.angle += Math.PI * 0.65;
            }

            // Chuyển trạng thái phồng gai
            switch (pf.state) {
                case CALM -> {
                    if (player.isAlive() && !player.isHidden() && distToPlayer <= Config.OceanCreatures.PUFFERFISH_TRIGGER_RADIUS) {
                        pf.state = Pufferfish.State.PUFFING;
                        pf.stateTimer = Config.OceanCreatures.PUFFERFISH_PUFF_DELAY;
                    }
                }
                case PUFFING -> {
                    pf.stateTimer -= dt;
                    if (pf.stateTimer <= 0.0) {
                        pf.state = Pufferfish.State.PUFFED;
                        pf.stateTimer = Config.OceanCreatures.PUFFERFISH_PUFF_DURATION;
                    }
                }
                case PUFFED -> {
                    pf.stateTimer -= dt;
                    if (pf.stateTimer <= 0.0) {
                        pf.state = Pufferfish.State.CALM;
                    }
                }
            }

            // Va chạm người chơi
            if (player.isAlive() && !player.isHidden()) {
                if (pf.state == Pufferfish.State.PUFFED) {
                    if (distToPlayer < 30.0 && pf.contactCooldown <= 0.0) {
                        pf.contactCooldown = 1.2;
                        if (player.takeDamageAt(Config.OceanCreatures.PUFFERFISH_DAMAGE, player.getX(), player.getY(), camera)) {
                            player.inflictPoison(Config.OceanCreatures.PUFFERFISH_DOT_DURATION, Config.OceanCreatures.PUFFERFISH_DOT_DMG);
                            double pushAng = Math.atan2(player.getY() - pf.y, player.getX() - pf.x);
                            player.knockback(Math.cos(pushAng) * 35.0, Math.sin(pushAng) * 35.0);
                            if (texts != null) {
                                texts.spawn(player.getX(), player.getY() - 32,
                                        "🐡 DÍNH GAI CÁ NÓC (-" + Config.OceanCreatures.PUFFERFISH_DAMAGE + " HP)!",
                                        new Color(239, 68, 68), 1.6, 15);
                            }
                            SoundManager.playHit();
                        }
                    }
                } else if (distToPlayer < 24.0) {
                    pf.alive = false; // Ăn gọn trước khi nó phồng xong!
                    SoundManager.playEat();
                }
            }

            // Đạn độc Q bắn hạ từ xa
            if (projectiles != null && pf.alive) {
                for (PoisonBolt bolt : projectiles) {
                    if (!bolt.isAlive() || bolt.isHostileToPlayer()) continue;
                    if (Math.hypot(bolt.getX() - pf.x, bolt.getY() - pf.y) < 28.0) {
                        int imp = Config.SnakeConfig.VENOM_IMPACT_DMG + player.getSkillDamageBonus();
                        int dot = Config.SnakeConfig.VENOM_DOT_DMG + (player.getSkillDamageBonus() / 3);
                        pf.takeDamage(imp, texts, particles);
                        pf.inflictPoison(Config.SnakeConfig.VENOM_DOT_DURATION, dot);
                        bolt.setAlive(false);
                        if (particles != null) particles.spawnPoisonSplash(bolt.getX(), bolt.getY());
                        break;
                    }
                }
            }
        }
    }

    private void updateTurtles(double dt, PlayerSnake player, ChunkManager world) {
        for (Iterator<ReefTurtle> it = turtles.iterator(); it.hasNext(); ) {
            ReefTurtle t = it.next();
            double headDist = Math.hypot(player.getX() - t.x, player.getY() - t.y);
            if (world != null && headDist > Config.Ecosystem.DESPAWN_DIST) {
                it.remove();
                continue;
            }
            double minSnakeDist = getMinSnakeDistance(player, t.x, t.y);
            t.playerInAura = player.isAlive() && minSnakeDist <= Config.OceanCreatures.TURTLE_AURA_RADIUS;

            t.animTimer += dt;
            // Khi người chơi ở trong hào quang, Rùa giữ ổn định hướng bơi và chậm còn 40% tốc độ
            if (!t.playerInAura && Math.random() < 0.015) {
                t.angle += (Math.random() - 0.5) * 0.9;
            }
            double spd = t.playerInAura
                    ? (Config.OceanCreatures.TURTLE_SPEED * 0.40)
                    : Config.OceanCreatures.TURTLE_SPEED;
            double nx = t.x + Math.cos(t.angle) * spd * dt;
            double ny = t.y + Math.sin(t.angle) * spd * dt;
            if (world == null || (!world.checkCollision(nx, ny, 20.0).collided && world.isInWater(nx, ny))) {
                t.x = nx;
                t.y = ny;
            } else {
                t.angle += Math.PI * 0.65;
            }

            if (t.playerInAura) {
                player.restoreMana(Config.OceanCreatures.TURTLE_MANA_BONUS * dt);
                player.restoreHealthFraction(Config.OceanCreatures.TURTLE_HEAL_BONUS * dt);
                player.applyTurtleCurrentResist(0.25);
            }
        }
    }

    private static double getMinSnakeDistance(PlayerSnake player, double ox, double oy) {
        double minDist = Math.hypot(player.getX() - ox, player.getY() - oy);
        if (player.getSegments() != null) {
            for (SnakeSegment seg : player.getSegments()) {
                double d = Math.hypot(seg.x - ox, seg.y - oy);
                if (d < minDist) {
                    minDist = d;
                }
            }
        }
        return minDist;
    }

    public void onRattleTail(PlayerSnake player, double originX, double originY, double radius,
                             ParticleSystem particles, FloatingTextManager texts) {
        for (ElectricJellyfish j : jellyfishes) {
            if (!j.alive) continue;
            double d = Math.hypot(j.x - originX, j.y - originY);
            if (d <= radius) {
                double pushAng = Math.atan2(j.y - originY, j.x - originX);
                double push = Config.OceanCreatures.JELLYFISH_KNOCKBACK;
                j.breakShieldAndKnockback(Math.cos(pushAng) * push, Math.sin(pushAng) * push,
                        18 + player.getSkillDamageBonus(), texts, particles);
                if (texts != null) {
                    texts.spawn(j.x, j.y - 34, "⚡ VỠ GIÁP & SUY YẾU!", COLOR_SHOCK, 1.2, 14);
                }
            }
        }
    }

    public double getAerialDamageMultiplier(PlayerSnake player) {
        if (player == null) return 1.0;
        for (ReefTurtle t : turtles) {
            if (getMinSnakeDistance(player, t.x, t.y) <= Config.OceanCreatures.TURTLE_AURA_RADIUS) {
                return Config.OceanCreatures.TURTLE_AERIAL_DAMAGE_MULT;
            }
        }
        return 1.0;
    }
}
