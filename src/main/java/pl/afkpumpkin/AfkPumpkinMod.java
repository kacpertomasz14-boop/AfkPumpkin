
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

    public static final Logger LOGGER =
            LoggerFactory.getLogger(MOD_ID);

    public static KeyMapping openKey;

    private static boolean initialized = false;

    @Override
    public void onInitializeClient() {

        if (initialized) {
            LOGGER.warn("AfkPumpkin został już zainicjalizowany.");
            return;
        }

        initialized = true;

        // Wczytanie konfiguracji
        AfkConfig config = AfkConfig.get();

        LOGGER.info("Wczytano konfigurację AfkPumpkin.");

        // Rejestracja kategorii klawiszy
        KeyMapping.Category category =
                KeyMapping.Category.register(
                        Identifier.fromNamespaceAndPath(
                                MOD_ID,
                                "main"
                        )
                );

        // Klawisz otwierania GUI
        openKey = KeyBindingHelper.registerKeyBinding(
                new KeyMapping(
                        "key.afkpumpkin.open",
                        InputConstants.Type.KEYSYM,
                        GLFW.GLFW_KEY_G,
                        category
                )
        );

        // Obsługa klawiszy i działania silnika
        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            while (openKey.consumeClick()) {

                if (client.screen == null
                        && client.player != null) {

                    client.setScreen(
                            new AfkPumpkinScreen()
                    );
                }
            }

            AfkEngine.INSTANCE.tick(client);
        });

        // Zapisywanie konfiguracji przy zamykaniu gry
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {

            try {
                AfkConfig.get().save();

                LOGGER.info(
                        "Konfiguracja AfkPumpkin została zapisana."
                );

            } catch (Exception exception) {

                LOGGER.error(
                        "Nie udało się zapisać konfiguracji AfkPumpkin.",
                        exception
                );
            }
        });

        // Rejestracja komend
        ClientCommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess) -> {
                    AfkCommands.register(dispatcher);

                    LOGGER.info(
                            "Zarejestrowano komendy AfkPumpkin."
                    );
                }
        );

        LOGGER.info("--------------------------------");
        LOGGER.info("AFKPUMPKIN ZOSTAŁ ZAŁADOWANY!");
        LOGGER.info("Menu moda: klawisz G.");
        LOGGER.info("Komenda: /afkpumpkin");
        LOGGER.info("--------------------------------");
    }
}
