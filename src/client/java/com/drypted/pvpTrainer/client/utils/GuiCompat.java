package com.drypted.pvpTrainer.client.utils;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/**
 * Small wrapper around GuiGraphicsExtractor rendering calls that changed names in 26.x.
 */
public final class GuiCompat
{
    private GuiCompat()
    {
    }

    public static void drawText(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color, boolean shadow)
    {
//? if >=26.1 {
        g.text(font, text, x, y, color, shadow);
//?} else {
        /*g.drawString(font, text, x, y, color, shadow);
*///?}
    }

    public static void renderItem(GuiGraphicsExtractor g, ItemStack stack, int x, int y)
    {
//? if >=26.1 {
        g.item(stack, x, y);
//?} else {
        /*g.renderItem(stack, x, y);
*///?}
    }
}
