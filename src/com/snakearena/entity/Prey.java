package com.snakearena.entity;

import com.snakearena.core.Camera;
import com.snakearena.core.Config;
import com.snakearena.render.ParticleSystem;
import com.snakearena.world.ChunkManager;
import java.util.List;

/**
 * Lớp đại diện cho các loài con mồi trong chuỗi thức ăn (Thỏ, Ếch, Chuột, Bướm, Cá biển).
 * Trang bị máy trạng thái hoạt ảnh cho Thỏ (REST -> ALERT -> HOP), Chuột (RUN -> PAUSE),
 * và Bướm (vỗ cánh theo tần số, độ cao nâng, nhấp nhô sin, biến thể màu cố định).
 */
public class Prey {
    public enum Type {
        RABBIT,
        FROG,
        MOUSE,
        BUTTERFLY,
        FIRE_SALAMANDER,
        MAGMA_BEETLE,
        EMBER_WISP
    }

    public enum RabbitState {
        REST,
        ALERT,
        HOP
    }

    public enum MouseState {
        RUN,
        PAUSE
    }

    public enum FrogState {
        REST,
        WINDUP,
        ACTION,
        LAND
    }

    private double x;
    private double y;
    private final Type type;
    private final int foodValue;
    private final int energyValue;
    private final double baseSpeed;
    private final double fleeRadius;

    private double angle;
    private boolean alive = true;
    private boolean hidden = false;
    private boolean inWater = false;
    private double animTimer = 0.0;
    private double stunTimer = 0.0;

    private boolean waterOnly = false;
    private boolean lavaImmune = false;

    // Hoạt ảnh chung (Common animation state)
    private double animClock = 0.0;
    private double hopPhase = 0.0; // 0.0 .. 1.0 (Rabbit hop progress)
    private String state = "REST";
    private final int variant; // 0..6 (Bướm biến thể cố định)
    private final double phaseOffset; // Độ lệch pha riêng
    private boolean facingRight = true;
    private double lift = 0.0; // Độ nâng sprite theo trục Y (screen px)
    private int currentFrame = 0; // Frame index hiển thị
    private int flapLevel = 0; // Mức vỗ cánh bướm (0..5)

    // Trạng thái Thỏ (Rabbit state machine)
    private RabbitState rabbitState = RabbitState.REST;
    private double rabbitRestTimer = 0.0;
    private double rabbitRestDuration;
    private double rabbitHopTimer = 0.0;
    private double rabbitHopDuration;
    private double rabbitAlertTimer = 0.0;
    private boolean wasInAlertRange = false;

    // Trạng thái Chuột (Mouse state machine)
    private MouseState mouseState = MouseState.RUN;
    private double mouseRunTimer = 0.0;
    private double mouseRunDuration;
    private double mousePauseTimer = 0.0;
    private double mousePauseDuration;
    private double mouseAnimTimer = 0.0;

    // Trạng thái Ếch (Frog state machine: On Land & In Water)
    private FrogState frogState = FrogState.REST;
    private double frogTimer = 0.0;
    private double frogDuration = 0.8;
    private double frogHopProgress = 0.0;
    private double frogSquashX = 1.0;
    private double frogSquashY = 1.0;
    private double frogWaterBob = 0.0;
    private boolean frogSplashSpawned = false;
    private double jumpStartX;
    private double jumpStartY;
    private double jumpTargetX;
    private double jumpTargetY;

    public Prey(double x, double y, Type type, int foodValue, int energyValue, double baseSpeed, double fleeRadius) {
        this.x = x;
        this.y = y;
        this.type = type;
        this.foodValue = foodValue;
        this.energyValue = energyValue;
        this.baseSpeed = baseSpeed;
        this.fleeRadius = fleeRadius;
        this.angle = Math.random() * Math.PI * 2.0;

        this.variant = (int) (Math.random() * Config.PreyAnim.BUTTERFLY_VARIANTS);
        this.phaseOffset = Math.random() * Math.PI * 2.0;
        this.facingRight = Math.cos(this.angle) >= 0;
        this.lavaImmune = (type == Type.FIRE_SALAMANDER || type == Type.MAGMA_BEETLE || type == Type.EMBER_WISP);

        // Khởi tạo thời gian nghỉ/chạy ngẫu nhiên
        this.rabbitRestDuration = Config.PreyAnim.RABBIT_REST_MIN +
                Math.random() * (Config.PreyAnim.RABBIT_REST_MAX - Config.PreyAnim.RABBIT_REST_MIN);
        this.rabbitHopDuration = Config.PreyAnim.RABBIT_HOP_DURATION;

        this.mouseRunDuration = Config.PreyAnim.MOUSE_PAUSE_INTERVAL_MIN +
                Math.random() * (Config.PreyAnim.MOUSE_PAUSE_INTERVAL_MAX - Config.PreyAnim.MOUSE_PAUSE_INTERVAL_MIN);
        this.mousePauseDuration = Config.PreyAnim.MOUSE_PAUSE_MIN +
                Math.random() * (Config.PreyAnim.MOUSE_PAUSE_MAX - Config.PreyAnim.MOUSE_PAUSE_MIN);

        this.frogDuration = Config.PreyAnim.FROG_REST_MIN +
                Math.random() * (Config.PreyAnim.FROG_REST_MAX - Config.PreyAnim.FROG_REST_MIN);
    }

    public void setWaterOnly(boolean waterOnly) {
        this.waterOnly = waterOnly;
    }

    public boolean isWaterOnly() {
        return waterOnly;
    }

    public void setLavaImmune(boolean lavaImmune) {
        this.lavaImmune = lavaImmune;
    }

    public boolean isLavaImmune() {
        return lavaImmune;
    }

    public void stun(double duration) {
        this.stunTimer = Math.max(this.stunTimer, duration);
    }

    /**
     * Tương thích ngược với các bài test và hệ thống cũ không truyền camera & particles.
     */
    public void update(double dt, ChunkManager world, List<? extends Snake> snakes) {
        update(dt, world, snakes, null, null);
    }

    /**
     * Cập nhật logic con mồi với hỗ trợ máy trạng thái, kiểm tra camera viewport để tối ưu hiệu năng.
     */
    public void update(double dt, ChunkManager world, List<? extends Snake> snakes,
                       Camera camera, ParticleSystem particles) {
        if (!alive) return;

        // Kiểm tra tối ưu hóa hiệu năng: nếu ngoài camera + 100px thì bỏ qua tính toán hoạt ảnh chi tiết
        boolean inView = (camera == null) || camera.isVisible(x, y, Config.PreyAnim.PREY_ANIM_VIEWPORT_PADDING);

        if (inView) {
            animClock += dt;
        }
        animTimer += dt;

        if (stunTimer > 0) {
            stunTimer -= dt;
            currentFrame = 0;
            lift = 0.0;
            return; // Đang bị choáng bởi Rung Đuôi
        }

        hidden = world.isInsideBush(x, y);
        inWater = world.isInWater(x, y);

        // Quét tìm kẻ săn mồi (Rắn) gần nhất trong bán kính hoảng sợ và cảnh giác
        Snake nearestPredator = null;
        double alertRadius = fleeRadius * Config.PreyAnim.RABBIT_ALERT_RADIUS_MULT;
        double minDist = alertRadius;
        for (Snake snake : snakes) {
            if (!snake.isAlive()) continue;
            double d = Math.hypot(snake.getX() - x, snake.getY() - y);
            if (d < minDist) {
                minDist = d;
                nearestPredator = snake;
            }
        }

        boolean inFleeRange = (nearestPredator != null && minDist <= fleeRadius);
        boolean inAlertRange = (nearestPredator != null && minDist <= alertRadius);

        // Hướng chạy khi có kẻ địch hoặc thong dong gặm cỏ
        if (inFleeRange) {
            angle = Math.atan2(y - nearestPredator.getY(), x - nearestPredator.getX());
        } else if (inAlertRange && type != Type.RABBIT) {
            angle = Math.atan2(y - nearestPredator.getY(), x - nearestPredator.getX());
        } else {
            if (Math.random() < 0.02) {
                angle += (Math.random() - 0.5) * 1.2;
            }
        }

        // Cập nhật hướng nhìn với độ trễ (hysteresis) tránh nhấp nháy khi bay/chạy dọc
        double cosA = Math.cos(angle);
        if (facingRight) {
            if (cosA < -Config.PreyAnim.BUTTERFLY_HYSTERESIS_THRESHOLD) {
                facingRight = false;
            }
        } else {
            if (cosA > Config.PreyAnim.BUTTERFLY_HYSTERESIS_THRESHOLD) {
                facingRight = true;
            }
        }

        // =========================================================================
        // A1. CÁ BIỂN (waterOnly)
        // =========================================================================
        if (waterOnly) {
            angle += Math.sin(animTimer * 3.5) * 0.05;
            double moveSpeed = inFleeRange ? baseSpeed * 1.45 : baseSpeed;
            moveStep(dt, world, moveSpeed);
            return;
        }

        // =========================================================================
        // A2. ẾCH (FROG) - HOPPING ON LAND & SWIMMING IN WATER
        // =========================================================================
        if (type == Type.FROG) {
            // AI: Né tránh và bỏ trốn khẩn cấp khi Rắn đến gần trong fleeRadius
            if (inFleeRange && nearestPredator != null) {
                double escapeAngle = Math.atan2(y - nearestPredator.getY(), x - nearestPredator.getX());
                double angleDiff = Math.atan2(Math.sin(escapeAngle - angle), Math.cos(escapeAngle - angle));
                angle += angleDiff * Math.min(1.0, dt * 10.0);
            }

            frogTimer += dt;
            double moveSpeed = 0.0;

            switch (frogState) {
                case REST -> {
                    lift = 0.0;
                    frogHopProgress = 0.0;
                    frogSquashX = 1.0;
                    frogSquashY = 1.0;

                    if (inWater) {
                        currentFrame = 4; // Thả lỏng dập dềnh
                        frogWaterBob = Math.sin(animTimer * Config.PreyAnim.FROG_WATER_BOB_FREQ) * Config.PreyAnim.FROG_WATER_BOB_AMP;
                    } else {
                        currentFrame = 0; // Ngồi nghỉ
                        frogWaterBob = 0.0;
                    }

                    if (frogTimer >= frogDuration) {
                        frogState = FrogState.WINDUP;
                        frogTimer = 0.0;
                        frogDuration = inFleeRange ? 0.08 : 0.12;
                        frogSplashSpawned = false;

                        // Khi bình tĩnh, có cơ hội đổi hướng ngẫu nhiên nhẹ trước khi nhảy
                        if (!inFleeRange && Math.random() < 0.45) {
                            angle += (Math.random() - 0.5) * 1.2;
                        }
                    }
                }

                case WINDUP -> {
                    lift = 0.0;
                    frogHopProgress = 0.0;

                    if (inWater) {
                        currentFrame = 3; // Co chân chuẩn bị đạp
                        frogSquashX = 1.0;
                        frogSquashY = 1.0;
                    } else {
                        currentFrame = 0; // Chùng chân chuẩn bị lò xo
                        frogSquashX = 1.08;
                        frogSquashY = 0.90;
                    }

                    if (frogTimer >= frogDuration) {
                        frogState = FrogState.ACTION;
                        frogTimer = 0.0;
                        frogDuration = inWater
                                ? (inFleeRange ? Config.PreyAnim.FROG_SWIM_FLEE_DURATION : Config.PreyAnim.FROG_SWIM_KICK_DURATION)
                                : (inFleeRange ? Config.PreyAnim.FROG_HOP_FLEE_DURATION : Config.PreyAnim.FROG_HOP_DURATION);

                        // Lưu điểm xuất phát A (Take-off)
                        jumpStartX = x;
                        jumpStartY = y;

                        // Tính toán điểm đích B (Landing) cho cú nhảy xa và bổng
                        double jumpDist = inFleeRange ? Config.PreyAnim.FROG_JUMP_DIST_FLEE : Config.PreyAnim.FROG_JUMP_DIST_WANDER;
                        double tx = x + Math.cos(angle) * jumpDist;
                        double ty = y + Math.sin(angle) * jumpDist;

                        if (world.isSafeGround(tx, ty, 8.0) && (!waterOnly || world.isInWater(tx, ty))) {
                            jumpTargetX = tx;
                            jumpTargetY = ty;
                        } else {
                            // Rút ngắn quãng nhảy nếu gặp bờ tường/đá/dung nham
                            double hx = x + Math.cos(angle) * (jumpDist * 0.5);
                            double hy = y + Math.sin(angle) * (jumpDist * 0.5);
                            if (world.isSafeGround(hx, hy, 8.0) && (!waterOnly || world.isInWater(hx, hy))) {
                                jumpTargetX = hx;
                                jumpTargetY = hy;
                            } else {
                                jumpTargetX = x;
                                jumpTargetY = y;
                                angle += Math.PI * 0.75 + (Math.random() - 0.5) * 0.5;
                            }
                        }

                        // SỰ KIỆN TÉ NƯỚC / BỤI LÚC BẬT LÊN (TAKE-OFF SPLASH)
                        if (particles != null) {
                            if (inWater) {
                                particles.spawnWaterSplashRing(jumpStartX, jumpStartY);
                            } else {
                                particles.spawnRabbitLandingDust(jumpStartX, jumpStartY);
                            }
                        }
                    }
                }

                case ACTION -> {
                    double progress = Math.min(1.0, frogTimer / frogDuration);
                    frogHopProgress = progress;

                    // Đường cong Ease-Out mượt mà cho mặt đất từ A đến B
                    double easeP = Math.sin(progress * Math.PI * 0.5);
                    x = jumpStartX + (jumpTargetX - jumpStartX) * easeP;
                    y = jumpStartY + (jumpTargetY - jumpStartY) * easeP;

                    if (inWater) {
                        // DƯỚI NƯỚC: Đạp chân (Kick) & Phun bọt nước
                        if (progress < 0.45) {
                            currentFrame = 1; // Đạp mạnh tung bọt
                        } else {
                            currentFrame = 2; // Lướt tiến kèm bọt nhỏ
                        }
                        frogSquashX = 1.0;
                        frogSquashY = 1.0;
                        lift = 0.0;
                        frogWaterBob = 0.0;

                        if (!frogSplashSpawned && progress >= 0.05) {
                            frogSplashSpawned = true;
                            if (particles != null) {
                                particles.spawnFrogWaterSplash(x, y, angle);
                            }
                        }
                    } else {
                        // TRÊN CẠN: Cú nhảy Parabol xa và bổng (Longer Parabolic Jump)
                        // Đường cong parabol nhô cao ở trục Y: đạt đỉnh FROG_ARC_HEIGHT (32px!)
                        lift = 4.0 * Config.PreyAnim.FROG_ARC_HEIGHT * progress * (1.0 - progress);

                        if (progress < 0.25) {
                            currentFrame = 1; // Bật vọt lên
                        } else if (progress < 0.70) {
                            currentFrame = 2; // Đỉnh nhảy
                        } else {
                            currentFrame = 3; // Chuẩn bị tiếp đất
                        }

                        // Kéo giãn nhẹ theo trục Y khi bay
                        frogSquashX = 0.90;
                        frogSquashY = 1.15;
                    }

                    if (frogTimer >= frogDuration) {
                        frogState = FrogState.LAND;
                        frogTimer = 0.0;
                        frogDuration = inWater ? 0.14 : 0.12;
                        frogHopProgress = 0.0;
                        lift = 0.0;
                        x = jumpTargetX;
                        y = jumpTargetY;

                        // SỰ KIỆN TÉ NƯỚC / BỤI LÚC CHẠM ĐẤT (LANDING SPLASH)
                        if (particles != null) {
                            if (inWater) {
                                particles.spawnWaterSplashRing(x, y);
                            } else {
                                particles.spawnRabbitLandingDust(x, y);
                            }
                        }
                    }
                }

                case LAND -> {
                    lift = 0.0;
                    frogHopProgress = 0.0;

                    if (inWater) {
                        currentFrame = 0; // Trôi thẳng chân
                        frogSquashX = 1.0;
                        frogSquashY = 1.0;
                    } else {
                        currentFrame = 4; // Tiếp đất squatted
                        frogSquashX = Config.PreyAnim.FROG_SQUASH_LAND_X;
                        frogSquashY = Config.PreyAnim.FROG_SQUASH_LAND_Y;
                    }

                    if (frogTimer >= frogDuration) {
                        frogState = FrogState.REST;
                        frogTimer = 0.0;
                        frogSquashX = 1.0;
                        frogSquashY = 1.0;

                        double minR = inFleeRange ? Config.PreyAnim.FROG_FLEE_REST_MIN : (inWater ? Config.PreyAnim.FROG_SWIM_REST_MIN : Config.PreyAnim.FROG_REST_MIN);
                        double maxR = inFleeRange ? Config.PreyAnim.FROG_FLEE_REST_MAX : (inWater ? Config.PreyAnim.FROG_SWIM_REST_MAX : Config.PreyAnim.FROG_REST_MAX);
                        frogDuration = minR + Math.random() * (maxR - minR);
                    }
                }
            }

            return;
        }

        // =========================================================================
        // B. BƯỚM (BUTTERFLY)
        // =========================================================================
        if (type == Type.BUTTERFLY) {
            state = "FLY";
            double flapFreq = inFleeRange ? Config.PreyAnim.BUTTERFLY_FLEE_FREQ : Config.PreyAnim.BUTTERFLY_FREQ;
            double flapVal = Math.abs(Math.cos(2.0 * Math.PI * flapFreq * animClock + phaseOffset));
            flapLevel = Math.min(Config.PreyAnim.BUTTERFLY_FLAP_LEVELS - 1,
                    Math.max(0, (int) Math.round(flapVal * (Config.PreyAnim.BUTTERFLY_FLAP_LEVELS - 1))));

            // Độ cao nâng 44px + nhấp nhô sin 8px
            double baseAlt = Config.PreyAnim.BUTTERFLY_ALTITUDE_NATIVE * Config.PreyAnim.BUTTERFLY_SCALE;
            double bob = Math.sin(animClock * 3.5 + phaseOffset) * (Config.PreyAnim.BUTTERFLY_BOB_AMP_NATIVE * Config.PreyAnim.BUTTERFLY_SCALE);
            lift = baseAlt + bob;

            // Tốc độ dao động +-20% theo sin, trung bình giữ nguyên baseSpeed
            double targetSpeed = inFleeRange ? (baseSpeed * 1.45) : baseSpeed;
            double oscSpeed = targetSpeed * (1.0 + Config.PreyAnim.BUTTERFLY_SPEED_OSC_AMP * Math.sin(animClock * 3.5 + phaseOffset));

            angle += Math.sin(animClock * 4.0) * 0.08;
            x += Math.cos(angle) * oscSpeed * dt;
            y += Math.sin(angle) * oscSpeed * dt;
            return;
        }

        // =========================================================================
        // C. THỎ (RABBIT)
        // =========================================================================
        if (type == Type.RABBIT) {
            // Kiểm tra kích hoạt tư thế cảnh giác (Alert pose) khi rắn vào 1.4 x fleeRadius
            if (inAlertRange && !wasInAlertRange && rabbitState != RabbitState.ALERT) {
                wasInAlertRange = true;
                rabbitState = RabbitState.ALERT;
                rabbitAlertTimer = Config.PreyAnim.RABBIT_ALERT_DURATION;
            } else if (!inAlertRange) {
                wasInAlertRange = false;
            }

            double moveSpeed = 0.0;

            switch (rabbitState) {
                case ALERT -> {
                    state = "ALERT";
                    moveSpeed = 0.0;
                    lift = 0.0;
                    hopPhase = 0.0;
                    currentFrame = 1; // Khung 1: ngồi thẳng cảnh giác
                    rabbitAlertTimer -= dt;
                    if (rabbitAlertTimer <= 0) {
                        // Chuyển sang nhảy hoảng loạn với lượt nhảy ngắn hơn
                        rabbitState = RabbitState.HOP;
                        rabbitHopTimer = 0.0;
                        rabbitHopDuration = Config.PreyAnim.RABBIT_HOP_FLEE_DURATION;
                    }
                }
                case REST -> {
                    state = "REST";
                    moveSpeed = 0.0;
                    lift = 0.0;
                    hopPhase = 0.0;
                    rabbitRestTimer += dt;

                    // Khung idle [0, 1] đổi mỗi 0.6s giống thở
                    currentFrame = (((int) Math.floor(rabbitRestTimer / Config.PreyAnim.RABBIT_IDLE_FRAME_TIME)) % 2 == 0) ? 0 : 1;

                    if (rabbitRestTimer >= rabbitRestDuration) {
                        rabbitState = RabbitState.HOP;
                        rabbitHopTimer = 0.0;
                        rabbitHopDuration = inFleeRange ? Config.PreyAnim.RABBIT_HOP_FLEE_DURATION : Config.PreyAnim.RABBIT_HOP_DURATION;
                    }
                }
                case HOP -> {
                    state = "HOP";
                    rabbitHopTimer += dt;
                    hopPhase = Math.min(1.0, rabbitHopTimer / rabbitHopDuration);

                    // Khung nhảy theo clip "hop": [3, 2, 4, 5, 3] với tỉ lệ [0.15, 0.25, 0.25, 0.20, 0.15]
                    if (hopPhase < 0.15) {
                        currentFrame = 3;
                    } else if (hopPhase < 0.40) {
                        currentFrame = 2;
                    } else if (hopPhase < 0.65) {
                        currentFrame = 4;
                    } else if (hopPhase < 0.85) {
                        currentFrame = 5;
                    } else {
                        currentFrame = 3;
                    }

                    // Đường cung nâng lift = sin(pi * p) * 25px * scale
                    lift = Math.sin(Math.PI * hopPhase) * (Config.PreyAnim.RABBIT_ARC_HEIGHT_NATIVE * Config.PreyAnim.RABBIT_SCALE);

                    // Di chuyển ngang CHỈ xảy ra khi p trong (0.10, 0.90)
                    double targetAvgSpeed = inFleeRange ? (baseSpeed * 1.45) : baseSpeed;
                    double cycleDuration = rabbitHopDuration + rabbitRestDuration;
                    double moveFraction = Config.PreyAnim.RABBIT_MOVE_END_P - Config.PreyAnim.RABBIT_MOVE_START_P; // 0.80
                    double activeMoveDuration = moveFraction * rabbitHopDuration;

                    if (hopPhase > Config.PreyAnim.RABBIT_MOVE_START_P && hopPhase < Config.PreyAnim.RABBIT_MOVE_END_P) {
                        moveSpeed = targetAvgSpeed * (cycleDuration / activeMoveDuration);
                    } else {
                        moveSpeed = 0.0;
                    }

                    // Tiếp đất khi kết thúc lượt nhảy
                    if (hopPhase >= 1.0) {
                        if (particles != null && (camera == null || camera.isVisible(x, y, 64))) {
                            particles.spawnRabbitLandingDust(x, y);
                        }
                        rabbitState = RabbitState.REST;
                        rabbitRestTimer = 0.0;
                        rabbitRestDuration = inFleeRange
                                ? Config.PreyAnim.RABBIT_REST_MIN
                                : (Config.PreyAnim.RABBIT_REST_MIN + Math.random() * (Config.PreyAnim.RABBIT_REST_MAX - Config.PreyAnim.RABBIT_REST_MIN));
                    }
                }
            }

            // Chỉ va chạm và đổi hướng khi có chuyển động trong lúc nhảy
            if (moveSpeed > 0.0) {
                moveStep(dt, world, moveSpeed);
            }
            return;
        }

        // =========================================================================
        // D. CHUỘT (MOUSE)
        // =========================================================================
        if (type == Type.MOUSE) {
            double moveSpeed = 0.0;

            if (inFleeRange) {
                // Hoảng loạn: chạy liên tục không dừng nghỉ
                mouseState = MouseState.RUN;
                state = "RUN";
                moveSpeed = baseSpeed * 1.45;
                mouseAnimTimer += dt * (moveSpeed / baseSpeed);
                currentFrame = 1 + ((int) Math.floor(mouseAnimTimer / Config.PreyAnim.MOUSE_FLEE_FRAME_TIME) % 5);
                lift = 0.0;
            } else {
                if (mouseState == MouseState.RUN) {
                    state = "RUN";
                    mouseRunTimer += dt;
                    double cycle = mouseRunDuration + mousePauseDuration;
                    moveSpeed = baseSpeed * (cycle / mouseRunDuration); // Bù tốc độ lúc chạy
                    mouseAnimTimer += dt * (moveSpeed / baseSpeed);
                    currentFrame = 1 + ((int) Math.floor(mouseAnimTimer / Config.PreyAnim.MOUSE_RUN_FRAME_TIME) % 5);
                    lift = 0.0;

                    if (mouseRunTimer >= mouseRunDuration) {
                        mouseState = MouseState.PAUSE;
                        mousePauseTimer = 0.0;
                        currentFrame = 0;
                        state = "PAUSE";
                    }
                } else {
                    state = "PAUSE";
                    mousePauseTimer += dt;
                    moveSpeed = 0.0;
                    currentFrame = 0; // Ngồi thẳng, đánh hơi
                    lift = Math.sin(mousePauseTimer * 12.0) * (Config.PreyAnim.MOUSE_SNIFF_BOB_AMP * Config.PreyAnim.MOUSE_SCALE);

                    if (mousePauseTimer >= mousePauseDuration) {
                        mouseState = MouseState.RUN;
                        state = "RUN";
                        currentFrame = 1;
                        mouseRunTimer = 0.0;
                        mouseRunDuration = Config.PreyAnim.MOUSE_PAUSE_INTERVAL_MIN +
                                Math.random() * (Config.PreyAnim.MOUSE_PAUSE_INTERVAL_MAX - Config.PreyAnim.MOUSE_PAUSE_INTERVAL_MIN);
                        mousePauseDuration = Config.PreyAnim.MOUSE_PAUSE_MIN +
                                Math.random() * (Config.PreyAnim.MOUSE_PAUSE_MAX - Config.PreyAnim.MOUSE_PAUSE_MIN);
                    }
                }
            }

            if (moveSpeed > 0.0) {
                moveStep(dt, world, moveSpeed);
            }
            return;
        }

        // =========================================================================
        // E. SINH VẬT NÚI LỬA (FIRE_SALAMANDER, MAGMA_BEETLE, EMBER_WISP)
        // =========================================================================
        if (type == Type.FIRE_SALAMANDER) {
            state = inFleeRange ? "FLEE" : "WALK";
            double frameInterval = inFleeRange ? 0.085 : 0.15;
            currentFrame = ((int) Math.floor((animClock + phaseOffset) / frameInterval)) & 1;
            lift = 0.0;
            double moveSpeed = inFleeRange ? baseSpeed * 1.45 : baseSpeed;
            moveStep(dt, world, moveSpeed);
            return;
        }

        if (type == Type.MAGMA_BEETLE) {
            state = inFleeRange ? "FLEE" : "WALK";
            double frameInterval = inFleeRange ? 0.11 : 0.22;
            currentFrame = ((int) Math.floor((animClock + phaseOffset) / frameInterval)) & 1;
            lift = 0.0;
            double moveSpeed = inFleeRange ? baseSpeed * 1.35 : baseSpeed;
            moveStep(dt, world, moveSpeed);
            return;
        }

        if (type == Type.EMBER_WISP) {
            state = "FLY";
            currentFrame = ((int) Math.floor((animClock + phaseOffset) / 0.14)) & 1;
            lift = 18.0 + Math.sin(animClock * 3.8 + phaseOffset) * 5.0;
            double moveSpeed = inFleeRange ? baseSpeed * 1.40 : baseSpeed;
            angle += Math.sin(animClock * 3.2 + phaseOffset) * 0.06;
            x += Math.cos(angle) * moveSpeed * dt;
            y += Math.sin(angle) * moveSpeed * dt;
            if (particles != null && inView && Math.random() < 0.02) {
                particles.spawnMeteorEmber(x, y - lift);
            }
        }
    }

    private void moveStep(double dt, ChunkManager world, double moveSpeed) {
        double nx = x + Math.cos(angle) * moveSpeed * dt;
        double ny = y + Math.sin(angle) * moveSpeed * dt;

        boolean groundOk = lavaImmune
                ? !world.checkCollision(nx, ny, 8.0).collided
                : world.isSafeGround(nx, ny, 8.0);
        if (groundOk && (!waterOnly || world.isInWater(nx, ny))) {
            x = nx;
            y = ny;
        } else {
            angle += Math.PI * 0.75 + (Math.random() - 0.5) * 0.5; // Đổi hướng khi gặp bờ cát hoặc vật cản
        }
    }

    // Getters / Setters
    public double getX() { return x; }
    public double getY() { return y; }
    public Type getType() { return type; }
    public int getFoodValue() { return foodValue; }
    public int getEnergyValue() { return energyValue; }
    public double getAngle() { return angle; }
    public boolean isAlive() { return alive; }
    public void setAlive(boolean alive) { this.alive = alive; }
    public boolean isHidden() { return hidden; }
    public boolean isInWater() { return inWater; }
    public double getAnimTimer() { return animTimer; }
    public double getAnimClock() { return animClock; }
    public double getHopPhase() { return hopPhase; }
    public double getHopProgress() { return hopPhase; }
    public String getState() { return state; }
    public int getVariant() { return variant; }
    public boolean isFacingRight() { return facingRight; }
    public double getLift() { return lift; }
    public int getCurrentFrame() { return currentFrame; }
    public int getFlapLevel() { return flapLevel; }
    public double getStunTimer() { return stunTimer; }
    public RabbitState getRabbitState() { return rabbitState; }
    public MouseState getMouseState() { return mouseState; }
    public FrogState getFrogState() { return frogState; }
    public double getFrogHopProgress() { return frogHopProgress; }
    public double getFrogSquashX() { return frogSquashX; }
    public double getFrogSquashY() { return frogSquashY; }
    public double getFrogWaterBob() { return frogWaterBob; }
    public boolean isFrogSplashTriggered() { return frogSplashSpawned; }
}
