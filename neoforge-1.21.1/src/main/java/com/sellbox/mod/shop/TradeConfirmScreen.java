package com.sellbox.mod.shop;

import com.sellbox.mod.gui.GuiDraw;
import com.sellbox.mod.gui.GuiTheme;
import com.sellbox.mod.shop.network.TradePayload;
import com.sellbox.mod.util.FontUtil;
import com.sellbox.mod.util.ItemIcons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

public class TradeConfirmScreen extends Screen {
    /** 主题对象身份恒定，切换主题就地刷新 */
    private final GuiTheme T = GuiTheme.get();
    private int popupW = 280;
    private int popupH = 170;

    private final ShopScreen parentScreen;
    private final ShopEntry entry;
    private EditBox quantityBox;
    private int quantityCache = 1;
    private int iconX, iconY, iconSize;

    public TradeConfirmScreen(ShopScreen parent, ShopEntry entry) {
        super(Component.translatable("gui.shop.trade_confirm"));
        this.parentScreen = parent;
        this.entry = entry;
    }

    @Override
    protected void init() {
        double scale = ShopUI.getScale(height);
        int baseW = (int) Math.round(280 * scale);
        int baseH = (int) Math.round(170 * scale);
        int maxW = (int) (width * 0.8);
        int maxH = (int) ((height - 48) * 0.8);
        popupW = Math.min(baseW, maxW);
        popupH = Math.min(baseH, maxH);
        float sf = Math.min((float) scale, (float) Math.min((double) maxW / 280, (double) maxH / 170));
        int cx = width / 2;
        int cy = (height - 48) / 2;
        int left = cx - popupW / 2;
        int top = cy - popupH / 2;

        int boxW = (int) Math.round(64 * sf);
        int boxH = (int) Math.round(16 * sf);
        int btnWSmall = (int) Math.round(40 * sf);
        int btnWMed = (int) Math.round(50 * sf);
        int btnWBig = (int) Math.round(70 * sf);
        int btnH = (int) Math.round(20 * sf);
        int btnShortH = (int) Math.round(16 * sf);

        this.quantityBox = new EditBox(font, GuiDraw.innerTextX(left + (int)(78 * sf)), GuiDraw.innerTextY(top + (int)(52 * sf), boxH), GuiDraw.innerWidth(boxW), boxH, Component.translatable("gui.shop.quantity"));
        this.quantityBox.setBordered(false);
        this.quantityBox.setValue("1");
        this.quantityBox.setResponder(s -> {
            try {
                int v = Integer.parseInt(s);
                if (v > 0) quantityCache = v;
            } catch (NumberFormatException ignored) {}
        });
        this.addRenderableWidget(this.quantityBox);

        // 数量输入框左右的小减号/加号
        addRenderableWidget(new ShopButton(left + (int)(56 * sf), top + (int)(52 * sf),
                (int) Math.round(16 * sf), boxH, Component.literal("\u2212"), btn -> adjustQuantity(-1)));
        addRenderableWidget(new ShopButton(left + (int)(78 * sf) + boxW + (int)(4 * sf), top + (int)(52 * sf),
                (int) Math.round(16 * sf), boxH, Component.literal("+"), btn -> adjustQuantity(1)));

        // 数量按钮：与输入框间隔10px
        int qtyBtnY = top + (int)(52 * sf) + boxH + (int)(6 * sf);

        // 物品图标：在标题与数量按钮之间居中，跟随×999下移
        iconSize = (int) Math.round(32 * sf);
        int btnStartX = left + (int)(15 * sf);
        int fourthBtnX = btnStartX + (int)(3 * 43 * sf);
        iconX = left + popupW - iconSize - 12;
        int titleBottom = top + (int)(8 * sf) + font.lineHeight;
        iconY = top + (int)(28 * sf);

        addRenderableWidget(new ShopButton(btnStartX, qtyBtnY, btnWSmall, btnShortH, Component.literal("×1"),
                btn -> quantityBox.setValue("1")));
        addRenderableWidget(new ShopButton(btnStartX + (int)(43 * sf), qtyBtnY, btnWSmall, btnShortH, Component.literal("×10"),
                btn -> quantityBox.setValue("10")));
        addRenderableWidget(new ShopButton(btnStartX + (int)(86 * sf), qtyBtnY, btnWSmall, btnShortH, Component.literal("×64"),
                btn -> quantityBox.setValue("64")));
        addRenderableWidget(new ShopButton(fourthBtnX, qtyBtnY, btnWMed, btnShortH, Component.literal("×999"),
                btn -> quantityBox.setValue(String.valueOf(999))));

        // 确认/取消：在总价上方5px
        int totalY = top + popupH - (int)(22 * sf);
        int confirmY = totalY - btnH - (int)(5 * sf);
        addRenderableWidget(new ShopButton(left + (int)(150 * sf), confirmY, btnWBig, btnH,
                Component.translatable("gui.shop.confirm"), btn -> confirmTrade()));
        addRenderableWidget(new ShopButton(left + (int)(60 * sf), confirmY, btnWBig, btnH,
                Component.translatable("gui.shop.cancel"),
                btn -> this.minecraft.setScreen(parentScreen)));
    }

    private void adjustQuantity(int delta) {
        int current;
        try {
            current = Integer.parseInt(quantityBox.getValue());
        } catch (NumberFormatException e) {
            current = quantityCache;
        }
        int next = Math.max(1, Math.min(999999, current + delta));
        quantityBox.setValue(String.valueOf(next));
        quantityCache = next;
    }

    private void confirmTrade() {
        try {
            int quantity = Integer.parseInt(quantityBox.getValue());
            if (quantity <= 0) return;
            if ("barter".equals(entry.entryType()) && entry.barterItemId() != null) {
                // 以物易物：quantity=交易的"组数"，总价无意义，传 offerQty*quantity、goodsQty*quantity
                PacketDistributor.sendToServer(new TradePayload(
                        parentScreen.currentCategory, entry.itemId(), entry.tradeType(), quantity, 0, entry.nbt()));
            } else {
                PacketDistributor.sendToServer(new TradePayload(
                        parentScreen.currentCategory, entry.itemId(), entry.tradeType(), quantity,
                        com.sellbox.mod.util.MoneyFormat.fromCents(
                                com.sellbox.mod.util.MoneyFormat.toCents(entry.price()) * quantity), entry.nbt()));
            }
            this.minecraft.setScreen(parentScreen);
        } catch (NumberFormatException ignored) {}
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        int cx = width / 2;
        int cy = (height - 48) / 2;
        int left = cx - popupW / 2;
        int top = cy - popupH / 2;
        float maxSfW = (float) (width * 0.8) / 220;
        float maxSfH = (float) ((height - 48) * 0.75) / 200;
        float sf = Math.min((float) ShopUI.getScale(height), Math.min(maxSfW, maxSfH));

        fillRoundedRect(g, left, top, popupW, popupH, T.popupBg);
        g.fill(left + 2, top, left + popupW - 2, top + 1, T.accentStripe);
        super.render(g, mx, my, pt);

        boolean isBarter = "barter".equals(entry.entryType()) && entry.barterItemId() != null;
        String tradeType;
        String displayName = entry.getDisplayName().getString();
        int qty = entry.quantity();
        String titleStr;
        if (isBarter) {
            ItemStack offerStack = (minecraft.level != null)
                    ? entry.createBarterOfferStack(minecraft.level.registryAccess()) : entry.createBarterOfferStack();
            String offerName = offerStack.isEmpty() ? "?" : offerStack.getHoverName().getString();
            int offerQ = Math.max(1, entry.barterItemQty());
            int goodsQ = Math.max(1, qty);
            titleStr = "购买: " + displayName + " x" + (goodsQ * quantityCache);
        } else {
            tradeType = entry.tradeType() == ShopEntry.TradeType.BUY ? "购买" : "出售";
            titleStr = tradeType + " - " + displayName + (qty > 1 ? " x" + qty : "");
        }
        Component title = Component.literal(titleStr);
        FontUtil.drawAutoFitCentered(g, font, title.getString(), cx, top + (int)(8 * sf), popupW - 10, T.textTitle);

        if (!isBarter) {
            Component price = Component.literal("单价: ¥" + com.sellbox.mod.util.MoneyFormat.format(entry.price()));
            FontUtil.drawAutoFitText(g, font, price.getString(), left + (int)(15 * sf), top + (int)(30 * sf), popupW - (int)(20 * sf), T.textPrice);
        } else {
            int offerQ = Math.max(1, entry.barterItemQty());
            Component barterPrice = Component.literal("单价: " +
                    (minecraft.level != null
                            ? entry.createBarterOfferStack(minecraft.level.registryAccess()) : entry.createBarterOfferStack())
                            .getHoverName().getString() + " x" + offerQ);
            FontUtil.drawAutoFitText(g, font, barterPrice.getString(), left + (int)(15 * sf), top + (int)(30 * sf), popupW - (int)(20 * sf), T.textPrice);
        }

        // 物品图标：以物易物显示商品物，普通显示原物品
        var mc = Minecraft.getInstance();
        ItemStack itemStack = (mc.level != null) ? entry.createStack(mc.level.registryAccess()) : entry.createStack();
        // 图标外框：先铺底色再描边。现代主题 cellBorder=0，只画框会看不见，
        // 所以底色用 cellBg（现代主题的深色块），保证任何主题下都能看出"这是一个格子"。
        int pad = Math.max(2, T.cornerRadius / 2);
        if (T.cellBg != 0) {
            fillRoundedRect(g, iconX - pad, iconY - pad, iconSize + pad * 2, iconSize + pad * 2, T.cellBg);
        }
        GuiDraw.iconFrame(g, iconX, iconY, iconSize);
        ItemIcons.renderScaled(g, itemStack, iconX, iconY, iconSize);

        // 鼠标悬浮预览框：显示完整原版物品标签（含 NBT/附魔等），改名仅影响名字行、标签位置不变
        if (mx >= iconX && mx <= iconX + iconSize && my >= iconY && my <= iconY + iconSize) {
            ItemStack tooltipStack = itemStack.copy();
            if (!entry.customName().isEmpty()) {
                tooltipStack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                        Component.literal(entry.customName()));
            }
            if (!tooltipStack.isEmpty()) {
                g.renderTooltip(font, tooltipStack, mx, my);
            } else {
                g.renderTooltip(font, Component.literal(displayName), mx, my);
            }
        }

        int boxW = (int) Math.round(64 * sf);
        int boxH = (int) Math.round(16 * sf);
        drawBox(g, left + (int)(78 * sf), top + (int)(52 * sf), GuiDraw.innerWidth(boxW), boxH, quantityBox.isFocused());

        Component qtyLabel = Component.literal("数量:");
        FontUtil.drawAutoFitText(g, font, qtyLabel.getString(), left + (int)(15 * sf), top + (int)(54 * sf), (int)(40 * sf), T.textPrimary);

        // 底部总价：以物易物显示"组数"
        String totalStr;
        if (isBarter) {
            int offerQ = Math.max(1, entry.barterItemQty());
            ItemStack offerStack = (minecraft.level != null)
                    ? entry.createBarterOfferStack(minecraft.level.registryAccess()) : entry.createBarterOfferStack();
            String offerName = offerStack.isEmpty() ? "?" : offerStack.getHoverName().getString();
            totalStr = "总价: " + offerName + " x" + (offerQ * quantityCache);
        } else {
            double total = com.sellbox.mod.util.MoneyFormat.fromCents(
                    com.sellbox.mod.util.MoneyFormat.toCents(entry.price()) * quantityCache);
            totalStr = "总价: ¥" + com.sellbox.mod.util.MoneyFormat.format(total);
        }
        FontUtil.drawAutoFitCentered(g, font, totalStr, cx, top + popupH - (int)(22 * sf), popupW - 20, T.textTotal);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        boolean handled = super.mouseClicked(mx, my, button);
        if (!handled) {
            for (var w : children()) {
                if (w instanceof EditBox eb) eb.setFocused(false);
            }
        }
        return handled;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            this.minecraft.setScreen(parentScreen);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void drawBox(GuiGraphics g, int x, int y, int w, int h, boolean focused) {
        GuiDraw.inputBox(g, x, y, w, h, focused);
    }

    private void fillRoundedRect(GuiGraphics g, int x, int y, int w, int h, int color) {
        fillRoundedRectRaw(g, x, y, w, h, color);
        com.sellbox.mod.gui.UiSkin.drawForColor(g, x, y, w, h, color);
    }

    private void fillRoundedRectRaw(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
    }
}
