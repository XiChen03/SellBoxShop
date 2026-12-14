package com.sellbox.mod.compat;

import com.sellbox.mod.network.ModNetwork;
import com.sellbox.mod.shop.SellBoxEconomy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;

/** OrderToCook 与 SellBox 的货币桥接辅助逻辑。 */
public final class OrderToCookCompat {
    private static final Map<String, Integer> OLD_COIN_VALUES = Map.of(
            "chef_coin_1", 1,
            "chef_coin_5", 5,
            "chef_coin_20", 20,
            "chef_coin_100", 100,
            "chef_coin_10000", 10000
    );

    private OrderToCookCompat() {
    }

    /**
     * 玩家登录时按配置回收旧版 oTc 物品币。
     * keep 模式不处理，旧币原样保留。
     */
    public static void recycleOldCoins(ServerPlayer player) {
        if (!OrderToCookCompatConfig.isEnabled()
                || !"recycle".equalsIgnoreCase(OrderToCookCompatConfig.oldCoinMode())) {
            return;
        }
        long totalOtc = 0;
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            Item item = stack.getItem();
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id == null || !"ordertocook".equals(id.getNamespace())) continue;
            Integer value = OLD_COIN_VALUES.get(id.getPath());
            if (value == null) continue;
            totalOtc += (long) value * stack.getCount();
            inventory.setItem(i, Items.AIR.getDefaultInstance());
        }
        if (totalOtc <= 0) return;
        long gain = Math.round(totalOtc * OrderToCookCompatConfig.multiplier());
        int amount = (int) Math.min(Integer.MAX_VALUE, Math.max(0, gain));
        SellBoxEconomy.addBalance(player, amount);
        ModNetwork.sendBalanceToPlayer(player);
        player.displayClientMessage(Component.literal(
                "已将旧版 oTc 币回收为 SellBox 余额：" + amount), false);
    }
}
