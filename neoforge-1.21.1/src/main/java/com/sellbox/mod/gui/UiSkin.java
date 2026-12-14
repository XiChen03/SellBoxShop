package com.sellbox.mod.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sellbox.mod.SellBoxMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 可选的图片皮肤系统。
 * <p>
 * 默认资源位于 {@code assets/sellbox/textures/gui/ui/}：
 * <ul>
 *   <li>{@code ui.json}：部件表、九宫格切片、尺寸</li>
 *   <li>各部件 PNG：面板、按钮、输入框、下拉、列表行、格子等</li>
 * </ul>
 * 玩家可以用资源包覆盖同名文件，或直接替换模组 jar 里的图片。
 * <p>
 * 默认 {@code ui.json} 的 {@code enabled} 为 false，因此不会影响现有主题；
 * 玩家把自己的图片放好后把 enabled 改成 true 即可。
 */
public final class UiSkin {
    private static final String BASE = "textures/gui/ui/";
    private static final ResourceLocation CONFIG_ID = id(BASE + "ui.json");

    private static boolean loaded;
    private static boolean enabled;
    private static final Map<String, Part> PARTS = new HashMap<>();

    private UiSkin() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SellBoxMod.MODID, path);
    }

    private static final class Part {
        final ResourceLocation texture;
        final int width;
        final int height;
        final int left, right, top, bottom;
        boolean textureRequested;

        Part(ResourceLocation texture, int width, int height, int left, int right, int top, int bottom) {
            this.texture = texture;
            this.width = Math.max(1, width);
            this.height = Math.max(1, height);
            this.left = Math.max(0, left);
            this.right = Math.max(0, right);
            this.top = Math.max(0, top);
            this.bottom = Math.max(0, bottom);
        }

        void ensureTexture() {
            if (textureRequested) return;
            textureRequested = true;
            try {
                Minecraft.getInstance().getTextureManager().getTexture(texture);
            } catch (Throwable t) {
                SellBoxMod.LOGGER.warn("无法加载 UI 皮肤纹理 {}", texture, t);
            }
        }
    }

    /** 资源重载 / /sellbox reload 后调用 */
    public static void reload() {
        loaded = true;
        enabled = false;
        PARTS.clear();
        try {
            Minecraft mc = Minecraft.getInstance();
            List<Resource> stack = mc.getResourceManager().getResourceStack(CONFIG_ID);
            if (stack.isEmpty()) return;
            Resource resource = stack.get(stack.size() - 1);
            JsonObject root;
            try (var in = resource.open()) {
                root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            }
            enabled = root.has("enabled") && root.get("enabled").getAsBoolean();
            if (!enabled || !root.has("parts") || !root.get("parts").isJsonObject()) return;
            JsonObject parts = root.getAsJsonObject("parts");
            for (Map.Entry<String, JsonElement> e : parts.entrySet()) {
                if (!e.getValue().isJsonObject()) continue;
                JsonObject o = e.getValue().getAsJsonObject();
                if (!o.has("texture")) continue;
                String file = o.get("texture").getAsString();
                ResourceLocation tex = file.contains(":")
                        ? ResourceLocation.tryParse(file)
                        : id(BASE + file);
                if (tex == null) continue;
                int w = o.has("width") ? o.get("width").getAsInt() : 16;
                int h = o.has("height") ? o.get("height").getAsInt() : 16;
                int l = 0, r = 0, t = 0, b = 0;
                if (o.has("slice") && o.getAsJsonArray("slice").size() >= 4) {
                    var s = o.getAsJsonArray("slice");
                    l = s.get(0).getAsInt();
                    r = s.get(1).getAsInt();
                    t = s.get(2).getAsInt();
                    b = s.get(3).getAsInt();
                }
                PARTS.put(e.getKey(), new Part(tex, w, h, l, r, t, b));
            }
        } catch (Throwable t) {
            SellBoxMod.LOGGER.warn("读取 UI 皮肤失败", t);
        }
    }

    private static void ensureLoaded() {
        if (!loaded) reload();
    }

    /** 按部件名画图；没有配置或未启用的部件不画 */
    public static boolean draw(GuiGraphics g, String part, int x, int y, int w, int h) {
        ensureLoaded();
        if (!enabled || w <= 0 || h <= 0) return false;
        Part p = PARTS.get(part);
        if (p == null) return false;
        p.ensureTexture();
        if (p.left <= 0 && p.right <= 0 && p.top <= 0 && p.bottom <= 0) {
            g.blit(p.texture, x, y, w, h, 0, 0, p.width, p.height, p.width, p.height);
            return true;
        }
        drawNineSlice(g, p, x, y, w, h);
        return true;
    }

    /** 按主题颜色自动选部件：面板、按钮、输入框、列表行、格子等 */
    public static void drawForColor(GuiGraphics g, int x, int y, int w, int h, int color) {
        if (color == 0) return;
        GuiTheme t = GuiTheme.get();
        String part = null;
        if (color == t.btnBgNormal) part = "button";
        else if (color == t.btnBgHovered) part = "button_hover";
        else if (color == t.catSelectedFill) part = "button_selected";
        else if (color == t.catHoveredFill) part = "button_hover";
        else if (color == t.popupBg || color == t.mainPanelBg || color == t.leftPanelBg) part = "panel";
        else if (color == t.inputBg || color == t.searchBg) part = "input";
        else if (color == t.listRowBg) part = "list_row";
        else if (color == t.listRowHover) part = "list_row_hover";
        else if (color == t.listRowSelected) part = "list_row_selected";
        else if (color == t.cellBg) part = "cell";
        else if (color == t.cellHoveredFill) part = "cell_hover";
        if (part != null) draw(g, part, x, y, w, h);
    }

    /** 按钮部件快捷入口，供自定义绘制的 Button 调用 */
    public static void drawButton(GuiGraphics g, int x, int y, int w, int h, boolean hovered) {
        draw(g, hovered ? "button_hover" : "button", x, y, w, h);
    }

    private static void drawNineSlice(GuiGraphics g, Part p, int x, int y, int w, int h) {
        int l = Math.min(p.left, w / 2);
        int r = Math.min(p.right, w - l);
        int t = Math.min(p.top, h / 2);
        int b = Math.min(p.bottom, h - t);
        int cw = w - l - r;
        int ch = h - t - b;
        int sw = p.width - p.left - p.right;
        int sh = p.height - p.top - p.bottom;

        // 四角
        blit(g, p, x, y, l, t, 0, 0, p.left, p.top);
        blit(g, p, x + w - r, y, r, t, p.width - p.right, 0, p.right, p.top);
        blit(g, p, x, y + h - b, l, b, 0, p.height - p.bottom, p.left, p.bottom);
        blit(g, p, x + w - r, y + h - b, r, b, p.width - p.right, p.height - p.bottom, p.right, p.bottom);

        // 四边 + 中心
        if (cw > 0) {
            blit(g, p, x + l, y, cw, t, p.left, 0, sw, p.top);
            blit(g, p, x + l, y + h - b, cw, b, p.left, p.height - p.bottom, sw, p.bottom);
        }
        if (ch > 0) {
            blit(g, p, x, y + t, l, ch, 0, p.top, p.left, sh);
            blit(g, p, x + w - r, y + t, r, ch, p.width - p.right, p.top, p.right, sh);
        }
        if (cw > 0 && ch > 0) {
            blit(g, p, x + l, y + t, cw, ch, p.left, p.top, sw, sh);
        }
    }

    private static void blit(GuiGraphics g, Part p, int x, int y, int w, int h,
                             int u, int v, int uw, int uh) {
        if (w <= 0 || h <= 0 || uw <= 0 || uh <= 0) return;
        g.blit(p.texture, x, y, w, h, u, v, uw, uh, p.width, p.height);
    }
}
