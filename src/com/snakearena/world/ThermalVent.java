package com.snakearena.world;

import com.snakearena.core.Config;

/**
 * Mạch nứt phun nhiệt theo chu kỳ trên Map 3 (VolcanoStage):
 * - 0.0s .. 3.5s: Nghỉ (âm ỉ nhẹ)
 * - 3.5s .. 4.5s: Cảnh báo (viền cam nhấp nháy trước khi phun)
 * - 4.5s .. 6.0s: Phun nhiệt (gây sát thương môi trường nếu rắn đứng đè lên)
 */
public class ThermalVent {
    private static final double CYCLE_DURATION = 6.0;
    private static final double TELEGRAPH_START = 3.5;
    private static final double ERUPT_START = 4.5;

    private final double x;
    private final double y;
    private final double radius;
    private double timer;

    public ThermalVent(double x, double y, double phaseOffset) {
        this.x = x;
        this.y = y;
        this.radius = Config.Terrain.THERMAL_VENT_RADIUS;
        this.timer = Math.abs(phaseOffset) % CYCLE_DURATION;
    }

    public void update(double dt) {
        timer = (timer + dt) % CYCLE_DURATION;
    }

    public boolean isTelegraphing() {
        return timer >= TELEGRAPH_START && timer < ERUPT_START;
    }

    public boolean isErupting() {
        return timer >= ERUPT_START;
    }

    public double getPhaseProgress() {
        return timer / CYCLE_DURATION;
    }

    public boolean contains(double px, double py) {
        return Math.hypot(px - x, py - y) <= radius;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getRadius() { return radius; }
}
