package dev.soupclient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CoreTest {
    @Test
    void cpsCountsOnlyTheLastSecond() {
        CpsCounter cps = new CpsCounter();
        cps.click(0);
        cps.click(500);
        cps.click(900);
        assertEquals(3, cps.count(999));
        assertEquals(2, cps.count(1000));
        assertEquals(0, cps.count(2000));
    }

    @Test
    void configSurvivesMissingDamagedAndOutOfRangeFiles(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("soupclient.json");
        assertEquals(4, Config.load(file).profiles.size());

        // Un archivo de la 0.2 (sin perfiles) pasa al perfil Main sin perder ajustes.
        Files.writeString(file, "{\"modules\":{\"fps\":{\"enabled\":true,\"x\":9,\"scale\":0},\"bad\":null},\"zoom\":99}");
        Config config = Config.load(file);
        assertEquals("Main", config.profile);
        assertEquals(1, config.active().size());
        assertEquals(1f, config.active().get("fps").x);
        assertEquals(0.5f, config.active().get("fps").scale);
        assertEquals(10f, config.zoom);

        String copy = config.addProfile();
        config.active().get("fps").enabled = false;
        assertTrue(config.profiles.get("Main").get("fps").enabled);
        assertTrue(!config.rename(copy, "Main") && !config.rename(copy, "  "));
        assertTrue(config.rename(copy, "PvP"));
        config.save(file);
        assertEquals("PvP", Config.load(file).profile);
        config.remove("PvP");
        assertEquals(4, config.profiles.size());

        Files.writeString(file, "{roto");
        assertEquals(4, Config.load(file).profiles.size());
        assertTrue(Files.exists(dir.resolve("soupclient.json.bak")));
    }

    @Test
    void savesAreGroupedAndFlushedOnClose(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("soupclient.json");
        String[] state = {"a"};
        int[] serialized = {0};
        ConfigWriter writer = new ConfigWriter(file, () -> {
            serialized[0]++;
            return state[0];
        });
        for (int i = 0; i < ConfigWriter.DELAY_TICKS; i++) {
            writer.request();
            if (i < ConfigWriter.DELAY_TICKS - 1) writer.tick();
        }
        assertEquals(0, serialized[0]);
        writer.tick();
        assertEquals(1, serialized[0]);
        state[0] = "b";
        writer.request();
        writer.close();
        assertEquals("b", Files.readString(file));
    }

    @Test
    void comboCountsConfirmedHitsAndResets() {
        Combo combo = new Combo();
        combo.attack(1, 2.5);
        combo.tick(false, false);
        assertEquals(0, combo.count());
        combo.tick(true, false);
        combo.attack(1, 2.9);
        combo.tick(true, false);
        assertEquals(2, combo.count());
        assertEquals(2.9, combo.distance());
        combo.attack(2, 1.0);
        combo.tick(true, false);
        assertEquals(1, combo.count());
        combo.tick(false, true);
        assertEquals(0, combo.count());
        combo.attack(2, 1.0);
        combo.tick(true, false);
        for (int i = 0; i < 61; i++) combo.tick(false, false);
        assertEquals(0, combo.count());
    }

    @Test
    void positionsSnapAndSurviveResizes() {
        assertEquals(1f, HudLayout.toFraction(HudLayout.toPixels(1f, 400, 50), 400, 50));
        assertEquals(0f, HudLayout.toFraction(7, 400, 50));
        assertEquals(0.5f, HudLayout.toFraction(177, 400, 50));
        assertEquals(800 - 50 - HudLayout.MARGIN, HudLayout.toPixels(1f, 800, 50));
    }
}
