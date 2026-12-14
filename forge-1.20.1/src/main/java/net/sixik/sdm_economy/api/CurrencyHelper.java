package net.sixik.sdm_economy.api;

import com.sellbox.mod.compat.OrderToCookCompatConfig;
import com.sellbox.mod.network.ModNetwork;
import com.sellbox.mod.shop.SellBoxEconomy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * OrderToCook 已有反射适配器会查找本类。
 * 这里只把货币读写转给 SellBox 的余额系统，不依赖真正的 SDM Economy。
 */
public final class CurrencyHelper {
    public static final String BASIC_KEY = "basic_money";

    /** 保存 getMoney 时的 oTc 数量/余额，setMoney 时按差额换算，尽量保留倍率余数 */
    private static final Map<UUID, long[]> BASELINE = new ConcurrentHashMap<>();

    private CurrencyHelper() {
    }

    public static long getMoney(Player player, String key) {
        if (!OrderToCookCompatConfig.isEnabled()) return 0;
        double rate = OrderToCookCompatConfig.multiplier();
        if (!(player instanceof ServerPlayer sp)) {
            int client = ModNetwork.clientBalance;
            return client < 0 ? 0 : toOtc(client, rate);
        }
        long balance = SellBoxEconomy.getBalance(sp);
        long otc = toOtc(balance, rate);
        BASELINE.put(sp.getUUID(), new long[]{otc, balance});
        return otc;
    }

    public static void addMoney(Player player, String key, long amount) {
        if (!OrderToCookCompatConfig.isEnabled() || amount <= 0) return;
        if (!(player instanceof ServerPlayer sp)) return;
        BASELINE.remove(sp.getUUID());
        double rate = OrderToCookCompatConfig.multiplier();
        long delta = toSellBox(amount, rate);
        if (delta <= 0) return;
        int current = SellBoxEconomy.getBalance(sp);
        long next = (long) current + delta;
        SellBoxEconomy.setBalance(sp, clampInt(next));
        ModNetwork.sendBalanceToPlayer(sp);
    }

    public static void setMoney(Player player, String key, long amount) {
        if (!OrderToCookCompatConfig.isEnabled()) return;
        if (!(player instanceof ServerPlayer sp)) return;
        if (amount < 0) amount = 0;
        double rate = OrderToCookCompatConfig.multiplier();
        long[] base = BASELINE.remove(sp.getUUID());
        long newBalance;
        if (base != null) {
            long delta = amount - base[0];
            newBalance = Math.round((double) base[1] + delta * rate);
        } else {
            newBalance = toSellBox(amount, rate);
        }
        SellBoxEconomy.setBalance(sp, clampInt(newBalance));
        ModNetwork.sendBalanceToPlayer(sp);
    }

    public static void clearBaseline(UUID uuid) {
        BASELINE.remove(uuid);
    }

    private static long toOtc(long balance, double rate) {
        if (balance <= 0) return 0;
        if (rate == 1.0D) return balance;
        return (long) Math.floor(balance / rate);
    }

    private static long toSellBox(long amount, double rate) {
        if (amount <= 0) return 0;
        return Math.round(amount * rate);
    }

    private static int clampInt(long v) {
        if (v <= 0) return 0;
        return (int) Math.min(Integer.MAX_VALUE, v);
    }

    /** 如果 OrderToCook 走 Basic 备用路径，也转发到同一个 SellBox 余额 */
    public static final class Basic {
        private Basic() {
        }

        public static long getMoney(Player player) {
            return CurrencyHelper.getMoney(player, BASIC_KEY);
        }

        public static void addMoney(Player player, long amount) {
            CurrencyHelper.addMoney(player, BASIC_KEY, amount);
        }

        public static void setMoney(Player player, long amount) {
            CurrencyHelper.setMoney(player, BASIC_KEY, amount);
        }
    }
}
