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
        assertTrue(Config.load(file).modules.isEmpty());

        Files.writeString(file, "{\"modules\":{\"fps\":{\"enabled\":true,\"x\":9,\"scale\":0},\"bad\":null},\"zoom\":99}");
        Config config = Config.load(file);
        assertEquals(1, config.modules.size());
        assertEquals(1f, config.modules.get("fps").x);
        assertEquals(0.5f, config.modules.get("fps").scale);
        assertEquals(10f, config.zoom);

        config.save(file);
        assertTrue(Config.load(file).modules.get("fps").enabled);

        Files.writeString(file, "{roto");
        assertTrue(Config.load(file).modules.isEmpty());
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
