package com.fa.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import org.lwjgl.input.Mouse;

public class Hud {
    private static final int GREEN = 0xFF00FF00;
    private final Minecraft mc = Minecraft.getMinecraft();
    private final Settings s;

    public Hud(Settings s) {
        this.s = s;
    }

    public void drawCrosshair(int cx, int cy) {
        Gui.drawRect(cx - 3, cy, cx - 1, cy + 1, GREEN);
        Gui.drawRect(cx + 2, cy, cx + 4, cy + 1, GREEN);
        Gui.drawRect(cx, cy - 3, cx + 1, cy - 1, GREEN);
        Gui.drawRect(cx, cy + 2, cx + 1, cy + 4, GREEN);
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    public void draw(int leftCps, int rightCps) {
        int y = s.y;
        if (s.info) {
            int ping = 0;
            if (mc.getNetHandler() != null) {
                NetworkPlayerInfo p = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
                if (p != null) ping = p.getResponseTime();
            }
            text("FPS " + Minecraft.getDebugFPS() + "  Ping " + ping, s.x, y);
            text("CPS " + leftCps + " | " + rightCps, s.x, y + 10);
            y += 24;
        }
        if (s.keys) {
            key("W", mc.gameSettings.keyBindForward, s.x + 19, y, 17);
            key("A", mc.gameSettings.keyBindLeft, s.x, y + 19, 17);
            key("S", mc.gameSettings.keyBindBack, s.x + 19, y + 19, 17);
            key("D", mc.gameSettings.keyBindRight, s.x + 38, y + 19, 17);
            box("LMB", Mouse.isButtonDown(0), s.x, y + 38, 27);
            box("RMB", Mouse.isButtonDown(1), s.x + 28, y + 38, 27);
            key("SPACE", mc.gameSettings.keyBindJump, s.x, y + 57, 55);
            y += 80;
        }
        if (s.armor) y = drawArmor(y);
        if (s.potions) {
            for (PotionEffect effect : mc.thePlayer.getActivePotionEffects()) {
                String name = I18n.format(Potion.potionTypes[effect.getPotionID()].getName());
                text(name + " " + (effect.getAmplifier() + 1) + "  " + Potion.getDurationString(effect), s.x, y);
                y += 10;
            }
        }
    }

    private int drawArmor(int y) {
        for (int i = 3; i >= 0; i--) {
            ItemStack stack = mc.thePlayer.inventory.armorInventory[i];
            if (stack == null) continue;
            RenderHelper.enableGUIStandardItemLighting();
            mc.getRenderItem().renderItemAndEffectIntoGUI(stack, s.x, y);
            RenderHelper.disableStandardItemLighting();
            if (stack.isItemStackDamageable()) {
                text(String.valueOf(stack.getMaxDamage() - stack.getItemDamage()), s.x + 20, y + 4);
            }
            y += 17;
        }
        return y;
    }

    private void text(String value, int x, int y) {
        mc.fontRendererObj.drawStringWithShadow(value, x, y, 0xFFFFFF);
    }

    private void key(String label, KeyBinding bind, int x, int y, int width) {
        box(label, bind.isKeyDown(), x, y, width);
    }

    private void box(String label, boolean down, int x, int y, int width) {
        Gui.drawRect(x, y, x + width, y + 17, down ? 0xC000CC44 : 0x80000000);
        text(label, x + (width - mc.fontRendererObj.getStringWidth(label)) / 2, y + 5);
    }
}
