package com.snakearena.world;

import com.snakearena.core.Config;

/**
 * Mạch bong bóng khí ấm dưới đáy biển (Map 2: OceanStage).
 * Rắn bơi qua được hồi nhanh Stamina và tăng nhẹ tốc độ.
 */
public class BubbleVent {
    private final double x;
    private final double y;
    private final double radius;
    private double phase;

    public BubbleVent(double x, double y, double phaseOffset) {
        this.x = x;
        this.y = y;
        this.radius = Config.Terrain.BUBBLE_VENT_RADIUS;
        this.phase = phaseOffset;
    }

    public void update(double dt) {
        phase += dt * 2.2;
    }

    public boolean contains(double px, double py) {
        return Math.hypot(px - x, py - y) <= radius;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getRadius() { return radius; }
    public double getPhase() { return phase; }
}
