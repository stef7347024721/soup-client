package dev.soupclient;

/** Clics en el último segundo, sin crear objetos. */
public final class CpsCounter {
    private final long[] times = new long[100];
    private int next;

    public void click(long nowMs) {
        times[next] = nowMs + 1; // +1: 0 significa hueco vacío
        next = (next + 1) % times.length;
    }

    public int count(long nowMs) {
        int n = 0;
        for (long t : times) {
            if (t != 0 && nowMs - (t - 1) < 1000) n++;
        }
        return n;
    }
}
