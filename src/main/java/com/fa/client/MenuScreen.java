package com.fa.client;

import java.io.IOException;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

public class MenuScreen extends GuiScreen {
    private static final String[] NAMES = {"FPS / Ping / CPS", "Keystrokes", "Armor", "Potions", "Toggle Sprint", "Green Crosshair"};
    private final Settings s;
    private final Hud hud;
    private boolean dragging;

    public MenuScreen(Settings s, Hud hud) {
        this.s = s;
        this.hud = hud;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        for (int i = 0; i < NAMES.length; i++) {
            buttonList.add(new GuiButton(i, width / 2 - 80, height / 2 - 70 + i * 22, 160, 20, label(i)));
        }
    }

    private boolean get(int i) {
        boolean[] values = {s.info, s.keys, s.armor, s.potions, s.sprint, s.crosshair};
        return values[i];
    }

    private String label(int i) {
        return NAMES[i] + ": " + (get(i) ? "\u00a7aON" : "\u00a7cOFF");
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b.id == 0) s.info = !s.info;
        if (b.id == 1) s.keys = !s.keys;
        if (b.id == 2) s.armor = !s.armor;
        if (b.id == 3) s.potions = !s.potions;
        if (b.id == 4) s.sprint = !s.sprint;
        if (b.id == 5) s.crosshair = !s.crosshair;
        b.displayString = label(b.id);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        dragging = button == 0 && mouseX >= s.x && mouseX <= s.x + 90 && mouseY >= s.y && mouseY <= s.y + 100;
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (dragging) {
            s.x = Math.max(0, mouseX - 20);
            s.y = Math.max(0, mouseY - 10);
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragging = false;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "\u00a7a\u00a7lFA Client", width / 2, height / 2 - 90, 0xFFFFFF);
        drawCenteredString(fontRendererObj, "Drag the HUD to move it", width / 2, height / 2 + 68, 0xAAAAAA);
        if (mc.thePlayer != null) hud.draw(0, 0);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void onGuiClosed() {
        s.save();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
