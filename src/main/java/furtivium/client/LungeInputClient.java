package furtivium.client;

import furtivium.item.custom.LungeWeaponItem;
import furtivium.network.LungeInput;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.PacketByteBuf;

public final class LungeInputClient {

    private LungeInputClient() {}

    /** Call once from your ClientModInitializer. */
    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClientPlayerEntity player = client.player;

            if (player == null || !player.isUsingItem()
                    || !(player.getActiveItem().getItem() instanceof LungeWeaponItem)) {
                return;
            }

            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeFloat(player.input.movementForward);
            buf.writeFloat(player.input.movementSideways);
            buf.writeBoolean(player.input.jumping);
            buf.writeBoolean(player.input.sneaking);
            ClientPlayNetworking.send(LungeInput.ID, buf);
        });
    }
}