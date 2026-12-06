package com.snakearena.render.atmosphere;

import com.snakearena.core.Camera;
import com.snakearena.render.ParticleSystem;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;

/**
 * PHẦN 3 - Lớp cha của mọi hiệu ứng thời tiết / bầu không khí.
 *
 * Mỗi map có một lớp con riêng (ForestAtmosphere, OceanAtmosphere, VolcanoAtmosphere).
 * Map nào không có hiệu ứng thì dùng NoAtmosphere.
 * Map tự chọn hiệu ứng qua Stage.createAtmosphere() => không cần "if (stageId == ...)".
 *
 * Thứ tự gọi mỗi frame (do AtmosphereLayer gọi):
 *   1. update(...)        : cập nhật vị trí hạt, hẹn giờ thiên thạch...
 *   2. renderWorld(...)   : vẽ SAU sinh vật nhưng TRƯỚC lớp tối ban đêm (lá rơi, sương mù, tro).
 *   3. renderOverlay(...) : vẽ SAU vignette, luôn sáng rõ (ánh sáng đỏ, tàn lửa phát sáng, cảnh báo thiên thạch).
 */
public abstract class AtmosphereEffect {

    /** Thời gian đã trôi qua (giây), dùng cho các chuyển động hình sin. */
    protected double time;

    // ===== Vòng đời =====

    public final void update(double dt, Camera camera, int viewW, int viewH, ParticleSystem particles) {
        time += dt;
        onUpdate(dt, camera, viewW, viewH, particles);
    }

    /** Lớp con ghi đè để cập nhật hạt. Mặc định: không làm gì. */
    protected void onUpdate(double dt, Camera camera, int viewW, int viewH, ParticleSystem particles) {}

    /** Lớp con ghi đè để vẽ hiệu ứng trong thế giới. Mặc định: không vẽ gì. */
    public void renderWorld(Graphics2D g, Camera camera, int viewW, int viewH) {}

    /** Lớp con ghi đè để vẽ lớp phủ trên cùng. Mặc định: không vẽ gì. */
    public void renderOverlay(Graphics2D g, Camera camera, int viewW, int viewH) {}

    // ===== Tiện ích dùng chung cho các lớp con =====

    /** Bảng AlphaComposite tạo sẵn 65 mức, tránh tạo object mới mỗi frame (ZERO-GC). */
    private static final AlphaComposite[] ALPHA = new AlphaComposite[65];
    static {
        for (int i = 0; i <= 64; i++) {
            ALPHA[i] = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, i / 64f);
        }
    }

    /** Lấy độ trong suốt từ 0.0 (vô hình) đến 1.0 (rõ hẳn). */
    protected static AlphaComposite alpha(double a) {
        int i = (int) Math.round(clamp(a, 0.0, 1.0) * 64);
        return ALPHA[i];
    }

    protected static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /**
     * "Bọc vòng" một tọa độ vào đoạn [min, min + span).
     * Dùng để giữ hạt luôn quanh camera: hạt trôi ra mép trái sẽ xuất hiện lại ở mép phải.
     * Nhờ vậy chỉ cần vài chục hạt mà thế giới vô hạn vẫn luôn có hiệu ứng.
     */
    protected static double wrap(double v, double min, double span) {
        double r = (v - min) % span;
        if (r < 0) r += span;
        return min + r;
    }

    /**
     * Độ lệch thế giới -> màn hình của frame hiện tại (đã gồm rung màn hình).
     * screenX = worldX + offset.x. Chỉ tạo 1 object mỗi frame thay vì 1 object cho mỗi hạt.
     */
    protected static Point2D.Double screenOffset(Camera camera) {
        return camera.worldToScreen(0, 0);
    }

    protected static double random(double min, double max) {
        return min + Math.random() * (max - min);
    }

    /** Tạo sẵn một ảnh tròn mờ dần ra mép (dùng cho sương mù, quầng sáng, tàn lửa). */
    protected static BufferedImage makeRadialSprite(int size, Color center, Color edge) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        float r = size / 2f;
        g.setPaint(new RadialGradientPaint(r, r, r, new float[]{0f, 1f}, new Color[]{center, edge}));
        g.fillOval(0, 0, size, size);
        g.dispose();
        return img;
    }
}
