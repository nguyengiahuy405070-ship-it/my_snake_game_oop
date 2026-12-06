package com.snakearena.world;

import com.snakearena.core.Config;

/**
 * Đại diện cho một vùng dòng chảy trên bản đồ biển (Map 2).
 * Lưu vùng hình chữ nhật, vector hướng chảy (dx, dy) và hệ số tốc độ (speedMultiplier).
 */
public class CurrentZone {
    private final double x;
    private final double y;
    private final double width;
    private final double height;
    private final double dx;
    private final double dy;
    private final float speedMultiplier;
    private final boolean whirlpool;

    public CurrentZone(double x, double y, double width, double height, double dx, double dy, float speedMultiplier) {
        this(x, y, width, height, dx, dy, speedMultiplier, false);
    }

    public CurrentZone(double x, double y, double width, double height, double dx, double dy,
                       float speedMultiplier, boolean whirlpool) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        double len = Math.hypot(dx, dy);
        if (len > 1e-6) {
            this.dx = dx / len;
            this.dy = dy / len;
        } else {
            this.dx = 1.0;
            this.dy = 0.0;
        }
        this.speedMultiplier = speedMultiplier;
        this.whirlpool = whirlpool;
    }

    public boolean contains(double px, double py) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    public double getPushSpeed() {
        return (speedMultiplier >= 1.0f)
                ? Config.Terrain.CURRENT_FAST_PUSH_SPEED
                : Config.Terrain.CURRENT_SLOW_PUSH_SPEED;
    }

    public boolean isWhirlpool() { return whirlpool; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }
    public double getDx() { return dx; }
    public double getDy() { return dy; }
    public float getSpeedMultiplier() { return speedMultiplier; }
}
