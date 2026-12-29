package furtivium.client;

import furtivium.item.custom.LungeWeaponItem;
import furtivium.item.custom.LungeStats;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;

/**
 * HUD for lunge weapons, drawn just below the crosshair. Every number comes from the held item's
 * LungeStats, so each weapon shows its own timings.
 *
 *  1. CHARGE BAR (while holding right-click): fills as you hold. The gold brackets mark the perfect
 *     window, the small white tick marks the minimum hold. The label says when to let go.
 *  2. LUNGE PIPS: one pip per lunge still available in the current chain.
 *  3. TIMER BAR under the pips: while a chain is open it drains (time left to start the next lunge);
 *     once the chain is over it fills back up as the cooldown recharges.
 *
 * Call LungeHud.init() once from your ClientModInitializer.
 */
public final class LungeHud {

    // --- Layout ---
    private static final int BAR_WIDTH = 80;
    private static final int BAR_HEIGHT = 5;
    private static final int PIP_SIZE = 6;
    private static final int PIP_GAP = 3;
    private static final int Y_OFFSET = 22; // pixels below screen centre

    // --- Colours (ARGB) ---
    private static final int BORDER = 0xAA000000;
    private static final int TRACK = 0xFF2A2A2A;
    private static final int ZONE_TINT = 0x66FFD54A;
    private static final int GOLD = 0xFFFFD54A;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GREY = 0xFF8A8A8A;
    private static final int CHARGING = 0xFF6EC6FF;
    private static final int LATE = 0xFFFF8A3D;
    private static final int PIP_ON = 0xFF6EC6FF;
    private static final int PIP_OFF = 0xFF2F3B45;
    private static final int GOOD = 0xFF5BE37D;
    private static final int WARN = 0xFFFFD54A;
    private static final int DANGER = 0xFFFF5252;
    private static final int COOLDOWN = 0xFF4A78B5;

    private LungeHud() {}

    public static void init() {
        HudRenderCallback.EVENT.register(LungeHud::render);
    }

    private static void render(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;

        if (player == null || client.options.hudHidden || player.isSpectator()) {
            return;
        }

        ItemStack weapon = findWeapon(player);
        if (weapon.isEmpty()) {
            return;
        }

        LungeStats stats = ((LungeWeaponItem) weapon.getItem()).getStats();

        TextRenderer font = client.textRenderer;
        int centerX = context.getScaledWindowWidth() / 2;
        int y = context.getScaledWindowHeight() / 2 + Y_OFFSET;

        boolean charging = player.isUsingItem() && player.getActiveItem().getItem() instanceof LungeWeaponItem;

        if (charging) {
            drawChargeBar(context, font, centerX, y, player.getItemUseTime() + tickDelta, stats);
        }

        // The chain readout sits below the charge bar's slot whether or not it is showing,
        // so nothing jumps around when you start charging.
        drawChain(context, font, centerX, y + 22, weapon, player.getWorld().getTime() + tickDelta, stats);
    }

    private static ItemStack findWeapon(ClientPlayerEntity player) {
        if (player.getMainHandStack().getItem() instanceof LungeWeaponItem) {
            return player.getMainHandStack();
        }
        if (player.getOffHandStack().getItem() instanceof LungeWeaponItem) {
            return player.getOffHandStack();
        }
        return ItemStack.EMPTY;
    }

    // ------------------------------------------------------------------
    // Charge bar and perfect window
    // ------------------------------------------------------------------
    private static void drawChargeBar(DrawContext context, TextRenderer font, int centerX, int y,
                                      float held, LungeStats stats) {
        int left = centerX - BAR_WIDTH / 2;
        float scale = (float) BAR_WIDTH / stats.maxHold();

        // Track
        context.fill(left - 1, y - 1, left + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, BORDER);
        context.fill(left, y, left + BAR_WIDTH, y + BAR_HEIGHT, TRACK);

        // Perfect window tint (the server accepts ticks perfectStart..perfectEnd inclusive)
        int zoneStart = left + Math.round(stats.perfectStart() * scale);
        int zoneEnd = left + Math.round((stats.perfectEnd() + 1) * scale);
        context.fill(zoneStart, y, zoneEnd, y + BAR_HEIGHT, ZONE_TINT);

        // State
        boolean tooEarly = held < stats.minHold();
        boolean inWindow = held >= stats.perfectStart() && held < stats.perfectEnd() + 1;
        boolean late = held >= stats.perfectEnd() + 1;
        boolean pulse = (System.currentTimeMillis() / 90) % 2 == 0;

        int fillColor;
        String label;
        int labelColor;

        if (tooEarly) {
            fillColor = GREY;
            label = "HOLD";
            labelColor = GREY;
        } else if (inWindow) {
            fillColor = pulse ? GOLD : WHITE;
            label = "NOW!";
            labelColor = fillColor;
        } else if (late) {
            fillColor = LATE;
            label = "LATE";
            labelColor = LATE;
        } else {
            fillColor = CHARGING;
            label = "READY";
            labelColor = CHARGING;
        }

        // Fill
        int fillEnd = left + Math.round(Math.min(held, stats.maxHold()) * scale);
        if (fillEnd > left) {
            context.fill(left, y, fillEnd, y + BAR_HEIGHT, fillColor);
        }

        // Minimum-hold tick (let go before this and the lunge cancels)
        int minX = left + Math.round(stats.minHold() * scale);
        context.fill(minX, y - 1, minX + 1, y + BAR_HEIGHT + 1, WHITE);

        // Perfect window brackets, drawn last so the fill never hides them
        context.fill(zoneStart - 1, y - 3, zoneStart, y + BAR_HEIGHT + 3, GOLD);
        context.fill(zoneEnd, y - 3, zoneEnd + 1, y + BAR_HEIGHT + 3, GOLD);

        context.drawCenteredTextWithShadow(font, Text.literal(label), centerX, y - 13, labelColor);
    }

    // ------------------------------------------------------------------
    // Lunge pips and the chain / cooldown timer
    // ------------------------------------------------------------------
    private static void drawChain(DrawContext context, TextRenderer font, int centerX, int y,
                                  ItemStack stack, float now, LungeStats stats) {

        NbtCompound nbt = stack.getNbt();
        int used = nbt == null ? 0 : nbt.getInt(LungeWeaponItem.KEY_LUNGES);
        long chainEnd = nbt == null ? 0L : nbt.getLong(LungeWeaponItem.KEY_CHAIN_END);
        long readyAt = nbt == null ? 0L : nbt.getLong(LungeWeaponItem.KEY_READY_AT);

        int max = stats.maxLunges();
        boolean inChain = used > 0 && used < max && now <= chainEnd;
        boolean coolingDown = !inChain && now < readyAt;

        int available = inChain ? max - used : (coolingDown ? 0 : max);

        // Pips
        int totalWidth = max * PIP_SIZE + (max - 1) * PIP_GAP;
        int pipX = centerX - totalWidth / 2;
        for (int i = 0; i < max; i++) {
            int color = i < available ? PIP_ON : PIP_OFF;
            int x = pipX + i * (PIP_SIZE + PIP_GAP);
            context.fill(x - 1, y - 1, x + PIP_SIZE + 1, y + PIP_SIZE + 1, BORDER);
            context.fill(x, y, x + PIP_SIZE, y + PIP_SIZE, color);
        }

        int barY = y + PIP_SIZE + 4;
        int left = centerX - BAR_WIDTH / 2;

        if (inChain) {
            // Drains: time left to start the next lunge
            float ticksLeft = Math.max(0.0F, chainEnd - now);
            float fraction = ticksLeft / stats.chainWindowTicks();

            int color = fraction > 0.5F ? GOOD : (fraction > 0.25F ? WARN : DANGER);
            if (ticksLeft < 20 && (System.currentTimeMillis() / 120) % 2 == 0) {
                color = 0xFFFFFFFF; // blink during the last second
            }

            drawTimerBar(context, left, barY, fraction, color);
            context.drawCenteredTextWithShadow(font,
                    Text.literal(String.format("RECAST %.1fs", ticksLeft / 20.0F)),
                    centerX, barY + BAR_HEIGHT + 3, color);

        } else if (coolingDown) {
            // Fills: cooldown recharging
            float ticksLeft = Math.max(0.0F, readyAt - now);
            float fraction = 1.0F - Math.min(1.0F, ticksLeft / stats.cooldownTicks());

            drawTimerBar(context, left, barY, fraction, COOLDOWN);
            context.drawCenteredTextWithShadow(font,
                    Text.literal(String.format("COOLDOWN %.1fs", ticksLeft / 20.0F)),
                    centerX, barY + BAR_HEIGHT + 3, GREY);
        }
    }

    private static void drawTimerBar(DrawContext context, int left, int y, float fraction, int color) {
        context.fill(left - 1, y - 1, left + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, BORDER);
        context.fill(left, y, left + BAR_WIDTH, y + BAR_HEIGHT, TRACK);

        int fillEnd = left + Math.round(BAR_WIDTH * Math.max(0.0F, Math.min(1.0F, fraction)));
        if (fillEnd > left) {
            context.fill(left, y, fillEnd, y + BAR_HEIGHT, color);
        }
    }
}