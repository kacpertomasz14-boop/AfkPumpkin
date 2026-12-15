
package pl.afkpumpkin;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class AfkCommands {

    private AfkCommands() {
    }

    private static Component message(String text) {
        return Component.literal("[AfkPumpkin] " + text);
    }

    public static void register(
            CommandDispatcher<FabricClientCommandSource> dispatcher
    ) {

        // Naprawianie narzędzi
        dispatcher.register(
                ClientCommandManager.literal("repair")
                        .executes(ctx -> {
                            AfkEngine.INSTANCE.repair(
                                    Minecraft.getInstance()
                            );
                            return 1;
                        })
        );

        dispatcher.register(
                ClientCommandManager.literal("afkpumpkin")

                        // Otwarcie GUI
                        .executes(ctx -> {
                            AfkEngine.INSTANCE.requestOpenGui();
                            return 1;
                        })

                        // Włączanie i wyłączanie moda
                        .then(ClientCommandManager.literal("toggle")
                                .executes(ctx -> {
                                    AfkConfig cfg = AfkConfig.get();

                                    cfg.toggle(Feature.ENABLED);
                                    cfg.save();

                                    ctx.getSource().sendFeedback(
                                            message(
                                                    cfg.isEnabled(Feature.ENABLED)
                                                            ? "Mod został włączony."
                                                            : "Mod został wyłączony."
                                            )
                                    );

                                    return 1;
                                })
                        )

                        // Zarządzanie obszarem farmy
                        .then(ClientCommandManager.literal("area")

                                .then(ClientCommandManager.literal("set")
                                        .executes(ctx -> {
                                            AfkEngine.INSTANCE.setAreaAroundPlayer(
                                                    Minecraft.getInstance(),
                                                    AfkConfig.get().areaRadius
                                            );

                                            ctx.getSource().sendFeedback(
                                                    message("Zapisano obszar farmy.")
                                            );

                                            return 1;
                                        })

                                        .then(ClientCommandManager.argument(
                                                "radius",
                                                IntegerArgumentType.integer(1, 64)
                                        ).executes(ctx -> {
                                            int radius =
                                                    IntegerArgumentType.getInteger(
                                                            ctx,
                                                            "radius"
                                                    );

                                            AfkConfig cfg = AfkConfig.get();
                                            cfg.areaRadius = radius;
                                            cfg.save();

                                            AfkEngine.INSTANCE.setAreaAroundPlayer(
                                                    Minecraft.getInstance(),
                                                    radius
                                            );

                                            ctx.getSource().sendFeedback(
                                                    message(
                                                            "Zapisano obszar. Promień: "
                                                                    + radius
                                                    )
                                            );

                                            return 1;
                                        }))
                                )

                                .then(ClientCommandManager.literal("clear")
                                        .executes(ctx -> {
                                            AfkEngine.INSTANCE.clearArea(
                                                    Minecraft.getInstance()
                                            );

                                            ctx.getSource().sendFeedback(
                                                    message("Wyczyszczono obszar farmy.")
                                            );

                                            return 1;
                                        })
                                )
                        )

                        // Statystyki
                        .then(ClientCommandManager.literal("stats")
                                .executes(ctx -> {
                                    AfkConfig cfg = AfkConfig.get();

                                    Stats session = cfg.session;
                                    Stats total = cfg.total;

                                    ctx.getSource().sendFeedback(
                                            message("STATYSTYKI SESJI")
                                    );

                                    ctx.getSource().sendFeedback(
                                            Component.literal(
                                                    "Wykopane: " + session.mined
                                                            + " | Posadzone: " + session.placed
                                                            + " | Zebrane: " + session.collected
                                            )
                                    );

                                    ctx.getSource().sendFeedback(
                                            message("STATYSTYKI ŁĄCZNE")
                                    );

                                    ctx.getSource().sendFeedback(
                                            Component.literal(
                                                    "Wykopane: " + total.mined
                                                            + " | Posadzone: " + total.placed
                                                            + " | Zebrane: " + total.collected
                                            )
                                    );

                                    return 1;
                                })
                        )

                        // Informacje o konfiguracji
                        .then(ClientCommandManager.literal("info")
                                .executes(ctx -> {
                                    AfkConfig cfg = AfkConfig.get();

                                    ctx.getSource().sendFeedback(
                                            message("INFORMACJE O MODZIE")
                                    );

                                    ctx.getSource().sendFeedback(
                                            Component.literal(
                                                    "Mod: "
                                                            + (cfg.isEnabled(Feature.ENABLED)
                                                            ? "WŁĄCZONY"
                                                            : "WYŁĄCZONY")
                                            )
                                    );

                                    ctx.getSource().sendFeedback(
                                            Component.literal(
                                                    "Wykrywanie farm: "
                                                            + cfg.detectionRadius
                                                            + " bloków"
                                            )
                                    );

                                    ctx.getSource().sendFeedback(
                                            Component.literal(
                                                    "Niszczenie dyń: "
                                                            + cfg.miningRadius
                                                            + " bloków"
                                            )
                                    );

                                    ctx.getSource().sendFeedback(
                                            Component.literal(
                                                    "Zbieranie dyń: "
                                                            + cfg.collectionRadius
                                                            + " bloków"
                                            )
                                    );

                                    ctx.getSource().sendFeedback(
                                            Component.literal(
                                                    "Sadzenie dyń: "
                                                            + cfg.plantingRadius
                                                            + " bloków"
                                            )
                                    );

                                    return 1;
                                })
                        )
        );
    }
}
