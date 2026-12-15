package com.sellbox.mod.gui;

import com.sellbox.mod.shop.MarketRateConfig;
import com.sellbox.mod.shop.ShopButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** 收购价倍率/每周波动设置。 */
public class RateScreen extends Screen {
    private final Screen parent;
    private final GuiTheme T = GuiTheme.get();
    private int popupW;
    private int popupH;
    private EditBox rangeBox;
    private EditBox periodBox;
    private ShopButton hourButton;
    private final List<ShopButton> hourButtons = new ArrayList<>();
    private int left;
    private int top;

    public RateScreen(Screen parent) {
        super(Component.literal("市场倍率"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        popupW = Math.min(340, width - 40);
        popupH = 230;
        left = (width - popupW) / 2;
        top = (height - popupH) / 2;
        rangeBox = new EditBox(font, GuiDraw.innerTextX(left + 150), GuiDraw.innerTextY(top + 76, 16), GuiDraw.innerWidth(80), 16, Component.literal("范围"));
        rangeBox.setBordered(false);
        rangeBox.setValue(String.format("%.2f", MarketRateConfig.rangePercent()));
        addRenderableWidget(rangeBox);
        periodBox = new EditBox(font, GuiDraw.innerTextX(left + 150), GuiDraw.innerTextY(top + 100, 16), GuiDraw.innerWidth(80), 16, Component.literal("周期"));
        periodBox.setBordered(false);
        periodBox.setValue(String.valueOf(MarketRateConfig.periodDays()));
        addRenderableWidget(periodBox);
        hourButton = new ShopButton(left + 150, top + 122, 80, 16,
                Component.literal(String.format("%02d:00 ▼", MarketRateConfig.changeHour())),
                b -> toggleHours());
        addRenderableWidget(hourButton);
        for (int h = 0; h < 24; h++) {
            final int hour = h;
            int col = h % 6;
            int row = h / 6;
            ShopButton b = new ShopButton(left + 30 + col * 50, top + 142 + row * 14, 46, 12,
                    Component.literal(String.format("%02d:00", h)), btn -> {
                MarketRateConfig.setChangeHour(hour);
                hourButton.setMessage(Component.literal(String.format("%02d:00 ▼", hour)));
                for (ShopButton x : hourButtons) x.visible = false;
            });
            b.visible = false;
            hourButtons.add(b);
            addRenderableWidget(b);
        }
        addRenderableWidget(new ShopButton(left + popupW / 2 - 105, top + popupH - 30, 60, 20,
                Component.literal("保存"), b -> saveSettings()));
        addRenderableWidget(new ShopButton(left + popupW / 2 - 40, top + popupH - 30, 80, 20,
                Component.literal("立即波动"), b -> MarketRateConfig.forceRefresh()));
        addRenderableWidget(new ShopButton(left + popupW / 2 + 45, top + popupH - 30, 60, 20,
                Component.literal("返回"), b -> minecraft.setScreen(parent)));
    }

    private void toggleHours() {
        boolean show = hourButtons.isEmpty() || !hourButtons.get(0).visible;
        for (ShopButton b : hourButtons) b.visible = show;
    }

    private void saveSettings() {
        try {
            MarketRateConfig.setRangePercent(Double.parseDouble(rangeBox.getValue()));
        } catch (NumberFormatException ignored) {
        }
        try {
            MarketRateConfig.setPeriodDays(Integer.parseInt(periodBox.getValue()));
        } catch (NumberFormatException ignored) {
        }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        g.fill(left, top, left + popupW, top + popupH, T.popupBg);
        g.fill(left + 2, top, left + popupW - 2, top + 1, T.accentStripe);
        int x = left + 30;
        g.drawString(font, "市场收购价倍率", x, top + 18, T.textTitle, true);
        double change = MarketRateConfig.changePercent();
        g.drawString(font, "当前倍率: " + String.format("%.2f", MarketRateConfig.multiplier()),
                x, top + 42, T.textPrimary, true);
        g.drawString(font, "当前波动: " + String.format("%+.2f%%", change),
                x, top + 58, change >= 0 ? 0xFF55FF55 : 0xFFFF5555, true);

        int row1 = top + 76;
        drawBox(g, left + 150, row1, 80, 16, rangeBox.isFocused());
        g.drawString(font, "波动范围(%):", x, GuiDraw.innerTextY(row1, 16), T.textSecondary, true);
        int row2 = top + 100;
        drawBox(g, left + 150, row2, 80, 16, periodBox.isFocused());
        g.drawString(font, "周期(天):", x, GuiDraw.innerTextY(row2, 16), T.textSecondary, true);
        int row3 = top + 122;
        g.drawString(font, "变动时刻:", x, GuiDraw.innerTextY(row3, 16), T.textSecondary, true);
        super.render(g, mx, my, pt);
    }

    private void drawBox(GuiGraphics g, int x, int y, int w, int h, boolean focused) {
        GuiDraw.inputBox(g, x, y, w, h, focused);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, T.screenBackground);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
