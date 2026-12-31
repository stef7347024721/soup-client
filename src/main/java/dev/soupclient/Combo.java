package dev.soupclient;

/**
 * Cuenta golpes confirmados (el objetivo entra en "herido") sin enviar ni cambiar nada.
 * Se reinicia al recibir daño, al cambiar de objetivo o tras 3 segundos sin acertar.
 */
public final class Combo {
    private static final int CONFIRM_TICKS = 20, EXPIRE_TICKS = 60;

    private int count, targetId = -1, pendingId = -1, waiting, idle;
    private double distance, pendingDistance;

    public void attack(int id, double blocks) {
        pendingId = id;
        pendingDistance = blocks;
        waiting = CONFIRM_TICKS;
    }

    /**
     * @param targetHit el objetivo pendiente acaba de recibir daño en este tick
     * @param selfHit   el jugador acaba de recibir daño en este tick
     */
    public void tick(boolean targetHit, boolean selfHit) {
        if (count > 0 && ++idle > EXPIRE_TICKS) count = 0;
        if (pendingId != -1) {
            if (targetHit) {
                count = pendingId == targetId ? count + 1 : 1;
                targetId = pendingId;
                distance = pendingDistance;
                pendingId = -1;
                idle = 0;
            } else if (--waiting <= 0) {
                pendingId = -1;
            }
        }
        if (selfHit) count = 0;
    }

    public int pendingId() {
        return pendingId;
    }

    public int count() {
        return count;
    }

    /** Distancia del último golpe confirmado; 0 si aún no hay ninguno. */
    public double distance() {
        return distance;
    }
}
