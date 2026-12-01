package com.snakearena.render;

import com.snakearena.core.Camera;
import com.snakearena.entity.PlayerSnake;
import com.snakearena.world.Chunk;
import com.snakearena.world.VegetationManager;
import com.snakearena.world.WorldProp;
import java.awt.AlphaComposite;
import java.awt.Composite;
import java.awt.Graphics2D;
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
}
