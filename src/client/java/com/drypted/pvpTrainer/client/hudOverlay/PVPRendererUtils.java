package com.drypted.pvpTrainer.client.hudOverlay;

import com.drypted.pvpTrainer.client.utils.Color;
import com.drypted.pvpTrainer.client.utils.Colors;
import com.drypted.pvpTrainer.client.utils.GuiCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import static com.drypted.pvpTrainer.client.hudOverlay.SharedConstants.*;


public class PVPRendererUtils
{
    public static final int DEFAULT_PADDING = 5;
    private static final Font FONT = Minecraft.getInstance().font;

    public static void drawTextRelative(GuiGraphicsExtractor g, String text, int posXPercent, int posYPercent, Color bgColor, Color fgColor)
    {
        drawTextRelative(g, text, posXPercent, posYPercent, bgColor, fgColor, DEFAULT_PADDING, 1.0f);
    }

    public static void drawTextRelative(GuiGraphicsExtractor g, String text, int posXPercent, int posYPercent, Color bgColor, Color fgColor, int padding, float scale)
    {
        int screenW = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int screenH = Minecraft.getInstance().getWindow().getGuiScaledHeight();

        int textW = FONT.width(text);
        int textH = FONT.lineHeight;

        int boxW = (int) ((textW * scale) + padding * 2);
        int boxH = (int) ((textH * scale) + padding * 2);

        // convert relative to absolute
        float posX = (posXPercent * 0.01f) * (screenW - boxW);
        float posY = (posYPercent * 0.01f) * (screenH - boxH);

        drawTextAbsolute(g, text, (int) posX, (int) posY, bgColor, fgColor, padding, scale);
    }

    public static void drawTextAbsolute(GuiGraphicsExtractor g, String text, int posX, int posY, Color bgColor, Color fgColor, int padding, float scale)
    {
        // ignore alpha value
        fgColor.makeOpaque();

        if (text == null || text.isEmpty()) return;

        int textW = FONT.width(text);
        int textH = FONT.lineHeight;

        int boxW = (int) ((textW * scale) + padding * 2);
        int boxH = (int) ((textH * scale) + padding * 2);

        int boxX1 = (int) (posX);
        int boxY1 = (int) (posY);
        int boxX2 = (int) (posX + boxW);
        int boxY2 = (int) (posY + boxH);

        // Fill main rectangle body
        g.fill(boxX1 + 1, boxY1 + 1, boxX2 - 1, boxY2 - 1, bgColor.asInt());

        // Fill pixel “rounded” corners
        g.fill(boxX1, boxY1 + 1, boxX1 + 1, boxY2 - 1, bgColor.asInt()); // left strip
        g.fill(boxX2 - 1, boxY1 + 1, boxX2, boxY2 - 1, bgColor.asInt()); // right strip
        g.fill(boxX1 + 1, boxY1, boxX2 - 1, boxY1 + 1, bgColor.asInt()); // top strip
        g.fill(boxX1 + 1, boxY2 - 1, boxX2 - 1, boxY2, bgColor.asInt()); // bottom strip

        // Optionally cut 1 pixel at corners for “rounded” look
        g.fill(boxX1, boxY1, boxX1 + 1, boxY1 + 1, Colors.iCLEAR); // top-left
        g.fill(boxX2 - 1, boxY1, boxX2, boxY1 + 1, Colors.iCLEAR); // top-right
        g.fill(boxX1, boxY2 - 1, boxX1 + 1, boxY2, Colors.iCLEAR); // bottom-left
        g.fill(boxX2 - 1, boxY2 - 1, boxX2, boxY2, Colors.iCLEAR); // bottom-right

        // Draw scaled text
//? if >=1.21.6 {
        g.pose().pushMatrix();
        g.pose().scale(scale, scale, g.pose());

        int scaledX = (int) ((posX + padding) / scale);
        int scaledY = (int) ((posY + padding) / scale);

        GuiCompat.drawText(g, FONT, text, scaledX, scaledY, fgColor.asInt(), false);

        g.pose().popMatrix();
//?} else {
        /*g.pose().pushPose();
        g.pose().scale(scale, scale, 1.0f);

        int scaledX = (int) ((posX + padding) / scale);
        int scaledY = (int) ((posY + padding) / scale);

        GuiCompat.drawText(g, FONT, text, scaledX, scaledY, fgColor.asInt(), false);

        g.pose().popPose();
*///?}
    }

    public static void drawHollowRect(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int innerThickness, Color color)
    {
        // Top
        g.fill(x1, y1, x2, y1 + innerThickness, color.asInt());
        // Bottom
        g.fill(x1, y2 - innerThickness, x2, y2, color.asInt());
        // Left
        g.fill(x1, y1 + innerThickness, x1 + innerThickness, y2 - innerThickness, color.asInt());
        // Right
        g.fill(x2 - innerThickness, y1 + innerThickness, x2, y2 - innerThickness, color.asInt());
    }

    public static void drawHotbarOutlineRect(GuiGraphicsExtractor g, int slot, Color color)
    {
        int slotX1 = (GetScreenW() / 2) - (HOTBAR_WIDTH / 2) + (slot * HOTBAR_SLOT_WIDTH);
        int slotY1 = GetScreenH() - HOTBAR_HEIGHT;
        int slotX2 = slotX1 + HOTBAR_SLOT_WIDTH + 2;
        int slotY2 = slotY1 + HOTBAR_HEIGHT;

        drawHollowRect(g, slotX1, slotY1, slotX2, slotY2, 3, color);
    }
}
