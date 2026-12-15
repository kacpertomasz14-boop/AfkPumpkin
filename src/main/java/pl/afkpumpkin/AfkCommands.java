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

	public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
		dispatcher.register(ClientCommandManager.literal("repair").executes(ctx -> {
			AfkEngine.INSTANCE.repair(Minecraft.getInstance());
			return 1;
		}));

		dispatcher.register(ClientCommandManager.literal("afkpumpkin")
				.executes(ctx -> {
					AfkEngine.INSTANCE.requestOpenGui();
					return 1;
				})
				.then(ClientCommandManager.literal("toggle").executes(ctx -> {
					AfkConfig cfg = AfkConfig.get();
					cfg.toggle(Feature.ENABLED);
					ctx.getSource().sendFeedback(Component.literal(
							"[AFK Pumpkin] " + (cfg.isEnabled(Feature.ENABLED) ? "WŁĄCZONY" : "WYŁĄCZONY")));
					cfg.save();
					return 1;
				}))
				.then(ClientCommandManager.literal("area")
						.then(ClientCommandManager.literal("set")
								.executes(ctx -> {
									AfkEngine.INSTANCE.setAreaAroundPlayer(Minecraft.getInstance(),
											AfkConfig.get().areaRadius);
									return 1;
								})
								.then(ClientCommandManager.argument("radius", IntegerArgumentType.integer(1, 64))
										.executes(ctx -> {
											int r = IntegerArgumentType.getInteger(ctx, "radius");
											AfkConfig.get().areaRadius = r;
											AfkEngine.INSTANCE.setAreaAroundPlayer(Minecraft.getInstance(), r);
											return 1;
										})))
						.then(ClientCommandManager.literal("clear").executes(ctx -> {
							AfkEngine.INSTANCE.clearArea(Minecraft.getInstance());
							return 1;
						})))
				.then(ClientCommandManager.literal("stats").executes(ctx -> {
					AfkConfig cfg = AfkConfig.get();
					Stats s = cfg.session;
					Stats t = cfg.total;
					ctx.getSource().sendFeedback(Component.literal("[AFK Pumpkin] Sesja: wykopane " + s.mined
							+ ", przerobione " + s.carved + ", postawione " + s.placed + ", zebrane " + s.collected));
					ctx.getSource().sendFeedback(Component.literal("[AFK Pumpkin] Łącznie: wykopane " + t.mined
							+ ", przerobione " + t.carved + ", postawione " + t.placed + ", zebrane " + t.collected));
					return 1;
				})));
	}
}
