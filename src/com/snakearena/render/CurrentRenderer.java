package com.snakearena.render;

import com.snakearena.core.Camera;
import com.snakearena.world.Chunk;
import com.snakearena.world.CurrentZone;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Point2D;
import java.util.List;

/**
 * Bộ vẽ hiệu ứng dòng chảy (CurrentZone) cho Map 2 (OceanStage), tách khỏi LayeredRenderer theo luật Vùng Đỏ.
 * Đồng bộ tốc độ hoạt ảnh mũi tên với CurrentZone.getPushSpeed().
 */
public final class CurrentRenderer {

    private static final Color FAST_COLOR = new Color(186, 230, 253, 120);
    private static final Color SLOW_COLOR = new Color(251, 146, 60, 105);
    private static final BasicStroke STREAM_STROKE = new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

    private CurrentRenderer() {}

    public static void renderCurrentZones(Graphics2D g, Camera camera, List<Chunk> chunks, double time) {
        Composite oldComp = g.getComposite();
        Stroke oldStroke = g.getStroke();

        g.setStroke(STREAM_STROKE);

        for (Chunk c : chunks) {
            for (CurrentZone zone : c.getCurrentZones()) {
                double cx = zone.getX() + zone.getWidth() * 0.5;
                double cy = zone.getY() + zone.getHeight() * 0.5;
                if (!camera.isVisible(cx, cy, zone.getWidth())) continue;

                boolean isFast = zone.getSpeedMultiplier() >= 1.0f;
                g.setColor(isFast ? FAST_COLOR : SLOW_COLOR);

                double dx = zone.getDx();
                double dy = zone.getDy();
                double perpX = -dy;
                double perpY = dx;
                double flowSpeed = zone.getPushSpeed();

                for (int i = 0; i < 4; i++) {
                    double seedOffset = (i - 1.5) * 26.0;
                    double phase = ((time * flowSpeed + i * 28.0) % 96.0) - 48.0;
                    double wx = cx + dx * phase + perpX * seedOffset;
                    double wy = cy + dy * phase + perpY * seedOffset;

                    Point2D.Double p1 = camera.worldToScreen(wx - dx * 13.0, wy - dy * 13.0);
                    Point2D.Double p2 = camera.worldToScreen(wx + dx * 13.0, wy + dy * 13.0);
                    g.drawLine((int) p1.x, (int) p1.y, (int) p2.x, (int) p2.y);

                    double tipX = p2.x;
                    double tipY = p2.y;
                    double backX = tipX - dx * 6.0;
                    double backY = tipY - dy * 6.0;
                    g.drawLine((int) tipX, (int) tipY, (int) (backX + perpX * 4.0), (int) (backY + perpY * 4.0));
                    g.drawLine((int) tipX, (int) tipY, (int) (backX - perpX * 4.0), (int) (backY - perpY * 4.0));
                }
            }
        }

        g.setStroke(oldStroke);
        g.setComposite(oldComp);
    }
}
