package com.sellbox.mod.client;

import com.sellbox.mod.SellBoxMod;
import com.sellbox.mod.integration.SDMShopIntegration;
import com.sellbox.mod.integration.VSSIntegration;
import com.sellbox.mod.network.ModNetwork;
import com.sellbox.mod.shop.ShopMenu;
import com.sellbox.mod.shop.ShopScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 物品栏界面里的商店按钮。
 * <p>
 * 以 widget 形式挂到界面，渲染顺序与合成书按钮一致：
 * 先画按钮，再画物品格，最后画物品提示框，所以按钮不会盖住物品介绍。
 * 只在生存背包显示；创造背包不创建这个按钮。
 */
@Mod.EventBusSubscriber(modid = SellBoxMod.MODID, value = Dist.CLIENT)
public final class InventoryShopButton {
    private static final ResourceLocation SELLBOX_ICON =
            new ResourceLocation(SellBoxMod.MODID, "textures/item/sellbox1.png");

    private static final int ICON_SIZE = 16;

    // 生存背包：副手槽（InventoryMenu 偏移 77,62）上方 5px
    private static final int SURVIVAL_X = 77;
    private static final int SURVIVAL_Y = 62 - ICON_SIZE - 5;

    private static final Component TITLE = Component.literal("打开商店");

    private InventoryShopButton() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (!(screen instanceof InventoryScreen inventory) || inventory.getMenu() == null) return;
        event.addListener(new ShopIconButton(
                inventory.getGuiLeft() + SURVIVAL_X,
                inventory.getGuiTop() + SURVIVAL_Y));
    }

    private static void openShop() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        com.sellbox.mod.client.SoundUtil.openShop();
        if (mc.screen != null) mc.setScreen(null);

        if (!ModNetwork.clientConfigSynced) return;
        boolean externalEco = (SDMShopIntegration.isLoaded() && ModNetwork.clientSdmEnabled)
                || (VSSIntegration.isLoaded() && ModNetwork.clientVssEnabled);
        if (externalEco && !ModNetwork.clientShopOverride) {
            mc.player.displayClientMessage(Component.literal("外部经济模式下商店已禁用"), true);
            return;
        }
        mc.setScreen(new ShopScreen(
                new ShopMenu(0, mc.player.getInventory()),
                mc.player.getInventory(),
                Component.translatable("gui.shop.title")
        ));
        ModNetwork.CHANNEL.sendToServer(new ModNetwork.ShopOpenPacket(""));
    }

    /** 无背景的图标按钮，渲染顺序与配方书按钮相同 */
    private static final class ShopIconButton extends AbstractButton {
        private ShopIconButton(int x, int y) {
            super(x, y, ICON_SIZE, ICON_SIZE, TITLE);
            setTooltip(Tooltip.create(TITLE));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            if (isHoveredOrFocused()) {
                g.fill(getX() - 1, getY() - 1, getX() + ICON_SIZE + 1, getY() + ICON_SIZE + 1, 0x33FFFFFF);
            }
            g.blit(SELLBOX_ICON, getX(), getY(), 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
        }

        @Override
        public void onPress() {
            openShop();
        }

        @Override
        public void playDownSound(net.minecraft.client.sounds.SoundManager handler) {
            // 打开商店使用木桶音效，避免叠加默认按钮音
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narration) {
            defaultButtonNarrationText(narration);
        }
    }
}
