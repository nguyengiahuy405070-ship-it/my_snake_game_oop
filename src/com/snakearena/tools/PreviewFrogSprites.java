package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

public class PreviewFrogSprites {
    public static void main(String[] args) throws Exception {
        int w = 800;
        int h = 400;
        BufferedImage preview = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = preview.createGraphics();

        // Top half: Land grass color
        g.setColor(new Color(67, 160, 71));
        g.fillRect(0, 0, w, h / 2);

        // Bottom half: Water ocean color
        g.setColor(new Color(30, 136, 229));
        g.fillRect(0, h / 2, w, h / 2);

        // Titles
        g.setColor(Color.WHITE);
        g.drawString("ON LAND (HOP CYCLE: Idle -> Windup/Spring -> Air Peak -> Descend -> Land)", 20, 25);
        g.drawString("IN WATER (SWIM CYCLE: Glide -> Kick/Splash -> Coast -> Tuck -> Rest)", 20, h / 2 + 25);

        // Draw land frames
        for (int i = 0; i < 5; i++) {
            BufferedImage land = ImageIO.read(new File("src/assets/frog/frog_land_" + i + ".png"));
            int dw = land.getWidth() / 2;
            int dh = land.getHeight() / 2;
            int x = 40 + i * 150;
            int y = 50 + (100 - dh);

            // Draw a subtle ground shadow underneath
            g.setColor(new Color(0, 0, 0, 60));
            g.fillOval(x + dw / 2 - 25, 150, 50, 18);

            g.drawImage(land, x, y, dw, dh, null);
        }

        // Draw swim frames
        for (int i = 0; i < 5; i++) {
            BufferedImage swim = ImageIO.read(new File("src/assets/frog/frog_swim_" + i + ".png"));
            int dw = swim.getWidth() / 2;
            int dh = swim.getHeight() / 2;
            int x = 30 + i * 150;
            int y = h / 2 + 50 + (80 - dh);

            // Subtle water ripple ring
            g.setColor(new Color(255, 255, 255, 70));
            g.drawOval(x + dw / 2 - 35, y + dh - 10, 70, 20);

            g.drawImage(swim, x, y, dw, dh, null);
        }

        g.dispose();
        File outFile = new File("C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/frog_sprites_preview.png");
        ImageIO.write(preview, "png", outFile);
        System.out.println("Preview saved to: " + outFile.getAbsolutePath());
    }
}
