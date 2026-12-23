package com.example.modrpg.ai.director;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Iterator;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Registra las ondas sonoras generadas por las acciones del jugador.
 * Usa serverLevel().getGameTime() como reloj global único para evitar desincronización
 * entre jugadores y con MacroDirectorManager.
 */
public class AudioFootprintTracker {

    public enum NoiseCategory {
        SNEAK(0.0),         // Sigilo total con Shift: Inaudible
        WALK(6.0),          // Caminar normal en superficie
        SPRINT(14.0),       // Correr a toda velocidad
        MINING(18.0),       // Picar roca o minerales duros
        SPELL_CAST(24.0),   // Estallidos de magia modular
        EXPLOSION(35.0);    // Detonaciones sísmicas o TNT

        private final double hearingRadius;

        NoiseCategory(double hearingRadius) {
            this.hearingRadius = hearingRadius;
        }

        public double getHearingRadius() {
            return hearingRadius;
        }
    }

    public record AcousticPing(
            UUID playerUUID,
            Vec3 position,
            NoiseCategory category,
            int tickCreated
    ) {
        public boolean isExpired(int currentTick) {
            return currentTick < tickCreated || (currentTick - tickCreated) > 60; // El eco se disipa tras 3s (60 ticks)
        }
    }

    private static final Queue<AcousticPing> ACTIVE_PINGS = new ConcurrentLinkedQueue<>();

    public static void clearAll() {
        ACTIVE_PINGS.clear();
    }

    public static void clearPlayer(UUID playerUUID) {
        if (playerUUID == null) return;
        ACTIVE_PINGS.removeIf(ping -> playerUUID.equals(ping.playerUUID()));
    }

    public static void emitPing(ServerPlayer player, NoiseCategory category) {
        if (player == null || category == NoiseCategory.SNEAK || category.getHearingRadius() <= 0.0) {
            return;
        }

        ServerLevel level = player.serverLevel();
        int currentTick = (int) (level.getGameTime() & 0x7FFFFFFF);
        AcousticPing ping = new AcousticPing(
                player.getUUID(),
                player.position(),
                category,
                currentTick
        );

        ACTIVE_PINGS.add(ping);

        if (category == NoiseCategory.MINING || category == NoiseCategory.SPELL_CAST) {
            level.sendParticles(ParticleTypes.SCULK_SOUL, player.getX(), player.getY() + 0.1, player.getZ(), 1, 0.1, 0.1, 0.1, 0.01);
        }
    }

    public static void cleanupExpiredPings(int currentTick) {
        Iterator<AcousticPing> iterator = ACTIVE_PINGS.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().isExpired(currentTick)) {
                iterator.remove();
            }
        }
    }

    // Devuelve el ping MÁS RECIENTE dentro del radio audible del oyente
    public static AcousticPing findHeardPing(Vec3 listenerPos, double listenerHearingRange) {
        return findHeardPingInternal(null, listenerPos, listenerHearingRange);
    }

    // Filtra por UUID para que en multijugador el Director de un jugador no reaccione al ruido de otro
    public static AcousticPing findHeardPingForPlayer(UUID targetPlayerUUID, Vec3 listenerPos, double listenerHearingRange) {
        return findHeardPingInternal(targetPlayerUUID, listenerPos, listenerHearingRange);
    }

    private static AcousticPing findHeardPingInternal(UUID targetPlayerUUID, Vec3 listenerPos, double listenerHearingRange) {
        AcousticPing bestPing = null;

        for (AcousticPing ping : ACTIVE_PINGS) {
            if (targetPlayerUUID != null && !targetPlayerUUID.equals(ping.playerUUID())) {
                continue;
            }

            double distSq = ping.position().distanceToSqr(listenerPos);
            double effectiveRange = Math.min(ping.category().getHearingRadius(), listenerHearingRange);

            if (distSq <= (effectiveRange * effectiveRange)) {
                if (bestPing == null || ping.tickCreated() > bestPing.tickCreated()) {
                    bestPing = ping;
                }
            }
        }
        return bestPing;
    }
}