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

public class AddCategoryScreen extends Screen {
    /** 主题对象身份恒定，切换主题就地刷新 */
    private final GuiTheme T = GuiTheme.get();
    private float sf;
    private int panelLeft, panelTop, panelW, panelH;
    private int cx;
    private int nameBoxX, nameBoxY, nameBoxW, boxH;
    private int labelY;
    private int addBtnX, backBtnX, btnRowY, btnW, btnH;

    private final ShopScreen parentScreen;
    private EditBox nameBox;

    public AddCategoryScreen(ShopScreen parent) {
        super(Component.translatable("添加分类"));
        this.parentScreen = parent;
    }

    @Override
    protected void init() {
        super.init();
        if (this.minecraft == null) this.minecraft = Minecraft.getInstance();
        if (this.font == null) this.font = Minecraft.getInstance().font;
        sf = (float) ShopUI.getScale(height);
        boxH = (int) Math.round(16 * sf);
        btnH = (int) Math.round(18 * sf);
        btnW = (int) Math.round(60 * sf);

        int maxW = Math.min(width - 20, (int) Math.round(260 * sf));
        panelW = Math.max(200, maxW);
        panelLeft = (width - panelW) / 2;
        cx = panelLeft + panelW / 2;

        int pad = (int) Math.round(15 * sf);
        nameBoxW = panelW - pad * 2;

        int titleAreaH = (int) Math.round(24 * sf);
        int labelH = (int) Math.round(14 * sf);
        int bottomH = btnH + (int) Math.round(12 * sf);
        int totalContentH = titleAreaH + labelH + (int) Math.round(4 * sf) + boxH + (int) Math.round(12 * sf) + bottomH;

        int maxPanelH = height - 15;
        panelH = Math.min((int) Math.round(totalContentH), maxPanelH);
        panelH = Math.max(panelH, (int) Math.round(120 * sf));

        panelTop = Math.max(10, (height - panelH) / 2);
        if (panelTop + panelH > height - 5) {
            panelTop = height - 5 - panelH;
            panelTop = Math.max(10, panelTop);
        }

        int curY = panelTop + (int) Math.round(8 * sf);
        curY += (int) Math.round(16 * sf);

        labelY = curY;
        curY += (int) Math.round(12 * sf);
        nameBoxY = curY;
        curY += boxH + (int) Math.round(12 * sf);
        btnRowY = curY;

        int lx = panelLeft + pad;
        nameBox = new EditBox(font, GuiDraw.innerTextX(lx), GuiDraw.innerTextY(nameBoxY, boxH), GuiDraw.innerWidth(nameBoxW), boxH - 2, Component.literal(""));
        nameBox.setBordered(false);
        nameBox.setValue("");
        addRenderableWidget(nameBox);

        addBtnX = cx + (int) Math.round(6 * sf);
        backBtnX = cx - btnW - (int) Math.round(6 * sf);
        addRenderableWidget(new ShopButton(addBtnX, btnRowY, btnW, btnH, Component.literal("添加"),
                btn -> {
                    String name = nameBox.getValue().trim();
                    if (this.minecraft == null) this.minecraft = Minecraft.getInstance();
                    if (!name.isEmpty()) {
                        ModNetwork.CHANNEL.sendToServer(new ModNetwork.ShopEditPacket(
                                "add_category", "", name, "", 0, -1, false, "", 1, "", "", 1));
                    }
                    minecraft.setScreen(parentScreen);
                    parentScreen.refreshFromConfig();
                }));
        addRenderableWidget(new ShopButton(backBtnX, btnRowY, btnW, btnH,
                Component.translatable("gui.shop.cancel"),
                btn -> { if (minecraft == null) minecraft = Minecraft.getInstance(); minecraft.setScreen(parentScreen); }));
    }

    public void renderBackground(GuiGraphics g) {
        g.fill(0, 0, this.width, this.height, 0x00000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (this.minecraft == null) this.minecraft = Minecraft.getInstance();
        if (this.font == null) this.font = Minecraft.getInstance().font;
        fillRoundedRect(g, panelLeft, panelTop, panelW, panelH, T.popupBg);
        g.fill(panelLeft + 2, panelTop, panelLeft + panelW - 2, panelTop + 1, T.accentStripe);
        super.render(g, mx, my, pt);

        FontUtil.drawAutoFitCentered(g, font, title.getString(), cx, panelTop + (int) Math.round(8 * sf), panelW - 10, T.textTitle);

        int lx = panelLeft + (int) Math.round(15 * sf);
        FontUtil.drawAutoFitText(g, font, "名称:", lx, labelY, nameBoxW, T.textPrimary);

        GuiDraw.inputBox(g, lx, nameBoxY, nameBoxW, boxH, nameBox.isFocused());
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
            if (minecraft == null) minecraft = Minecraft.getInstance();
            minecraft.setScreen(parentScreen);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private void fillRoundedRect(GuiGraphics g, int x, int y, int w, int h, int color) {
        fillRoundedRectRaw(g, x, y, w, h, color);
        com.sellbox.mod.gui.UiSkin.drawForColor(g, x, y, w, h, color);
    }

    private void fillRoundedRectRaw(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
    }
}
