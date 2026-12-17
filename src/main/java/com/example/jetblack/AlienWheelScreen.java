package com.example.jetblack;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Male fioletowe kolo wyboru kosmity (klawisz V). */
public class AlienWheelScreen extends Screen {
    private static final int RADIUS = 68;
    // {forma, przesuniecie x, przesuniecie y}
    private static final int[][] SLOTS = {
            {Forms.KWARCOR, 0, -45}, {Forms.FURKOT, 39, -23}, {Forms.KAMILOUS, 39, 23},
            {Forms.CRIOSISIAN, 0, 45}, {Forms.GOO, -39, 23}, {Forms.HUMAN, -39, -23}};

    public AlienWheelScreen() {
        super(Component.literal("Astrolit"));
    }

    private int slotAt(double x, double y) {
        for (int[] s : SLOTS) {
            double dx = x - (width / 2 + s[1]);
            double dy = y - (height / 2 + s[2]);
            if (dx * dx + dy * dy <= 18 * 18) return s[0];
        }
        return -1;
    }

    private static void circle(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int y = -r; y <= r; y++) {
            int x = (int) Math.sqrt(r * r - y * y);
            g.fill(cx - x, cy + y, cx + x + 1, cy + y + 1, color);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int cx = width / 2;
        int cy = height / 2;
        circle(g, cx, cy, RADIUS + 2, 0xFFD9B8FF);
        circle(g, cx, cy, RADIUS, 0xE6501E82);
        int hovered = slotAt(mouseX, mouseY);
        for (int[] s : SLOTS) {
            int x = cx + s[1];
            int y = cy + s[2];
            circle(g, x, y, 18, s[0] == hovered ? 0xFFB57BF0 : 0xFF2E0F4D);
            g.blit(new ResourceLocation(JetBlackMod.MODID, "textures/gui/" + Forms.NAMES[s[0]] + ".png"),
                    x - 12, y - 12, 24, 24, 0, 0, 16, 16, 16, 16);
        }
        if (hovered >= 0) {
            g.drawCenteredString(font, Component.translatable("form.jetblack." + Forms.NAMES[hovered]),
                    cx, cy + RADIUS + 8, 0xFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int form = slotAt(mouseX, mouseY);
        if (button == 0 && form >= 0) {
            Network.CHANNEL.sendToServer(new Network.Action(Network.SELECT, form));
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (ClientEvents.WHEEL.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
