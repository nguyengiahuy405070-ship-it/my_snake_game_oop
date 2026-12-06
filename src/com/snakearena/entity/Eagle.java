package com.snakearena.entity;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.core.SoundManager;
import com.snakearena.render.FloatingTextManager;
import com.snakearena.render.ParticleSystem;
import java.awt.Color;
import java.util.List;

/**
 * Đại bàng săn mồi trên không (Apex Aerial Predator).
 * Cơ chế Săn mồi Bổ nhào (Swoop Attack):
 * 1. TELEGRAPH: Bóng đen báo hiệu xuất hiện trên mặt đất vài giây, rình rập và khóa tọa độ.
 * 2. SWOOP: Bổ nhào cực nhanh từ trên cao xuống điểm đã khóa.
 * 3. IMPACT: Đập xuống mặt đất gây sát thương diện rộng (trừ khi mục tiêu trốn trong bụi rậm).
 * 4. ASCEND: Bay vút lên trời và rời đi.
 */
public class Eagle {
    public enum State {
        TELEGRAPH,  // Bóng báo hiệu trên mặt đất vài giây trước khi tấn công
        SWOOP,      // Lao xuống từ trên cao
        ASCEND      // Bay vút lên trời và biến mất
    }

    private State state = State.TELEGRAPH;
    private double timer;
    private boolean locked = false;

    // Tọa độ mục tiêu trên mặt đất (nơi bóng đổ và điểm dậm chân)
    private double groundX;
    private double groundY;

    // Tọa độ đại bàng trên không gian 3D
    private double x;
    private double y;
    private double altitude = 360.0; // Độ cao (360: bầu trời, 0: mặt đất)
    private double exitVx = 0.0;
    private double exitVy = 0.0;
    private double vx = 0.0;
    private double vy = 0.0;
    private boolean facingRight = true;
    private double bankAngle = 0.0;
    private double orbitAngle = Math.random() * Math.PI * 2.0;
    private double swoopStartX = 0.0;
    private double swoopStartY = 0.0;

    private boolean alive = true;
    private double wingTimer = 0.0;
    private boolean impactDone = false;
    private int stageId = 1;

    public Eagle(double targetStartX, double targetStartY, int stageId) {
        this.groundX = targetStartX;
        this.groundY = targetStartY;
        this.stageId = stageId;
        this.timer = Config.Ecosystem.EAGLE_TELEGRAPH_TIME;
        this.altitude = 360.0;
        this.x = groundX;
        this.y = groundY - 180.0;
        this.state = State.TELEGRAPH;
    }

    public Eagle(double targetStartX, double targetStartY) {
        this(targetStartX, targetStartY, 1);
    }

    public void update(double dt, List<? extends Snake> snakes, List<Prey> preys,
                       PlayerSnake player, Camera camera, ParticleSystem particles, FloatingTextManager texts) {
        wingTimer += dt;

        switch (state) {
            case TELEGRAPH -> {
                timer -= dt;

                // Trong giai đoạn rình rập chưa khóa (còn hơn 0.9s), bóng bám theo Người chơi (nếu không ẩn nấp trong bụi từ xa)
                if (timer > Config.Ecosystem.EAGLE_LOCK_TIME) {
                    if (player != null && player.isAlive()) {
                        double distToPlayer = Math.hypot(player.getX() - groundX, player.getY() - groundY);
                        if (!player.isHidden() || distToPlayer <= Config.Terrain.BUSH_CLOSE_DETECT_RADIUS) {
                            // Lerp nhẹ nhàng bóng theo người chơi khi lộ diện hoặc đã tiến sát bụi
                            groundX += (player.getX() - groundX) * 0.08;
                            groundY += (player.getY() - groundY) * 0.08;
                        }
                    }
                    locked = false;
                } else {
                    // Trong 0.9s cuối: KHÓA TỌA ĐỘ MẶT ĐẤT!
                    // Bóng dừng lại cố định để người chơi kịp dùng Sprint/Dash hoặc chui vào bụi cây né đòn
                    if (!locked) {
                        locked = true;
                        if (texts != null) {
                            String lockMsg = (stageId == 2) ? "⚠ HẢI ÂU KHÓA TỌA ĐỘ VỒ MỒI!" : "⚠ KHÓA TỌA ĐỘ VỒ MỒI!";
                            texts.spawn(groundX, groundY - 32, lockMsg, new Color(239, 68, 68), 0.9, 14);
                        }
                    }
                }

                // Quỹ đạo lượn vòng hình số 8 / elip mượt mà phía trên mục tiêu
                orbitAngle += dt * (locked ? 1.45 : 2.35);
                double orbitR = (stageId == 2) ? (locked ? 36.0 : 72.0) : 44.0;
                double targetSkyX = groundX + Math.cos(orbitAngle) * orbitR;
                double targetSkyY = groundY - 180.0 + Math.sin(orbitAngle * 2.0) * 22.0;
                double smooth = 1.0 - Math.exp(-6.5 * Math.max(0.001, dt));
                double nx = x + (targetSkyX - x) * smooth;
                double ny = y + (targetSkyY - y) * smooth;
                if (dt > 1e-6) {
                    vx = (nx - x) / dt;
                    vy = (ny - y) / dt;
                    if (Math.abs(vx) > 8.0) {
                        facingRight = (vx >= 0.0);
                    }
                }
                x = nx;
                y = ny;
                double targetBank = Math.max(-0.32, Math.min(0.32, vy * 0.0022));
                bankAngle += (targetBank - bankAngle) * (1.0 - Math.exp(-8.0 * Math.max(0.001, dt)));

                if (timer <= 0) {
                    // Chuyển sang giai đoạn LAO XUỐNG (SWOOP)
                    state = State.SWOOP;
                    timer = Config.Ecosystem.EAGLE_DIVE_TIME;
                    swoopStartX = x;
                    swoopStartY = y;
                    facingRight = (groundX >= x);
                    SoundManager.playEagleDive();
                }
            }

            case SWOOP -> {
                timer -= dt;
                double progress = Math.max(0.0, Math.min(1.0, 1.0 - (timer / Config.Ecosystem.EAGLE_DIVE_TIME)));
                // Đường cong gia tốc mượt (Ease-In-Cubic / Smoothstep kết hợp)
                double eased = Math.pow(progress, 1.8);

                altitude = 360.0 * (1.0 - eased);
                double targetY = groundY - altitude * 0.5;
                double nx = swoopStartX + (groundX - swoopStartX) * eased;
                double ny = swoopStartY + (targetY - swoopStartY) * eased;
                if (dt > 1e-6) {
                    vx = (nx - x) / dt;
                    vy = (ny - y) / dt;
                }
                x = nx;
                y = ny;
                double diveBank = (facingRight ? 0.36 : -0.36) * (1.0 - progress * 0.5);
                bankAngle += (diveBank - bankAngle) * (1.0 - Math.exp(-10.0 * Math.max(0.001, dt)));

                if (timer <= 0 && !impactDone) {
                    impactDone = true;
                    altitude = 0.0;

                    // ĐẬP XUỐNG MẶT ĐẤT / MẶT BIỂN (IMPACT)
                    if (camera != null) camera.shake(22.0);
                    if (particles != null) {
                        if (stageId == 2) {
                            particles.spawnWaterSplashRing(groundX, groundY);
                            particles.spawnWaterBubble(groundX - 10, groundY);
                            particles.spawnWaterBubble(groundX + 10, groundY);
                        } else {
                            particles.spawnTrapSparks(groundX, groundY);
                        }
                    }

                    // 1. Kiểm tra sát thương lên Rắn (Người chơi & AI)
                    boolean hitAny = false;
                    for (Snake snake : snakes) {
                        if (!snake.isAlive()) continue;

                        // Tính khoảng cách tới đầu rắn hoặc bất kỳ đốt thân nào
                        double minDist = Math.hypot(snake.getX() - groundX, snake.getY() - groundY);
                        if (snake.getSegments() != null) {
                            for (SnakeSegment seg : snake.getSegments()) {
                                double dSeg = Math.hypot(seg.x - groundX, seg.y - groundY);
                                if (dSeg < minDist) {
                                    minDist = dSeg;
                                }
                            }
                        }

                        if (minDist < Config.Ecosystem.EAGLE_STRIKE_RADIUS) {
                            if (snake.isHidden()) {
                                // Người chơi/Rắn ẩn nấp trong bụi cây -> Đại bàng vồ hụt!
                                if (texts != null && snake.isPlayer()) {
                                    texts.spawn(snake.getX(), snake.getY() - 36, "[ẨN NẤP] TRỐN THOÁT THÀNH CÔNG!", new Color(134, 239, 172), 1.8, 16);
                                }
                            } else {
                                // Vồ trúng mục tiêu lộ diện: CHỈ GÂY SÁT THƯƠNG, TUYỆT ĐỐI KHÔNG QUẮP HAY NHẤC LÊN!
                                int dmg = Config.Ecosystem.EAGLE_DAMAGE;
                                if (snake.isPlayer()) {
                                    dmg = Math.max(1, (int) Math.round(dmg * com.snakearena.stage.StageRegistry.get(stageId).getAerialDamageMultiplier(player)));
                                }
                                if (snake.takeDamageAt(dmg, groundX, groundY, camera)) {
                                    hitAny = true;
                                    if (texts != null) {
                                        if (snake.isPlayer()) {
                                            String pMsg = (stageId == 2)
                                                    ? "⚡ HẢI ÂU VỒ TRÚNG (-" + dmg + " HP)!"
                                                    : "⚡ ĐẠI BÀNG VỒ TRÚNG (-" + dmg + " HP)!";
                                            texts.spawn(snake.getX(), snake.getY() - 36, pMsg, new Color(239, 68, 68), 2.2, 16);
                                        } else {
                                            String aiMsg = (stageId == 2)
                                                    ? "⚡ HẢI ÂU BẮT CÁ MẬP (-" + dmg + " HP)!"
                                                    : "⚡ ĐẠI BÀNG BẮT RẮN AI (-" + dmg + " HP)!";
                                            texts.spawn(snake.getX(), snake.getY() - 28, aiMsg, new Color(248, 113, 113), 1.8, 14);
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Nếu người chơi ở ngoài bán kính -> Né đòn thành công
                    if (!hitAny && player != null && player.isAlive() && !player.isHidden()) {
                        double dPlayer = Math.hypot(player.getX() - groundX, player.getY() - groundY);
                        if (dPlayer < 150.0 && texts != null) {
                            texts.spawn(groundX, groundY - 36, "✦ NÉ ĐÒN THÀNH CÔNG!", new Color(56, 189, 248), 1.8, 16);
                        }
                    }

                    // 2. Kiểm tra bắt con mồi xung quanh
                    for (Prey prey : preys) {
                        if (!prey.isAlive() || prey.isHidden()) continue;
                        double dist = Math.hypot(prey.getX() - groundX, prey.getY() - groundY);
                        if (dist < Config.Ecosystem.EAGLE_STRIKE_RADIUS) {
                            prey.setAlive(false);
                            if (texts != null) {
                                String mMsg = (stageId == 2) ? "🕊 HẢI ÂU BẮT CÁ!" : "🦅 ĐẠI BÀNG BẮT MỒI!";
                                texts.spawn(prey.getX(), prey.getY() - 20, mMsg, new Color(251, 191, 36), 1.6, 14);
                            }
                            break;
                        }
                    }

                    // Chuyển sang giai đoạn BAY LÊN (ASCEND)
                    state = State.ASCEND;
                    timer = Config.Ecosystem.EAGLE_ASCEND_TIME;

                    // Hướng bay vút ra xa theo đường cong parabol
                    double exitAngle = -Math.PI * 0.4 + (Math.random() - 0.5) * 0.6;
                    exitVx = Math.cos(exitAngle) * 320.0;
                    exitVy = Math.sin(exitAngle) * 320.0;
                    facingRight = (exitVx >= 0.0);
                }
            }

            case ASCEND -> {
                timer -= dt;
                double progress = Math.max(0.0, Math.min(1.0, 1.0 - (timer / Config.Ecosystem.EAGLE_ASCEND_TIME)));

                // Bay vút lên cao theo đường cong parabol tự nhiên
                double easeOut = 1.0 - (1.0 - progress) * (1.0 - progress);
                altitude = 480.0 * easeOut;
                vx = exitVx;
                vy = exitVy - 95.0 * progress;
                x += vx * dt;
                y += vy * dt;
                double targetAscendBank = facingRight ? -0.22 : 0.22;
                bankAngle += (targetAscendBank - bankAngle) * (1.0 - Math.exp(-8.0 * Math.max(0.001, dt)));

                if (timer <= 0) {
                    alive = false; // Rời khỏi màn hình
                }
            }
        }
    }

    // Getters
    public State getState() { return state; }
    public double getTimer() { return timer; }
    public boolean isLocked() { return locked; }
    public double getGroundX() { return groundX; }
    public double getGroundY() { return groundY; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getAltitude() { return altitude; }
    public boolean isAlive() { return alive; }
    public double getWingTimer() { return wingTimer; }
    public int getStageId() { return stageId; }
    public double getExitVx() { return exitVx; }
    public double getExitVy() { return exitVy; }
    public boolean isImpactDone() { return impactDone; }
    public boolean isFacingRight() { return facingRight; }
    public double getBankAngle() { return bankAngle; }
    public double getVx() { return vx; }
    public double getVy() { return vy; }
}
