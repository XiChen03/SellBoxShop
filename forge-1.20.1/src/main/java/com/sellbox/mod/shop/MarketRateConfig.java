package com.sellbox.mod.shop;

import com.sellbox.mod.SellBoxMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/** 每周收购价波动配置。文件：config/SellBox/market_rate.json */
public final class MarketRateConfig {
    private static boolean loaded;
    private static Path file;
    private static double multiplier = 1.0D;
    private static double rangePercent = 5.0D;
    private static int periodDays = 7;
    /** 游戏内变更时刻：0-23 点，换算为 dayTime 小时*1000 */
    private static int changeHour = 12;
    private static long lastChangeDay = -1L;
    private static long lastUpdate;

    private MarketRateConfig() {
    }

    private static Path path() {
        if (file == null) {
            file = net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get()
                    .resolve("SellBox").resolve("market_rate.json");
        }
        return file;
    }

    public static synchronized void load() {
        if (loaded) return;
        loaded = true;
        try {
            Path p = path();
            if (!Files.exists(p)) {
                save();
                return;
            }
            var o = com.google.gson.JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            if (o.has("multiplier")) multiplier = o.get("multiplier").getAsDouble();
            if (o.has("rangePercent")) rangePercent = o.get("rangePercent").getAsDouble();
            if (o.has("periodDays")) periodDays = o.get("periodDays").getAsInt();
            if (o.has("changeHour")) changeHour = o.get("changeHour").getAsInt();
            if (o.has("lastChangeDay")) lastChangeDay = o.get("lastChangeDay").getAsLong();
            if (o.has("lastUpdate")) lastUpdate = o.get("lastUpdate").getAsLong();
        } catch (Throwable t) {
            SellBoxMod.LOGGER.warn("读取市场倍率配置失败", t);
        }
        if (rangePercent < 0) rangePercent = 0;
        if (periodDays < 1) periodDays = 7;
        if (changeHour < 0) changeHour = 0;
        if (changeHour > 23) changeHour = 23;
    }

    /** 服务端每 tick 调用；只在配置的游戏时刻触发。 */
    public static synchronized void ensureCurrent(MinecraftServer server) {
        load();
        if (server == null) return;
        var level = server.overworld();
        if (level == null) return;
        long day = level.getDayTime() / 24000L;
        long timeOfDay = level.getDayTime() % 24000L;
        if (lastChangeDay < 0) {
            lastChangeDay = day;
            if (lastUpdate == 0) {
                forceRefresh(server, false);
            }
            return;
        }
        if (day - lastChangeDay >= periodDays && timeOfDay >= (long) changeHour * 1000L) {
            forceRefresh(server, true);
        }
    }

    /** 兼容旧调用：只检查本地时间，不通知游戏内消息。 */
    public static synchronized void ensureCurrent() {
        load();
        long period = periodDays * 24L * 60L * 60L * 1000L;
        if (lastUpdate == 0 || System.currentTimeMillis() - lastUpdate >= period) {
            forceRefresh();
        }
    }

    public static synchronized void forceRefresh() {
        load();
        double change = (new Random().nextDouble() * 2.0D - 1.0D) * rangePercent;
        multiplier = Math.max(0.01D, 1.0D + change / 100.0D);
        lastUpdate = System.currentTimeMillis();
        save();
    }

    public static synchronized void forceRefresh(MinecraftServer server, boolean notify) {
        load();
        double change = (new Random().nextDouble() * 2.0D - 1.0D) * rangePercent;
        multiplier = Math.max(0.01D, 1.0D + change / 100.0D);
        lastUpdate = System.currentTimeMillis();
        if (server != null) {
            lastChangeDay = server.overworld().getDayTime() / 24000L;
            if (notify) {
                for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                    p.sendSystemMessage(Component.literal(
                            "当前收购价波动: " + String.format("%+.2f%%", change)));
                }
            }
        }
        save();
    }

    private static void save() {
        try {
            Path p = path();
            Files.createDirectories(p.getParent());
            var o = new com.google.gson.JsonObject();
            o.addProperty("multiplier", multiplier);
            o.addProperty("rangePercent", rangePercent);
            o.addProperty("periodDays", periodDays);
            o.addProperty("changeHour", changeHour);
            o.addProperty("lastChangeDay", lastChangeDay);
            o.addProperty("lastUpdate", lastUpdate);
            Files.writeString(p, o.toString());
        } catch (Throwable t) {
            SellBoxMod.LOGGER.warn("保存市场倍率配置失败", t);
        }
    }

    public static double multiplier() {
        load();
        return multiplier;
    }

    public static double changePercent() {
        return (multiplier() - 1.0D) * 100.0D;
    }

    public static double rangePercent() {
        load();
        return rangePercent;
    }

    public static int periodDays() {
        load();
        return periodDays;
    }

    public static int changeHour() {
        load();
        return changeHour;
    }

    public static synchronized void setRangePercent(double value) {
        load();
        rangePercent = Math.max(0.0D, Math.min(100.0D, value));
        save();
    }

    public static synchronized void setPeriodDays(int value) {
        load();
        periodDays = Math.max(1, value);
        save();
    }

    public static synchronized void setChangeHour(int value) {
        load();
        changeHour = Math.max(0, Math.min(23, value));
        save();
    }

    public static double applyPrice(double basePrice) {
        if (basePrice <= 0) return 0.0D;
        return Math.max(0.0D, basePrice * multiplier());
    }

    public static double applyPriceExact(double basePrice) {
        if (basePrice <= 0) return 0.0D;
        return Math.max(0.0D, basePrice * multiplier());
    }

    /** 显示价格；出售价附带本周倍率产生的额外金额。 */
    public static String priceLabel(double basePrice, boolean sell) {
        double exact = sell ? applyPriceExact(basePrice) : basePrice;
        String text = com.sellbox.mod.util.MoneyFormat.format(exact);
        if (sell) {
            double delta = exact - basePrice;
            if (Math.abs(delta) >= 0.005D) {
                text += " (" + String.format("%+.2f", delta) + ")";
            }
        }
        return text;
    }
}
