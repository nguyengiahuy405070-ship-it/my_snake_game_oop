package com.snakearena.render;

import com.snakearena.core.Camera;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.world.Chunk;
import com.snakearena.world.VegetationManager;
import com.snakearena.world.WorldProp;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.util.List;

/**
 * Bộ vẽ bụi rậm che tầm nhìn (COVER_BUSH) ở lớp trên cùng, tách khỏi LayeredRenderer theo luật Vùng Đỏ.
 */
public final class TerrainPropRenderer {

    private static final AlphaComposite COMPOSITE_INSIDE = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f);
    private static final AlphaComposite COMPOSITE_OUTSIDE = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f);
    private static final AlphaComposite COMPOSITE_SHELTER_INSIDE = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.65f);

    private static final Color SHELTER_AURA_OUTER = new Color(45, 212, 191, 28);
    private static final Color SHELTER_AURA_RING  = new Color(94, 234, 212, 95);
    private static final Color SHELTER_BASALT_RIM = new Color(36, 32, 38, 225);
    private static final Color SHELTER_BASALT_TOP = new Color(56, 49, 58, 215);
    private static final Color SHELTER_RIM_DARK   = new Color(17, 34, 34, 225);
    private static final Color SHELTER_MOSS_MID   = new Color(27, 59, 54, 218);
    private static final Color SHELTER_MOSS_HIGH  = new Color(41, 89, 80, 212);
    private static final Color SHELTER_CRYSTAL_OUT = new Color(20, 184, 166, 230);
    private static final Color SHELTER_CRYSTAL    = new Color(94, 234, 212, 235);
    private static final Color SHELTER_SPARKLE    = new Color(204, 251, 241, 215);
    private static final Color SHELTER_LABEL_COL  = new Color(153, 246, 228);
    private static final Stroke SHELTER_RING_STROKE = new BasicStroke(1.5f);

    private TerrainPropRenderer() {}

    public static void renderCoverBushesTopLayer(
            Graphics2D g, Camera camera, List<Chunk> chunks,
            PlayerSnake player, double time, BufferedImage fallbackBush) {
        VegetationManager.init();
        Composite oldComp = g.getComposite();

        for (Chunk c : chunks) {
            for (WorldProp prop : c.getProps()) {
                if (prop.getType() != WorldProp.Type.COVER_BUSH) continue;
                if (!camera.isVisible(prop.getX(), prop.getY(), prop.getWidth())) continue;

                int variant = Math.abs(prop.getVariant()) % 3;
                BufferedImage img = switch (variant) {
                    case 1 -> VegetationManager.getSprite(VegetationManager.SPRITE_BUSH_DOME, false);
                    case 2 -> VegetationManager.getSprite(VegetationManager.SPRITE_BUSH_YELLOW, false);
                    default -> AssetManager.getImage("bush");
                };
                if (img == null) img = AssetManager.getImage("bush");
                if (img == null) img = fallbackBush;
                if (img == null) continue;

                Point2D.Double pos = camera.worldToScreen(prop.getX(), prop.getY());
                boolean playerInside = (player != null)
                        && Math.hypot(player.getX() - prop.getX(), player.getY() - prop.getY()) <= prop.getRadius();

                g.setComposite(playerInside ? COMPOSITE_INSIDE : COMPOSITE_OUTSIDE);

                double swayPhase = prop.getX() * 0.04 + prop.getY() * 0.06;
                double swayAngle = Math.sin(time * 1.8 + swayPhase) * 0.035;
                int w = prop.getWidth();
                int h = prop.getHeight();
                AffineTransform oldTx = g.getTransform();
                g.translate(pos.x, pos.y + h * 0.35);
                g.rotate(swayAngle);
                g.drawImage(img, -w / 2, -(int) (h * 0.85), w, h, null);
                g.setTransform(oldTx);
            }
        }

        g.setComposite(oldComp);
    }

    /**
     * Vẽ nơi ẩn nấp & hồi máu đặc trưng của Map 3 (Ốc Đảo Tinh Thể / Rêu Ngọc Bích Núi Lửa):
     * - Che phủ ở lớp trên cùng giống COVER_BUSH của Map 1, mờ nhẹ khi người chơi chui vào.
     * - Phát hào quang ngọc bích dịu và tinh thể hồi phục dễ nhận diện giữa nền bazan & dung nham.
     */
    public static void renderVolcanoSheltersTopLayer(
            Graphics2D g, Camera camera, List<Chunk> chunks,
            PlayerSnake player, double time) {
        Composite oldComp = g.getComposite();
        Stroke oldStroke = g.getStroke();

        for (Chunk c : chunks) {
            for (WorldProp prop : c.getProps()) {
                if (prop.getType() != WorldProp.Type.VOLCANO_SHELTER) continue;
                if (!camera.isVisible(prop.getX(), prop.getY(), prop.getWidth() + 30)) continue;

                Point2D.Double pos = camera.worldToScreen(prop.getX(), prop.getY());
                double distToPlayer = (player != null)
                        ? Math.hypot(player.getX() - prop.getX(), player.getY() - prop.getY())
                        : 9999.0;
                boolean playerInside = distToPlayer <= prop.getRadius();

                int cx = (int) Math.round(pos.x);
                int cy = (int) Math.round(pos.y);
                int rx = (int) Math.round(prop.getRadius());
                int ry = (int) Math.round(prop.getRadius() * 0.82);

                double pulse = 0.5 + 0.5 * Math.sin(time * 2.6 + prop.getX() * 0.03 + prop.getY() * 0.05);
                g.setComposite(playerInside ? COMPOSITE_SHELTER_INSIDE : COMPOSITE_OUTSIDE);

                // 1. Nền đá bazan núi lửa & vòng hào quang khoáng dịu
                int auraPad = 4 + (int) Math.round(pulse * 4.0);
                g.setColor(SHELTER_AURA_OUTER);
                g.fillOval(cx - rx - auraPad, cy - ry - auraPad, (rx + auraPad) * 2, (ry + auraPad) * 2);
                g.setColor(SHELTER_BASALT_RIM);
                g.fillOval(cx - rx + 4, cy - ry + 4, (rx - 4) * 2, (ry - 4) * 2);
                g.setColor(SHELTER_BASALT_TOP);
                g.fillOval(cx - rx + 10, cy - ry + 9, (rx - 10) * 2, (ry - 9) * 2);
                g.setColor(SHELTER_AURA_RING);
                g.setStroke(SHELTER_RING_STROKE);
                g.drawOval(cx - rx, cy - ry, rx * 2, ry * 2);

                // 2. Cụm rêu tro ngọc trầm chịu nhiệt che phủ (hợp tông bazan Map 3)
                int lobes = 6 + (Math.abs(prop.getVariant()) % 2);
                double basePhase = prop.getVariant() * 0.9;
                for (int i = 0; i < lobes; i++) {
                    double ang = basePhase + i * (Math.PI * 2.0 / lobes);
                    double sway = Math.sin(time * 1.8 + i * 1.1 + prop.getX() * 0.02) * 2.0;
                    int lx = cx + (int) Math.round(Math.cos(ang) * (rx * 0.46) + sway);
                    int ly = cy + (int) Math.round(Math.sin(ang) * (ry * 0.44));
                    int lw = (int) Math.round(rx * 0.68);
                    int lh = (int) Math.round(ry * 0.64);
                    g.setColor(SHELTER_RIM_DARK);
                    g.fillOval(lx - lw / 2 - 2, ly - lh / 2 - 2, lw + 4, lh + 4);
                    g.setColor(SHELTER_MOSS_MID);
                    g.fillOval(lx - lw / 2, ly - lh / 2, lw, lh);
                    g.setColor(SHELTER_MOSS_HIGH);
                    g.fillOval(lx - lw / 3, ly - lh / 3 - 2, (int) (lw * 0.58), (int) (lh * 0.52));
                }

                // Tán giữa che phủ trung tâm
                g.setColor(SHELTER_MOSS_MID);
                g.fillOval(cx - (int) (rx * 0.44), cy - (int) (ry * 0.40), (int) (rx * 0.88), (int) (ry * 0.80));
                g.setColor(SHELTER_MOSS_HIGH);
                g.fillOval(cx - (int) (rx * 0.30), cy - (int) (ry * 0.28), (int) (rx * 0.60), (int) (ry * 0.54));

                // 3. Cụm tinh thể thạch anh ngọc nguội ở trung tâm hốc đá
                int[] crX = { cx - 16, cx + 13, cx - 2 };
                int[] crY = { cy + 3, cy - 3, cy - 12 };
                for (int k = 0; k < 3; k++) {
                    int h = 13 + k * 3;
                    g.setColor(SHELTER_CRYSTAL_OUT);
                    g.fillPolygon(
                            new int[]{ crX[k] - 6, crX[k], crX[k] + 6 },
                            new int[]{ crY[k] + 5, crY[k] - h - 1, crY[k] + 5 }, 3);
                    g.setColor(SHELTER_CRYSTAL);
                    g.fillPolygon(
                            new int[]{ crX[k] - 4, crX[k], crX[k] + 4 },
                            new int[]{ crY[k] + 4, crY[k] - h, crY[k] + 4 }, 3);
                    g.setColor(SHELTER_SPARKLE);
                    g.fillRect(crX[k] - 1, crY[k] - h + 3, 2, 5);
                }

                // Hạt năng lượng bay lên nhẹ nhàng
                g.setColor(SHELTER_SPARKLE);
                for (int s = 0; s < 4; s++) {
                    double spPhase = (time * 0.75 + s * 0.27 + prop.getX() * 0.01) % 1.0;
                    int sx = cx + (int) Math.round(Math.cos(s * 1.7 + prop.getVariant()) * (rx * 0.55));
                    int sy = cy + (int) Math.round(12.0 - spPhase * 36.0);
                    g.fillOval(sx - 2, sy - 2, 4, 4);
                }

                // 4. Nhãn chỉ dẫn khi người chơi ở gần hoặc đang ẩn nấp hồi máu bên trong
                if (distToPlayer <= prop.getRadius() + 90.0) {
                    g.setComposite(COMPOSITE_OUTSIDE);
                    String label = playerInside ? "✦ ĐANG ẨN NẤP (+4 HP/s | +25 MP/s)" : "✦ RÊU HỒI MÁU (+4 HP/s)";
                    LayeredRenderer.drawOutlinedPixelString(
                            g, label, cx - (playerInside ? 88 : 58), cy - ry - 10,
                            SHELTER_LABEL_COL, LayeredRenderer.HUD_TEXT_OUTLINE,
                            LayeredRenderer.FONT_PIXEL_SMALL, LayeredRenderer.FONT_SMALL_BOLD);
                }
            }
        }

        g.setStroke(oldStroke);
        g.setComposite(oldComp);
    }
}
