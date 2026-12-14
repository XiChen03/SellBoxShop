package com.sellbox.mod.client;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** 聊天图片大图查看器，右上角可关闭。 */
public final class ChatImageViewerScreen extends Screen {
    private static final int MAX_BYTES = 30 * 1024 * 1024;

    private final String url;
    private final Screen parent;
    private ResourceLocation texture;
    private int imageW;
    private int imageH;
    private boolean loading = true;
    private boolean failed;
    private boolean sharedTexture;
    private boolean started;
    private Button closeButton;

    public ChatImageViewerScreen(String url, Screen parent) {
        super(Component.literal("图片预览"));
        this.url = url;
        this.parent = parent;
    }

    @Override
    protected void init() {
        int bw = 60;
        closeButton = addRenderableWidget(Button.builder(Component.literal("关闭"), b -> this.onClose())
                .bounds(width - bw - 10, 10, bw, 20).build());
        if (started) return;
        started = true;
        ChatImagePreview.ImageData data = ChatImagePreview.imageData(url);
        if (data != null) {
            texture = data.texture();
            imageW = data.width();
            imageH = data.height();
            loading = false;
            sharedTexture = true;
        } else {
            load();
        }
    }

    private void load() {
        Thread thread = new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(15000);
                c.setInstanceFollowRedirects(true);
                c.setRequestProperty("User-Agent", "SellBoxShop/1.6.0");
                if (c.getResponseCode() < 200 || c.getResponseCode() >= 300) {
                    throw new IllegalStateException("HTTP " + c.getResponseCode());
                }
                byte[] bytes;
                try (InputStream in = c.getInputStream()) {
                    bytes = in.readNBytes(MAX_BYTES + 1);
                }
                if (bytes.length > MAX_BYTES) throw new IllegalStateException("too large");
                NativeImage ni = ChatImagePreview.decodeImage(bytes);
                int iw = ni.getWidth();
                int ih = ni.getHeight();
                Minecraft.getInstance().execute(() -> {
                    var tex = new net.minecraft.client.renderer.texture.DynamicTexture(ni);
                    tex.setFilter(true, false);
                    ResourceLocation id = ResourceLocation.fromNamespaceAndPath("sellbox",
                            "chatimg/full_" + Integer.toHexString(url.hashCode()));
                    Minecraft.getInstance().getTextureManager().register(id, tex);
                    texture = id;
                    imageW = iw;
                    imageH = ih;
                    loading = false;
                });
            } catch (Throwable t) {
                Minecraft.getInstance().execute(() -> {
                    failed = true;
                    loading = false;
                });
            }
        }, "SellBox-ChatImageViewer");
        thread.setDaemon(true);
        thread.start();
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(0, 0, width, height, 0xEE000000);
        if (texture != null && imageW > 0 && imageH > 0) {
            int maxW = width - 40;
            int maxH = height - 70;
            double scale = Math.min((double) maxW / imageW, (double) maxH / imageH);
            int w = Math.max(1, (int) Math.round(imageW * scale));
            int h = Math.max(1, (int) Math.round(imageH * scale));
            int x = (width - w) / 2;
            int y = (height - h) / 2 + 10;
            g.blit(texture, x, y, w, h, 0, 0, imageW, imageH, imageW, imageH);
        } else if (loading) {
            g.drawCenteredString(font, "图片加载中…", width / 2, height / 2, 0xFFFFFFFF);
        } else if (failed) {
            g.drawCenteredString(font, "图片加载失败", width / 2, height / 2, 0xFFFF5555);
        }
        if (closeButton != null) closeButton.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (texture != null && !sharedTexture) {
            try {
                Minecraft.getInstance().getTextureManager().release(texture);
            } catch (Throwable ignored) {
            }
            texture = null;
        }
        if (minecraft != null) minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
