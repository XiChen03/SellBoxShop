package com.sellbox.mod.shop;

import com.sellbox.mod.gui.GuiDraw;
import com.sellbox.mod.gui.GuiTheme;
import com.sellbox.mod.network.ModNetwork;
import com.sellbox.mod.util.FontUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class AddXpScreen extends Screen {
    /** 主题对象身份恒定，切换主题就地刷新 */
    private final GuiTheme T = GuiTheme.get();
    private int popupW = 260;
    private int popupH = 200;

    private final ShopScreen parentScreen;
    private final String categoryName;
    private final int editIndex;
    private final ShopEntry editEntry;

    private EditBox xpBox;
    private EditBox priceBox;

    public AddXpScreen(ShopScreen parent, String categoryName) {
        this(parent, categoryName, -1, null);
    }

    public AddXpScreen(ShopScreen parent, String categoryName, int editIndex, ShopEntry editEntry) {
        super(Component.literal(editIndex >= 0 ? "编辑经验" : "添加经验"));
        this.parentScreen = parent;
        this.categoryName = categoryName;
        this.editIndex = editIndex;
        this.editEntry = editEntry;
    }

    @Override
    protected void init() {
        if (this.minecraft == null) this.minecraft = Minecraft.getInstance();
        if (this.font == null) this.font = Minecraft.getInstance().font;
        double scale = ShopUI.getScale(height);
        popupW = (int) Math.round(260 * scale);
        popupH = (int) Math.round(200 * scale);
        int cx = width / 2;
        int cy = height / 2;
        int left = cx - popupW / 2;
        int top = cy - popupH / 2;
        float sf = (float) scale;

        int boxW = (int) Math.round(80 * sf);
        int boxH = (int) Math.round(16 * sf);
        int btnW = (int) Math.round(60 * sf);
        int btnH = (int) Math.round(20 * sf);

        this.xpBox = new EditBox(font, cx - boxW / 2 + GuiDraw.textPadX(), GuiDraw.innerTextY(top + (int)(48 * sf), boxH), GuiDraw.innerWidth(boxW), boxH, Component.literal("1"));
        this.xpBox.setBordered(false);
        this.xpBox.setFilter(s -> s.matches("\\d*"));
        if (editEntry != null) {
            try { xpBox.setValue(String.valueOf(Integer.parseInt(editEntry.extraData()))); } catch (NumberFormatException e) {}
        }
        this.addRenderableWidget(this.xpBox);

        this.priceBox = new EditBox(font, cx - boxW / 2 + GuiDraw.textPadX(), GuiDraw.innerTextY(top + (int)(86 * sf), boxH), GuiDraw.innerWidth(boxW), boxH, Component.literal("1"));
        this.priceBox.setBordered(false);
        this.priceBox.setFilter(s -> s.matches("\\d*(\\.\\d*)?"));
        if (editEntry != null) priceBox.setValue(String.valueOf(editEntry.price()));
        this.addRenderableWidget(this.priceBox);

        int btnGap = (int) Math.round(20 * sf);
        int btnGroupW = 2 * btnW + btnGap;
        int btnStartX = cx - btnGroupW / 2;
        int btnY = top + (int)(130 * sf);
        addRenderableWidget(new ShopButton(btnStartX, btnY, btnW, btnH, Component.literal("保存"), btn -> save()));
        addRenderableWidget(new ShopButton(btnStartX + btnW + btnGap, btnY, btnW, btnH, Component.literal("返回"), btn -> { if (minecraft == null) minecraft = Minecraft.getInstance(); minecraft.setScreen(parentScreen); }));
    }

    private void save() {
        int xpAmount;
        try { xpAmount = Integer.parseInt(xpBox.getValue()); if (xpAmount < 1) xpAmount = 1; }
        catch (NumberFormatException e) { return; }
        double price;
        try { price = Double.parseDouble(priceBox.getValue()); if (price < 0) price = 0;
            price = com.sellbox.mod.util.MoneyFormat.normalize(price); }
        catch (NumberFormatException e) { return; }
        String action = editIndex >= 0 ? "edit_xp" : "add_xp";
        if (this.minecraft == null) this.minecraft = Minecraft.getInstance();
        ModNetwork.CHANNEL.sendToServer(new ModNetwork.ShopEditPacket(
                action, categoryName, String.valueOf(xpAmount), "", price, Math.max(0, editIndex), false, "", 1, "", "", 1));
        minecraft.setScreen(parentScreen);
        parentScreen.refreshFromConfig();
    }

    public void renderBackground(GuiGraphics g) {
        // 背景在 render 开头自绘，这里阻止原版再盖一层
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, this.width, this.height, T.scrim);
        if (this.minecraft == null) this.minecraft = Minecraft.getInstance();
        if (this.font == null) this.font = Minecraft.getInstance().font;
        int cx = width / 2;
        int cy = height / 2;
        int left = cx - popupW / 2;
        int top = cy - popupH / 2;

        fillRoundedRect(g, left, top, popupW, popupH, T.popupBg);
        g.fill(left + 2, top, left + popupW - 2, top + 1, T.accentStripe);
        float s = (float) ShopUI.getScale(height);
        FontUtil.drawAutoFitCentered(g, font, title.getString(), cx, top + (int)(8 * s), popupW - 10, T.textTitle);

        Component hint = Component.literal("此选项仅可设置购买经验");
        FontUtil.drawAutoFitCentered(g, font, hint.getString(), cx, top + (int)(22 * s), popupW - 10, T.textMuted);

        super.render(g, mx, my, pt);

        int boxW = (int) Math.round(80 * s);
        int boxH = (int) Math.round(16 * s);
        int boxX = cx - boxW / 2;
        drawBox(g, boxX, top + (int)(48 * s), boxW, boxH, xpBox.isFocused());
        drawBox(g, boxX, top + (int)(86 * s), boxW, boxH, priceBox.isFocused());

        FontUtil.drawAutoFitCentered(g, font, "每瓶经验值:", cx, top + (int)(36 * s), popupW - 20, T.textPrimary);
        FontUtil.drawAutoFitCentered(g, font, "价格:", cx, top + (int)(74 * s), popupW - 20, T.textPrimary);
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
    public boolean keyPressed(int kc, int sc, int mod) {
        if (kc == 256) {
            if (minecraft == null) minecraft = Minecraft.getInstance();
            minecraft.setScreen(parentScreen);
            return true;
        }
        return super.keyPressed(kc, sc, mod);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}