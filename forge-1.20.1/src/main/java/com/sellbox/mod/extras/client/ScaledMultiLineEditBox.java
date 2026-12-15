package com.sellbox.mod.extras.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.network.chat.Component;

/** 在父界面整体 pose 缩放下正确裁剪的 MultiLineEditBox。 */
public class ScaledMultiLineEditBox extends MultiLineEditBox {
    private float uiScale = 1.0F;
    private int offsetX = 0, offsetY = 0;

    public ScaledMultiLineEditBox(Font font, int x, int y, int w, int h,
                                  Component placeholder, Component narration) {
        super(font, x, y, w, h, placeholder, narration);
    }

    public void setUiTransform(int offsetX, int offsetY, float uiScale) {
        this.offsetX = offsetX;
        this.offsetY = offsetY;
        this.uiScale = uiScale;
    }

    public void resetScroll() {
        this.setScrollAmount(0.0D);
    }

    public void scrollBy(double delta) {
        this.setScrollAmount(this.scrollAmount() + delta);
    }

    public double maxScroll() {
        return this.getMaxScrollAmount();
    }

    @Override
    public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (!this.visible) return;
        int sx = offsetX + (int) Math.floor((this.getX() + 1) * uiScale);
        int sy = offsetY + (int) Math.floor((this.getY() + 1) * uiScale);
        int ex = offsetX + (int) Math.ceil((this.getX() + this.getWidth() - 1) * uiScale);
        int ey = offsetY + (int) Math.ceil((this.getY() + this.getHeight() - 1) * uiScale);
        g.enableScissor(sx, sy, ex, ey);
        g.pose().pushPose();
        g.pose().translate(0.0D, -this.scrollAmount(), 0.0D);
        this.renderContents(g, mouseX, mouseY, partialTick);
        g.pose().popPose();
        g.disableScissor();
        this.renderDecorations(g);
    }
}
