package com.sellbox.mod.integration;

import com.sellbox.mod.SellBoxMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * NeoForge SDMShop 3.x 经济集成。
 * SDMShop 3.3.1 使用 SDM Economy 的旧 API，这里通过它的
 * ShopComands.getMoney/setMoney 统一读写 sdmcoin，避免重复实现旧 Economy API。
 */
public final class SDMShopIntegration {
    private static final String CURRENCY_KEY = "sdmcoin";
    private static volatile boolean loaded;
    private static volatile boolean probed;
    private static Method getMoneyMethod;
    private static Method setMoneyMethod;
    private static String currencyKey = CURRENCY_KEY;

    private SDMShopIntegration() {
    }

    public static synchronized boolean probe() {
        if (probed) return loaded;
        probed = true;
        try {
            Class<?> shopCommands = Class.forName("net.sixk.sdmshop.shop.ShopComands");
            getMoneyMethod = shopCommands.getMethod("getMoney", Player.class, String.class);
            setMoneyMethod = shopCommands.getMethod("setMoney", Player.class, String.class, long.class);
            try {
                Class<?> coin = Class.forName("net.sixk.sdmshop.shop.currency.SDMCoin");
                Object id = coin.getField("ID").get(null);
                if (id instanceof String s && !s.isEmpty()) currencyKey = s;
            } catch (Throwable ignored) {
            }
            loaded = true;
            SellBoxMod.LOGGER.info("SDMShop integration loaded (NeoForge 3.x, currency={})", currencyKey);
        } catch (Throwable t) {
            loaded = false;
            SellBoxMod.LOGGER.info("SDMShop 3.x API not present: {}", t.toString());
        }
        return loaded;
    }

    public static boolean isLoaded() {
        probe();
        return loaded;
    }

    public static String getApiVersion() {
        return isLoaded() ? "3.x (SDMShop Legacy)" : "(none)";
    }

    public static int getMoney(ServerPlayer player) {
        if (!isLoaded()) return 0;
        try {
            Object result = getMoneyMethod.invoke(null, player, currencyKey);
            long value = result instanceof Number n ? n.longValue() : 0L;
            return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, value));
        } catch (Throwable t) {
            SellBoxMod.LOGGER.error("SDMShop getMoney failed for {}", player.getName().getString(), t);
            return 0;
        }
    }

    public static void addMoney(ServerPlayer player, int amount) {
        if (!isLoaded() || amount <= 0) return;
        try {
            long current = getRaw(player);
            setRaw(player, current + amount);
        } catch (Throwable t) {
            SellBoxMod.LOGGER.error("SDMShop addMoney failed for {}", player.getName().getString(), t);
        }
    }

    public static void removeMoney(ServerPlayer player, int amount) {
        if (!isLoaded() || amount <= 0) return;
        try {
            long current = getRaw(player);
            setRaw(player, Math.max(0L, current - amount));
        } catch (Throwable t) {
            SellBoxMod.LOGGER.error("SDMShop removeMoney failed for {}", player.getName().getString(), t);
        }
    }

    public static void setMoney(ServerPlayer player, int amount) {
        if (!isLoaded()) return;
        try {
            setRaw(player, Math.max(0, amount));
        } catch (Throwable t) {
            SellBoxMod.LOGGER.error("SDMShop setMoney failed for {}", player.getName().getString(), t);
        }
    }

    private static long getRaw(ServerPlayer player) throws Exception {
        Object result = getMoneyMethod.invoke(null, player, currencyKey);
        return result instanceof Number n ? n.longValue() : 0L;
    }

    private static void setRaw(ServerPlayer player, long amount) throws Exception {
        setMoneyMethod.invoke(null, player, currencyKey, amount);
    }

    public static String formatMoney(int amount) {
        return String.format(Locale.ROOT, "%,d", amount);
    }
}
