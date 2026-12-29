package furtivium.combat;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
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

/** Applies a lunge's damage to everything the player passes through (each target once per lunge). */
public final class LungeTracker {

    private static final class Lunge {
        final RegistryKey<World> dimension;
        final long endTick;
        final float damage;
        final boolean perfect;
        final float perfectHeal;
        final Vec3d reach;
        final Set<UUID> alreadyHit = new HashSet<>();

        Lunge(RegistryKey<World> dimension, long endTick, float damage, boolean perfect,
              float perfectHeal, Vec3d reach) {
            this.dimension = dimension;
            this.endTick = endTick;
            this.damage = damage;
            this.perfect = perfect;
            this.perfectHeal = perfectHeal;
            this.reach = reach;
        }
    }

    private static final Map<UUID, Lunge> LUNGES = new HashMap<>();

    private LungeTracker() {}

    /** Call once from your ModInitializer. */
    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(LungeTracker::tick);
    }

    /** reach = horizontal direction of the stab (used for the hitbox and knockback). */
    public static void start(ServerPlayerEntity player, int durationTicks, float damage, boolean perfect,
                             float perfectHeal, Vec3d reach) {
        ServerWorld world = player.getServerWorld();
        LUNGES.put(player.getUuid(),
                new Lunge(world.getRegistryKey(), world.getTime() + durationTicks, damage, perfect, perfectHeal, reach));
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

            // Hitbox: the player's box, stretched ahead along the stab and a bit wider
            Box box = player.getBoundingBox().stretch(lunge.reach.multiply(1.5)).expand(0.6, 0.3, 0.6);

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