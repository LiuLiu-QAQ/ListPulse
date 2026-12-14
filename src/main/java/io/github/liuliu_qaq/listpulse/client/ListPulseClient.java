package io.github.liuliu_qaq.listpulse.client;

import net.minecraftforge.client.ConfigScreenHandler;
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
    }
}
