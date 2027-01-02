package furtivium.client.pose;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.command.CommandSource;
import net.minecraft.text.Text;

/**
 * Live pose tuning, client side only (no server needed):
 *
 *   /pose list
 *   /pose glaive_first                          shows the current numbers
 *   /pose glaive_first -0.14 0.08 0.14 75 -80 15 0   sets: x y z, then one angle per letter of the order
 *
 * Hold the weapon, block, and re-run the command to adjust. When it looks right, copy the printed
 * line into HandPoses.java.
 *
 * Call PoseCommand.init() once from your ClientModInitializer.
 */
public final class PoseCommand {

    private PoseCommand() {}

    public static void init() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("pose")
                        .then(ClientCommandManager.literal("list")
                                .executes(ctx -> list(ctx.getSource())))
                        .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                .suggests((ctx, builder) -> CommandSource.suggestMatching(HandPoses.ALL.keySet(), builder))
                                .executes(ctx -> show(ctx.getSource(),
                                        StringArgumentType.getString(ctx, "name")))
                                .then(ClientCommandManager.argument("values", StringArgumentType.greedyString())
                                        .executes(ctx -> set(ctx.getSource(),
                                                StringArgumentType.getString(ctx, "name"),
                                                StringArgumentType.getString(ctx, "values")))))));
    }

    private static int list(FabricClientCommandSource source) {
        source.sendFeedback(Text.literal("Poses: " + String.join(", ", HandPoses.ALL.keySet())));
        return 1;
    }

    private static int show(FabricClientCommandSource source, String name) {
        HandPose pose = HandPoses.ALL.get(name);
        if (pose == null) {
            source.sendError(Text.literal("Unknown pose '" + name + "'. Try /pose list"));
            return 0;
        }
        source.sendFeedback(Text.literal(name + ": " + pose.describe()));
        source.sendFeedback(Text.literal("Paste: " + pose.toJava()));
        return 1;
    }

    private static int set(FabricClientCommandSource source, String name, String values) {
        HandPose pose = HandPoses.ALL.get(name);
        if (pose == null) {
            source.sendError(Text.literal("Unknown pose '" + name + "'. Try /pose list"));
            return 0;
        }

        String[] parts = values.trim().split("\\s+");
        int expected = 3 + pose.order.length();

        if (parts.length != expected) {
            source.sendError(Text.literal("'" + name + "' needs " + expected + " numbers: x y z, then "
                    + pose.order.length() + " angles for the axes " + pose.order));
            return 0;
        }

        float[] numbers = new float[expected];
        try {
            for (int i = 0; i < expected; i++) {
                numbers[i] = Float.parseFloat(parts[i]);
            }
        } catch (NumberFormatException e) {
            source.sendError(Text.literal("Couldn't read those as numbers: " + values));
            return 0;
        }

        pose.tx = numbers[0];
        pose.ty = numbers[1];
        pose.tz = numbers[2];
        for (int i = 0; i < pose.order.length(); i++) {
            pose.angles[i] = numbers[3 + i];
        }

        source.sendFeedback(Text.literal("Set " + name + ": " + pose.describe()));
        source.sendFeedback(Text.literal("Paste: " + pose.toJava()));
        return 1;
    }
}