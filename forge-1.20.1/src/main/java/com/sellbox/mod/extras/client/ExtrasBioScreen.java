package com.sellbox.mod.extras.client;

import com.sellbox.mod.client.ChatImagePreview;
import com.sellbox.mod.client.ChatImageViewerScreen;
import com.sellbox.mod.gui.GuiDraw;
import com.sellbox.mod.gui.GuiTheme;
import com.sellbox.mod.playershop.PlayerShopScreen;
import com.sellbox.mod.shop.ShopButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 个人介绍页：整体等比例缩放，图文混排，支持多行编辑。 */
public class ExtrasBioScreen extends Screen {
    private static final Pattern URL = Pattern.compile("https?://\\S+");
    private static final int DESIGN_W = 600, DESIGN_H = 410;
    private static final int AREA_X = 20, AREA_Y = 40, AREA_W = 560, AREA_H = 340;
    private final ExtrasScreen parent;
    private final String owner;
    private String bioText;
    private final boolean editable;
    private final GuiTheme T = GuiTheme.get();
    private boolean editing;
    private ScaledMultiLineEditBox bioBox;
    private int scrollPx = 0;
    private int maxScroll = 0;
    private boolean draggingScroll = false;
    private final List<String> hitUrls = new ArrayList<>();
    private final List<int[]> hitRects = new ArrayList<>();
    private String lastClickUrl = "";
    private long lastClickAt = 0L;
    private static final class Token {
        final int x, y, w, h;
        final String text;
        final boolean image;
        Token(int x, int y, int w, int h, String text, boolean image) {
            this.x = x; this.y = y; this.w = w; this.h = h; this.text = text; this.image = image;
        }
    }
    private final List<Token> tokens = new ArrayList<>();
    private int selAnchor = -1, selEnd = -1;
    private boolean selectingText = false;
    private String draftGender = "";
    private long marketEmptyUntil = 0L;
    private boolean friendRequested = false;
    private String lastStateJson = "";

    public ExtrasBioScreen(ExtrasScreen parent, String owner, String bio, boolean editable) {
        super(Component.literal(editable ? "我的 BIO" : owner + " 的 BIO"));
        this.parent = parent;
        this.owner = owner;
        this.bioText = bio == null ? "" : bio;
        this.editable = editable;
        this.editing = false;
        this.draftGender = resolveGender();
    }

    private float uiScale() {
        float fit = Math.min((width - 8) / (float) DESIGN_W, (height - 8) / (float) DESIGN_H);
        return Math.max(0.55F, Math.min(1.0F, fit));
    }
    private int panelLeft() { return Math.round((width - DESIGN_W * uiScale()) / 2.0F); }
    private int panelTop() { return Math.round((height - DESIGN_H * uiScale()) / 2.0F); }
    private int designMouseX(double mx) { return (int) Math.floor((mx - panelLeft()) / uiScale()); }
    private int designMouseY(double my) { return (int) Math.floor((my - panelTop()) / uiScale()); }

    private String resolveOwnerUuid() {
        if (editable) {
            Minecraft mc = Minecraft.getInstance();
            return mc.player == null ? "" : mc.player.getUUID().toString();
        }
        for (var f : ExtrasClientState.friends) {
            if (f.name.equals(owner)) return f.uuid;
        }
        return ExtrasClientState.onlineUuids.getOrDefault(owner, "");
    }

    private String resolveGender() {
        if (editable) return editing ? draftGender : ExtrasClientState.myGender;
        for (var f : ExtrasClientState.friends) {
            if (f.name.equals(owner)) return f.gender == null ? "" : f.gender;
        }
        return ExtrasClientState.onlineGenders.getOrDefault(owner, "");
    }

    private boolean isFriendOwner() {
        for (var f : ExtrasClientState.friends) if (f.name.equals(owner)) return true;
        return false;
    }

    private void showMarketEmpty() {
        marketEmptyUntil = System.currentTimeMillis() + 3000L;
    }

    private int genderBaseX() {
        return 20 + font.width("编辑我的 BIO") + 13;
    }

    private void renderGenderOptions(GuiGraphics g) {
        int x = genderBaseX(), y = 16;
        ExtrasGender.drawRadio(g, "male", "male".equals(draftGender), x, y, 12);
        g.drawString(font, "男", x + 16, y + 2, "male".equals(draftGender) ? 0xFF2E86DE : T.textSecondary,
                GuiDraw.shadow());
        int x2 = x + 54;
        ExtrasGender.drawRadio(g, "female", "female".equals(draftGender), x2, y, 12);
        g.drawString(font, "女", x2 + 16, y + 2, "female".equals(draftGender) ? 0xFFFF699E : T.textSecondary,
                GuiDraw.shadow());
    }

    private void openOwnerMarket() {
        String uuid = resolveOwnerUuid();
        if (uuid.isEmpty()) { showMarketEmpty(); return; }
        int count = ExtrasClientState.marketCounts.getOrDefault(uuid, 0);
        if (count <= 0) { showMarketEmpty(); return; }
        try {
            Minecraft.getInstance().setScreen(new PlayerShopScreen(null, UUID.fromString(uuid)));
        } catch (Exception e) {
            showMarketEmpty();
        }
    }

    private String resolveBio() {
        for (var f : ExtrasClientState.friends) {
            if (f.name.equals(owner)) return f.bio == null ? "" : f.bio;
        }
        return ExtrasClientState.onlineBios.getOrDefault(owner, "");
    }

    private void removeFriend() {
        String uuid = resolveOwnerUuid();
        if (uuid.isEmpty()) return;
        ExtrasClientState.friends.removeIf(f -> f.uuid.equals(uuid));
        ExtrasActions.friendRemove(uuid);
        this.rebuildWidgets();
    }

    @Override
    protected void init() {
        selAnchor = -1;
        selEnd = -1;
        selectingText = false;
        if (editing && editable) {
            bioBox = new ScaledMultiLineEditBox(font, AREA_X, AREA_Y, AREA_W, AREA_H,
                    Component.literal("输入你的在线描述（可插入图片链接）"), Component.literal("BIO"));
            bioBox.setCharacterLimit(10000);
            bioBox.setValue(bioText);
            bioBox.resetScroll();
            addRenderableWidget(bioBox);
            addRenderableWidget(new ShopButton(542, 14, 24, 18, Component.literal("✓"), b -> save()));
        } else if (editable) {
            addRenderableWidget(new ShopButton(542, 14, 24, 18, Component.literal("✎"),
                    b -> { draftGender = resolveGender(); editing = true; this.rebuildWidgets(); }));
        } else {
            if (isFriendOwner()) {
                addRenderableWidget(new ShopButton(468, 14, 44, 18, Component.literal("删好友"),
                        b -> removeFriend()));
            } else if (friendRequested) {
                addRenderableWidget(new ShopButton(468, 14, 44, 18, Component.literal("已申请"),
                        b -> {}));
            } else {
                addRenderableWidget(new ShopButton(468, 14, 44, 18, Component.literal("加好友"),
                        b -> {
                            ExtrasActions.friendAdd(owner);
                            friendRequested = true;
                            this.rebuildWidgets();
                        }));
            }
            addRenderableWidget(new ShopButton(516, 14, 46, 18, Component.literal("市场"),
                    b -> openOwnerMarket()));
        }
        addRenderableWidget(new ShopButton(570, 14, 24, 18, Component.literal("✗"),
                b -> Minecraft.getInstance().setScreen(parent)));
    }

    private void save() {
        bioText = bioBox == null ? "" : bioBox.getValue();
        ExtrasClientState.myBio = bioText;
        ExtrasClientState.myGender = draftGender;
        ExtrasActions.bioSet(bioText, draftGender);
        editing = false;
        this.rebuildWidgets();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        String state = com.sellbox.mod.network.ModNetwork.clientExtrasState;
        if (state != null && !state.equals(lastStateJson)) {
            lastStateJson = state;
            ExtrasClientState.apply(state);
            if (!editing) {
                draftGender = resolveGender();
                this.rebuildWidgets();
            }
        }
        if (!editable) bioText = resolveBio();
        g.fill(0, 0, width, height, T.screenBackground);
        float s = uiScale();
        int pl = panelLeft(), ptop = panelTop();
        g.pose().pushPose();
        g.pose().translate(pl, ptop, 0);
        g.pose().scale(s, s, 1.0F);
        GuiDraw.fillRounded(g, 0, 0, DESIGN_W, DESIGN_H, T.popupBg);
        String title = editing ? "编辑我的 BIO" : (editable ? "我的 BIO" : owner + " 的 BIO");
        g.drawString(font, title, 20, 18, T.textTitle, GuiDraw.shadow());
        if (editing) {
            renderGenderOptions(g);
        } else {
            ExtrasGender.draw(g, resolveGender(), 20 + font.width(title) + 5, 16, 12);
        }
        if (!editing && System.currentTimeMillis() < marketEmptyUntil) {
            g.pose().pushPose();
            g.pose().translate(DESIGN_W / 2.0F, 16.5F, 0.0F);
            g.pose().scale(1.25F, 1.25F, 1.0F);
            g.drawCenteredString(font, "该玩家暂未上架商品", 0, 0, T.textHint);
            g.pose().popPose();
        }
        GuiDraw.fillRounded(g, 16, 36, DESIGN_W - 32, DESIGN_H - 64, T.cellBg);
        int frame = T.cellBorder != 0 ? T.cellBorder : T.separatorLine;
        if (frame != 0) GuiDraw.borderRounded(g, 16, 36, DESIGN_W - 32, DESIGN_H - 64, frame);
        g.pose().popPose();

        if (!editing) {
            int sx = pl + Math.round(AREA_X * s), sy = ptop + Math.round(AREA_Y * s);
            int sw = Math.round(AREA_W * s), sh = Math.round(AREA_H * s);
            g.enableScissor(sx, sy, sx + sw, sy + sh);
            g.pose().pushPose();
            g.pose().translate(pl, ptop, 0);
            g.pose().scale(s, s, 1.0F);
            renderRich(g);
            g.pose().popPose();
            g.disableScissor();
        }

        g.pose().pushPose();
        g.pose().translate(pl, ptop, 0);
        g.pose().scale(s, s, 1.0F);
        if (bioBox != null) bioBox.setUiTransform(pl, ptop, s);
        super.render(g, designMouseX(mx), designMouseY(my), pt);
        g.pose().popPose();

        if (!editing) {
            for (int[] r : hitRects) {
                int rx = pl + Math.round(r[0] * s), ry = ptop + Math.round(r[1] * s);
                int rw = Math.round(r[2] * s), rh = Math.round(r[3] * s);
                if (mx >= rx && mx < rx + rw && my >= ry && my < ry + rh) {
                    g.renderTooltip(font, Component.literal("双击全屏 / 右键复制链接"), mx, my);
                    break;
                }
            }
        }
    }

    private void renderRich(GuiGraphics g) {
        hitUrls.clear();
        hitRects.clear();
        tokens.clear();
        int x = AREA_X, y = AREA_Y - scrollPx;
        int lineH = font.lineHeight + 2;
        int imgMaxW = 180, imgMaxH = 100;
        int maxX = AREA_X + AREA_W - 16;
        String[] lines = bioText.split("\\r?\\n", -1);
        for (String line : lines) {
            int imageBottom = y;
            x = AREA_X;
            Matcher m = URL.matcher(line);
            int pos = 0;
            while (pos < line.length()) {
                boolean hasUrl = m.find(pos);
                int next = hasUrl ? m.start() : line.length();
                String text = line.substring(pos, next);
                for (int i = 0; i < text.length(); i++) {
                    String ch = String.valueOf(text.charAt(i));
                    int cw = font.width(ch);
                    if (x + cw > maxX) { x = AREA_X; y += lineH; }
                    g.drawString(font, ch, x, y, T.textSecondary, GuiDraw.shadow());
                    tokens.add(new Token(x, y, cw, lineH, ch, false));
                    x += cw;
                }
                if (!hasUrl) break;
                String url = m.group();
                var data = ChatImagePreview.ensureImage(url);
                if (data != null) {
                    float scale = Math.min(imgMaxW / (float) data.width(), imgMaxH / (float) data.height());
                    int w = Math.max(1, Math.round(data.width() * scale));
                    int h = Math.max(1, Math.round(data.height() * scale));
                    if (x + w > maxX && x > AREA_X) { x = AREA_X; y += lineH; }
                    int iy = y;
                    g.blit(data.texture(), x, iy, w, h, 0, 0, data.width(), data.height(),
                            data.width(), data.height());
                    hitUrls.add(url);
                    hitRects.add(new int[]{x, iy, w, h});
                    tokens.add(new Token(x, iy, w, h, url, true));
                    imageBottom = Math.max(imageBottom, iy + h);
                    x += w + 4;
                } else {
                    String waiting = "[图片加载中]";
                    if (x + font.width(waiting) > maxX) { x = AREA_X; y += lineH; }
                    g.drawString(font, waiting, x, y, T.textHint, true);
                    tokens.add(new Token(x, y, font.width(waiting), lineH, waiting, false));
                    x += font.width(waiting) + 2;
                }
                pos = m.end();
            }
            y = Math.max(y + lineH, imageBottom + 4);
            tokens.add(new Token(AREA_X, y - lineH, 0, lineH, "\n", false));
        }
        int selA = Math.min(selAnchor, selEnd), selB = Math.max(selAnchor, selEnd);
        if (selA >= 0) {
            for (int i = selA; i <= selB && i < tokens.size(); i++) {
                Token t = tokens.get(i);
                if (t.w > 0 && t.h > 0)
                    g.fill(t.x, t.y, t.x + t.w, t.y + t.h, 0x553E8CFF);
            }
        }
        int contentH = Math.max(AREA_H, y + scrollPx - AREA_Y);
        maxScroll = Math.max(0, contentH - AREA_H);
        scrollPx = Math.max(0, Math.min(scrollPx, maxScroll));
        if (maxScroll > 0) GuiDraw.scrollbar(g, AREA_X + AREA_W - 6, AREA_Y, AREA_H, scrollPx, maxScroll);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        double dmx = (mx - panelLeft()) / uiScale();
        double dmy = (my - panelTop()) / uiScale();
        if (editing && button == 0 && dmy >= 14 && dmy <= 32) {
            int x = genderBaseX();
            if (dmx >= x && dmx <= x + 44) {
                draftGender = "male";
                com.sellbox.mod.client.SoundUtil.buttonClick();
                return true;
            }
            if (dmx >= x + 54 && dmx <= x + 98) {
                draftGender = "female";
                com.sellbox.mod.client.SoundUtil.buttonClick();
                return true;
            }
        }
        if (super.mouseClicked(dmx, dmy, button)) return true;
        if (editing) return false;
        float s = uiScale();
        int dX = designMouseX(mx), dY = designMouseY(my);
        int sbX = AREA_X + AREA_W - 6, sbY = AREA_Y, sbH = AREA_H;
        if (button == 0 && maxScroll > 0 && dX >= sbX - 6 && dX < sbX + 8
                && dY >= sbY && dY < sbY + sbH) {
            scrollPx = Math.max(0, Math.min(maxScroll,
                    (int) ((dY - sbY) / (float) Math.max(1, sbH) * maxScroll)));
            draggingScroll = true;
            return true;
        }
        for (int i = 0; i < hitRects.size(); i++) {
            int[] r = hitRects.get(i);
            if (dX >= r[0] && dX < r[0] + r[2] && dY >= r[1] && dY < r[1] + r[3]) {
                String url = hitUrls.get(i);
                if (button == 1) {
                    Minecraft mc = Minecraft.getInstance();
                    mc.keyboardHandler.setClipboard(url);
                    if (mc.player != null) mc.player.displayClientMessage(Component.literal("已复制图片链接"), true);
                    return true;
                }
                if (button == 0) {
                    long now = System.currentTimeMillis();
                    if (url.equals(lastClickUrl) && now - lastClickAt <= 350L) {
                        Minecraft.getInstance().setScreen(new ChatImageViewerScreen(url, this));
                        return true;
                    }
                    lastClickUrl = url; lastClickAt = now;
                }
            }
        }
        if (button == 0) {
            int idx = tokenAt(dX, dY);
            if (idx >= 0) {
                selAnchor = idx;
                selEnd = idx;
                selectingText = true;
                return true;
            }
        }
        return false;
    }

    private int tokenAt(int mx, int my) {
        int best = -1;
        long bestDist = Long.MAX_VALUE;
        for (int i = 0; i < tokens.size(); i++) {
            Token t = tokens.get(i);
            if (t.w <= 0 || "\n".equals(t.text)) continue;
            if (mx >= t.x && mx < t.x + t.w && my >= t.y && my < t.y + t.h) return i;
            long dx = mx < t.x ? t.x - mx : (mx >= t.x + t.w ? mx - (t.x + t.w) : 0);
            long dy = my < t.y ? t.y - my : (my >= t.y + t.h ? my - (t.y + t.h) : 0);
            long d = dx * dx + dy * dy;
            if (d < bestDist) { bestDist = d; best = i; }
        }
        return best;
    }

    private void copySelection() {
        if (selAnchor < 0 || selEnd < 0) return;
        int a = Math.min(selAnchor, selEnd), b = Math.max(selAnchor, selEnd);
        StringBuilder sb = new StringBuilder();
        for (int i = a; i <= b && i < tokens.size(); i++) sb.append(tokens.get(i).text);
        if (sb.length() == 0) return;
        Minecraft mc = Minecraft.getInstance();
        mc.keyboardHandler.setClipboard(sb.toString());
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("已复制选中内容"), true);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!editing && Screen.hasControlDown()) {
            if (keyCode == GLFW.GLFW_KEY_C) {
                copySelection();
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_A) {
                if (!tokens.isEmpty()) {
                    selAnchor = 0;
                    selEnd = tokens.size() - 1;
                }
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (selectingText && button == 0) {
            int idx = tokenAt(designMouseX(mx), designMouseY(my));
            if (idx >= 0) selEnd = idx;
            return true;
        }
        if (draggingScroll && button == 0) {
            int dY = designMouseY(my);
            scrollPx = Math.max(0, Math.min(maxScroll,
                    (int) ((dY - AREA_Y) / (float) Math.max(1, AREA_H) * maxScroll)));
            return true;
        }
        return super.mouseDragged((mx - panelLeft()) / uiScale(), (my - panelTop()) / uiScale(),
                button, dx / uiScale(), dy / uiScale());
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        draggingScroll = false;
        selectingText = false;
        return super.mouseReleased((mx - panelLeft()) / uiScale(), (my - panelTop()) / uiScale(), button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (!editing) {
            scrollPx = Math.max(0, Math.min(maxScroll, scrollPx - (int) Math.signum(delta) * 24));
            return true;
        }
        int dX = designMouseX(mx), dY = designMouseY(my);
        if (bioBox != null && dX >= AREA_X && dX < AREA_X + AREA_W
                && dY >= AREA_Y && dY < AREA_Y + AREA_H) {
            bioBox.scrollBy(-Math.signum(delta) * 24.0D);
            return true;
        }
        return super.mouseScrolled(designMouseX(mx), designMouseY(my), delta);
    }

    public void renderBackground(GuiGraphics g) {}
    @Override
    public boolean isPauseScreen() { return false; }
}
