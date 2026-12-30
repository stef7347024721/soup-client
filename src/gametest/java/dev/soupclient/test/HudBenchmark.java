package dev.soupclient.test;

import dev.soupclient.Module;
import dev.soupclient.SoupClient;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;

/** Tiempo de CPU que gasta el HUD en preparar un fotograma (no incluye la GPU). */
final class HudBenchmark {
    static void run(Minecraft mc) {
        boolean[] before = new boolean[Module.values().length];
        for (Module m : Module.values()) {
            before[m.ordinal()] = m.settings.enabled;
            m.settings.enabled = true;
            m.update(mc, true);
        }
        measure(mc, 20000); // calentamiento del JIT
        double on = measure(mc, 20000);
        for (Module m : Module.values()) m.settings.enabled = false;
        measure(mc, 20000);
        double off = measure(mc, 20000);
        for (Module m : Module.values()) m.settings.enabled = before[m.ordinal()];
        SoupClient.LOGGER.info("BENCH hud_on_us={} hud_off_us={}", String.format("%.2f", on), String.format("%.3f", off));
    }

    /** Mediana, en microsegundos por fotograma, de lotes de 100. */
    private static double measure(Minecraft mc, int frames) {
        long[] batches = new long[frames / 100];
        for (int b = 0; b < batches.length; b++) {
            long total = 0;
            for (int i = 0; i < 100; i++) {
                GuiGraphics g = new GuiGraphics(mc, new GuiRenderState(), 0, 0);
                long start = System.nanoTime();
                SoupClient.renderHud(g);
                total += System.nanoTime() - start;
            }
            batches[b] = total;
        }
        Arrays.sort(batches);
        return batches[batches.length / 2] / 100_000.0;
    }
}
