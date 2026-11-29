package com.snakearena.world;

/**
 * Đại diện cho một vùng dòng chảy trên bản đồ biển (Map 2).
 * Lưu vùng hình chữ nhật, vector hướng chảy (dx, dy) và hệ số tốc độ (speedMultiplier).
 * - speedMultiplier > 1.0 (ví dụ 1.4f): Dòng chảy thuận / tăng tốc.
 * - speedMultiplier < 1.0 (ví dụ 0.6f): Dòng chảy ngược / xoáy giảm tốc.
 */
public class CurrentZone {
    private final double x;
    private final double y;
    private final double width;
    private final double height;
    private final double dx;
    private final double dy;
    private final float speedMultiplier;

    public CurrentZone(double x, double y, double width, double height, double dx, double dy, float speedMultiplier) {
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
    }

    public boolean contains(double px, double py) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }
    public double getDx() { return dx; }
    public double getDy() { return dy; }
    public float getSpeedMultiplier() { return speedMultiplier; }
}
