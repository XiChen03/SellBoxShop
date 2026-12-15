package com.sellbox.mod.extras.client;

import com.sellbox.mod.SellBoxMod;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.api.distmarker.Dist;

/** 垃圾箱界面两侧的上一页/下一页按钮。 */
@EventBusSubscriber(modid = SellBoxMod.MODID, value = Dist.CLIENT)
public final class SweeperDustbinButtons {
    private static double pendingMouseX = -1, pendingMouseY = -1;
    private static int restoreFrames = 0;

    private SweeperDustbinButtons() {
    }

    private static void captureMouse() {
        long win = Minecraft.getInstance().getWindow().getWindow();
        double[] x = new double[1], y = new double[1];
        GLFW.glfwGetCursorPos(win, x, y);
        pendingMouseX = x[0];
        pendingMouseY = y[0];
    }

    private static void restoreMouse() {
        if (pendingMouseX >= 0 && pendingMouseY >= 0) {
            GLFW.glfwSetCursorPos(Minecraft.getInstance().getWindow().getWindow(), pendingMouseX, pendingMouseY);
        }
    }

    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        restoreMouse();
        restoreFrames = 5;
    }

    @SubscribeEvent
    public static void onRenderPre(ScreenEvent.Render.Pre event) {
        if (restoreFrames > 0) {
            restoreMouse();
            restoreFrames--;
            if (restoreFrames == 0) {
                pendingMouseX = -1;
                pendingMouseY = -1;
            }
        }
    }

    @SubscribeEvent
    public static void onInitPre(ScreenEvent.Init.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?>)) return;
        restoreMouse();
    }

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        String title = screen.getTitle().getString();
        if (!title.startsWith("垃圾箱 ")) return;
        int idx;
        try {
            idx = Integer.parseInt(title.substring(4).trim());
        } catch (Throwable e) {
            return;
        }
        int count = ExtrasClientState.sweeperDustbins;
        // 标题里的编号从 1 开始，内部索引从 0 开始
        int display = idx;
        int left = screen.width / 2 - 88;
        int top = screen.height / 2 - 111;
        Button prev = Button.builder(Component.literal("<"), b -> {
            if (display > 1) {
                captureMouse();
                ExtrasActions.sweeperDustbin(display - 2);
            }
        }).bounds(left + 48, top + 5, 16, 11).build();
        prev.active = display > 1;
        Button next = Button.builder(Component.literal(">"), b -> {
            if (display < count) {
                captureMouse();
                ExtrasActions.sweeperDustbin(display);
            }
        }).bounds(left + 70, top + 5, 16, 11).build();
        next.active = display < count;
        event.addListener(prev);
        event.addListener(next);
    }
}
