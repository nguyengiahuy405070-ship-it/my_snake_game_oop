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

    public Role getRole() { return role; }
    public boolean isHuntingPlayer() { return isHuntingPlayer; }
    public boolean canTakeBodyHit() { return bodyHitCooldown <= 0; }
    public void triggerBodyHitCooldown() { bodyHitCooldown = 0.5; }
}
