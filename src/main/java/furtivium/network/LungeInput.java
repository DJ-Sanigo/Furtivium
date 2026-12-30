package furtivium.network;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The server can't see a player's keys on foot (vanilla only sends them while riding), so the
 * client reports WASD, jump and sneak every tick while charging a lunge.
 */
public final class LungeInput {

    // Change "furtivium" if your mod id is different
    public static final Identifier ID = new Identifier("furtivium", "lunge_input");

    private record Input(float forward, float sideways, boolean jumping, boolean sneaking) {}

    private static final Map<UUID, Input> LATEST = new ConcurrentHashMap<>();

    private LungeInput() {}

    /** Call once from your ModInitializer (server side). */
    public static void init() {
        ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, handler, buf, responseSender) -> {
            float forward = buf.readFloat();
            float sideways = buf.readFloat();
            boolean jumping = buf.readBoolean();
            boolean sneaking = buf.readBoolean();
            LATEST.put(player.getUuid(), new Input(forward, sideways, jumping, sneaking));
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                LATEST.remove(handler.player.getUuid()));
    }

    /**
     * The direction the player is asking to lunge in, as a unit vector, or Vec3d.ZERO if they pressed nothing.
     *
     *  - W / S / A / D move relative to where you are facing.
     *  - freeAim = true: W follows your pitch too, so looking up and pressing W lunges upward.
     *  - Jump (space) adds "up" and sneak (shift) adds "down", whatever the camera is doing.
     *
     * Consumes the stored input so a stale value can't leak into the next lunge.
     */
    public static Vec3d takeDirection(ServerPlayerEntity player, boolean freeAim) {
        Input input = LATEST.remove(player.getUuid());
        if (input == null) {
            return Vec3d.ZERO;
        }

        // The client sends scaled values (item use slows movement input), so only the sign matters
        double forward = sign(input.forward());
        double sideways = sign(input.sideways());
        double vertical = (input.jumping() ? 1.0 : 0.0) - (input.sneaking() ? 1.0 : 0.0);

        if (forward == 0.0 && sideways == 0.0 && vertical == 0.0) {
            return Vec3d.ZERO;
        }

        Vec3d look = player.getRotationVec(1.0F); // includes pitch
        Vec3d forwardVec = freeAim ? look : new Vec3d(look.x, 0.0, look.z).normalize();

        double yaw = Math.toRadians(player.getYaw());
        Vec3d left = new Vec3d(Math.cos(yaw), 0.0, Math.sin(yaw));

        Vec3d direction = forwardVec.multiply(forward)
                .add(left.multiply(sideways))
                .add(0.0, vertical, 0.0);

        return direction.lengthSquared() < 1.0E-4 ? Vec3d.ZERO : direction.normalize();
    }

    private static double sign(float value) {
        return value > 1.0E-3F ? 1.0 : (value < -1.0E-3F ? -1.0 : 0.0);
    }
}