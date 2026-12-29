package furtivium.client;

import com.mojang.logging.LogUtils;
import furtivium.item.custom.LungeWeaponItem;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;
import org.slf4j.Logger;

/**
 * Floats the player while they charge a lunge in mid-air.
 *
 * Player movement is decided by the client, so this needs no server code: at the start of every
 * client tick, before the player's physics run, the vertical velocity is overwritten with a tiny bob.
 * (Gravity is re-applied at the END of each tick, so the value has to be set fresh every tick.)
 *
 * Call LungeHoverClient.init() once from your ClientModInitializer.
 */
public final class LungeHoverClient {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Gentle up-and-down drift while floating (blocks per tick). Set the amplitude to 0 for a dead-still hover. */
    private static final double BOB_AMPLITUDE = 0.012;
    private static final double BOB_SPEED = 0.35;

    private static int hoverTicks = 0;

    private LungeHoverClient() {}

    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(LungeHoverClient::tick);
        LOGGER.info("[LungeHover] initialised"); // if you never see this in latest.log, init() isn't being called
    }

    private static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;

        if (player == null || !canHover(player)) {
            hoverTicks = 0;
            return;
        }

        // Hover is spent: let gravity take over. The counter stays high until you land or stop charging,
        // so holding the button can't be used to restart it.
        LungeWeaponItem item = (LungeWeaponItem) player.getActiveItem().getItem();
        if (hoverTicks >= item.getStats().hoverMaxTicks()) {
            return;
        }

        hoverTicks++;

        // Overwrite (don't blend) the vertical velocity: gravity pulls it back down every tick, so any
        // partial blend just settles into a slow fall instead of a hover.
        Vec3d velocity = player.getVelocity();
        double bob = Math.sin(hoverTicks * BOB_SPEED) * BOB_AMPLITUDE;
        player.setVelocity(velocity.x, bob, velocity.z);
        player.fallDistance = 0.0F;

        if (hoverTicks == 1) {
            LOGGER.info("[LungeHover] hover started");
            player.getWorld().playSound(player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, SoundCategory.PLAYERS, 0.7F, 1.6F, false);
        }

        // Soft particles trailing under the feet
        if (hoverTicks % 3 == 0) {
            player.getWorld().addParticle(ParticleTypes.SCULK_SOUL,
                    player.getParticleX(0.5), player.getY() + 0.1, player.getParticleZ(0.5),
                    0.0, 0.02, 0.0);
        }
    }

    private static boolean canHover(ClientPlayerEntity player) {
        if (!player.isUsingItem() || !(player.getActiveItem().getItem() instanceof LungeWeaponItem)) {
            return false;
        }

        return !player.isOnGround()
                && !player.isTouchingWater()
                && !player.isInLava()
                && !player.isClimbing()
                && !player.hasVehicle()
                && !player.isFallFlying()
                && !player.getAbilities().flying;
    }
}