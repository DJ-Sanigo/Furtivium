package furtivium.combat;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Stuns entities.
 *
 *  - Mobs: their AI is switched off (the same flag as the NoAI tag) so they stop moving and attacking.
 *    Gravity and knockback still work. The AI is switched back on when the stun ends, if the mob
 *    dies or is removed, and when the server stops. A mob that ALREADY has NoAI is left alone.
 *  - Players: heavy Slowness, Weakness and Mining Fatigue, and whatever they were holding is dropped
 *    from use every tick (no blocking, no drawing a bow).
 *  - The Ender Dragon and the Wither are immune.
 *
 * Call StunTracker.init() once from your ModInitializer.
 */
public final class StunTracker {

    private static final class Stun {
        final RegistryKey<World> dimension;
        final long endTick;

        Stun(RegistryKey<World> dimension, long endTick) {
            this.dimension = dimension;
            this.endTick = endTick;
        }
    }

    private static final Map<UUID, Stun> STUNS = new HashMap<>();

    private StunTracker() {}

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(StunTracker::tick);

        // Clean shutdown: switch everyone's AI back on before the world is saved
        ServerLifecycleEvents.SERVER_STOPPING.register(StunTracker::releaseAll);
    }

    public static boolean isStunned(Entity entity) {
        return STUNS.containsKey(entity.getUuid());
    }

    public static void stun(LivingEntity target, int ticks) {
        if (!(target.getWorld() instanceof ServerWorld world) || !target.isAlive() || ticks <= 0) {
            return;
        }
        if (target instanceof EnderDragonEntity || target instanceof WitherEntity) {
            return;
        }

        boolean alreadyStunned = STUNS.containsKey(target.getUuid());

        if (target instanceof MobEntity mob) {
            // A mob that already has NoAI can't be stunned, and we must never touch its flag
            if (!alreadyStunned && mob.isAiDisabled()) {
                return;
            }
            mob.getNavigation().stop();
            mob.setAiDisabled(true);

        } else if (target instanceof PlayerEntity player) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, ticks, 6));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.WEAKNESS, ticks, 3));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, ticks, 2));
            player.clearActiveItem();

        } else {
            return;
        }

        // Re-stunning an already stunned target just extends it
        STUNS.put(target.getUuid(), new Stun(world.getRegistryKey(), world.getTime() + ticks));

        world.spawnParticles(ParticleTypes.CRIT,
                target.getX(), target.getBodyY(0.6), target.getZ(), 25, 0.4, 0.5, 0.4, 0.3);
        world.playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ITEM_SHIELD_BREAK, SoundCategory.PLAYERS, 1.0F, 1.2F);
    }

    private static void tick(ServerWorld world) {
        if (STUNS.isEmpty()) return;

        long time = world.getTime();
        Iterator<Map.Entry<UUID, Stun>> it = STUNS.entrySet().iterator();

        while (it.hasNext()) {
            Map.Entry<UUID, Stun> entry = it.next();
            Stun stun = entry.getValue();

            if (!stun.dimension.equals(world.getRegistryKey())) continue;

            Entity entity = world.getEntity(entry.getKey());
            if (entity == null || !entity.isAlive() || time >= stun.endTick) {
                if (entity != null) {
                    restore(entity);
                }
                it.remove();
                continue;
            }

            if (entity instanceof PlayerEntity player && player.isUsingItem()) {
                player.clearActiveItem();
            }

            // Little sparks above the head so you can see who is stunned
            if (time % 4 == 0) {
                world.spawnParticles(ParticleTypes.CRIT,
                        entity.getX(), entity.getBodyY(1.0) + 0.4, entity.getZ(), 4, 0.25, 0.05, 0.25, 0.05);
            }
        }
    }

    /** Switches a stunned mob's AI back on. Only ever called for mobs this class stunned. */
    private static void restore(Entity entity) {
        if (entity instanceof MobEntity mob) {
            mob.setAiDisabled(false);
        }
    }

    private static void releaseAll(MinecraftServer server) {
        for (UUID id : STUNS.keySet()) {
            for (ServerWorld world : server.getWorlds()) {
                Entity entity = world.getEntity(id);
                if (entity != null) {
                    restore(entity);
                    break;
                }
            }
        }
        STUNS.clear();
    }
}