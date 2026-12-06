package com.snakearena.entity;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.core.SoundManager;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.ChunkManager;
import com.snakearena.world.MeteorManager;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Hệ sinh thái sinh vật đặc trưng Map 3 (Núi Lửa):
 * - MagmaWorm (Sâu Dung Nham): Ẩn dưới hồ dung nham, sủi bọt báo trước rồi trồi lên phun lửa.
 * - ObsidianCrab (Cua Đá Hắc Diện): Giáp trước cứng 55%, cuộn tròn chặn đạn Boss; đánh sau lưng hoặc Rung Đuôi (E) để lật ngửa.
 * - EmberScarab (Bọ Cánh Cứng Lửa): Sinh theo cụm quanh hố thiên thạch (Crater), ăn hồi +3 HP và +12 Mana.
 */
public class VolcanoEcosystem {
    private static final Color COLOR_WORM   = new Color(249, 115, 22);
    private static final Color COLOR_CRAB   = new Color(168, 85, 247);
    private static final Color COLOR_SCARAB = new Color(250, 204, 21);

    public static class MagmaWorm {
        public enum Phase { HIDDEN, TELEGRAPH, EXPOSED, COOLDOWN }

        private final double x, y;
        private double angle = 0.0;
        private int health;
        private final int maxHealth;
        private boolean alive = true;
        private boolean expAwarded = false;
        private Phase phase = Phase.HIDDEN;
        private double timer = 0.0;
        private double animTimer = Math.random() * 5.0;
        private double poisonTimer = 0.0;
        private double poisonTickTimer = 0.0;
        private int poisonDmgPerTick = 0;

        public MagmaWorm(double x, double y) {
            this.x = x;
            this.y = y;
            this.maxHealth = Config.VolcanoCreatures.WORM_HP;
            this.health = this.maxHealth;
        }

        public double getX() { return x; }
        public double getY() { return y; }
        public double getAngle() { return angle; }
        public int getHealth() { return health; }
        public int getMaxHealth() { return maxHealth; }
        public boolean isAlive() { return alive; }
        public Phase getPhase() { return phase; }
        public double getTimer() { return timer; }
        public double getAnimTimer() { return animTimer; }
        public boolean isTargetable() { return phase == Phase.EXPOSED || phase == Phase.TELEGRAPH; }

        public void setPhaseForTest(Phase p, double timer) {
            this.phase = p;
            this.timer = timer;
        }

        public void takeDamage(int dmg, FloatingTextManager texts, ParticleSystem particles) {
            if (!alive) return;
            health = Math.max(0, health - dmg);
            if (texts != null) {
                texts.spawn(x, y - 24, "-" + dmg, COLOR_WORM, 1.0, 13);
            }
            if (particles != null) {
                particles.spawnMeteorEmber(x, y);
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

    public static class ObsidianCrab {
        public enum State { CHASE, GUARD, FLIPPED }

        private double x, y, angle;
        private int health;
        private final int maxHealth;
        private boolean alive = true;
        private boolean expAwarded = false;
        private State state = State.CHASE;
        private double stateTimer = 0.0;
        private double attackCooldown = 0.0;
        private double animTimer = Math.random() * 5.0;
        private double poisonTimer = 0.0;
        private double poisonTickTimer = 0.0;
        private int poisonDmgPerTick = 0;

        public ObsidianCrab(double x, double y) {
            this.x = x;
            this.y = y;
            this.angle = Math.random() * Math.PI * 2.0;
            this.maxHealth = Config.VolcanoCreatures.CRAB_HP;
            this.health = this.maxHealth;
        }

        public double getX() { return x; }
        public double getY() { return y; }
        public double getAngle() { return angle; }
        public void setAngle(double angle) { this.angle = angle; }
        public int getHealth() { return health; }
        public int getMaxHealth() { return maxHealth; }
        public boolean isAlive() { return alive; }
        public State getState() { return state; }
        public double getAnimTimer() { return animTimer; }
        public boolean isGuarding() { return state == State.GUARD; }
        public boolean isFlipped() { return state == State.FLIPPED; }

        public void setStateForTest(State s, double timer) {
            this.state = s;
            this.stateTimer = timer;
        }

        public int takeDirectionalDamage(int rawDmg, double hitFromX, double hitFromY, boolean isDot,
                                         FloatingTextManager texts, ParticleSystem particles) {
            if (!alive) return 0;
            int finalDmg = rawDmg;
            String tag = "";
            Color col = new Color(248, 113, 113);

            if (!isDot) {
                if (state == State.FLIPPED) {
                    finalDmg = Math.max(1, (int) Math.round(rawDmg * Config.VolcanoCreatures.CRAB_FLIP_MULT));
                    tag = " [LẬT NGỬA!]";
                    col = new Color(250, 204, 21);
                } else {
                    double dx = hitFromX - x;
                    double dy = hitFromY - y;
                    double d = Math.hypot(dx, dy);
                    if (d > 1e-4) {
                        double cos = (dx * Math.cos(angle) + dy * Math.sin(angle)) / d;
                        if (cos > 0.25) {
                            finalDmg = Math.max(1, (int) Math.round(rawDmg * (1.0 - Config.VolcanoCreatures.CRAB_FRONT_REDUCTION)));
                            tag = " [GIÁP CỨNG]";
                            col = new Color(148, 163, 184);
                            if (state == State.CHASE) {
                                state = State.GUARD;
                                stateTimer = Config.VolcanoCreatures.CRAB_GUARD_DURATION;
                            }
                        } else if (cos < -0.25) {
                            finalDmg = Math.max(1, (int) Math.round(rawDmg * Config.VolcanoCreatures.CRAB_BACK_MULT));
                            tag = " [ĐÁNH LƯNG!]";
                            col = new Color(250, 204, 21);
                        }
                    }
                }
            }

            health = Math.max(0, health - finalDmg);
            if (texts != null) {
                texts.spawn(x, y - 24, "-" + finalDmg + tag, col, 1.0, 13);
            }
            if (particles != null) {
                particles.spawnTrapSparks(x, y);
            }
            if (health <= 0) {
                alive = false;
            }
            return finalDmg;
        }

        public void inflictPoison(double duration, int dmgPerTick) {
            this.poisonTimer = Math.max(this.poisonTimer, duration);
            this.poisonDmgPerTick = dmgPerTick;
            this.poisonTickTimer = 0.5;
        }

        public void flip(double duration) {
            this.state = State.FLIPPED;
            this.stateTimer = Math.max(this.stateTimer, duration);
        }
    }

    public static class EmberScarab {
        private double x, y, angle;
        private double lifeTimer;
        private double animTimer = Math.random() * 4.0;
        private boolean alive = true;
        private boolean awarded = false;

        public EmberScarab(double x, double y) {
            this.x = x;
            this.y = y;
            this.angle = Math.random() * Math.PI * 2.0;
            this.lifeTimer = Config.VolcanoCreatures.SCARAB_LIFETIME;
        }

        public double getX() { return x; }
        public double getY() { return y; }
        public double getAngle() { return angle; }
        public double getAnimTimer() { return animTimer; }
        public boolean isAlive() { return alive; }
    }

    private final List<MagmaWorm> worms = new ArrayList<>();
    private final List<ObsidianCrab> crabs = new ArrayList<>();
    private final List<EmberScarab> scarabs = new ArrayList<>();
    private double scarabSpawnCooldown = 0.0;

    public void reset() {
        worms.clear();
        crabs.clear();
        scarabs.clear();
        scarabSpawnCooldown = 0.0;
    }

    public List<MagmaWorm> getWorms() { return worms; }
    public List<ObsidianCrab> getCrabs() { return crabs; }
    public List<EmberScarab> getScarabs() { return scarabs; }

    public int update(double dt, PlayerSnake player, ChunkManager world,
                      List<PoisonBolt> projectiles, MeteorManager meteorManager,
                      Camera camera, ParticleSystem particles, FloatingTextManager texts) {
        if (player == null) return 0;
        if (scarabSpawnCooldown > 0.0) {
            scarabSpawnCooldown = Math.max(0.0, scarabSpawnCooldown - dt);
        }

        maintainSpawns(player, world);
        updateMeteorScarabs(meteorManager);
        int kills = 0;
        kills += updateWorms(dt, player, world, projectiles, camera, particles, texts);
        kills += updateCrabs(dt, player, world, projectiles, camera, particles, texts);
        updateScarabs(dt, player, world, projectiles, particles, texts);
        return kills;
    }

    private void maintainSpawns(PlayerSnake player, ChunkManager world) {
        if (world == null) return;
        int wormAttempts = 0;
        while (worms.size() < Config.VolcanoCreatures.WORM_TARGET && wormAttempts < 12) {
            wormAttempts++;
            double ang = Math.random() * Math.PI * 2.0;
            double dist = 280.0 + Math.random() * 680.0;
            double sx = player.getX() + Math.cos(ang) * dist;
            double sy = player.getY() + Math.sin(ang) * dist;
            if (world.isOnLava(sx, sy) && !world.checkCollision(sx, sy, 18.0).collided) {
                worms.add(new MagmaWorm(sx, sy));
            }
        }

        int crabAttempts = 0;
        while (crabs.size() < Config.VolcanoCreatures.CRAB_TARGET && crabAttempts < 12) {
            crabAttempts++;
            double ang = Math.random() * Math.PI * 2.0;
            double dist = 340.0 + Math.random() * 640.0;
            double sx = player.getX() + Math.cos(ang) * dist;
            double sy = player.getY() + Math.sin(ang) * dist;
            if (world.isSafeGround(sx, sy, 20.0)) {
                crabs.add(new ObsidianCrab(sx, sy));
            }
        }
    }

    private void updateMeteorScarabs(MeteorManager meteorManager) {
        if (meteorManager == null) return;
        for (MeteorManager.Meteor m : meteorManager.getMeteors()) {
            if (m.getPhase() == MeteorManager.Meteor.Phase.CRATER && !m.isScarabsSpawned()) {
                m.setScarabsSpawned(true);
                if (scarabSpawnCooldown <= 0.0
                        && scarabs.size() < Config.VolcanoCreatures.SCARAB_MAX_ACTIVE
                        && Math.random() < Config.VolcanoCreatures.SCARAB_SPAWN_CHANCE) {
                    int count = 2 + (Math.random() < 0.5 ? 1 : 0);
                    spawnScarabClusterAt(m.getTargetX(), m.getTargetY(), count);
                    scarabSpawnCooldown = Config.VolcanoCreatures.SCARAB_SPAWN_COOLDOWN;
                }
            }
        }
    }

    public void spawnScarabClusterAt(double cx, double cy, int count) {
        for (int i = 0; i < count && scarabs.size() < Config.VolcanoCreatures.SCARAB_MAX_ACTIVE; i++) {
            double ang = i * (Math.PI * 2.0 / Math.max(1, count)) + Math.random() * 0.5;
            double r = 24.0 + Math.random() * 24.0;
            scarabs.add(new EmberScarab(cx + Math.cos(ang) * r, cy + Math.sin(ang) * r));
        }
    }

    private int updateWorms(double dt, PlayerSnake player, ChunkManager world,
                          List<PoisonBolt> projectiles, Camera camera,
                          ParticleSystem particles, FloatingTextManager texts) {
        int kills = 0;
        for (Iterator<MagmaWorm> it = worms.iterator(); it.hasNext(); ) {
            MagmaWorm w = it.next();
            double dist = Math.hypot(player.getX() - w.x, player.getY() - w.y);

            if (!w.alive) {
                if (!w.expAwarded) {
                    w.expAwarded = true;
                    kills++;
                    player.addExp(Config.VolcanoCreatures.WORM_EXP, Config.VolcanoCreatures.WORM_SCORE, particles, texts);
                    player.healOnKill(Config.VolcanoCreatures.WORM_HEAL, particles, texts);
                    if (texts != null) {
                        texts.spawn(w.x, w.y - 28,
                                "★ DIỆT SÂU DUNG NHAM (+" + Config.VolcanoCreatures.WORM_EXP + " EXP)!",
                                COLOR_WORM, 1.8, 15);
                    }
                }
                it.remove();
                continue;
            }
            if (world != null && dist > Config.Ecosystem.DESPAWN_DIST) {
                it.remove();
                continue;
            }

            w.animTimer += dt;
            if (w.poisonTimer > 0.0) {
                w.poisonTimer -= dt;
                w.poisonTickTimer -= dt;
                if (w.poisonTickTimer <= 0.0) {
                    w.poisonTickTimer = 0.5;
                    w.takeDamage(w.poisonDmgPerTick, texts, particles);
                }
            }

            switch (w.phase) {
                case HIDDEN -> {
                    if (player.isAlive() && !player.isHidden() && dist <= Config.VolcanoCreatures.WORM_DETECT_RADIUS) {
                        w.phase = MagmaWorm.Phase.TELEGRAPH;
                        w.timer = Config.VolcanoCreatures.WORM_TELEGRAPH_TIME;
                        w.angle = Math.atan2(player.getY() - w.y, player.getX() - w.x);
                        if (texts != null) {
                            texts.spawn(w.x, w.y - 24, "♨ DUNG NHAM SỦI BỌT!", COLOR_WORM, 0.8, 13);
                        }
                    }
                }
                case TELEGRAPH -> {
                    w.timer -= dt;
                    if (!player.isHidden()) {
                        w.angle = Math.atan2(player.getY() - w.y, player.getX() - w.x);
                    }
                    if (particles != null && Math.random() < 0.35) {
                        particles.spawnMeteorEmber(w.x, w.y);
                    }
                    if (w.timer <= 0.0) {
                        if (projectiles != null) {
                            projectiles.add(new PoisonBolt(
                                    w.x + Math.cos(w.angle) * 20.0,
                                    w.y + Math.sin(w.angle) * 20.0,
                                    w.angle,
                                    Config.VolcanoCreatures.WORM_FIRE_SPEED,
                                    true,
                                    Config.VolcanoCreatures.WORM_FIRE_DAMAGE,
                                    Config.VolcanoCreatures.WORM_FIRE_DOT,
                                    1.35));
                        }
                        SoundManager.playVenomSpit();
                        w.phase = MagmaWorm.Phase.EXPOSED;
                        w.timer = Config.VolcanoCreatures.WORM_EXPOSED_TIME;
                    }
                }
                case EXPOSED -> {
                    w.timer -= dt;
                    if (w.timer <= 0.0) {
                        w.phase = MagmaWorm.Phase.COOLDOWN;
                        w.timer = Config.VolcanoCreatures.WORM_COOLDOWN;
                    }
                }
                case COOLDOWN -> {
                    w.timer -= dt;
                    if (w.timer <= 0.0) {
                        w.phase = MagmaWorm.Phase.HIDDEN;
                    }
                }
            }

            // Nhận sát thương từ Dash hoặc Đạn độc Q khi lộ diện
            if (w.isTargetable() && w.alive) {
                if (player.isDashing() && dist < 34.0 && player.tryRegisterDashHit(w)) {
                    int dashDmg = 45 + player.getSkillDamageBonus();
                    w.takeDamage(dashDmg, texts, particles);
                    if (camera != null) camera.shake(7.0);
                }
                if (projectiles != null && w.alive) {
                    for (PoisonBolt bolt : projectiles) {
                        if (!bolt.isAlive() || bolt.isHostileToPlayer()) continue;
                        if (Math.hypot(bolt.getX() - w.x, bolt.getY() - w.y) < 32.0) {
                            int imp = Config.SnakeConfig.VENOM_IMPACT_DMG + player.getSkillDamageBonus();
                            int dot = Config.SnakeConfig.VENOM_DOT_DMG + (player.getSkillDamageBonus() / 3);
                            w.takeDamage(imp, texts, particles);
                            w.inflictPoison(Config.SnakeConfig.VENOM_DOT_DURATION, dot);
                            bolt.setAlive(false);
                            if (particles != null) particles.spawnPoisonSplash(bolt.getX(), bolt.getY());
                            break;
                        }
                    }
                }
            }
        }
        return kills;
    }

    private int updateCrabs(double dt, PlayerSnake player, ChunkManager world,
                          List<PoisonBolt> projectiles, Camera camera,
                          ParticleSystem particles, FloatingTextManager texts) {
        int kills = 0;
        for (Iterator<ObsidianCrab> it = crabs.iterator(); it.hasNext(); ) {
            ObsidianCrab c = it.next();
            double dist = Math.hypot(player.getX() - c.x, player.getY() - c.y);

            if (!c.alive) {
                if (!c.expAwarded) {
                    c.expAwarded = true;
                    kills++;
                    player.addExp(Config.VolcanoCreatures.CRAB_EXP, Config.VolcanoCreatures.CRAB_SCORE, particles, texts);
                    player.healOnKill(Config.VolcanoCreatures.CRAB_HEAL, particles, texts);
                    if (texts != null) {
                        texts.spawn(c.x, c.y - 28,
                                "★ DIỆT CUA HẮC DIỆN (+" + Config.VolcanoCreatures.CRAB_EXP + " EXP)!",
                                COLOR_CRAB, 2.0, 15);
                    }
                }
                it.remove();
                continue;
            }
            if (world != null && dist > Config.Ecosystem.DESPAWN_DIST) {
                it.remove();
                continue;
            }

            c.animTimer += dt;
            if (c.attackCooldown > 0.0) c.attackCooldown -= dt;

            if (c.poisonTimer > 0.0) {
                c.poisonTimer -= dt;
                c.poisonTickTimer -= dt;
                if (c.poisonTickTimer <= 0.0) {
                    c.poisonTickTimer = 0.5;
                    c.takeDirectionalDamage(c.poisonDmgPerTick, c.x, c.y, true, texts, particles);
                }
            }

            if (c.state == ObsidianCrab.State.FLIPPED || c.state == ObsidianCrab.State.GUARD) {
                c.stateTimer -= dt;
                if (c.stateTimer <= 0.0) {
                    c.state = ObsidianCrab.State.CHASE;
                }
            } else {
                // CHASE / PATROL
                boolean aggro = player.isAlive() && !player.isHidden() && dist < 380.0;
                if (aggro) {
                    double targetAng = Math.atan2(player.getY() - c.y, player.getX() - c.x);
                    double diff = targetAng - c.angle;
                    while (diff < -Math.PI) diff += Math.PI * 2.0;
                    while (diff > Math.PI) diff -= Math.PI * 2.0;
                    double turn = 1.8 * dt; // Xoay vừa phải để người chơi vòng ra sau lưng
                    c.angle += Math.abs(diff) < turn ? diff : Math.signum(diff) * turn;
                } else if (Math.random() < 0.02) {
                    c.angle += (Math.random() - 0.5) * 1.1;
                }

                double spd = aggro ? Config.VolcanoCreatures.CRAB_SPEED : Config.VolcanoCreatures.CRAB_SPEED * 0.55;
                double nx = c.x + Math.cos(c.angle) * spd * dt;
                double ny = c.y + Math.sin(c.angle) * spd * dt;
                if (world == null || world.isSafeGround(nx, ny, 18.0)) {
                    c.x = nx;
                    c.y = ny;
                } else {
                    c.angle += Math.PI * 0.65;
                }

                // Kẹp càng cận chiến
                if (aggro && dist < 46.0 && c.attackCooldown <= 0.0) {
                    c.attackCooldown = 1.8;
                    if (player.takeDamageAt(Config.VolcanoCreatures.CRAB_DAMAGE, c.x, c.y, camera)) {
                        double pushAng = Math.atan2(player.getY() - c.y, player.getX() - c.x);
                        double k = Config.VolcanoCreatures.CRAB_KNOCKBACK;
                        player.knockback(Math.cos(pushAng) * k, Math.sin(pushAng) * k);
                        if (texts != null) {
                            texts.spawn(player.getX(), player.getY() - 32,
                                    "🦀 CUA ĐÁ KẸP CÀNG (-" + Config.VolcanoCreatures.CRAB_DAMAGE + " HP)!",
                                    new Color(239, 68, 68), 1.6, 15);
                        }
                        SoundManager.playHit();
                    }
                }
            }

            // Va chạm Dash từ người chơi (tính hướng đâm!)
            if (c.alive && player.isDashing() && dist < 36.0 && player.tryRegisterDashHit(c)) {
                int dashDmg = 45 + player.getSkillDamageBonus();
                c.takeDirectionalDamage(dashDmg, player.getX(), player.getY(), false, texts, particles);
                if (camera != null) camera.shake(8.0);
            }

            // Va chạm Đạn độc Q từ người chơi (tính hướng đạn!)
            if (c.alive && projectiles != null) {
                for (PoisonBolt bolt : projectiles) {
                    if (!bolt.isAlive() || bolt.isHostileToPlayer()) continue;
                    if (Math.hypot(bolt.getX() - c.x, bolt.getY() - c.y) < 34.0) {
                        int imp = Config.SnakeConfig.VENOM_IMPACT_DMG + player.getSkillDamageBonus();
                        int dot = Config.SnakeConfig.VENOM_DOT_DMG + (player.getSkillDamageBonus() / 3);
                        c.takeDirectionalDamage(imp, bolt.getX(), bolt.getY(), false, texts, particles);
                        c.inflictPoison(Config.SnakeConfig.VENOM_DOT_DURATION, dot);
                        bolt.setAlive(false);
                        if (particles != null) particles.spawnPoisonSplash(bolt.getX(), bolt.getY());
                        break;
                    }
                }
            }
        }
        return kills;
    }

    private void updateScarabs(double dt, PlayerSnake player, ChunkManager world,
                               List<PoisonBolt> projectiles, ParticleSystem particles, FloatingTextManager texts) {
        for (Iterator<EmberScarab> it = scarabs.iterator(); it.hasNext(); ) {
            EmberScarab s = it.next();
            s.animTimer += dt;
            s.lifeTimer -= dt;
            if (!s.alive || s.lifeTimer <= 0.0) {
                it.remove();
                continue;
            }
            if (Math.random() < 0.06) {
                s.angle += (Math.random() - 0.5) * 1.4;
            }
            double nx = s.x + Math.cos(s.angle) * Config.VolcanoCreatures.SCARAB_SPEED * dt;
            double ny = s.y + Math.sin(s.angle) * Config.VolcanoCreatures.SCARAB_SPEED * dt;
            if (world == null || !world.checkCollision(nx, ny, 8.0).collided) {
                s.x = nx;
                s.y = ny;
            } else {
                s.angle += Math.PI * 0.7;
            }

            boolean collected = false;
            if (player.isAlive() && !player.isHidden() && Math.hypot(player.getX() - s.x, player.getY() - s.y) < 24.0) {
                collected = true;
            } else if (projectiles != null) {
                for (PoisonBolt bolt : projectiles) {
                    if (!bolt.isAlive() || bolt.isHostileToPlayer()) continue;
                    if (Math.hypot(bolt.getX() - s.x, bolt.getY() - s.y) < 26.0) {
                        bolt.setAlive(false);
                        collected = true;
                        break;
                    }
                }
            }

            if (collected && !s.awarded) {
                s.awarded = true;
                s.alive = false;
                player.addExp(Config.VolcanoCreatures.SCARAB_EXP, Config.VolcanoCreatures.SCARAB_SCORE, particles, texts);
                player.healOnKill(Config.VolcanoCreatures.SCARAB_HEAL, particles, texts);
                player.restoreMana(Config.VolcanoCreatures.SCARAB_MANA);
                SoundManager.playEat();
                if (texts != null) {
                    texts.spawn(s.x, s.y - 18,
                            "✦ BỌ LỬA (+" + Config.VolcanoCreatures.SCARAB_HEAL + " HP | +"
                                    + (int) Config.VolcanoCreatures.SCARAB_MANA + " MP)",
                            COLOR_SCARAB, 1.3, 13);
                }
                it.remove();
            }
        }
    }

    public void onRattleTail(PlayerSnake player, double originX, double originY, double radius,
                             ParticleSystem particles, FloatingTextManager texts) {
        for (ObsidianCrab c : crabs) {
            if (!c.alive) continue;
            if (Math.hypot(c.x - originX, c.y - originY) <= radius) {
                c.flip(Config.VolcanoCreatures.CRAB_FLIP_DURATION);
                c.takeDirectionalDamage(15 + player.getSkillDamageBonus(), originX, originY, false, texts, particles);
                if (texts != null) {
                    texts.spawn(c.x, c.y - 38, "★ CUA BỊ LẬT NGỬA (2.5s)!", COLOR_SCARAB, 1.4, 14);
                }
            }
        }
    }

    public boolean blocksHostileProjectile(double x, double y) {
        for (ObsidianCrab c : crabs) {
            if (c.alive && c.isGuarding() && Math.hypot(c.x - x, c.y - y) <= 34.0) {
                return true;
            }
        }
        return false;
    }
}
