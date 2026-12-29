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
 * The server can't see WASD for a player on foot (vanilla only sends it while riding), so the
 * client reports its movement keys every tick while charging a lunge.
 */
public final class LungeInput {

    // Change "furtivium" if your mod id is different
    public static final Identifier ID = new Identifier("furtivium", "lunge_input");

    private record Input(float forward, float sideways) {}

    private static final Map<UUID, Input> LATEST = new ConcurrentHashMap<>();

    private LungeInput() {}

    /** Call once from your ModInitializer (server side). */
    public static void init() {
        ServerPlayNetworking.registerGlobalReceiver(ID, (server, player, handler, buf, responseSender) -> {
            float forward = buf.readFloat();
            float sideways = buf.readFloat();
            LATEST.put(player.getUuid(), new Input(forward, sideways));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LATEST.remove(handler.player.getUuid()));
    }

    /**
     * World-space horizontal direction the player is holding, or Vec3d.ZERO if they pressed nothing.
     * Consumes the stored input so a stale value can't leak into the next lunge.
     */
    public static Vec3d takeWorldDirection(ServerPlayerEntity player) {
        Input input = LATEST.remove(player.getUuid());
        if (input == null || (Math.abs(input.forward()) < 1.0E-3 && Math.abs(input.sideways()) < 1.0E-3)) {
            return Vec3d.ZERO;
        }

        double yaw = Math.toRadians(player.getYaw());
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);

        // Same maths vanilla uses to turn movement input into a world-space direction
        Vec3d direction = new Vec3d(
                input.sideways() * cos - input.forward() * sin,
                0.0,
                input.forward() * cos + input.sideways() * sin);

        return direction.normalize();
    }
}