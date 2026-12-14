package com.sellbox.mod.compat;

import com.sellbox.mod.SellBoxMod;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * OrderToCook 货币兼容的独立配置。
 * 文件：config/SellBox/order_to_cook.json
 */
public final class OrderToCookCompatConfig {
    private static boolean loaded;
    private static boolean enabled = true;
    private static double multiplier = 1.0D;
    private static String oldCoinMode = "keep";
    private static Path file;

    private OrderToCookCompatConfig() {
    }

    private static Path path() {
        if (file == null) {
            file = net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get()
                    .resolve("SellBox").resolve("order_to_cook.json");
        }
        return file;
    }

    public static synchronized void load() {
        if (loaded) return;
        loaded = true;
        try {
            Path p = path();
            if (!Files.exists(p)) {
                saveDefault(p);
                return;
            }
            var o = com.google.gson.JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            if (o.has("sellBoxShopCurrencyCompat")) {
                enabled = o.get("sellBoxShopCurrencyCompat").getAsBoolean();
            } else if (o.has("enabled")) {
                // 兼容早期配置
                enabled = o.get("enabled").getAsBoolean();
            }
            if (o.has("multiplier")) multiplier = o.get("multiplier").getAsDouble();
            if (o.has("oldCoinMode")) oldCoinMode = o.get("oldCoinMode").getAsString();
        } catch (Throwable t) {
            SellBoxMod.LOGGER.warn("读取 OrderToCook 兼容配置失败，使用默认值", t);
        }
        if (multiplier <= 0 || Double.isNaN(multiplier) || Double.isInfinite(multiplier)) {
            multiplier = 1.0D;
        }
        if (!"recycle".equalsIgnoreCase(oldCoinMode)) {
            oldCoinMode = "keep";
        }
    }

    private static void saveDefault(Path p) throws Exception {
        Files.createDirectories(p.getParent());
        var o = new com.google.gson.JsonObject();
        o.addProperty("sellBoxShopCurrencyCompat", true);
        o.addProperty("multiplier", 1.0D);
        o.addProperty("oldCoinMode", "keep");
        Files.writeString(p, o.toString());
    }

    public static boolean isEnabled() {
        load();
        return enabled;
    }

    /** 1 个 oTc 币等于多少 SellBox 货币 */
    public static double multiplier() {
        load();
        return multiplier;
    }

    /** keep=旧币原样保留；recycle=玩家登录时自动回收成 SellBox 余额 */
    public static String oldCoinMode() {
        load();
        return oldCoinMode;
    }
}
