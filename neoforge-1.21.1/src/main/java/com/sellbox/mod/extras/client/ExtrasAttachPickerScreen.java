package com.sellbox.mod.extras.client;

import com.sellbox.mod.gui.GuiDraw;
import com.sellbox.mod.gui.GuiTheme;
import com.sellbox.mod.shop.ShopButton;
import com.sellbox.mod.util.ItemIcons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.HashSet;
import java.util.Set;

/** 从玩家背包选择邮件附件，支持多选。 */
public class ExtrasAttachPickerScreen extends Screen {
    private static final int COLS = 9, ROWS = 4, SLOT = 20;
    private final ExtrasScreen parent;
    private final boolean admin;
    private final Set<Integer> selected = new HashSet<>();
    private final GuiTheme T = GuiTheme.get();

    public ExtrasAttachPickerScreen(ExtrasScreen parent, boolean admin) {
        super(Component.literal("选择邮件附件"));
        this.parent = parent;
        this.admin = admin;
        this.selected.addAll(admin ? parent.adminAttachSlots : parent.composeAttachSlots);
    }

    @Override
    protected void init() {
        int cx = width / 2, cy = height / 2;
        addRenderableWidget(new ShopButton(cx - 84, cy + 64, 80, 20, Component.literal("确认"),
                b -> finish()));
        addRenderableWidget(new ShopButton(cx + 4, cy + 64, 80, 20, Component.literal("取消"),
                b -> Minecraft.getInstance().setScreen(parent)));
    }

    private void finish() {
        Set<Integer> target = admin ? parent.adminAttachSlots : parent.composeAttachSlots;
        target.clear();
        target.addAll(selected);
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, T.screenBackground);
        int cx = width / 2, cy = height / 2;
        int left = cx - 100, top = cy - 92;
        GuiDraw.fillRounded(g, left, top, 200, 184, T.popupBg);
        g.drawString(font, "选择邮件附件（点击物品多选）", cx - font.width("选择邮件附件（点击物品多选）") / 2,
                top + 7, T.textTitle, GuiDraw.shadow());
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        int gridX = cx - COLS * SLOT / 2, gridY = top + 26;
        ItemStack hoveredStack = ItemStack.EMPTY;
        for (int i = 0; i < COLS * ROWS; i++) {
            int x = gridX + (i % COLS) * SLOT, y = gridY + (i / COLS) * SLOT;
            boolean sel = selected.contains(i);
            g.fill(x, y, x + SLOT - 1, y + SLOT - 1, sel ? 0x8040A0FF : T.cellBg);
            if (sel) g.renderOutline(x, y, SLOT - 1, SLOT - 1, 0xFF66CCFF);
            ItemStack st = p.getInventory().items.get(i);
            if (!st.isEmpty()) {
                ItemIcons.render(g, st, x + 2, y + 2);
                if (st.getCount() > 1) {
                    String count = String.valueOf(st.getCount());
                    g.pose().pushPose();
                    g.pose().translate((double) x + SLOT - 2, (double) y + SLOT - 2, 300.0D);
                    g.pose().scale(0.6F, 0.6F, 1.0F);
                    g.drawString(font, count, -font.width(count), -font.lineHeight,
                            0xFFFFFFFF, true);
                    g.pose().popPose();
                }
                if (mx >= x && mx < x + SLOT && my >= y && my < y + SLOT) hoveredStack = st;
            }
        }
        g.drawString(font, "已选: " + selected.size(), cx - font.width("已选: " + selected.size()) / 2,
                top + 116, T.textMuted, GuiDraw.shadow());
        super.render(g, mx, my, pt);
        if (!hoveredStack.isEmpty()) g.renderTooltip(font, hoveredStack, mx, my);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        if (button != 0) return false;
        int cx = width / 2, cy = height / 2;
        int gridX = cx - COLS * SLOT / 2, gridY = cy - 92 + 26;
        int col = (int) ((mx - gridX) / SLOT), row = (int) ((my - gridY) / SLOT);
        if (col < 0 || col >= COLS || row < 0 || row >= ROWS) return false;
        int idx = row * COLS + col;
        var p = Minecraft.getInstance().player;
        if (p == null || p.getInventory().items.get(idx).isEmpty()) return false;
        if (!selected.remove(idx)) selected.add(idx);
        return true;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        // 背景由本界面自己绘制，避免 super.render 再次覆盖模糊遮罩
    }
}
