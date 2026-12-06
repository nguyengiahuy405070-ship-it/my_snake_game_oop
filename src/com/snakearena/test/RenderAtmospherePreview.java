package com.snakearena.test;

import com.snakearena.core.GamePanel;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Method;

/**
 * PHẦN 3 - Chụp ảnh hiệu ứng thời tiết của cả 3 map để kiểm tra nhanh.
 * Chạy: java -cp bin com.snakearena.test.RenderAtmospherePreview [thu_muc_luu_anh]
 * Ảnh lưu thành atmosphere_map1_*.png, atmosphere_map2_*.png, atmosphere_map3_*.png
 */
public class RenderAtmospherePreview {

    public static void main(String[] args) throws Exception {
        String outDir = args.length > 0 ? args[0] : ".";
        int width = 1280, height = 720;

        double[] shots = {1.0, 6.0, 6.3};

        for (int stageId = 1; stageId <= 3; stageId++) {
            GamePanel panel = new GamePanel();
            panel.stopGameLoop();
            panel.setSize(width, height);
            panel.startStage(stageId);

            Method updateGame = GamePanel.class.getDeclaredMethod("updateGame", double.class);
            updateGame.setAccessible(true);

            BufferedImage img = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            double t = 0;
            int shot = 0;
            while (shot < shots.length) {
                updateGame.invoke(panel, 1.0 / 60.0);
                Graphics2D g = img.createGraphics();
                panel.paint(g);
                g.dispose();
                t += 1.0 / 60.0;
                if (t >= shots[shot]) {
                    File f = new File(outDir, "atmosphere_map" + stageId + "_" + shot + ".png");
                    ImageIO.write(img, "png", f);
                    System.out.println("Saved " + f.getPath());
                    shot++;
                }
            }
            panel.stopGameLoop();
        }
        System.exit(0);
    }
}
