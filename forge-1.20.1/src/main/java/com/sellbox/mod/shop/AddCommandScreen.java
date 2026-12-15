package com.sellbox.mod.shop;

import com.sellbox.mod.gui.GuiDraw;
import com.sellbox.mod.gui.GuiTheme;
import com.sellbox.mod.network.ModNetwork;
import com.sellbox.mod.util.FontUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class AddCommandScreen extends Screen {
    /** 主题对象身份恒定，切换主题就地刷新 */
    private final GuiTheme T = GuiTheme.get();
    private float sf;
    private int panelLeft, panelTop, panelW, panelH;
    private int cx;
    private int fieldW, boxH, btnH, btnW;
    private int commandBoxY, commandLabelY;
    private int priceBoxY, priceLabelY;
    private int opBtnY;
    private int iconBoxY, iconLabelY;
    private int nameBoxY, nameLabelY;
    private int saveBtnX, backBtnX, btnRowY;

    private final ShopScreen parentScreen;
    private final String categoryName;
    private final int editIndex;
    private final ShopEntry editEntry;

    private EditBox commandBox;
    private EditBox priceBox;
    private EditBox iconBox;
    private EditBox nameBox;
    private boolean requireOp = false;

    private String pendingFormCommand;
    private String pendingFormPrice;
    private String pendingFormName;
    private String pendingFormIcon;
    private boolean pendingFormRequireOp;
    private boolean hasPendingForm;

    public AddCommandScreen(ShopScreen parent, String categoryName) {
        this(parent, categoryName, -1, null);
    }

    public AddCommandScreen(ShopScreen parent, String categoryName, int editIndex, ShopEntry editEntry) {
        super(Component.literal(editIndex >= 0 ? "编辑指令" : "添加指令"));
        this.parentScreen = parent;
        this.categoryName = categoryName;
        this.editIndex = editIndex;
        this.editEntry = editEntry;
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

        int maxW = Math.min(width - 20, (int) Math.round(320 * sf));
        panelW = Math.max(260, maxW);
        panelLeft = (width - panelW) / 2;
        cx = panelLeft + panelW / 2;

        int pad = (int) Math.round(15 * sf);
        fieldW = panelW - pad * 2;

        int titleAreaH = (int) Math.round(24 * sf);
        int rowGap = (int) Math.round(6 * sf);
        int fieldH = boxH + (int) Math.round(14 * sf);
        int opRowH = (int) Math.round(4 * sf) + btnH;
        int bottomRowH = btnH + (int) Math.round(10 * sf);

        int totalContentH = titleAreaH + fieldH * 3 + rowGap + opRowH + bottomRowH;

        int maxPanelH = height - 15;
        panelH = Math.min((int) Math.round(totalContentH) + 8, maxPanelH);
        panelH = Math.max(panelH, (int) Math.round(200 * sf));
        panelH += 10;

        panelTop = Math.max(10, (height - panelH) / 2 - 15);
        if (panelTop + panelH > height - 5) {
            panelTop = height - 5 - panelH;
            panelTop = Math.max(10, panelTop);
        }

        int curY = panelTop + (int) Math.round(8 * sf);
        curY += (int) Math.round(16 * sf);

        commandLabelY = curY;
        curY += (int) Math.round(12 * sf);
        commandBoxY = curY;
        curY += boxH + (int) Math.round(8 * sf);

        priceLabelY = curY;
        curY += (int) Math.round(12 * sf);
        priceBoxY = curY;
        curY += boxH + (int) Math.round(8 * sf);

        opBtnY = curY;
        curY += btnH + (int) Math.round(8 * sf);

        nameLabelY = curY;
        curY += (int) Math.round(12 * sf);
        nameBoxY = curY;
        curY += boxH + (int) Math.round(8 * sf);

        iconLabelY = curY;
        curY += (int) Math.round(12 * sf);
        iconBoxY = curY;
        curY += boxH + (int) Math.round(10 * sf);

        btnRowY = curY;

        int lx = panelLeft + pad;
        commandBox = new EditBox(font, GuiDraw.innerTextX(lx), GuiDraw.innerTextY(commandBoxY, boxH), GuiDraw.innerWidth(fieldW), boxH - 2, Component.literal(""));
        commandBox.setBordered(false);
        commandBox.setMaxLength(256);
        if (editEntry != null) commandBox.setValue(editEntry.extraData());
        addRenderableWidget(commandBox);

        int priceW = (int) Math.round(80 * sf);
        priceBox = new EditBox(font, GuiDraw.innerTextX(lx), GuiDraw.innerTextY(priceBoxY, boxH), GuiDraw.innerWidth(priceW), boxH - 2, Component.literal(""));
        priceBox.setBordered(false);
        priceBox.setFilter(s -> s.matches("\\d*(\\.\\d*)?"));
        if (editEntry != null) priceBox.setValue(String.valueOf(editEntry.price()));
        addRenderableWidget(priceBox);

        requireOp = editEntry != null && editEntry.requireOp();
        addRenderableWidget(new ShopButton(lx, opBtnY, (int) Math.round(120 * sf), btnH,
                Component.literal("OP权限: " + (requireOp ? "是" : "否")),
                btn -> {
                    requireOp = !requireOp;
                    btn.setMessage(Component.literal("OP权限: " + (requireOp ? "是" : "否")));
                }));

        int pickerBtnX = lx + (int) Math.round(120 * sf) + (int) Math.round(4 * sf);
        int pickerBtnW = (int) Math.round(100 * sf);
        addRenderableWidget(new ShopButton(pickerBtnX, opBtnY, pickerBtnW, btnH,
                Component.literal("选择物品作为贴图"),
                btn -> { if (minecraft == null) minecraft = Minecraft.getInstance(); minecraft.setScreen(new PlayerInventoryPickerScreen(this,
                        stack -> {
                            pendingFormCommand = commandBox.getValue();
                            pendingFormPrice = priceBox.getValue();
                            pendingFormName = nameBox.getValue();
                            pendingFormRequireOp = requireOp;
                            pendingFormIcon = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                            hasPendingForm = true;
                        }));}));

        nameBox = new EditBox(font, GuiDraw.innerTextX(lx), GuiDraw.innerTextY(nameBoxY, boxH), GuiDraw.innerWidth(fieldW), boxH - 2, Component.literal(""));
        nameBox.setBordered(false);
        nameBox.setMaxLength(64);
        if (editEntry != null) nameBox.setValue(editEntry.customName());
        addRenderableWidget(nameBox);

        iconBox = new EditBox(font, GuiDraw.innerTextX(lx), GuiDraw.innerTextY(iconBoxY, boxH), GuiDraw.innerWidth(fieldW), boxH - 2, Component.literal(""));
        iconBox.setBordered(false);
        if (editEntry != null) {
            iconBox.setValue(editEntry.itemId().toString());
        } else {
            iconBox.setValue("minecraft:command_block");
        }
        addRenderableWidget(iconBox);

        saveBtnX = cx - btnW - (int) Math.round(6 * sf);
        backBtnX = cx + (int) Math.round(6 * sf);
        addRenderableWidget(new ShopButton(saveBtnX, btnRowY, btnW, btnH, Component.literal("保存"), btn -> save()));
        addRenderableWidget(new ShopButton(backBtnX, btnRowY, btnW, btnH, Component.literal("返回"), btn -> { if (minecraft == null) minecraft = Minecraft.getInstance(); minecraft.setScreen(parentScreen); }));

        if (hasPendingForm) {
            commandBox.setValue(pendingFormCommand);
            priceBox.setValue(pendingFormPrice);
            iconBox.setValue(pendingFormIcon);
            nameBox.setValue(pendingFormName);
            requireOp = pendingFormRequireOp;
            for (var w : children()) {
                if (w instanceof ShopButton sb && sb.getMessage().getString().startsWith("OP权限")) {
                    sb.setMessage(Component.literal("OP权限: " + (requireOp ? "是" : "否")));
                }
            }
            hasPendingForm = false;
        }
    }

    private void save() {
        String cmd = commandBox.getValue().trim();
        if (cmd.isEmpty()) return;
        double price;
        try { price = Double.parseDouble(priceBox.getValue()); if (price < 0) price = 0;
            price = com.sellbox.mod.util.MoneyFormat.normalize(price); }
        catch (NumberFormatException e) { return; }
        ResourceLocation icon = ResourceLocation.tryParse(iconBox.getValue().trim());
        if (icon == null) icon = new ResourceLocation("minecraft:command_block");
        if (this.minecraft == null) this.minecraft = Minecraft.getInstance();
        String action = editIndex >= 0 ? "edit_command" : "add_command";
        int idx = editIndex >= 0 ? editIndex : 0;
        ModNetwork.CHANNEL.sendToServer(new ModNetwork.ShopEditPacket(
                action, categoryName, cmd, "", price, idx, requireOp, icon.toString(), 1, nameBox.getValue().trim(), "", 1));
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
        fillRoundedRect(g, panelLeft, panelTop, panelW, panelH, T.popupBg);
        g.fill(panelLeft + 2, panelTop, panelLeft + panelW - 2, panelTop + 1, T.accentStripe);

        super.render(g, mx, my, pt);

        FontUtil.drawAutoFitCentered(g, font, title.getString(), cx, panelTop + (int) Math.round(8 * sf), panelW - 10, T.textTitle);

        int lx = panelLeft + (int) Math.round(15 * sf);

        drawStyledBox(g, lx, commandBoxY, fieldW, boxH, commandBox.isFocused());
        FontUtil.drawAutoFitText(g, font, "指令 (不含/):", lx, commandLabelY, fieldW, T.textPrimary);

        int priceW = (int) Math.round(80 * sf);
        drawStyledBox(g, lx, priceBoxY, priceW, boxH, priceBox.isFocused());
        FontUtil.drawAutoFitText(g, font, "价格:", lx, priceLabelY, fieldW, T.textPrimary);

        drawStyledBox(g, lx, iconBoxY, fieldW, boxH, iconBox.isFocused());
        FontUtil.drawAutoFitText(g, font, "图标物品ID:", lx, iconLabelY, fieldW, T.textPrimary);

        drawStyledBox(g, lx, nameBoxY, fieldW, boxH, nameBox.isFocused());
        FontUtil.drawAutoFitText(g, font, "自定义名称:", lx, nameLabelY, fieldW, T.textPrimary);
        if (nameBox.getValue().isEmpty() && !nameBox.isFocused()) {
            FontUtil.drawAutoFitText(g, font, "可选，留空则默认显示指令", GuiDraw.innerTextX(lx), GuiDraw.innerTextY(nameBoxY, boxH), fieldW - (int) Math.round(12 * sf), T.textHint);
        }
    }

    private void drawStyledBox(GuiGraphics g, int x, int y, int w, int h, boolean focused) {
        GuiDraw.inputBox(g, x, y, w, h, focused);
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

    private void fillRoundedRect(GuiGraphics g, int x, int y, int w, int h, int color) {
        fillRoundedRectRaw(g, x, y, w, h, color);
        com.sellbox.mod.gui.UiSkin.drawForColor(g, x, y, w, h, color);
    }

    private void fillRoundedRectRaw(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
    }
}