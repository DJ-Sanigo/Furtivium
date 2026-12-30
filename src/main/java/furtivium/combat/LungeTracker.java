package furtivium.combat;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Runs a lunge after release: keeps the dash going (if the weapon sustains it), leaves the trail, and
 * damages everything the player passes through, each target once per lunge.
 */
public final class LungeTracker {

    /** On the last sustained tick the dash is slowed to this fraction, so you stop instead of sliding. */
    private static final double SUSTAIN_END_DAMPING = 0.35;

    private static final class Lunge {
        final RegistryKey<World> dimension;
        final long endTick;
        final float damage;
        final boolean perfect;
        final float perfectHeal;
        final Vec3d reach;
        final Vec3d dashVelocity;
        final boolean sonicTrail;
        final boolean enderTrail;
        int sustainLeft;
        Vec3d lastPos;
        final Set<UUID> alreadyHit = new HashSet<>();

        Lunge(RegistryKey<World> dimension, long endTick, float damage, boolean perfect, float perfectHeal,
              Vec3d reach, Vec3d dashVelocity, int sustainTicks, boolean sonicTrail, boolean enderTrail,
              Vec3d startPos) {
            this.dimension = dimension;
            this.endTick = endTick;
            this.damage = damage;
            this.perfect = perfect;
            this.perfectHeal = perfectHeal;
            this.reach = reach;
            this.dashVelocity = dashVelocity;
            this.sustainLeft = sustainTicks;
            this.sonicTrail = sonicTrail;
            this.enderTrail = enderTrail;
            this.lastPos = startPos;
        }
    }

    private static final Map<UUID, Lunge> LUNGES = new HashMap<>();

    private LungeTracker() {}

    /** Call once from your ModInitializer. */
    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(LungeTracker::tick);
    }

    /**
     * reach = direction of the stab (used for knockback and a little extra hitbox reach).
     * dashVelocity = full velocity of the dash (ZERO for a stationary stab).
     * sustainTicks = how many ticks to hold dashVelocity (0 = just the initial burst).
     * sonicTrail / enderTrail = which particle trails to leave along the path.
     */
    public static void start(ServerPlayerEntity player, int durationTicks, float damage, boolean perfect,
                             float perfectHeal, Vec3d reach, Vec3d dashVelocity, int sustainTicks,
                             boolean sonicTrail, boolean enderTrail) {
        ServerWorld world = player.getServerWorld();
        LUNGES.put(player.getUuid(), new Lunge(world.getRegistryKey(), world.getTime() + durationTicks,
                damage, perfect, perfectHeal, reach, dashVelocity, sustainTicks, sonicTrail, enderTrail,
                player.getPos()));
    }

    private static void tick(ServerWorld world) {
        if (LUNGES.isEmpty()) return;

        Iterator<Map.Entry<UUID, Lunge>> it = LUNGES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Lunge> entry = it.next();
            Lunge lunge = entry.getValue();

            if (!lunge.dimension.equals(world.getRegistryKey())) continue;

            PlayerEntity player = world.getPlayerByUuid(entry.getKey());
            if (player == null || !player.isAlive() || world.getTime() >= lunge.endTick) {
                it.remove();
                continue;
            }

            // Keep the dash going at full speed, then ease off on the last tick
            if (lunge.sustainLeft > 0 && player instanceof ServerPlayerEntity serverPlayer) {
                lunge.sustainLeft--;
                double factor = lunge.sustainLeft == 0 ? SUSTAIN_END_DAMPING : 1.0;
                Vec3d v = lunge.dashVelocity;

                serverPlayer.setVelocity(v.x * factor, v.y * factor, v.z * factor);
                serverPlayer.velocityModified = true;
                serverPlayer.fallDistance = 0.0F;
                serverPlayer.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(serverPlayer));
            }

            // Everything the player passed through since the last tick, so a fast dash can't skip enemies
            Vec3d now = player.getPos();
            Box current = player.getBoundingBox();
            Box previous = current.offset(lunge.lastPos.subtract(now));

            if (lunge.sonicTrail || lunge.enderTrail) {
                LungeEffects.trail(world, player, lunge.lastPos, now, lunge.sonicTrail, lunge.enderTrail);
            }
            lunge.lastPos = now;

            Box box = current.union(previous).stretch(lunge.reach).expand(0.6, 0.3, 0.6);

            List<LivingEntity> targets = world.getEntitiesByClass(LivingEntity.class, box,
                    e -> e != player && e.isAlive() && !lunge.alreadyHit.contains(e.getUuid()));

            for (LivingEntity target : targets) {
                lunge.alreadyHit.add(target.getUuid());

                target.damage(world.getDamageSources().playerAttack(player), lunge.damage);
                target.takeKnockback(lunge.perfect ? 0.8 : 0.4, -lunge.reach.x, -lunge.reach.z);

                if (lunge.perfect) {
                    player.heal(lunge.perfectHeal);
                    world.spawnParticles(ParticleTypes.CRIT,
                            target.getX(), target.getBodyY(0.6), target.getZ(), 20, 0.3, 0.3, 0.3, 0.4);
                    world.playSound(null, target.getX(), target.getY(), target.getZ(),
                            SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundCategory.PLAYERS, 1.2F, 1.2F);
                } else {
                    world.spawnParticles(ParticleTypes.SWEEP_ATTACK,
                            target.getX(), target.getBodyY(0.5), target.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                }
            }
        }
    }
}