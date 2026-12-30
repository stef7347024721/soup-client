package dev.soupclient;

import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/** Agrupa los guardados y escribe fuera del hilo de renderizado. */
final class ConfigWriter {
    static final int DELAY_TICKS = 20;

    private final Path file;
    private final Supplier<String> json;
    private final ExecutorService thread = Executors.newSingleThreadExecutor(task -> {
        Thread t = new Thread(task, "soupclient-config");
        t.setDaemon(true);
        return t;
    });
    private int ticksLeft;

    ConfigWriter(Path file, Supplier<String> json) {
        this.file = file;
        this.json = json;
    }

    void request() {
        if (ticksLeft == 0) ticksLeft = DELAY_TICKS;
    }

    void tick() {
        if (ticksLeft > 0 && --ticksLeft == 0) submit();
    }

    /** Al cerrar el juego: escribe el estado final y espera a que termine. */
    void close() {
        if (thread.isShutdown()) return;
        ticksLeft = 0;
        submit();
        thread.shutdown();
        try {
            if (!thread.awaitTermination(5, TimeUnit.SECONDS)) SoupClient.LOGGER.warn("La configuración no terminó de guardarse");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void submit() {
        if (thread.isShutdown()) return;
        String snapshot = json.get(); // se serializa aquí: el otro hilo no toca objetos vivos
        thread.execute(() -> Config.write(file, snapshot));
    }
}
