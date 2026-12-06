package com.snakearena.entity;

import com.snakearena.core.Config;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.ChunkManager;
import java.util.List;

/**
 * Rắn do AI điều khiển với 2 vai trò:
 * 1. FORAGER: Săn tìm con mồi tự nhiên (Chuột, Ếch, Thỏ).
 * 2. HUNTER: Rắn sát thủ chủ động rình rập và săn đuổi Người Chơi.
 */
public class AISnake extends Snake {
    public enum Role {
        HUNTER,
        FORAGER
    }

    public enum SharkState {
        PATROL,
        STALK,
        LUNGE,
        COOLDOWN
    }

    private final Role role;
    private boolean isHuntingPlayer = false;
    private double targetLockTimer = 0.0;
    private Prey lockedPrey = null;
    private double avoidTimer = 0.0;
    private double avoidAngle = 0.0;
    private int steerDir = (Math.random() < 0.5) ? 1 : -1;
    private double chaseStamina = 2.5;
    private double chaseCooldown = 0.0;
    private double bodyHitCooldown = 0.0;

    // Trạng thái AI & hoạt họa riêng cho Cá Mập (Map 2 - OceanStage)
    private SharkState sharkState = SharkState.PATROL;
    private double sharkStateTimer = 0.0;
    private double sharkLungeCooldown = 0.0;
    private double sharkWindupAngle = 0.0;
    private double swimPhase = Math.random() * Math.PI * 2.0;

    public AISnake(double x, double y) {
        this(x, y, 1);
    }

    public AISnake(double x, double y, int playerLevel) {
        this(x, y, (Math.random() < 0.60) ? Role.HUNTER : Role.FORAGER);
        int scaledMax = Config.SnakeConfig.AI_SNAKE_MAX_HP + 25 * Math.max(0, playerLevel - 1);
        this.maxHealth = scaledMax;
        this.health = scaledMax;
    }

    public AISnake(double x, double y, Role role) {
        super(x, y, false);
        this.role = role;
        this.speed = Config.SnakeConfig.BASE_SPEED * 0.85;
    }

    public void updateAI(double dt, ChunkManager world, List<Prey> preys, PlayerSnake player, ParticleSystem particles) {
        if (world != null && world.getStage() != null && world.getStage().isWaterWorld()) {
            updateSharkAI(dt, world, preys, player, particles);
            return;
        }
        targetLockTimer -= dt;
        if (bodyHitCooldown > 0) bodyHitCooldown -= dt;
        if (chaseCooldown > 0) {
            chaseCooldown -= dt;
            if (chaseCooldown <= 0) {
                chaseStamina = 2.5;
            }
        } else if (!isHuntingPlayer && chaseStamina < 2.5) {
            chaseStamina = Math.min(2.5, chaseStamina + dt * (2.5 / 4.0));
        }

        // CƠ CHẾ SĂN NGƯỜI CHƠI (PREDATOR HUNTING PLAYER) có giới hạn thể lực (2.5s đuổi, hồi 4s)
        if (role == Role.HUNTER && player != null && player.isAlive() && chaseCooldown <= 0) {
            double distToPlayer = Math.hypot(player.getX() - x, player.getY() - y);

            // NẾU NGƯỜI CHƠI ẨN NẤP TRONG BỤI RẬM -> KHÔNG THỂ KHÓA TỪ XA NẾU CHƯA TIẾN VÀO SÁT BỤI!
            double detectRadius = player.isHidden()
                    ? Config.Terrain.BUSH_CLOSE_DETECT_RADIUS
                    : Config.Ecosystem.AI_HUNTER_AGGRO_RADIUS;

            if (distToPlayer <= detectRadius && chaseStamina > 0) {
                isHuntingPlayer = true;
                chaseStamina -= dt;
                if (chaseStamina <= 0) {
                    chaseStamina = 0;
                    chaseCooldown = 4.0;
                    isHuntingPlayer = false;
                } else {
                    double directAngle = Math.atan2(player.getY() - y, player.getX() - x);
                    // Đánh vòng (flank) thay vì lao thẳng vào thân/đuôi người chơi
                    if (distToPlayer > 70.0) {
                        targetAngle = directAngle + steerDir * 0.35;
                    } else {
                        targetAngle = directAngle;
                    }
                    // Né thân người chơi nếu sắp đâm vào segment (i >= 2)
                    List<SnakeSegment> pSegs = player.getSegments();
                    for (int i = 2; i < pSegs.size(); i++) {
                        SnakeSegment seg = pSegs.get(i);
                        double dSeg = Math.hypot(seg.x - (x + Math.cos(angle) * 28.0), seg.y - (y + Math.sin(angle) * 28.0));
                        if (dSeg < 34.0) {
                            targetAngle = Math.atan2(y - seg.y, x - seg.x) + steerDir * 0.45;
                            break;
                        }
                    }
                    speed = Config.Ecosystem.AI_HUNTER_SPEED;
                }
            } else {
                isHuntingPlayer = false;
            }
        } else {
            isHuntingPlayer = false;
        }

        // Nếu không săn người chơi thì săn các con mồi xung quanh hoặc đi tuần tra
        if (!isHuntingPlayer) {
            speed = Config.SnakeConfig.BASE_SPEED * 0.80;

            if (targetLockTimer <= 0 || lockedPrey == null || !lockedPrey.isAlive()) {
                Prey nearest = null;
                double minDist = 380.0;
                for (Prey p : preys) {
                    if (!p.isAlive()) continue;
                    double d = Math.hypot(p.getX() - x, p.getY() - y);
                    if (d < minDist) {
                        minDist = d;
                        nearest = p;
                    }
                }
                lockedPrey = nearest;
                targetLockTimer = 2.5; // Khóa mục tiêu trong 2.5 giây chống rung giật
            }

            if (lockedPrey != null && lockedPrey.isAlive()) {
                targetAngle = Math.atan2(lockedPrey.getY() - y, lockedPrey.getX() - x);
            } else {
                if (Math.random() < 0.03) {
                    targetAngle += (Math.random() - 0.5) * 1.4;
                }
            }
        }

        // Thoát khẩn cấp nếu AI đang nằm bên trong vũng dung nham (quét 16 hướng ở 40-120px)
        if (world.isOnLava(x, y)) {
            double[] scanDists = { 40.0, 80.0, 120.0 };
            outerEscape:
            for (double d : scanDists) {
                for (int i = 0; i < 16; i++) {
                    double candAngle = i * (Math.PI * 2.0 / 16.0);
                    double tx = x + Math.cos(candAngle) * d;
                    double ty = y + Math.sin(candAngle) * d;
                    if (world.isSafeGround(tx, ty, 12.0)) {
                        avoidAngle = candAngle;
                        targetAngle = candAngle;
                        avoidTimer = 0.40;
                        break outerEscape;
                    }
                }
            }
        } else if (avoidTimer > 0) {
            // Né vũng dung nham (Map 3) và đá chắn / tường cản đường
            avoidTimer -= dt;
            targetAngle = avoidAngle;
        } else {
            double lookShort = 32.0;
            double lookLong = 56.0;

            boolean dangerCurrent = world.isOnLava(x + Math.cos(angle) * lookShort, y + Math.sin(angle) * lookShort)
                    || world.isOnLava(x + Math.cos(angle) * lookLong, y + Math.sin(angle) * lookLong)
                    || world.checkCollision(x + Math.cos(angle) * lookShort, y + Math.sin(angle) * lookShort, 12.0).collided;

            boolean dangerTarget = world.isOnLava(x + Math.cos(targetAngle) * lookShort, y + Math.sin(targetAngle) * lookShort)
                    || world.isOnLava(x + Math.cos(targetAngle) * lookLong, y + Math.sin(targetAngle) * lookLong)
                    || world.checkCollision(x + Math.cos(targetAngle) * lookShort, y + Math.sin(targetAngle) * lookShort, 12.0).collided;

            if (dangerCurrent || dangerTarget) {
                double baseAngle = dangerCurrent ? angle : targetAngle;
                double[] steerOffsets = {
                    steerDir * 0.65, -steerDir * 0.65,
                    steerDir * 1.30, -steerDir * 1.30,
                    steerDir * 2.00, -steerDir * 2.00,
                    Math.PI
                };
                for (double off : steerOffsets) {
                    double candAngle = baseAngle + off;
                    double lx = x + Math.cos(candAngle) * lookLong;
                    double ly = y + Math.sin(candAngle) * lookLong;
                    double sx = x + Math.cos(candAngle) * lookShort;
                    double sy = y + Math.sin(candAngle) * lookShort;
                    if (!world.isOnLava(lx, ly) && !world.isOnLava(sx, sy)
                            && !world.checkCollision(sx, sy, 12.0).collided) {
                        avoidAngle = candAngle;
                        targetAngle = candAngle;
                        avoidTimer = 0.32; // Giữ hướng né 0.32s tránh lắc qua lại ở mép hồ
                        break;
                    }
                }
            }
        }

        // Cập nhật di chuyển vật lý
        super.update(dt, world, particles);
    }

    /**
     * AI 4 trạng thái cho Cá Mập Map 2 (PATROL -> STALK -> LUNGE -> COOLDOWN),
     * kết hợp lái mượt (turnRate giới hạn), xuôi dòng hải lưu và né đảo cát / rạn san hô sớm.
     */
    private void updateSharkAI(double dt, ChunkManager world, List<Prey> preys, PlayerSnake player, ParticleSystem particles) {
        if (bodyHitCooldown > 0) bodyHitCooldown -= dt;
        if (sharkLungeCooldown > 0) sharkLungeCooldown = Math.max(0.0, sharkLungeCooldown - dt);
        targetLockTimer -= dt;

        double targetSpeed = Config.SnakeConfig.BASE_SPEED * 0.85;
        double turnRate = 3.2; // rad/s
        double desiredAngle = targetAngle;

        // Xác định mục tiêu tiềm năng (ưu tiên người chơi nếu không ẩn nấp, hoặc con mồi gần)
        boolean hasPlayerTarget = (role == Role.HUNTER && player != null && player.isAlive());
        double distToPlayer = hasPlayerTarget ? Math.hypot(player.getX() - x, player.getY() - y) : Double.MAX_VALUE;
        double detectRadius = (player != null && player.isHidden())
                ? Config.Terrain.BUSH_CLOSE_DETECT_RADIUS
                : Config.Ecosystem.AI_HUNTER_AGGRO_RADIUS;
        boolean playerDetected = hasPlayerTarget && distToPlayer <= detectRadius;

        switch (sharkState) {
            case PATROL -> {
                isHuntingPlayer = false;
                turnRate = 2.6;
                targetSpeed = Config.SnakeConfig.BASE_SPEED * 0.86;

                // Bơi lượn hình cung mềm mại & ưu tiên xuôi theo dòng hải lưu
                com.snakearena.world.CurrentZone cz = world.getCurrentZoneAt(x, y);
                if (cz != null && !cz.isWhirlpool()) {
                    double flowAng = Math.atan2(cz.getDy(), cz.getDx());
                    desiredAngle = flowAng + Math.sin(slitherTime * 0.85) * 0.35;
                } else {
                    desiredAngle = angle + Math.sin(slitherTime * 0.9 + steerDir) * 0.55 * dt * 2.5;
                }

                if (playerDetected) {
                    sharkState = SharkState.STALK;
                    sharkStateTimer = 0.0;
                }
            }
            case STALK -> {
                if (!playerDetected) {
                    sharkState = SharkState.PATROL;
                    sharkStateTimer = 0.0;
                    isHuntingPlayer = false;
                    break;
                }
                isHuntingPlayer = true;
                turnRate = 4.2;
                targetSpeed = Config.Ecosystem.AI_HUNTER_SPEED * 1.08;

                double directAng = Math.atan2(player.getY() - y, player.getX() - x);
                // Tiếp cận từ góc chéo thay vì lao thẳng đơn điệu
                desiredAngle = (distToPlayer > 140.0) ? (directAng + steerDir * 0.38) : directAng;

                // Né thân người chơi nếu sắp đâm vào đốt thân (i >= 2)
                List<SnakeSegment> pSegs = player.getSegments();
                for (int i = 2; i < pSegs.size(); i++) {
                    SnakeSegment seg = pSegs.get(i);
                    double dSeg = Math.hypot(seg.x - (x + Math.cos(angle) * 32.0), seg.y - (y + Math.sin(angle) * 32.0));
                    if (dSeg < 38.0) {
                        desiredAngle = Math.atan2(y - seg.y, x - seg.x) + steerDir * 0.50;
                        break;
                    }
                }

                // Vào tầm gần & hết hồi chiêu -> chuyển sang LUNGE (0.35s lấy đà + phóng vọt)
                if (distToPlayer <= 145.0 && sharkLungeCooldown <= 0.0) {
                    sharkState = SharkState.LUNGE;
                    sharkStateTimer = 0.0;
                    sharkWindupAngle = directAng;
                }
            }
            case LUNGE -> {
                isHuntingPlayer = true;
                sharkStateTimer += dt;
                if (sharkStateTimer < 0.35) {
                    // Pha lấy đà (0.35s): khựng nhẹ và khóa hướng mũi về phía mục tiêu
                    targetSpeed = Config.SnakeConfig.BASE_SPEED * 0.28;
                    turnRate = 5.5;
                    if (player != null && player.isAlive() && !player.isHidden()) {
                        sharkWindupAngle = Math.atan2(player.getY() - y, player.getX() - x);
                    }
                    desiredAngle = sharkWindupAngle;
                } else if (sharkStateTimer < 0.78) {
                    // Pha phóng vọt (dash ~0.43s) kèm bọt nước tung tóe
                    targetSpeed = Config.Ecosystem.AI_HUNTER_SPEED * 1.58;
                    turnRate = 1.6;
                    desiredAngle = sharkWindupAngle;
                    if (particles != null && Math.random() < 0.65) {
                        particles.spawnWaterBubble(x - Math.cos(angle) * 22.0, y - Math.sin(angle) * 22.0);
                    }
                } else {
                    sharkState = SharkState.COOLDOWN;
                    sharkStateTimer = 0.0;
                    sharkLungeCooldown = 2.6;
                    isHuntingPlayer = false;
                }
            }
            case COOLDOWN -> {
                isHuntingPlayer = false;
                sharkStateTimer += dt;
                turnRate = 2.8;
                targetSpeed = Config.SnakeConfig.BASE_SPEED * 0.65;
                desiredAngle = angle + steerDir * 0.45 * dt * 2.0;
                if (sharkStateTimer >= 0.90) {
                    sharkState = playerDetected ? SharkState.STALK : SharkState.PATROL;
                    sharkStateTimer = 0.0;
                }
            }
        }

        // Né đảo cát (vùng cạn) & rạn san hô sớm bằng tia dò phía trước mũi
        if (avoidTimer > 0.0) {
            avoidTimer -= dt;
            desiredAngle = avoidAngle;
        } else {
            double lookNear = 52.0;
            double lookFar = 92.0;
            boolean dangerAhead = isSharkObstacle(world, x + Math.cos(angle) * lookNear, y + Math.sin(angle) * lookNear)
                    || isSharkObstacle(world, x + Math.cos(angle) * lookFar, y + Math.sin(angle) * lookFar);
            if (dangerAhead) {
                double[] steerOffsets = {
                    steerDir * 0.70, -steerDir * 0.70,
                    steerDir * 1.35, -steerDir * 1.35,
                    steerDir * 2.05, -steerDir * 2.05,
                    Math.PI
                };
                for (double off : steerOffsets) {
                    double cand = angle + off;
                    if (!isSharkObstacle(world, x + Math.cos(cand) * lookNear, y + Math.sin(cand) * lookNear)
                            && !isSharkObstacle(world, x + Math.cos(cand) * lookFar, y + Math.sin(cand) * lookFar)) {
                        avoidAngle = cand;
                        desiredAngle = cand;
                        avoidTimer = 0.36;
                        break;
                    }
                }
            }
        }

        // Gia tốc & lái góc mượt (Smooth Steering)
        speed += (targetSpeed - speed) * Math.min(1.0, dt * 6.5);
        double diff = desiredAngle - angle;
        while (diff < -Math.PI) diff += Math.PI * 2.0;
        while (diff > Math.PI) diff -= Math.PI * 2.0;
        double maxStep = turnRate * dt;
        targetAngle = angle + Math.signum(diff) * Math.min(Math.abs(diff), maxStep);

        // Đồng bộ pha quẫy đuôi theo tốc độ bơi thực tế
        swimPhase += dt * (4.5 + (speed / Math.max(1.0, Config.SnakeConfig.BASE_SPEED)) * 5.5);

        super.update(dt, world, particles);
    }

    private static boolean isSharkObstacle(ChunkManager world, double wx, double wy) {
        return !world.isInWater(wx, wy) || world.checkCollision(wx, wy, 16.0).collided;
    }

    public Role getRole() { return role; }
    public boolean isHuntingPlayer() { return isHuntingPlayer; }
    public boolean canTakeBodyHit() { return bodyHitCooldown <= 0; }
    public void triggerBodyHitCooldown() { bodyHitCooldown = 0.5; }
    public SharkState getSharkState() { return sharkState; }
    public boolean isSharkLungeWindup() { return sharkState == SharkState.LUNGE && sharkStateTimer < 0.35; }
    public boolean isSharkLungeDashing() { return sharkState == SharkState.LUNGE && sharkStateTimer >= 0.35; }
    public double getSwimPhase() { return swimPhase; }
}
