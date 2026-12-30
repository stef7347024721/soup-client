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
    void positionsSnapAndSurviveResizes() {
        assertEquals(1f, HudLayout.toFraction(HudLayout.toPixels(1f, 400, 50), 400, 50));
        assertEquals(0f, HudLayout.toFraction(7, 400, 50));
        assertEquals(0.5f, HudLayout.toFraction(177, 400, 50));
        assertEquals(800 - 50 - HudLayout.MARGIN, HudLayout.toPixels(1f, 800, 50));
    }
}
