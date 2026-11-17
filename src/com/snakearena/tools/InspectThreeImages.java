package com.snakearena.tools;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

public class InspectThreeImages {
    public static void main(String[] args) throws Exception {
        String[] files = {
            "C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794549615479_9d8f6bb3.png",
            "C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794549619259_d4f06c8b.jpg",
            "C:/Users/Gia Huy/.gemini/antigravity/brain/654b6c66-ba54-4cb1-9fa5-1e908db71677/.user_uploaded/media_1794549631664_ae38c222.jpg"
        };

        for (int i = 0; i < files.length; i++) {
            File f = new File(files[i]);
            if (f.exists()) {
                BufferedImage img = ImageIO.read(f);
                System.out.printf("Image %d (%s): %dx%d px\n", i, f.getName(), img.getWidth(), img.getHeight());
            } else {
                System.out.println("Not found: " + files[i]);
            }
        }
    }
}
