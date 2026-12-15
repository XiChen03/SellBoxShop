package com.sellbox.mod.client;

import com.sellbox.mod.gui.GuiDraw;
import com.sellbox.mod.SellBoxMod;
import com.sellbox.mod.integration.CuriosIntegration;
import com.sellbox.mod.network.ModPayloads;
import com.sellbox.mod.util.MoneyFormat;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid = SellBoxMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class BalanceOverlay {
    private static final ResourceLocation COIN_ICON = ResourceLocation.fromNamespaceAndPath(SellBoxMod.MODID, "textures/gui/coin.png");
    private static boolean cachedHasMoney = false;
    private static long lastEquippedCheck = 0;
    private static long displayedBalance = -1;
    private static long targetBalance = -1;
    private static long animationStart = 0;
    private static final long ANIMATION_MS = 700L;

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(SellBoxMod.MODID, "balance"),
                BalanceOverlay::render);
    }

    private static void render(GuiGraphics gui, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        long now = System.currentTimeMillis();
        if (now - lastEquippedCheck > 500) {
            lastEquippedCheck = now;
            cachedHasMoney = CuriosIntegration.hasMoneyEquipped(mc.player);
        }
        if (!cachedHasMoney) return;
        if (mc.getDebugOverlay().showDebugScreen()) return;

        long balance = ModPayloads.clientBalanceCents >= 0
                ? ModPayloads.clientBalanceCents : (long) ModPayloads.clientBalance * 100L;
        if (balance < 0) return;

        long nowMs = System.currentTimeMillis();
        if (displayedBalance < 0) {
            displayedBalance = balance;
            targetBalance = balance;
        } else if (balance != targetBalance) {
            targetBalance = balance;
            if (animationStart == 0) animationStart = nowMs;
        }
        boolean animating = animationStart != 0;
        if (animating && nowMs - animationStart >= ANIMATION_MS) {
            displayedBalance = targetBalance;
            animationStart = 0;
            animating = false;
        }

        if (mc.screen instanceof InventoryScreen
                || mc.screen instanceof CreativeModeInventoryScreen
                || mc.screen instanceof com.sellbox.mod.extras.client.ExtrasScreen) {
            return;
        }

        int iconSize = 16;
        int padding = 4;
        String text = MoneyFormat.formatCents(displayedBalance);
        int x = padding;
        int y = padding;

        gui.blit(COIN_ICON, x, y, 0, 0, iconSize, iconSize, iconSize, iconSize);
        gui.drawString(mc.font, text, x + iconSize + padding, y + (iconSize - 8) / 2 + 1, 0xFFFFD700, GuiDraw.shadow());

        long balanceDelta = targetBalance - displayedBalance;
        if (animating && balanceDelta != 0) {
            float progress = Math.min(1.0F, (nowMs - animationStart) / (float) ANIMATION_MS);
            float scale = 1.25F - 0.45F * progress;
            String deltaText = (balanceDelta > 0 ? "+" : "-") + MoneyFormat.formatCents(Math.abs(balanceDelta));
            int color = balanceDelta > 0 ? 0xFF55FF55 : 0xFFFF5555;
            gui.pose().pushPose();
            gui.pose().translate(x + iconSize + padding, y + iconSize + 4, 0);
            gui.pose().scale(scale, scale, 1.0F);
            gui.drawString(mc.font, deltaText, 0, 0, color, GuiDraw.shadow());
            gui.pose().popPose();
        }
    }
}
