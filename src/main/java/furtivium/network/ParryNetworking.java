package furtivium.network;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class ParryNetworking {

    // Change "furtivium" if your mod id is different
    public static final Identifier PARRY_SUCCESS = new Identifier("furtivium", "parry_success");

    private ParryNetworking() {}

    /** Tells the parrying player's client that a parry landed, and how much health it gave back. */
    public static void sendSuccess(PlayerEntity player, float healed) {
        if (player instanceof ServerPlayerEntity serverPlayer) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeFloat(healed);
            ServerPlayNetworking.send(serverPlayer, PARRY_SUCCESS, buf);
        }
    }
}