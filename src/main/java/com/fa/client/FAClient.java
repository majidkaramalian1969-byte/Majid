package com.fa.client;

import java.util.ArrayDeque;
import java.util.Deque;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

@Mod(modid = "faclient", name = "FA Client", version = "1.0.0", clientSideOnly = true)
public class FAClient {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final KeyBinding menuKey = new KeyBinding("FA Client Menu", Keyboard.KEY_RSHIFT, "FA Client");
    private final Deque<Long> left = new ArrayDeque<Long>();
    private final Deque<Long> right = new ArrayDeque<Long>();
    private boolean forcingSprint;
    private Settings settings;
    private Hud hud;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        settings = new Settings(e.getSuggestedConfigurationFile());
        hud = new Hud(settings);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ClientRegistry.registerKeyBinding(menuKey);
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (menuKey.isPressed()) mc.displayGuiScreen(new MenuScreen(settings, hud));
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (!e.buttonstate) return;
        if (e.button == 0) left.add(System.currentTimeMillis());
        if (e.button == 1) right.add(System.currentTimeMillis());
    }

    private static int cps(Deque<Long> clicks) {
        long limit = System.currentTimeMillis() - 1000L;
        while (!clicks.isEmpty() && clicks.peek() < limit) clicks.poll();
        return clicks.size();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START || mc.thePlayer == null) return;
        int key = mc.gameSettings.keyBindSprint.getKeyCode();
        if (settings.sprint && mc.currentScreen == null) {
            KeyBinding.setKeyBindState(key, true);
            forcingSprint = true;
        } else if (forcingSprint) {
            KeyBinding.setKeyBindState(key, false);
            forcingSprint = false;
        }
    }

    @SubscribeEvent
    public void onCrosshair(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS || !settings.crosshair) return;
        e.setCanceled(true);
        if (mc.gameSettings.thirdPersonView == 0) {
            hud.drawCrosshair(e.resolution.getScaledWidth() / 2, e.resolution.getScaledHeight() / 2);
        }
    }

    @SubscribeEvent
    public void onText(RenderGameOverlayEvent.Text e) {
        if (mc.thePlayer == null || mc.gameSettings.showDebugInfo || mc.currentScreen instanceof MenuScreen) return;
        hud.draw(cps(left), cps(right));
    }
}
