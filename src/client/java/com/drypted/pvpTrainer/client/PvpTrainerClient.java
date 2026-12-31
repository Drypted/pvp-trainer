package com.drypted.pvpTrainer.client;

import com.drypted.pvpTrainer.client.config.ModConfig;
import com.drypted.pvpTrainer.client.hudOverlay.PVPAttackDetector;
import com.drypted.pvpTrainer.client.hudOverlay.PVPLabels;
import me.shedaniel.autoconfig.AutoConfig;
import me.shedaniel.autoconfig.serializer.GsonConfigSerializer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=1.21.6 {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
//?} else if >=1.21.4 {
/*import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
*///?} else {
/*import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//? if >=1.21.11 {
import net.minecraft.resources.Identifier;
//?} else {
/*import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.world.InteractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class PvpTrainerClient implements ClientModInitializer
{
    public static final String MOD_ID = "pvp-trainer";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    // render layer
//? if >=1.21.11 {
    public static final Identifier RENDER_LAYER = Identifier.fromNamespaceAndPath(MOD_ID, "pvp-trainer-layer");
//?} else if >=1.21 {
    /*public static final ResourceLocation RENDER_LAYER = ResourceLocation.fromNamespaceAndPath(MOD_ID, "pvp-trainer-layer");
*///?} else {
    /*public static final ResourceLocation RENDER_LAYER = new ResourceLocation(MOD_ID, "pvp-trainer-layer");
*///?}
    // config
    public static ModConfig CONFIG;
    public static Minecraft CLIENT;

    @Override
    public void onInitializeClient()
    {
        // init config
        AutoConfig.register(ModConfig.class, GsonConfigSerializer::new);
        CONFIG = AutoConfig.getConfigHolder(ModConfig.class).getConfig();
        AutoConfig.getConfigHolder(ModConfig.class).registerSaveListener((holder, newConfig) -> {
            CONFIG = newConfig;
            return InteractionResult.PASS;
        });

        // init screens
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            CLIENT = client;
            PVPLabels.init();
            PVPAttackDetector.init();
        });

        // tick screens
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            PVPLabels.tick(client);
            PVPAttackDetector.tick(client);
        });

        // render screens
//? if >=26.4 {
        HudElementRegistry.addLast(RENDER_LAYER, guiGraphics -> renderHud(guiGraphics));
//?} else if >=1.21.6 {
        /*HudElementRegistry.addLast(RENDER_LAYER, (guiGraphics, deltaTracker) -> renderHud(guiGraphics));
*///?} else if >=1.21.4 {
        /*// 1.21.4-1.21.5 render the HUD through vanilla's LayeredDraw; attach after the last vanilla layer
        // so the overlay is drawn on top of the hotbar.
        HudLayerRegistrationCallback.EVENT.register(layeredDrawer -> layeredDrawer.attachLayerAfter(
                IdentifiedLayer.SUBTITLES, RENDER_LAYER, (guiGraphics, deltaTracker) -> renderHud(guiGraphics)));
*///?} else {
        /*HudRenderCallback.EVENT.register((guiGraphics, deltaTracker) -> renderHud(guiGraphics));
*///?}
    }

    private static void renderHud(GuiGraphicsExtractor guiGraphics)
    {
        PVPLabels.render(guiGraphics);
        PVPAttackDetector.render(guiGraphics);
    }

    public static void saveConfig()
    {
        AutoConfig.getConfigHolder(ModConfig.class).setConfig(CONFIG);
        AutoConfig.getConfigHolder(ModConfig.class).save();
    }
}
