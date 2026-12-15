package com.sellbox.mod.client;

import com.sellbox.mod.SellBoxMod;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 聊天栏图片预览。
 * <p>
 * 聊天消息里出现 http/https 图片直链时，在聊天界面右侧显示缩略图。
 * 双击缩略图打开大图，大图右上角有关闭按钮。
 */
@EventBusSubscriber(modid = SellBoxMod.MODID, value = Dist.CLIENT)
public final class ChatImagePreview {
    private static final Pattern URL_PATTERN =
            Pattern.compile("https?://[^\\s<>\"']+", Pattern.CASE_INSENSITIVE);
    private static final Pattern IMAGE_URL =
            Pattern.compile(".*\\.(png|jpe?g|gif|bmp|tga)([?#].*)?$", Pattern.CASE_INSENSITIVE);
    private static final int MAX_BYTES = 30 * 1024 * 1024;
    private static final int MAX_ENTRIES = 12;
    private static final int MAX_W = 160;
    private static final int MAX_H = 120;
    private static final int MIN_W = 56;

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static final Map<String, Entry> BY_URL = new ConcurrentHashMap<>();
    private static final List<Hit> HITS = new ArrayList<>();
    private static boolean enabled = true;
    private static boolean configLoaded;
    private static String activeUrl = "";
    private static String lastClickUrl = "";
    private static long lastClickAt;

    private ChatImagePreview() {
    }

    private static final class Entry {
        final String url;
        final String sender;
        final String time;
        final long createdAt = System.currentTimeMillis();
        ResourceLocation texture;
        int imageW;
        int imageH;
        boolean loading;
        boolean failed;

        Entry(String url, String sender, String time) {
            this.url = url;
            this.sender = sender;
            this.time = time;
        }
    }

    private record Hit(String url, int x, int y, int w, int h) {
    }

    @SubscribeEvent
    public static void onChat(ClientChatReceivedEvent event) {
        loadConfig();
        if (!enabled) return;
        Component message = event.getMessage();
        String text = message.getString();
        Matcher m = URL_PATTERN.matcher(text);
        String time = new java.text.SimpleDateFormat("HH:mm").format(new java.util.Date());
        String sender = "";
        boolean found = false;
        while (m.find()) {
            String url = m.group().replaceAll("[),.;!?]+$", "");
            if (!IMAGE_URL.matcher(url).matches()) continue;
            found = true;
            if (sender.isEmpty() && m.start() > 0) {
                sender = text.substring(0, m.start())
                        .replaceAll("[(){}<>:/\s]+", " ").trim();
            }
            add(url, sender, time);
            activeUrl = url;
        }
        if (!found) return;
        String firstUrl = "";
        Matcher mm = URL_PATTERN.matcher(text);
        while (mm.find()) {
            String u = mm.group().replaceAll("[),.;!?]+$", "");
            if (IMAGE_URL.matcher(u).matches()) { firstUrl = u; break; }
        }
        Component preview = Component.empty();
        if (!firstUrl.isEmpty()) {
            preview = Component.literal(" [预览]")
                    .withStyle(Style.EMPTY.withColor(0x55CCFF)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND,
                                    "/sellboximg " + firstUrl)));
        }
        event.setMessage(message.copy()
                .append(Component.literal(" [" + time + "]").withStyle(net.minecraft.ChatFormatting.GRAY))
                .append(preview));
    }

    private static Path configPath() {
        return net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("SellBox").resolve("chat_image.json");
    }

    private static void loadConfig() {
        if (configLoaded) return;
        configLoaded = true;
        try {
            Path p = configPath();
            if (!Files.exists(p)) return;
            var o = com.google.gson.JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            if (o.has("enabled")) enabled = o.get("enabled").getAsBoolean();
        } catch (Throwable ignored) {
        }
    }

    private static void saveConfig() {
        try {
            Path p = configPath();
            Files.createDirectories(p.getParent());
            var o = new com.google.gson.JsonObject();
            o.addProperty("enabled", enabled);
            Files.writeString(p, o.toString());
        } catch (Throwable ignored) {
        }
    }

    public static boolean isEnabled() {
        loadConfig();
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        saveConfig();
        if (!value) clear();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        clear();
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(
                net.minecraft.commands.Commands.literal("sellbox").then(net.minecraft.commands.Commands.literal("img")
                        .then(net.minecraft.commands.Commands.literal("on").executes(ctx -> {
                            setEnabled(true);
                            ctx.getSource().sendSuccess(() -> Component.literal("聊天图片预览已开启"), false);
                            return 1;
                        }))
                        .then(net.minecraft.commands.Commands.literal("off").executes(ctx -> {
                            setEnabled(false);
                            ctx.getSource().sendSuccess(() -> Component.literal("聊天图片预览已关闭"), false);
                            return 1;
                        }))
                        .then(net.minecraft.commands.Commands.literal("toggle").executes(ctx -> {
                            setEnabled(!enabled);
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "聊天图片预览已" + (enabled ? "开启" : "关闭")), false);
                            return 1;
                        }))
                        .then(net.minecraft.commands.Commands.argument(
                                        "url", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    select(com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "url"));
                                    return 1;
                                }))));
    }

    public static void select(String url) {
        loadConfig();
        if (!enabled || url == null || url.isEmpty()) return;
        add(url, "", new java.text.SimpleDateFormat("HH:mm").format(new java.util.Date()));
        activeUrl = url;
        Minecraft mc = Minecraft.getInstance();
        mc.execute(() -> {
            if (!(mc.screen instanceof ChatScreen)) mc.setScreen(new ChatScreen(""));
        });
    }

    private static void add(String url, String sender, String time) {
        Entry existing = BY_URL.get(url);
        if (existing != null) {
            ENTRIES.remove(existing);
            ENTRIES.add(0, existing);
            if (existing.texture == null && !existing.loading) {
                existing.failed = false;
                load(existing);
            }
            return;
        }
        Entry entry = new Entry(url, sender, time);
        BY_URL.put(url, entry);
        ENTRIES.add(0, entry);
        while (ENTRIES.size() > MAX_ENTRIES) {
            Entry removed = ENTRIES.remove(ENTRIES.size() - 1);
            BY_URL.remove(removed.url);
        }
        load(entry);
    }

    private static void load(Entry entry) {
        entry.loading = true;
        Thread thread = new Thread(() -> {
            try {
                HttpURLConnection connection = (HttpURLConnection) new URL(entry.url).openConnection();
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(12000);
                connection.setInstanceFollowRedirects(true);
                connection.setRequestProperty("User-Agent", "SellBoxShop/1.6.0");
                int code = connection.getResponseCode();
                if (code < 200 || code >= 300) throw new IllegalStateException("HTTP " + code);
                String type = connection.getContentType();
                if (type != null && !type.toLowerCase().startsWith("image/")) {
                    throw new IllegalStateException("not an image: " + type);
                }
                byte[] bytes;
                try (InputStream in = connection.getInputStream()) {
                    bytes = in.readNBytes(MAX_BYTES + 1);
                }
                if (bytes.length > MAX_BYTES) throw new IllegalStateException("image too large");
                com.mojang.blaze3d.platform.NativeImage nativeImage = decodeImage(bytes);
                int iw = nativeImage.getWidth();
                int ih = nativeImage.getHeight();
                Minecraft.getInstance().execute(() -> {
                    try {
                        var image = new net.minecraft.client.renderer.texture.DynamicTexture(nativeImage);
                        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
                                SellBoxMod.MODID, "chatimg/" + Integer.toHexString(entry.url.hashCode()));
                        image.setFilter(false, false);
                        Minecraft.getInstance().getTextureManager().register(id, image);
                        entry.texture = id;
                        entry.imageW = iw;
                        entry.imageH = ih;
                        entry.loading = false;
                    } catch (Throwable t) {
                        entry.failed = true;
                        entry.loading = false;
                    }
                });
            } catch (Throwable t) {
                Minecraft.getInstance().execute(() -> {
                    entry.failed = true;
                    entry.loading = false;
                });
            }
        }, "SellBox-ChatImage");
        thread.setDaemon(true);
        thread.start();
    }



    @SubscribeEvent
    public static void onScreenRender(ScreenEvent.Render.Post event) {
        loadConfig();
        if (!enabled) { HITS.clear(); return; }
        if (!(event.getScreen() instanceof ChatScreen screen)) return;
        cleanupExpired();
        HITS.clear();
        Entry entry;
        if (!activeUrl.isEmpty()) {
            entry = BY_URL.get(activeUrl);
            if (entry == null) return;
        } else {
            entry = null;
            for (Entry e : ENTRIES) {
                if (e.texture != null) { entry = e; break; }
            }
            if (entry == null) return;
        }
        if (entry.texture == null) {
            var f = Minecraft.getInstance().font;
            String name0 = entry.sender == null || entry.sender.isEmpty() ? "图片" : entry.sender;
            int bw = Math.max(120, Math.max(f.width(name0), f.width(entry.time)) + 8);
            int bh = 38;
            int bx = screen.width - bw - 8;
            int by = screen.height - 30 - bh;
            var gg = event.getGuiGraphics();
            gg.fill(bx - 2, by - 2, bx + bw + 2, by + bh + 2, 0xAA000000);
            gg.drawString(f, f.plainSubstrByWidth(name0, bw - 6), bx + 3, by + 2, 0xFF55CCFF, false);
            gg.drawString(f, entry.time, bx + 3, by + 11, 0xFFAAAAAA, false);
            gg.drawString(f, entry.failed ? "加载失败" : "加载中…", bx + 3, by + 22,
                    entry.failed ? 0xFFFF5555 : 0xFFFFFFFF, false);
            return;
        }
        int[] size = thumbSize(entry);
        int w = size[0];
        int h = size[1];
        var font = Minecraft.getInstance().font;
        String name = entry.sender == null || entry.sender.isEmpty() ? "图片" : entry.sender;
        int textW = Math.max(font.width(name), font.width(entry.time));
        int cardW = Math.max(w, Math.min(190, textW + 8));
        int cardH = h + 23;
        int x = screen.width - cardW - 8;
        int y = screen.height - 30 - cardH;
        var g = event.getGuiGraphics();
        g.fill(x - 2, y - 2, x + cardW + 2, y + cardH + 2, 0xAA000000);
        g.fill(x - 2, y - 2, x + cardW + 2, y - 1, 0xFFFFFFFF);
        g.fill(x - 2, y + cardH + 1, x + cardW + 2, y + cardH + 2, 0xFFFFFFFF);
        g.fill(x - 2, y - 2, x - 1, y + cardH + 2, 0xFFFFFFFF);
        g.fill(x + cardW + 1, y - 2, x + cardW + 2, y + cardH + 2, 0xFFFFFFFF);
        g.drawString(font, font.plainSubstrByWidth(name, cardW - 6), x + 3, y + 2, 0xFF55CCFF, false);
        g.drawString(font, entry.time, x + 3, y + 11, 0xFFAAAAAA, false);
        int ix = x + (cardW - w) / 2;
        int iy = y + 21;
        g.blit(entry.texture, ix, iy, w, h, 0, 0, entry.imageW, entry.imageH,
                entry.imageW, entry.imageH);
        HITS.add(new Hit(entry.url, ix, iy, w, h));
        int mx = event.getMouseX();
        int my = event.getMouseY();
        if (mx >= ix && mx < ix + w && my >= iy && my < iy + h) {
            g.renderTooltip(font, Component.literal(entry.url), mx, my);
        }
    }

    /** STB 优先，失败时回退 Java2D（部分大 JPEG 只有 ImageIO 能解） */
    public static com.mojang.blaze3d.platform.NativeImage decodeImage(byte[] bytes) throws java.io.IOException {
        java.nio.ByteBuffer input = org.lwjgl.system.MemoryUtil.memAlloc(bytes.length);
        java.nio.ByteBuffer pixels = null;
        try {
            input.put(bytes).rewind();
            java.nio.IntBuffer w = org.lwjgl.BufferUtils.createIntBuffer(1);
            java.nio.IntBuffer h = org.lwjgl.BufferUtils.createIntBuffer(1);
            java.nio.IntBuffer c = org.lwjgl.BufferUtils.createIntBuffer(1);
            pixels = org.lwjgl.stb.STBImage.stbi_load_from_memory(input, w, h, c, 4);
            if (pixels != null) {
                int iw = w.get(0);
                int ih = h.get(0);
                com.mojang.blaze3d.platform.NativeImage image =
                        new com.mojang.blaze3d.platform.NativeImage(
                                com.mojang.blaze3d.platform.NativeImage.Format.RGBA, iw, ih, false);
                for (int y = 0; y < ih; y++) {
                    for (int x = 0; x < iw; x++) {
                        int i = (y * iw + x) * 4;
                        int r = pixels.get(i) & 0xFF;
                        int g = pixels.get(i + 1) & 0xFF;
                        int b = pixels.get(i + 2) & 0xFF;
                        int a = pixels.get(i + 3) & 0xFF;
                        image.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r);
                    }
                }
                return image;
            }
            System.err.println("[SellBox] STB decode failed: " + org.lwjgl.stb.STBImage.stbi_failure_reason());
        } catch (Throwable t) {
            System.err.println("[SellBox] STB decode error: " + t);
        } finally {
            if (pixels != null) org.lwjgl.stb.STBImage.stbi_image_free(pixels);
            org.lwjgl.system.MemoryUtil.memFree(input);
        }
        return decodeWithImageIO(bytes);
    }

    private static com.mojang.blaze3d.platform.NativeImage decodeWithImageIO(byte[] bytes) throws java.io.IOException {
        try {
            javax.imageio.ImageIO.setUseCache(false);
            java.io.ByteArrayInputStream bin = new java.io.ByteArrayInputStream(bytes);
            javax.imageio.stream.ImageInputStream iis = javax.imageio.ImageIO.createImageInputStream(bin);
            java.util.Iterator<javax.imageio.ImageReader> it = javax.imageio.ImageIO.getImageReaders(iis);
            if (!it.hasNext()) throw new java.io.IOException("no ImageIO reader");
            javax.imageio.ImageReader reader = it.next();
            try {
                reader.setInput(iis, true, true);
                int iw = reader.getWidth(0);
                int ih = reader.getHeight(0);
                javax.imageio.ImageReadParam param = reader.getDefaultReadParam();
                int sub = Math.max(1, (Math.max(iw, ih) + 2047) / 2048);
                if (sub > 1) param.setSourceSubsampling(sub, sub, 0, 0);
                java.awt.image.BufferedImage img = reader.read(0, param);
                com.mojang.blaze3d.platform.NativeImage image =
                        new com.mojang.blaze3d.platform.NativeImage(
                                com.mojang.blaze3d.platform.NativeImage.Format.RGBA,
                                img.getWidth(), img.getHeight(), false);
                for (int y = 0; y < img.getHeight(); y++) {
                    for (int x = 0; x < img.getWidth(); x++) {
                        int argb = img.getRGB(x, y);
                        int a = (argb >>> 24) & 0xFF;
                        int r = (argb >>> 16) & 0xFF;
                        int g = (argb >>> 8) & 0xFF;
                        int b = argb & 0xFF;
                        image.setPixelRGBA(x, y, (a << 24) | (b << 16) | (g << 8) | r);
                    }
                }
                return image;
            } finally {
                reader.dispose();
                iis.close();
            }
        } catch (Throwable t) {
            System.err.println("[SellBox] ImageIO decode failed: " + t);
            throw new java.io.IOException("unsupported image", t);
        }
    }

    public record ImageData(ResourceLocation texture, int width, int height) {
    }

    /** 大图查看器复用已加载的纹理，避免第二次下载失败 */
    public static ImageData imageData(String url) {
        Entry entry = BY_URL.get(url);
        if (entry == null || entry.texture == null) return null;
        return new ImageData(entry.texture, entry.imageW, entry.imageH);
    }

    /** 供 BIO 等界面预览图片：只加载到纹理缓存，不加入聊天浮层 */
    public static ImageData ensureImage(String url) {
        loadConfig();
        if (url == null || url.isEmpty()) return null;
        Entry entry = BY_URL.get(url);
        if (entry == null) {
            entry = new Entry(url, "", "");
            BY_URL.put(url, entry);
        }
        if (entry.texture == null && !entry.loading) {
            entry.failed = false;
            load(entry);
        }
        return imageData(url);
    }

    private static void cleanupExpired() {
        long cutoff = System.currentTimeMillis() - 3L * 24L * 60L * 60L * 1000L;
        ENTRIES.removeIf(entry -> {
            if (entry.createdAt >= cutoff) return false;
            BY_URL.remove(entry.url);
            release(entry);
            return true;
        });
    }

    public static void clear() {
        for (Entry entry : ENTRIES) release(entry);
        ENTRIES.clear();
        BY_URL.clear();
        HITS.clear();
        activeUrl = "";
        lastClickUrl = "";
        lastClickAt = 0;
    }

    private static void release(Entry entry) {
        if (entry.texture != null) {
            try {
                Minecraft.getInstance().getTextureManager().release(entry.texture);
            } catch (Throwable ignored) {
            }
            entry.texture = null;
        }
    }

    private static int[] thumbSize(Entry entry) {
        int iw = Math.max(1, entry.imageW);
        int ih = Math.max(1, entry.imageH);
        double scale = Math.min((double) MAX_W / iw, (double) MAX_H / ih);
        if (iw * scale < MIN_W) scale = Math.min(2.0, (double) MIN_W / iw);
        int w = Math.max(1, (int) Math.round(iw * scale));
        int h = Math.max(1, (int) Math.round(ih * scale));
        if (w > MAX_W) {
            h = Math.max(1, (int) Math.round(h * (double) MAX_W / w));
            w = MAX_W;
        }
        if (h > MAX_H) {
            w = Math.max(1, (int) Math.round(w * (double) MAX_H / h));
            h = MAX_H;
        }
        return new int[]{w, h};
    }

    @SubscribeEvent
    public static void onMouse(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!enabled) return;
        if (!(event.getScreen() instanceof ChatScreen)) return;
        double mx = event.getMouseX();
        double my = event.getMouseY();
        for (Hit hit : HITS) {
            if (mx < hit.x || mx >= hit.x + hit.w || my < hit.y || my >= hit.y + hit.h) continue;
            if (event.getButton() == 1) {
                Minecraft.getInstance().keyboardHandler.setClipboard(hit.url);
                event.setCanceled(true);
                return;
            }
            if (event.getButton() != 0) return;
            long now = System.currentTimeMillis();
            if (hit.url.equals(lastClickUrl) && now - lastClickAt < 400) {
                lastClickUrl = "";
                Minecraft.getInstance().setScreen(new ChatImageViewerScreen(hit.url, event.getScreen()));
            } else {
                lastClickUrl = hit.url;
                lastClickAt = now;
            }
            event.setCanceled(true);
            return;
        }
    }
}
