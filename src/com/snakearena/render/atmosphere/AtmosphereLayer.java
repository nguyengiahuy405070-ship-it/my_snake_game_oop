package com.snakearena.render.atmosphere;

import com.snakearena.core.Camera;
import com.snakearena.render.ParticleSystem;
import com.snakearena.stage.Stage;
import java.awt.Composite;
import java.awt.Graphics2D;

/**
 * PHẦN 3 - Cầu nối giữa LayeredRenderer và hiệu ứng thời tiết của map đang chơi.
 *
 * LayeredRenderer chỉ cần gọi 2 hàm:
 *   com.snakearena.render.atmosphere.renderWorld(...)   ngay sau renderAirLayer(...)
 *   com.snakearena.render.atmosphere.renderOverlay(...) ngay sau renderVignette(...)
 *
 * Khi người chơi đổi map, lớp này tự hỏi Stage mới: "hiệu ứng của mày là gì?" (stage.createAtmosphere()).
 */
public final class AtmosphereLayer {

    private Stage currentStage;
    private AtmosphereEffect effect = new NoAtmosphere();

    public void renderWorld(Graphics2D g, Camera camera, int viewW, int viewH,
                            Stage stage, ParticleSystem particles, double dt) {
        if (stage != currentStage) {
            currentStage = stage;
            effect = (stage != null) ? stage.createAtmosphere() : new NoAtmosphere();
        }
        effect.update(dt, camera, viewW, viewH, particles);

        Composite old = g.getComposite();
        effect.renderWorld(g, camera, viewW, viewH);
        g.setComposite(old);
    }

    public void renderOverlay(Graphics2D g, Camera camera, int viewW, int viewH) {
        Composite old = g.getComposite();
        effect.renderOverlay(g, camera, viewW, viewH);
        g.setComposite(old);
    }
}
