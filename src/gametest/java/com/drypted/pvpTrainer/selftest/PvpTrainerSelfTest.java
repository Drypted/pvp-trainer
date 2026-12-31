package com.drypted.pvpTrainer.selftest;

import com.drypted.pvpTrainer.client.PvpTrainerClient;
import com.drypted.pvpTrainer.client.config.ModConfig;
import com.drypted.pvpTrainer.client.config.ModMenuIntegration;
import com.drypted.pvpTrainer.client.config.gui.ScrollBoxWidget;
import com.drypted.pvpTrainer.client.hudOverlay.PVPAttackDetector;
import com.drypted.pvpTrainer.client.hudOverlay.PVPLabels;
import com.drypted.pvpTrainer.client.utils.PVPAttackType;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import java.nio.file.Path;

/**
 * End-to-end client self-test run through Fabric's client gametest framework.
 */
public class PvpTrainerSelfTest implements FabricClientGameTest
{
    private static void check(boolean condition, String message)
    {
        if (!condition)
        {
            System.err.println("[PVP Trainer self-test] FAIL: " + message);
            throw new AssertionError(message);
        }
        System.out.println("[PVP Trainer self-test] OK: " + message);
    }

    private static Screen currentScreen(Minecraft client)
    {
//? if >=26.2 {
        return client.gui.screen();
//?} else {
        /*return client.screen;
*///?}
    }

    private static void screenshot(ClientGameTestContext context, String name)
    {
        Path path = context.takeScreenshot("pvp-trainer-selftest-" + name);
        System.out.println("[PVP Trainer self-test] screenshot: " + path.toAbsolutePath());
    }

    private static void clickGui(ClientGameTestContext context, TestInput input, double guiX, double guiY)
    {
        double scale = context.computeOnClient(client -> client.getWindow().getGuiScale());
        input.setCursorPos(guiX * scale, guiY * scale);
        context.waitTicks(2);
        input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
        context.waitTicks(2);
    }

    @Override
    public void runTest(ClientGameTestContext context)
    {
        System.out.println("[PVP Trainer self-test] starting");

        check(PvpTrainerClient.CONFIG != null, "config loaded on client init");
        check(PvpTrainerClient.CONFIG.enableHud, "HUD enabled by default");
        check(PvpTrainerClient.CONFIG.showInCreative, "HUD shown in creative by default");
        check(PvpTrainerClient.CONFIG.moveStateLabelConfig.enabled, "move state label enabled by default");
        check(PvpTrainerClient.CONFIG.pressedKeyLabelConfig.enabled, "pressed key label enabled by default");
        check(PvpTrainerClient.CONFIG.pitchAngleLabelConfig.enabled, "pitch label enabled by default");
        check(PvpTrainerClient.CONFIG.hotbar.showHotbarKeybinds, "hotbar keybinds enabled by default");
        StringBuilder hotbarKeys = new StringBuilder();
        for (int i = 0; i < 9; i++)
        {
            if (i > 0) hotbarKeys.append(',');
            hotbarKeys.append(PVPLabels.getHotbarKeybind(i));
        }
        System.out.println("[PVP Trainer self-test] hotbar keybinds: " + hotbarKeys);
        check(PVPLabels.getHotbarKeybind(0) != null && !PVPLabels.getHotbarKeybind(0).isEmpty(), "hotbar keybind labels are populated");

        try (TestSingleplayerContext singleplayer = context.worldBuilder().create())
        {
//? if >=26.1 {
            singleplayer.getConnection().waitForChunksRender();
//?} else {
            /*singleplayer.getClientWorld().waitForChunksRender();
*///?}
            context.waitTicks(30);
            TestInput input = context.getInput();

            check(context.computeOnClient(client -> client.player != null), "local player exists in the test world");
            context.runOnClient(client -> client.player.setXRot(0.0F));
            context.waitTicks(2);
            screenshot(context, "01-world");

            // 1. Pressed key label (the mod polls held keys every tick, so hold the key for a couple of ticks)
            input.holdKey(InputConstants.KEY_G);
            context.waitTicks(2);
            String lastKey = PVPLabels.getLastPressedKey();
            check(lastKey != null && !lastKey.isEmpty(), "pressed key label shows a key (got '" + lastKey + "')");
            screenshot(context, "02-key-pressed");
            input.releaseKey(InputConstants.KEY_G);
            context.waitTicks(2);

            // 2. Sprint / sneak movement state
            input.holdKey(options -> options.keyUp);
            input.holdKey(options -> options.keySprint);
            context.waitTicks(30);
            check("Sprinting".equals(PVPLabels.getMoveState()), "move state is 'Sprinting' while sprinting (got '" + PVPLabels.getMoveState() + "')");
            screenshot(context, "03-sprinting");
            input.releaseKey(options -> options.keySprint);
            input.releaseKey(options -> options.keyUp);
            context.waitTicks(10);

            input.holdKey(options -> options.keyShift);
            context.waitTicks(5);
            check("Sneaking".equals(PVPLabels.getMoveState()), "move state is 'Sneaking' while sneaking (got '" + PVPLabels.getMoveState() + "')");
            screenshot(context, "04-sneaking");
            input.releaseKey(options -> options.keyShift);
            context.waitTicks(5);
            check(!"Sneaking".equals(PVPLabels.getMoveState()) && !"Sprinting".equals(PVPLabels.getMoveState()),
                    "move state clears after releasing keys (got '" + PVPLabels.getMoveState() + "')");

            // 3. Pitch label (rendered; captured in screenshot)
            context.runOnClient(client -> client.player.setXRot(42.5F));
            context.waitTicks(3);
            screenshot(context, "05-pitch");
            context.runOnClient(client -> client.player.setXRot(0.0F));
            context.waitTicks(2);

            // 4. Attack detection through PlayerMixin
            context.waitTicks(30);
            context.runOnClient(client -> client.player.setXRot(0.0F));
            singleplayer.getServer().runCommand("execute as @a at @s run summon minecraft:zombie ^ ^ ^2");
            context.waitTicks(10);
            input.pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
            context.waitTicks(2);
            PVPAttackType attackType = PVPAttackDetector.getAttackType();
            check(attackType == PVPAttackType.NORMAL_ATTACK, "attack detector registers NORMAL_ATTACK after hitting a zombie (got " + attackType + ")");
            screenshot(context, "06-attack");
            context.waitTicks(30);

            // 5. Config screen opened through the Mod Menu integration
            context.setScreen(() -> new ModMenuIntegration().getModConfigScreenFactory().create(null));
            context.waitTicks(3);
            String screenName = context.computeOnClient(client -> currentScreen(client) == null ? "null" : currentScreen(client).getClass().getName());
            check("com.drypted.pvpTrainer.client.config.ModConfigScreen".equals(screenName), "Mod Menu opens the config screen (got " + screenName + ")");
            screenshot(context, "07-config-screen");

            // Click the first label button in the top-left corner (6,6 - 86,26)
            clickGui(context, input, 46, 16);
            context.waitTicks(2);
            boolean dropdownVisible = context.computeOnClient(client -> {
                if (currentScreen(client) == null) return false;
                return currentScreen(client).children().stream().anyMatch(child -> child instanceof ScrollBoxWidget box && box.isBoxVisible());
            });
            check(dropdownVisible, "clicking a label button opens its option dropdown");
            screenshot(context, "08-config-dropdown");

            // Click the first option row ("-") inside the dropdown, then Cancel
            clickGui(context, input, 136, 19);
            context.waitTicks(2);
            screenshot(context, "09-config-option-selected");

            int guiWidth = context.computeOnClient(client -> client.getWindow().getGuiScaledWidth());
            clickGui(context, input, guiWidth / 2.0, 60);
            context.waitTicks(2);
            check(context.computeOnClient(client -> currentScreen(client) == null), "Cancel closes the config screen");
            check(PvpTrainerClient.CONFIG.moveStateLabelConfig.enabled, "move state label config stays intact after Cancel");

            // Restore in-memory state because the screen mutates the shared config instance directly
            context.runOnClient(client -> {
                ModConfig config = PvpTrainerClient.CONFIG;
                config.moveStateLabelConfig.corner = ModConfig.LabelCorner.TOP_LEFT;
                config.moveStateLabelConfig.positionIndex = 0;
            });

            // Reopen via Mod Menu, then close with Done (save path)
            context.setScreen(() -> new ModMenuIntegration().getModConfigScreenFactory().create(null));
            context.waitTicks(3);
            clickGui(context, input, guiWidth / 2.0, 40);
            context.waitTicks(2);
            check(context.computeOnClient(client -> currentScreen(client) == null), "Done saves and closes the config screen");
            check(context.computeOnClient(client -> client.player != null), "player is still in the world after config changes");
            screenshot(context, "10-after-config");

            System.out.println("[PVP Trainer self-test] ALL CHECKS PASSED");
        }
    }
}
