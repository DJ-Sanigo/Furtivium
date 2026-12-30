package furtivium.combat;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

/** Server-side visuals and sounds for lunges: the release burst, the perfect-release boom and the trails. */
public final class LungeEffects {

    // --- Perfect-release burst (only happens on a perfect release) ---
    private static final int BURST_SPARKS = 90;
    private static final int BURST_CLOUDS = 30;
    /** Sonic booms in the burst appear this far BEHIND the player so they never fill the camera. */
    private static final double BOOM_BEHIND = 1.5;
    private static final double BOOM_SPACING = 1.2;
    private static final int BURST_BOOMS = 3;

    // --- Perfect release sound ---
    private static final float PERFECT_BOOM_VOLUME = 1.5F;
    private static final float PERFECT_BOOM_PITCH = 1.0F;

    // --- Trails ---
    /** Ignore tiny movements (a slow drift after the dash shouldn't keep spawning particles). */
    private static final double TRAIL_MIN_MOVE = 0.6;

    private static final double SONIC_SPACING = 1.2;     // blocks between sonic booms
    private static final int SONIC_MAX_PER_TICK = 4;

    private static final double ENDER_SPACING = 0.5;     // blocks between ender puffs
    private static final int ENDER_MAX_PER_TICK = 6;
    private static final int ENDER_PARTICLES_PER_POINT = 8;

    private LungeEffects() {}

    /**
     * Called once when the lunge is released. Does nothing unless the release was perfect.
     * reach = direction of the dash (booms are placed opposite to it).
     * burst = whether this weapon has the particle burst enabled (the sound always plays).
     */
    public static void release(ServerWorld world, ServerPlayerEntity player, Vec3d reach,
                               boolean perfect, boolean burst) {

        if (!perfect) {
            return;
        }

        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENTITY_WARDEN_SONIC_BOOM, SoundCategory.PLAYERS,
                PERFECT_BOOM_VOLUME, PERFECT_BOOM_PITCH);

        if (!burst) {
            return;
        }

        Vec3d center = new Vec3d(player.getX(), player.getBodyY(0.5), player.getZ());

        // Dense omnidirectional spray
        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z,
                BURST_SPARKS, 0.4, 0.5, 0.4, 0.6);
        world.spawnParticles(ParticleTypes.CLOUD, center.x, center.y, center.z,
                BURST_CLOUDS, 0.3, 0.4, 0.3, 0.25);

        // Sonic boom shockwaves trailing out behind the dash
        for (int i = 0; i < BURST_BOOMS; i++) {
            Vec3d p = center.subtract(reach.multiply(BOOM_BEHIND + i * BOOM_SPACING));
            world.spawnParticles(ParticleTypes.SONIC_BOOM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /**
     * Called every tick while the lunge is active, with the path travelled this tick.
     * Sonic booms start at the OLD position and stop short of the new one, so the newest boom is always
     * behind the player instead of exploding across the camera.
     */
    public static void trail(ServerWorld world, PlayerEntity player, Vec3d from, Vec3d to,
                             boolean sonic, boolean ender) {

        double length = from.distanceTo(to);
        if (length < TRAIL_MIN_MOVE) {
            return;
        }

        double halfHeight = player.getHeight() * 0.5;

        if (sonic) {
            int count = (int) Math.min(SONIC_MAX_PER_TICK, Math.max(1L, Math.round(length / SONIC_SPACING)));
            for (int i = 0; i < count; i++) {
                Vec3d p = from.lerp(to, (double) i / count);
                world.spawnParticles(ParticleTypes.SONIC_BOOM, p.x, p.y + halfHeight, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }

        if (ender) {
            int count = (int) Math.min(ENDER_MAX_PER_TICK, Math.max(1L, Math.round(length / ENDER_SPACING)));
            for (int i = 0; i < count; i++) {
                Vec3d p = from.lerp(to, (i + 0.5) / count);
                world.spawnParticles(ParticleTypes.PORTAL, p.x, p.y + halfHeight, p.z,
                        ENDER_PARTICLES_PER_POINT, 0.3, 0.5, 0.3, 0.3);
            }
        }
    }
}