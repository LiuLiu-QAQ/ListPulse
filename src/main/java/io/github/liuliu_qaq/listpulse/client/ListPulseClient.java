package io.github.liuliu_qaq.listpulse.client;

import io.github.liuliu_qaq.listpulse.ListPulseMod;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class ListPulseClient {
    private ListPulseClient() {
    }

    public static void registerConfigScreen(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.CLIENT, ListPulseClientConfig.SPEC);
        context.registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory(
                        (minecraft, parent) -> new ListPulseConfigScreen(parent)
                )
        );

        if (ModList.get().isLoaded("betterpingdisplay")) {
            ListPulseMod.LOGGER.warn(
                    "Detected BetterPingDisplay alongside ListPulse client. "
                            + "Both mods customize Tab ping rendering; disable pingTextEnabled in listpulse-client.toml "
                            + "or remove BetterPingDisplay to avoid visual overlap."
            );
        }
    }
}
