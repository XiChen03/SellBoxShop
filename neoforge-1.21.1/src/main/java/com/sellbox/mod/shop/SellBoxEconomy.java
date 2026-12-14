package com.sellbox.mod.shop;

import com.sellbox.mod.SellBoxMod;
import com.sellbox.mod.config.SellBoxConfig;
import com.sellbox.mod.integration.SDMShopIntegration;
import com.sellbox.mod.integration.VSSIntegration;
import com.sellbox.mod.integration.VaultIntegration;
import com.sellbox.mod.network.ModPayloads;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class SellBoxEconomy {
    private static final ConcurrentHashMap<UUID, Long> balances = new ConcurrentHashMap<>();
    private static Path balanceFile;
    private static volatile boolean dirty = false;

    private static boolean isVssEnabled() {
        return VSSIntegration.isLoaded() && SellBoxConfig.isVssCurrencyEnabled();
    }

    private static boolean isSdmEnabled() {
        return SDMShopIntegration.isLoaded() && SellBoxConfig.isSdmCurrencyEnabled();
    }

    /** Vault 经济：只有在混合端探测到 Economy 提供者、且配置开关打开时才接管 */
    private static boolean isVaultEnabled() {
        return SellBoxConfig.isVaultCurrencyEnabled() && VaultIntegration.isEconomyReady();
    }

    public static void init(Path configDir) {
        balanceFile = configDir.resolve("SellBox").resolve("sellbox_economy.dat");
        load();
    }

    public static void initPerWorld(Path worldDir) {
        balanceFile = worldDir.resolve("config").resolve("SellBox").resolve("sellbox_economy.dat");
        load();
    }

    public static int getBalance(ServerPlayer player) {
        if (isVaultEnabled()) {
            return VaultIntegration.getBalance(player);
        }
        if (isVssEnabled()) {
            return VSSIntegration.getMoney(player);
        }
        if (isSdmEnabled()) {
            return SDMShopIntegration.getMoney(player);
        }
        return (int) (balances.getOrDefault(player.getUUID(), 0L) / 100L);
    }

    public static long getBalanceCents(ServerPlayer player) {
        if (isVaultEnabled() || isVssEnabled() || isSdmEnabled()) {
            return (long) getBalance(player) * 100L;
        }
        return balances.getOrDefault(player.getUUID(), 0L);
    }

    public static double getBalanceExact(ServerPlayer player) {
        return getBalanceCents(player) / 100.0D;
    }

    public static boolean hasBalance(ServerPlayer player, int amount) {
        return getBalance(player) >= amount;
    }

    public static void addBalance(ServerPlayer player, int amount) {
        if (amount <= 0) return;
        if (isVaultEnabled()) {
            VaultIntegration.addBalance(player, amount);
            return;
        }
        if (isVssEnabled()) {
            VSSIntegration.addMoney(player, amount);
            return;
        }
        if (isSdmEnabled()) {
            SDMShopIntegration.addMoney(player, amount);
            ModPayloads.sendBalanceToPlayer(player);
            return;
        }
        addBalanceExact(player, amount);
    }

    public static void addBalanceExact(ServerPlayer player, double amount) {
        long cents = Math.round(amount * 100.0D);
        if (cents <= 0) return;
        UUID uuid = player.getUUID();
        balances.merge(uuid, cents, Long::sum);
        dirty = true;
    }

    public static boolean deductBalance(ServerPlayer player, int amount) {
        if (amount <= 0) return true;
        if (isVaultEnabled()) {
            return VaultIntegration.deductBalance(player, amount);
        }
        if (isVssEnabled()) {
            VSSIntegration.removeMoney(player, amount);
            return true;
        }
        if (isSdmEnabled()) {
            SDMShopIntegration.removeMoney(player, amount);
            ModPayloads.sendBalanceToPlayer(player);
            return true;
        }
        UUID uuid = player.getUUID();
        long need = (long) amount * 100L;
        long current = balances.getOrDefault(uuid, 0L);
        if (current < need) return false;
        if (current == need) {
            balances.remove(uuid);
        } else {
            balances.put(uuid, current - need);
        }
        dirty = true;
        return true;
    }

    public static boolean tryDeductBalance(ServerPlayer player, int amount) {
        if (amount <= 0) return true;
        if (!hasBalance(player, amount)) return false;
        return deductBalance(player, amount);
    }

    public static void setBalance(ServerPlayer player, int amount) {
        if (amount < 0) amount = 0;
        if (isVaultEnabled()) {
            VaultIntegration.setBalance(player, amount);
            return;
        }
        if (isVssEnabled()) {
            VSSIntegration.setMoney(player, amount);
            return;
        }
        if (isSdmEnabled()) {
            SDMShopIntegration.setMoney(player, amount);
            ModPayloads.sendBalanceToPlayer(player);
            return;
        }
        if (amount == 0) {
            balances.remove(player.getUUID());
        } else {
            balances.put(player.getUUID(), (long) amount * 100L);
        }
        dirty = true;
    }

    public static void sendLeaderboard(ServerPlayer requester, int page) {
        if (isVssEnabled()) {
            VSSIntegration.sendLeaderboard(requester, page);
            return;
        }
        // Local fallback leaderboard
        var allPlayers = requester.server.getPlayerList().getPlayers();
        List<Map.Entry<String, Integer>> rankings = new ArrayList<>();
        for (ServerPlayer player : allPlayers) {
            int money = getBalance(player);
            rankings.add(new AbstractMap.SimpleEntry<>(player.getName().getString(), money));
        }
        rankings.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        int pageSize = 8;
        int totalPages = Math.max(1, (int) Math.ceil((double) rankings.size() / pageSize));
        int rawPage = Math.min(page, totalPages);
        if (rawPage < 1) rawPage = 1;
        int currentPage = rawPage;
        int start = (currentPage - 1) * pageSize;
        int end = Math.min(start + pageSize, rankings.size());

        requester.sendSystemMessage(Component.literal("").withStyle(ChatFormatting.GOLD));
        MutableComponent header = Component.literal(" ====== ").withStyle(ChatFormatting.GOLD)
                .append(Component.translatable("message.sellbox.leaderboard_title").withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(" ======").withStyle(ChatFormatting.GOLD));
        requester.sendSystemMessage(header);

        if (rankings.isEmpty()) {
            requester.sendSystemMessage(Component.translatable("message.sellbox.leaderboard_empty").withStyle(ChatFormatting.GRAY));
        } else {
            int maxNameWidth = 0;
            for (int i = start; i < end; i++) maxNameWidth = Math.max(maxNameWidth, rankings.get(i).getKey().length());
            maxNameWidth = Math.min(maxNameWidth + 2, 20);
            for (int i = start; i < end; i++) {
                var entry = rankings.get(i);
                String sb = " " + String.format("%-4s", (i + 1) + ".") +
                        String.format("%-" + maxNameWidth + "s", entry.getKey()) +
                        " " + entry.getValue();
                ChatFormatting color = (i == 0) ? ChatFormatting.GOLD :
                        (i == 1) ? ChatFormatting.WHITE :
                                (i == 2) ? ChatFormatting.RED : ChatFormatting.GRAY;
                requester.sendSystemMessage(Component.literal(sb).withStyle(color));
            }
        }
        requester.sendSystemMessage(Component.literal(" ====*====*====*====").withStyle(ChatFormatting.DARK_GRAY));
        if (totalPages > 1) {
            MutableComponent nav = Component.literal("");
            if (currentPage > 1) {
                nav = nav.append(Component.literal(" << ").withStyle(ChatFormatting.GREEN)
                        .withStyle(style -> style.withClickEvent(
                                new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/sellbox leaderboard " + (currentPage - 1)))));
            }
            nav = nav.append(Component.literal(" " + currentPage + "/" + totalPages + " ").withStyle(ChatFormatting.GRAY));
            if (currentPage < totalPages) {
                nav = nav.append(Component.literal(" >> ").withStyle(ChatFormatting.GREEN)
                        .withStyle(style -> style.withClickEvent(
                                new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/sellbox leaderboard " + (currentPage + 1)))));
            }
            requester.sendSystemMessage(nav);
        }
        requester.sendSystemMessage(Component.literal("").withStyle(ChatFormatting.GOLD));
    }

    public static String formatMoney(int amount) {
        if (isVssEnabled()) {
            return VSSIntegration.formatMoney(amount);
        }
        if (isSdmEnabled()) {
            return SDMShopIntegration.formatMoney(amount);
        }
        return String.format("%,d", amount);
    }

    // 从 sellbox_economy.dat 加载本地经济数据
    private static void load() {
        balances.clear();
        if (balanceFile == null || !Files.exists(balanceFile)) return;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(balanceFile)))) {
            int first = in.readInt();
            boolean centsFormat = first == 0x53424C32;
            int count = centsFormat ? in.readInt() : first;
            for (int i = 0; i < count; i++) {
                long mostSig = in.readLong();
                long leastSig = in.readLong();
                long balance = centsFormat ? in.readLong() : (long) in.readInt() * 100L;
                if (balance > 0) {
                    balances.put(new UUID(mostSig, leastSig), balance);
                }
            }
        } catch (IOException e) {
            SellBoxMod.LOGGER.error("Failed to load economy data", e);
        }
    }

    public static void flushSave() {
        if (dirty) {
            dirty = false;
            save();
        }
    }

    // 保存本地经济数据到 sellbox_economy.dat
    private static void save() {
        if (balanceFile == null) return;
        try {
            Files.createDirectories(balanceFile.getParent());
            try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(balanceFile)))) {
                out.writeInt(0x53424C32);
                out.writeInt(balances.size());
                for (var entry : balances.entrySet()) {
                    out.writeLong(entry.getKey().getMostSignificantBits());
                    out.writeLong(entry.getKey().getLeastSignificantBits());
                    out.writeLong(entry.getValue());
                }
            }
        } catch (IOException e) {
            SellBoxMod.LOGGER.error("Failed to save economy data", e);
        }
    }
}
