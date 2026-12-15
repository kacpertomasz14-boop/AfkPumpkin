package pl.afkpumpkin;

import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class AfkPumpkinMod implements ClientModInitializer {
	public static final String MOD_ID = "afkpumpkin";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static KeyMapping openKey;

	@Override
	public void onInitializeClient() {
		AfkConfig.get();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		openKey = KeyBindingHelper.registerKeyBinding(
				new KeyMapping("key.afkpumpkin.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openKey.consumeClick()) {
				if (client.screen == null && client.player != null) {
					client.setScreen(new AfkPumpkinScreen());
				}
			}
			AfkEngine.INSTANCE.tick(client);
		});

		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> AfkConfig.get().save());

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> AfkCommands.register(dispatcher));

		LOGGER.info("AFK Pumpkin załadowany. Menu: klawisz G.");
	}
}
