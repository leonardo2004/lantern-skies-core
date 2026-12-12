package caminhos.client.menu;

import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** The only motion in the sky: twinkling stars and, now and then, a shooting star. */
final class StarField {
    private static final int STARS = 70;
    private static final float TRAIL_SECONDS = 0.9F;

    private final Random random = new Random();
    private final float[] x = new float[STARS];
    private final float[] y = new float[STARS];
    private final float[] phase = new float[STARS];
    private final float[] speed = new float[STARS];

    private float shootAt = 5F + random.nextFloat() * 6F;
    private float shootX, shootY;
    private float clock = -1F;
    private float lastTime;

    StarField() {
        for (int i = 0; i < STARS; i++) {
            x[i] = random.nextFloat();
            y[i] = random.nextFloat();
            phase[i] = random.nextFloat() * Mth.TWO_PI;
            speed[i] = 0.5F + random.nextFloat() * 1.3F;
        }
    }

    void draw(GuiGraphics graphics, int width, int height, float time) {
        for (int i = 0; i < STARS; i++) {
            float shine = Mth.sin(time * speed[i] + phase[i]);
            if (shine < 0.25F) continue;
            int alpha = (int) ((shine - 0.25F) / 0.75F * 190F);
            int sx = (int) (x[i] * width), sy = (int) (y[i] * height);
            graphics.fill(sx, sy, sx + 1, sy + 1, alpha << 24 | 0xDCE8FF);
        }
        shootingStar(graphics, width, height, time);
    }

    private void shootingStar(GuiGraphics graphics, int width, int height, float time) {
        float step = clock < 0F ? 0F : Mth.clamp(time - lastTime, 0F, 0.1F);
        lastTime = time;
        clock = Math.max(clock, 0F) + step;
        float age = clock - shootAt;
        if (age < 0F) return;
        if (age > TRAIL_SECONDS) {
            clock = 0F;
            shootAt = 9F + random.nextFloat() * 12F;
            return;
        }
        if (step == 0F || age <= step) {
            shootX = 0.12F + random.nextFloat() * 0.66F;
            shootY = 0.04F + random.nextFloat() * 0.22F;
        }
        float travel = age / TRAIL_SECONDS;
        int headX = (int) (shootX * width + travel * width * 0.16F);
        int headY = (int) (shootY * height + travel * width * 0.055F);
        float fade = Mth.sin(travel * Mth.PI);
        for (int i = 0; i < 18; i++) {
            int alpha = (int) (fade * (1F - i / 18F) * 220F);
            int sx = headX - i * 3, sy = headY - i;
            graphics.fill(sx - 2, sy, sx + 1, sy + 1, alpha << 24 | 0xEAF2FF);
        }
    }
}
