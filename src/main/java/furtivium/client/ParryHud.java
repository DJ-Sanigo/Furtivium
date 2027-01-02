package furtivium.client;

import furtivium.combat.ParryWeapons;
import furtivium.network.ParryNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/**
 * HUD for the Spadone's parry, drawn just below the crosshair.
 *
 *  1. PARRY WINDOW: while you block, a gold bar drains over the parry window. Get hit while it still
 *     has gold in it and the parry lands.
 *  2. RECOVERING: if the window runs out with no parry, a blue bar shows the cooldown before you can
 *     block again.
 *  3. SUCCESS FLASH: a fading "PARRY!" with the health you got back.
 *
 * Call ParryHud.init() once from your ClientModInitializer.
 */
public final class ParryHud {

    // --- Layout ---
    private static final int BAR_WIDTH = 80;
    private static final int BAR_HEIGHT = 5;
    private static final int Y_OFFSET = 22; // pixels below screen centre

    // --- Colours (ARGB) ---
    private static final int BORDER = 0xAA000000;
    private static final int TRACK = 0xFF2A2A2A;
    private static final int GOLD = 0xFFFFD54A;
    private static final int GOLD_PULSE = 0xFFFFF2B0;
    private static final int RECOVER = 0xFF4A78B5;
    private static final int GREY = 0xFF8A8A8A;
    private static final int HEAL_GREEN = 0xFF5BE37D;

    // --- Success flash ---
    private static final long FLASH_MS = 900L;
    private static long flashStartMs = -FLASH_MS; // starts "already over"
    private static float flashHealed = 0.0F;

    private ParryHud() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ParryNetworking.PARRY_SUCCESS,
                (client, handler, buf, responseSender) -> {
                    float healed = buf.readFloat();
                    client.execute(() -> {
                        flashStartMs = System.currentTimeMillis();
                        flashHealed = healed;
                    });
                });

        HudRenderCallback.EVENT.register(ParryHud::render);
    }

    private static void render(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;

        if (player == null || client.options.hudHidden || player.isSpectator()) {
            return;
        }

        TextRenderer font = client.textRenderer;
        int centerX = context.getScaledWindowWidth() / 2;
        int y = context.getScaledWindowHeight() / 2 + Y_OFFSET;
        int left = centerX - BAR_WIDTH / 2;

        ItemStack spadone = findSpadone(player);

        if (!spadone.isEmpty()) {
            boolean blocking = player.isUsingItem()
                    && ParryWeapons.is(player.getActiveItem().getItem());

            if (blocking) {
                // Drains from full to empty over the parry window
                float used = player.getItemUseTime() + tickDelta;
                int window = ParryWeapons.window(player.getActiveItem().getItem());
                float remaining = Math.max(0.0F, window - used);
                float fraction = remaining / window;

                boolean pulse = (System.currentTimeMillis() / 90) % 2 == 0;
                drawBar(context, left, y, fraction, pulse ? GOLD_PULSE : GOLD);
                context.drawCenteredTextWithShadow(font, Text.literal("PARRY"), centerX, y - 12, GOLD);

            } else {
                float cooldown = player.getItemCooldownManager().getCooldownProgress(spadone.getItem(), tickDelta);

                if (cooldown > 0.0F) {
                    float seconds = cooldown * ParryWeapons.cooldown(spadone.getItem()) / 20.0F;
                    drawBar(context, left, y, cooldown, RECOVER);
                    context.drawCenteredTextWithShadow(font,
                            Text.literal(String.format("RECOVERING %.1fs", seconds)), centerX, y - 12, GREY);
                }
            }
        }

        drawFlash(context, font, centerX, y);
    }

    private static void drawFlash(DrawContext context, TextRenderer font, int centerX, int y) {
        long since = System.currentTimeMillis() - flashStartMs;
        if (since < 0 || since >= FLASH_MS) {
            return;
        }

        // Fade out (alpha below ~4 would be treated as opaque by the font renderer, so keep a floor)
        float fade = 1.0F - since / (float) FLASH_MS;
        int alpha = Math.max(12, (int) (255 * fade));

        context.drawCenteredTextWithShadow(font, Text.literal("PARRY!"), centerX, y - 2,
                (alpha << 24) | 0xFFD54A);

        if (flashHealed > 0.05F) {
            context.drawCenteredTextWithShadow(font,
                    Text.literal(String.format("+%.1f \u2665", flashHealed / 2.0F)), centerX, y + 9,
                    (alpha << 24) | 0x5BE37D);
        }
    }

    private static ItemStack findSpadone(ClientPlayerEntity player) {
        if (ParryWeapons.is(player.getMainHandStack().getItem())) {
            return player.getMainHandStack();
        }
        if (ParryWeapons.is(player.getOffHandStack().getItem())) {
            return player.getOffHandStack();
        }
        return ItemStack.EMPTY;
    }

    private static void drawBar(DrawContext context, int left, int y, float fraction, int color) {
        context.fill(left - 1, y - 1, left + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, BORDER);
        context.fill(left, y, left + BAR_WIDTH, y + BAR_HEIGHT, TRACK);

        int fillEnd = left + Math.round(BAR_WIDTH * Math.max(0.0F, Math.min(1.0F, fraction)));
        if (fillEnd > left) {
            context.fill(left, y, fillEnd, y + BAR_HEIGHT, color);
        }
    }
}