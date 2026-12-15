package com.sellbox.mod.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.sellbox.mod.SellBoxMod;
import com.sellbox.mod.config.SellBoxConfig;
import com.sellbox.mod.integration.SDMShopIntegration;
import com.sellbox.mod.integration.VSSIntegration;
import com.sellbox.mod.network.ModNetwork;
import com.sellbox.mod.playershop.PlayerShopBlacklist;
import com.sellbox.mod.playershop.PlayerShopConfig;
import com.sellbox.mod.shop.SellBoxEconomy;
import com.sellbox.mod.shop.ShopConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

import java.util.UUID;

public class ModCommands {
    private static final String[][] HELP_DATA = {
        {"help [page]", "查看指令帮助", "0", ""},
        {"handprice", "查询手中物品的收购价", "0", ""},
        {"getselltime", "查看当前自动售货机出货时间", "2", ""},
        {"leaderboard <page>", "查看经济排行榜", "2", ""},
        {"money", "查看自己余额（占位符 %sellboxmoney%）", "0", ""},
        {"rate", "查询当前收购价倍率与当前波动", "0", ""},
        {"eco pay <id> <amount>", "向指定在线玩家转账（支持小数）", "0", ""},
        {"eco del <id> <amount>", "扣除指定在线玩家余额（支持小数）", "2", ""},
        {"sell", "直接按收购价出售手中物品", "0", ""},
        {"adminshop open", "打开管理员商店GUI", "0", "shop"},
        {"shoplist [page]", "查看玩家商店排行榜", "0", ""},
        {"handset <price>", "设置手中物品的收购价", "2", ""},
        {"handsetnbt <price>", "按手中物品 NBT 精确设置收购价（如酒品质）", "2", ""},
        {"handremove", "移除手中物品的收购价", "2", ""},
        {"handremovenbt", "移除手中物品的 NBT 精确收购价", "2", ""},
        {"delnbt", "清空所有 NBT 精确收购价", "2", ""},
        {"editpricing", "打开物品定价GUI", "2", ""},
        {"adminshop edit", "切换管理员商店编辑模式", "2", "shop"},
        {"adminshop <true/false>", "SDMShop经济下启用/禁用管理员商店", "2", "sdm"},
        {"extras true/false", "扩展功能总开关（默认开启）", "2", ""},
        {"extras admin on/off", "扩展面板管理员模式开关", "2", ""},
        {"extras", "扩展模块管理（兑换表/兑换码/邮件）", "2", ""},
        {"eco give <player> <amount>", "给予玩家金钱", "2", ""},
        {"eco set <player> <amount>", "设置玩家金钱", "2", ""},
        {"SDMShop <true/false>", "切换SDMShop经济(true)或内置经济(false)", "2", ""},
        {"setselltime <tick>", "设置自动售货机出货时间", "2", ""},
        {"reload", "重载所有配置", "2", ""},
        {"blacklist add", "将手中物品加入黑名单", "2", ""},
        {"blacklist add <item>", "将指定物品加入黑名单", "2", ""},
        {"blacklist remove <item>", "从黑名单移除物品", "2", ""},
        {"blacklist list", "查看黑名单列表", "2", ""},
        {"playershop edit", "切换玩家商店编辑模式", "2", ""},
        {"img on/off/toggle", "开关聊天图片预览（客户端）", "0", ""},
        {"img <url>", "在聊天中打开图片链接预览（客户端）", "0", ""},
        {"theme [name]", "查看/切换GUI主题", "0", ""},
        {"vault [true/false]", "查看/切换 Vault 经济（仅混合端）", "2", ""},
        {"dustbin [index]", "打开扫地女仆垃圾箱（从1开始）", "0", ""},
        {"ViScriptShop [true/false]", "查看/切换 VSS 经济", "2", ""},
    };
    private static final int PER_PAGE = 5;

    private static String stripColor(String s) {
        return s.replaceAll("§.", "");
    }

    private static void sendHelpPage(CommandSourceStack source, int page) {
        boolean isOp = source.hasPermission(2);
        boolean isSdmActive = SDMShopIntegration.isLoaded() && SellBoxConfig.isSdmCurrencyEnabled();
        boolean isVssActive = VSSIntegration.isLoaded() && SellBoxConfig.isVssCurrencyEnabled();
        // 外部经济接管时管理员商店默认禁用（可用 adminshop true 临时启用）
        boolean externalEcoActive = isSdmActive || isVssActive;
        boolean shopAllowed = !externalEcoActive || SellBoxConfig.isShopOverrideEnabled();
        java.util.List<String[]> visible = new java.util.ArrayList<>();
        for (String[] entry : HELP_DATA) {
            int needPerm = Integer.parseInt(entry[2]);
            if (!(isOp || needPerm <= 0)) continue;
            String tag = entry.length > 3 ? entry[3] : "";
            if ("shop".equals(tag) && !shopAllowed) continue;
            if ("sdm".equals(tag) && !externalEcoActive) continue;
            visible.add(entry);
        }

        int total = visible.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / PER_PAGE));
        if (page < 1) page = 1;
        if (page > totalPages) page = totalPages;

        MutableComponent msg = Component.literal("");

        if (total <= PER_PAGE) {
            msg.append(Component.literal("§6=== SellBox指令 ===\n"));
        } else {
            msg.append(Component.literal("§6=== SellBox指令 (§e" + page + "/" + totalPages + "§6) ===\n"));
        }

        int maxLineLen = 0;
        int start = (page - 1) * PER_PAGE;
        int end = Math.min(start + PER_PAGE, total);
        java.util.List<String[]> pageEntries = new java.util.ArrayList<>();
        for (int i = start; i < end; i++) {
            pageEntries.add(visible.get(i));
            String usage = visible.get(i)[0];
            String lineStr = "/sellbox " + usage;
            int len = stripColor(lineStr).length();
            if (len > maxLineLen) maxLineLen = len;
        }

        for (String[] entry : pageEntries) {
            String usage = entry[0];
            String desc = entry[1];
            MutableComponent line = Component.literal("§7/sellbox " + usage + "\n")
                    .withStyle(Style.EMPTY
                            .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Component.literal("§a" + desc)))
                            .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/sellbox " + usage.split(" \\[")[0].split(" <")[0])));
            msg.append(line);
        }

        if (total <= PER_PAGE) {
            String footerText = "<<底部>>";
            int padding = Math.max(0, (maxLineLen - footerText.length()) / 2);
            msg.append(Component.literal("§7" + " ".repeat(padding) + footerText + "\n"));
        } else {
            MutableComponent nav = Component.literal("");
            if (page > 1) {
                int prev = page - 1;
                nav.append(Component.literal("§e<< 上一页")
                        .withStyle(Style.EMPTY
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/sellbox help " + prev))));
            } else {
                nav.append(Component.literal("§7<< 上一页"));
            }
            nav.append(Component.literal(" §7| "));
            if (page < totalPages) {
                int next = page + 1;
                nav.append(Component.literal("§e下一页 >>")
                        .withStyle(Style.EMPTY
                                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/sellbox help " + next))));
            } else {
                nav.append(Component.literal("§7下一页 >>"));
            }
            msg.append(nav);
        }

        source.sendSuccess(() -> msg, false);
    }

    private static void sendShopList(CommandSourceStack source, int page) {
        var allShops = PlayerShopConfig.getAllShops();
        var allStats = PlayerShopConfig.getAllStats();
        var server = source.getServer();
        java.util.List<Object[]> entries = new java.util.ArrayList<>();

        for (var e : allShops.entrySet()) {
            UUID uuid = e.getKey();
            var info = e.getValue();
            var stats = allStats.getOrDefault(uuid, new PlayerShopConfig.ShopStats(0, 0));
            String shopName = info.shopName() != null && !info.shopName().isEmpty() ? info.shopName() : "§7(未命名)";
            String playerName = server.getPlayerList().getPlayer(uuid) != null
                    ? server.getPlayerList().getPlayer(uuid).getName().getString()
                    : uuid.toString().substring(0, 8);
            entries.add(new Object[]{shopName, playerName, stats.totalEarnings(), stats.totalItemsSold()});
        }

        entries.sort((a, b) -> Double.compare((double) b[2], (double) a[2]));

        int total = entries.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / 5));
        if (page < 1) page = 1;
        if (page > totalPages) page = totalPages;

        MutableComponent msg = Component.literal("");
        msg.append(Component.literal("§6=== 玩家商店排行榜 (§e" + page + "/" + totalPages + "§6) ===\n"));

        int start = (page - 1) * 5;
        int end = Math.min(start + 5, total);
        for (int i = start; i < end; i++) {
            Object[] e = entries.get(i);
            msg.append(Component.literal("§7" + (i + 1) + ". §f" + e[0] + " §7- §f" + e[1]
                    + " §7- 赚取: §a" + com.sellbox.mod.util.MoneyFormat.format((double) e[2])
                    + " §7- 物品: §b" + e[3] + "\n"));
        }

        if (totalPages > 1) {
            MutableComponent nav = Component.literal("");
            if (page > 1) {
                nav.append(Component.literal("§e<< 上一页")
                        .withStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/sellbox shoplist " + (page - 1)))));
            } else {
                nav.append(Component.literal("§7<< 上一页"));
            }
            nav.append(Component.literal(" §7| "));
            if (page < totalPages) {
                nav.append(Component.literal("§e下一页 >>")
                        .withStyle(Style.EMPTY.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/sellbox shoplist " + (page + 1)))));
            } else {
                nav.append(Component.literal("§7下一页 >>"));
            }
            msg.append(nav);
        }

        source.sendSuccess(() -> msg, false);
    }

    @SuppressWarnings("resource")
    private static void broadcastShopConfig(net.minecraft.server.MinecraftServer server) {
        boolean globalEditMode = ShopConfig.isEditMode();
        boolean sdm = SellBoxConfig.isSdmCurrencyEnabled();
        boolean override = SellBoxConfig.isShopOverrideEnabled();
        boolean vss = SellBoxConfig.isVssCurrencyEnabled();
        for (var player : server.getPlayerList().getPlayers()) {
            boolean playerEdit = globalEditMode && player.hasPermissions(2);
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new ModNetwork.SyncShopConfigPacket(sdm, override, playerEdit, vss, SellBoxConfig.isExtrasEnabled()));
        }
    }

    private static ServerPlayer findOnlineById(CommandSourceStack source, String id) {
        ServerPlayer byName = source.getServer().getPlayerList().getPlayerByName(id);
        if (byName != null) return byName;
        try {
            return source.getServer().getPlayerList().getPlayer(java.util.UUID.fromString(id));
        } catch (Exception ignored) {
            return null;
        }
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("sellbox")
                .requires(source -> source.hasPermission(0))

                .then(Commands.literal("help")
                        .executes(ctx -> {
                            sendHelpPage(ctx.getSource(), 1);
                            return 1;
                        })
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    int page = IntegerArgumentType.getInteger(ctx, "page");
                                    sendHelpPage(ctx.getSource(), page);
                                    return 1;
                                })))

                .then(Commands.literal("leaderboard")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("page", IntegerArgumentType.integer(1, 1000))
                                .executes(ctx -> {
                                    int page = IntegerArgumentType.getInteger(ctx, "page");
                                    SellBoxEconomy.sendLeaderboard(ctx.getSource().getPlayerOrException(), page);
                                    return 1;
                                })))

                .then(Commands.literal("money")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            String resolved = com.sellbox.mod.api.SellBoxPlaceholders.resolve("%sellboxmoney%", player);
                            ctx.getSource().sendSuccess(() -> Component.literal("余额: " + resolved), true);
                            return 1;
                        }))

                .then(Commands.literal("sell")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ItemStack held = player.getMainHandItem();
                            if (held.isEmpty()) {
                                ctx.getSource().sendFailure(Component.translatable("command.sellbox.no_item"));
                                return 0;
                            }
                            double price = SellBoxConfig.getPrice(held);
                            if (price <= 0) {
                                ctx.getSource().sendFailure(Component.translatable("command.sellbox.sell_no_price", BuiltInRegistries.ITEM.getKey(held.getItem()).toString()));
                                return 0;
                            }
                            long totalValueCents = com.sellbox.mod.util.MoneyFormat.toCents(price) * held.getCount();
                            SellBoxEconomy.addBalanceCents(player, totalValueCents);
                            ModNetwork.sendBalanceToPlayer(player);
                            player.getMainHandItem().shrink(held.getCount());
                            String priceText = com.sellbox.mod.util.MoneyFormat.formatCents(totalValueCents);
                            String unitText = com.sellbox.mod.util.MoneyFormat.format(price);
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.sellbox.sell_success", priceText, unitText), true);
                            return 1;
                        }))

                .then(Commands.literal("handset")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("price", DoubleArgumentType.doubleArg(0))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ItemStack held = player.getMainHandItem();
                                    if (held.isEmpty()) {
                                        ctx.getSource().sendFailure(Component.translatable("command.sellbox.no_item"));
                                        return 0;
                                    }
                                    Item item = held.getItem();
                                    double price = DoubleArgumentType.getDouble(ctx, "price");
                                    price = com.sellbox.mod.util.MoneyFormat.normalize(price);
                                    SellBoxConfig.setPrice(item, price);
                                    ModNetwork.broadcastAllPrices(ctx.getSource().getServer());
                                    String priceText = com.sellbox.mod.util.MoneyFormat.format(price);
                                    ctx.getSource().sendSuccess(() -> Component.translatable("command.sellbox.price_set", BuiltInRegistries.ITEM.getKey(item).toString(), priceText), true);
                                    return 1;
                                })))

                .then(Commands.literal("handsetnbt")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("price", DoubleArgumentType.doubleArg(0))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ItemStack held = player.getMainHandItem();
                                    if (held.isEmpty()) {
                                        ctx.getSource().sendFailure(Component.translatable("command.sellbox.no_item"));
                                        return 0;
                                    }
                                    if (held.getTag() == null) {
                                        ctx.getSource().sendFailure(Component.translatable("command.sellbox.no_nbt"));
                                        return 0;
                                    }
                                    double price = DoubleArgumentType.getDouble(ctx, "price");
                                    price = com.sellbox.mod.util.MoneyFormat.normalize(price);
                                    SellBoxConfig.setPriceNbt(held, price);
                                    ModNetwork.broadcastAllPrices(ctx.getSource().getServer());
                                    String nbtStr = held.getTag() != null ? held.getTag().toString() : "";
                                    String priceText = com.sellbox.mod.util.MoneyFormat.format(price);
                                    ctx.getSource().sendSuccess(() -> Component.translatable("command.sellbox.price_set_nbt",
                                            BuiltInRegistries.ITEM.getKey(held.getItem()).toString(), nbtStr, priceText), true);
                                    return 1;
                                })))

                .then(Commands.literal("handremove")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ItemStack held = player.getMainHandItem();
                            if (held.isEmpty()) {
                                ctx.getSource().sendFailure(Component.translatable("command.sellbox.no_item"));
                                return 0;
                            }
                            Item item = held.getItem();
                            SellBoxConfig.setPrice(item, 0);
                            ModNetwork.broadcastAllPrices(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.sellbox.price_removed", BuiltInRegistries.ITEM.getKey(item).toString()), true);
                            return 1;
                        }))

                .then(Commands.literal("handremovenbt")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ItemStack held = player.getMainHandItem();
                            if (held.isEmpty()) {
                                ctx.getSource().sendFailure(Component.translatable("command.sellbox.no_item"));
                                return 0;
                            }
                            SellBoxConfig.removePriceNbt(held);
                            ModNetwork.broadcastAllPrices(ctx.getSource().getServer());
                            String nbtStr = held.getTag() != null ? held.getTag().toString() : "";
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.sellbox.price_removed_nbt",
                                    BuiltInRegistries.ITEM.getKey(held.getItem()).toString(), nbtStr), true);
                            return 1;
                        }))

                .then(Commands.literal("delnbt")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            int cleared = SellBoxConfig.clearPricesNbt();
                            ModNetwork.broadcastAllPrices(ctx.getSource().getServer());
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.sellbox.nbt_prices_cleared", String.valueOf(cleared)), true);
                            return 1;
                        }))

                .then(Commands.literal("handprice")
                        .executes(ctx -> {
                            var player = ctx.getSource().getPlayerOrException();
                            ItemStack held = player.getMainHandItem();
                            if (held.isEmpty()) {
                                ctx.getSource().sendFailure(Component.translatable("command.sellbox.no_item"));
                                return 0;
                            }
                            double price = SellBoxConfig.getPrice(held);
                            ResourceLocation id = BuiltInRegistries.ITEM.getKey(held.getItem());
                            if (id.toString().equals("minecraft:air")) {
                                ctx.getSource().sendFailure(Component.translatable("command.sellbox.no_item"));
                            } else {
                                ctx.getSource().sendSuccess(
                                        () -> Component.translatable("command.sellbox.handprice", id.toString(),
                                                com.sellbox.mod.util.MoneyFormat.format(price)), false
                                );
                            }
                            return 1;
                        }))

                .then(Commands.literal("setselltime")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("tick", IntegerArgumentType.integer(0, 24000))
                                .executes(ctx -> {
                                    int tick = IntegerArgumentType.getInteger(ctx, "tick");
                                    SellBoxConfig.SELL_TIME.set(tick);
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("Auto-sell time set to tick " + tick), true
                                    );
                                    return 1;
                                })))

                .then(Commands.literal("getselltime")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            int tick = SellBoxConfig.SELL_TIME.get();
                            ctx.getSource().sendSuccess(
                                    () -> Component.literal("Auto-sell time: tick " + tick), true
                            );
                            return 1;
                        }))

                .then(Commands.literal("editpricing")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            if (!player.isCreative()) {
                                ctx.getSource().sendFailure(Component.translatable("command.sellbox.pricing_not_creative"));
                                return 0;
                            }
                            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                                    new ModNetwork.OpenPricingPacket());
                            ctx.getSource().sendSuccess(() -> Component.translatable("command.sellbox.pricing_opening"), false);
                            return 1;
                        }))

                .then(Commands.literal("adminshop")
                        .then(Commands.literal("edit")
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> {
                                    ShopConfig.toggleEditMode();
                                    boolean mode = ShopConfig.isEditMode();
                                    broadcastShopConfig(ctx.getSource().getServer());
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            mode ? "编辑模式已开启" : "编辑模式已关闭"), true);
                                    return 1;
                                }))
                        .then(Commands.literal("open")
                                .executes(ctx -> {
                                    if ((SDMShopIntegration.isLoaded() && SellBoxConfig.isSdmCurrencyEnabled()
                                            || VSSIntegration.isLoaded() && SellBoxConfig.isVssCurrencyEnabled())
                                            && !SellBoxConfig.isShopOverrideEnabled()) {
                                        ctx.getSource().sendFailure(Component.literal("外部经济模式下管理员商店已禁用，使用 /sellbox adminshop true 启用"));
                                        return 0;
                                    }
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                                            new ModNetwork.OpenShopScreenPacket());
                                    return 1;
                                }))
                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> {
                                    if (!(SDMShopIntegration.isLoaded() && SellBoxConfig.isSdmCurrencyEnabled()
                                            || VSSIntegration.isLoaded() && SellBoxConfig.isVssCurrencyEnabled())) {
                                        ctx.getSource().sendFailure(Component.literal("该指令仅在使用外部经济（SDMShop / ViScriptShop）时可用"));
                                        return 0;
                                    }
                                    boolean enabled = BoolArgumentType.getBool(ctx, "enabled");
                                    SellBoxConfig.setShopOverrideEnabled(enabled);
                                    broadcastShopConfig(ctx.getSource().getServer());
                                    ctx.getSource().sendSuccess(() -> Component.literal("管理员商店已" + (enabled ? "启用" : "禁用")), true);
                                    return 1;
                                })))

                .then(Commands.literal("extras")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            var src = ctx.getSource();
                            src.sendSuccess(() -> Component.literal("\u00a7e=== 扩展模块 ==="), false);
                            src.sendSuccess(() -> Component.literal("\u00a77兑换表条目: \u00a7f"
                                    + com.sellbox.mod.extras.ExtrasConfigFile.getExchangeRates().size()), false);
                            src.sendSuccess(() -> Component.literal("\u00a77兑换码数量: \u00a7f"
                                    + com.sellbox.mod.extras.ExtrasConfigFile.getRedeemCodes().size()), false);
                            src.sendSuccess(() -> Component.literal("\u00a77玩家数据条数: \u00a7f"
                                    + com.sellbox.mod.extras.ExtrasManager.loadedCount()), false);
                            src.sendSuccess(() -> Component.literal("\u00a77指令: /sellbox extras rate <物品> <价格> | rate remove <物品> | rate list | code create <码> [金币] | code remove <码> | code list | mail <玩家> <内容> | admin [on|off] | save"), false);
                            return 1;
                        })
                        .then(Commands.literal("true").executes(ctx -> toggleExtras(ctx, true)))
                        .then(Commands.literal("false").executes(ctx -> toggleExtras(ctx, false)))
                        .then(Commands.literal("admin")
                                .executes(ctx -> toggleAdmin(ctx, null))
                                .then(Commands.literal("on").executes(ctx -> toggleAdmin(ctx, true)))
                                .then(Commands.literal("off").executes(ctx -> toggleAdmin(ctx, false))))
                        .then(Commands.literal("rate")
                                .then(Commands.literal("list")
                                        .executes(ctx -> {
                                            var src = ctx.getSource();
                                            var rates = com.sellbox.mod.extras.ExtrasConfigFile.getExchangeRates();
                                            if (rates.isEmpty()) {
                                                src.sendSuccess(() -> Component.literal("\u00a77兑换表为空"), false);
                                                return 1;
                                            }
                                            src.sendSuccess(() -> Component.literal("\u00a7e=== 兑换表 ==="), false);
                                            for (var e : rates.entrySet()) {
                                                src.sendSuccess(() -> Component.literal("\u00a7f" + e.getKey()
                                                        + " \u00a77= \u00a7a" + e.getValue() + " 金币"), false);
                                            }
                                            return 1;
                                        }))
                                .then(Commands.literal("remove")
                                        .then(Commands.argument("item", StringArgumentType.string())
                                                .executes(ctx -> {
                                                    String item = StringArgumentType.getString(ctx, "item");
                                                    com.sellbox.mod.extras.ExtrasConfigFile.removeRate(item);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "\u00a7a已移除兑换项: " + item), true);
                                                    return 1;
                                                })))
                                .then(Commands.argument("item", StringArgumentType.string())
                                        .then(Commands.argument("value", IntegerArgumentType.integer(1))
                                                .executes(ctx -> {
                                                    String item = StringArgumentType.getString(ctx, "item");
                                                    int value = IntegerArgumentType.getInteger(ctx, "value");
                                                    com.sellbox.mod.extras.ExtrasConfigFile.setRate(item, value);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "\u00a7a已设置 " + item + " = " + value + " 金币/个"), true);
                                                    return 1;
                                                }))))
                        .then(Commands.literal("code")
                                .then(Commands.literal("list")
                                        .executes(ctx -> {
                                            var src = ctx.getSource();
                                            var codes = com.sellbox.mod.extras.ExtrasConfigFile.getRedeemCodes();
                                            if (codes.isEmpty()) {
                                                src.sendSuccess(() -> Component.literal("\u00a77还没有兑换码"), false);
                                                return 1;
                                            }
                                            src.sendSuccess(() -> Component.literal("\u00a7e=== 兑换码 ==="), false);
                                            for (var c : codes.values()) {
                                                String uses = c.maxUses < 0 ? "不限" : (c.uses + "/" + c.maxUses);
                                                src.sendSuccess(() -> Component.literal("\u00a7f" + c.code
                                                        + " \u00a77次数: \u00a7a" + uses
                                                        + " \u00a77金币: \u00a7a" + c.money
                                                        + " \u00a77已领: \u00a7a" + c.claimedBy.size()), false);
                                            }
                                            return 1;
                                        }))
                                .then(Commands.literal("remove")
                                        .then(Commands.argument("code", StringArgumentType.string())
                                                .executes(ctx -> {
                                                    String code = StringArgumentType.getString(ctx, "code");
                                                    com.sellbox.mod.extras.ExtrasConfigFile.removeCode(code);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "\u00a7a已删除兑换码: " + code.toUpperCase()), true);
                                                    return 1;
                                                })))
                                .then(Commands.literal("create")
                                        .then(Commands.argument("code", StringArgumentType.string())
                                                .executes(ctx -> createCode(ctx, StringArgumentType.getString(ctx, "code"), 0, -1))
                                                .then(Commands.argument("money", IntegerArgumentType.integer(0))
                                                        .executes(ctx -> createCode(ctx, StringArgumentType.getString(ctx, "code"),
                                                                IntegerArgumentType.getInteger(ctx, "money"), -1))
                                                        .then(Commands.argument("maxUses", IntegerArgumentType.integer(-1))
                                                                .executes(ctx -> createCode(ctx, StringArgumentType.getString(ctx, "code"),
                                                                        IntegerArgumentType.getInteger(ctx, "money"),
                                                                        IntegerArgumentType.getInteger(ctx, "maxUses"))))))))
                        .then(Commands.literal("mail")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("text", StringArgumentType.greedyString())
                                                .executes(ctx -> {
                                                    var target = EntityArgument.getPlayer(ctx, "player");
                                                    String text = StringArgumentType.getString(ctx, "text");
                                                    var data = com.sellbox.mod.extras.ExtrasManager.get(target.getUUID());
                                                    var mail = new com.sellbox.mod.extras.ExtrasData.Mail();
                                                    mail.title = "系统通知";
                                                    mail.content = text;
                                                    mail.kind = "admin";
                                                    mail.sender = ctx.getSource().getTextName();
                                                    data.addMail(mail);
                                                    com.sellbox.mod.extras.ExtrasManager.markDirty();
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "\u00a7a已给 " + target.getName().getString() + " 发送邮件"), true);
                                                    return 1;
                                                }))))
                        .then(Commands.literal("save")
                                .executes(ctx -> {
                                    com.sellbox.mod.extras.ExtrasConfigFile.save();
                                    com.sellbox.mod.extras.ExtrasManager.save();
                                    ctx.getSource().sendSuccess(() -> Component.literal("\u00a7a扩展数据已保存"), true);
                                    return 1;
                                })))

                .then(Commands.literal("vault")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            var src = ctx.getSource();
                            boolean loaded = com.sellbox.mod.integration.VaultIntegration.isLoaded();
                            boolean ready = com.sellbox.mod.integration.VaultIntegration.isEconomyReady();
                            src.sendSuccess(() -> Component.literal("\u00a7eVault: \u00a7f"
                                    + (loaded ? "\u00a7a已探测到 Bukkit" : "\u00a7c未探测到 Bukkit（纯 Forge 端不支持）")), false);
                            src.sendSuccess(() -> Component.literal("\u00a7eEconomy 提供者: \u00a7f"
                                    + com.sellbox.mod.integration.VaultIntegration.getProviderName()
                                    + (ready ? " \u00a7a(可用)" : " \u00a7c(不可用)")), false);
                            src.sendSuccess(() -> Component.literal("\u00a7e当前开关: \u00a7f"
                                    + (SellBoxConfig.isVaultCurrencyEnabled() ? "开启" : "关闭")
                                    + " \u00a77（/sellbox vault <true|false> 切换）"), false);
                            return 1;
                        })
                        .then(Commands.argument("value", BoolArgumentType.bool())
                                .executes(ctx -> {
                                    boolean value = BoolArgumentType.getBool(ctx, "value");
                                    if (value) {
                                        if (!com.sellbox.mod.integration.VaultIntegration.isLoaded()) {
                                            ctx.getSource().sendFailure(Component.literal(
                                                    "\u00a7c当前服务端没有 Bukkit/Vault（纯 Forge 端不支持）"));
                                            return 0;
                                        }
                                        if (!com.sellbox.mod.integration.VaultIntegration.isEconomyReady()) {
                                            ctx.getSource().sendFailure(Component.literal(
                                                    "\u00a7c没找到 Vault 的 Economy 提供者，请确认服务端已装经济插件"));
                                            return 0;
                                        }
                                        // 互斥：开 Vault 就关掉 SDM
                                        SellBoxConfig.setSdmCurrencyEnabled(false);
                                    }
                                    SellBoxConfig.setVaultCurrencyEnabled(value);
                                    var server = ctx.getSource().getServer();
                                    for (var p : server.getPlayerList().getPlayers()) {
                                        ModNetwork.sendBalanceToPlayer(p);
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "\u00a7aVault 经济已" + (value ? "启用" : "禁用") + "，余额走 "
                                                    + (value ? com.sellbox.mod.integration.VaultIntegration.getProviderName() : "SellBox内置")
                                                    + " 经济系统"), true);
                                    broadcastShopConfig(server);
                                    return 1;
                                })))

                .then(Commands.literal("blacklist")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.literal("add")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ItemStack held = player.getMainHandItem();
                                    if (held.isEmpty()) {
                                        ctx.getSource().sendFailure(Component.literal("§c手中没有物品"));
                                        return 0;
                                    }
                                    ResourceLocation id = BuiltInRegistries.ITEM.getKey(held.getItem());
                                    if (id.toString().equals("minecraft:air")) {
                                        ctx.getSource().sendFailure(Component.literal("§c手中物品无效"));
                                        return 0;
                                    }
                                    if (PlayerShopBlacklist.isBlacklisted(id)) {
                                        ctx.getSource().sendFailure(Component.literal("§c该物品已在黑名单中"));
                                        return 0;
                                    }
                                    PlayerShopBlacklist.add(id);
                                    broadcastBlacklist(ctx.getSource().getServer());
                                    ctx.getSource().sendSuccess(() -> Component.literal("§a已将 §e" + id + " §a加入黑名单"), true);
                                    return 1;
                                })
                                .then(Commands.argument("item", com.mojang.brigadier.arguments.StringArgumentType.string())
                                        .executes(ctx -> {
                                            String itemStr = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "item");
                                            ResourceLocation id = ResourceLocation.tryParse(itemStr);
                                            if (id == null) {
                                                ctx.getSource().sendFailure(Component.literal("§c无效的物品ID格式"));
                                                return 0;
                                            }
                                            if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)) {
                                                ctx.getSource().sendFailure(Component.literal("§c物品 §e" + id + " §c不存在"));
                                                return 0;
                                            }
                                            if (PlayerShopBlacklist.isBlacklisted(id)) {
                                                ctx.getSource().sendFailure(Component.literal("§c该物品已在黑名单中"));
                                                return 0;
                                            }
                                            PlayerShopBlacklist.add(id);
                                            broadcastBlacklist(ctx.getSource().getServer());
                                            ctx.getSource().sendSuccess(() -> Component.literal("§a已将 §e" + id + " §a加入黑名单"), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("item", com.mojang.brigadier.arguments.StringArgumentType.string())
                                        .executes(ctx -> {
                                            String itemStr = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "item");
                                            ResourceLocation id = ResourceLocation.tryParse(itemStr);
                                            if (id == null) {
                                                ctx.getSource().sendFailure(Component.literal("§c无效的物品ID格式"));
                                                return 0;
                                            }
                                            if (!PlayerShopBlacklist.remove(id)) {
                                                ctx.getSource().sendFailure(Component.literal("§c该物品不在黑名单中"));
                                                return 0;
                                            }
                                            broadcastBlacklist(ctx.getSource().getServer());
                                            ctx.getSource().sendSuccess(() -> Component.literal("§a已将 §e" + id + " §a从黑名单移除"), true);
                                            return 1;
                                        })))
                        .then(Commands.literal("list")
                                .executes(ctx -> {
                                    var all = PlayerShopBlacklist.getAll();
                                    if (all.isEmpty()) {
                                        ctx.getSource().sendSuccess(() -> Component.literal("§7黑名单为空"), false);
                                        return 1;
                                    }
                                    MutableComponent msg = Component.literal("§6=== 物品黑名单 (" + all.size() + ") ===\n");
                                    int i = 0;
                                    for (ResourceLocation id : all) {
                                        msg.append(Component.literal("§7" + (i + 1) + ". §e" + id + "\n"));
                                        i++;
                                    }
                                    ctx.getSource().sendSuccess(() -> msg, false);
                                    return 1;
                                })))

                .then(Commands.literal("shoplist")
                        .executes(ctx -> { sendShopList(ctx.getSource(), 1); return 1; })
                        .then(Commands.argument("page", IntegerArgumentType.integer(1))
                                .executes(ctx -> {
                                    int page = IntegerArgumentType.getInteger(ctx, "page");
                                    sendShopList(ctx.getSource(), page);
                                    return 1;
                                })))

                .then(Commands.literal("dustbin")
                        .executes(ctx -> {
                            com.sellbox.mod.extras.ExtrasSweeper.openDustbin(
                                    ctx.getSource().getPlayerOrException(), 0);
                            return 1;
                        })
                        .then(Commands.argument("index", IntegerArgumentType.integer(1, 64))
                                .executes(ctx -> {
                                    com.sellbox.mod.extras.ExtrasSweeper.openDustbin(
                                            ctx.getSource().getPlayerOrException(),
                                            IntegerArgumentType.getInteger(ctx, "index") - 1);
                                    return 1;
                                })))

                .then(Commands.literal("reload")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            SellBoxConfig.loadPricing();
                            PlayerShopConfig.load();
                            PlayerShopConfig.loadStats();
                            ShopConfig.load();
                            com.sellbox.mod.playershop.PlayerShopBlacklist.reload();
                            ModNetwork.broadcastAllPrices(ctx.getSource().getServer());
                            broadcastBlacklist(ctx.getSource().getServer());
                            broadcastAdminEdit(ctx.getSource().getServer());
                            if (net.minecraftforge.fml.loading.FMLEnvironment.dist.isClient()) {
                                com.sellbox.mod.gui.UiSkin.reload();
                            }
                            ctx.getSource().sendSuccess(
                                    () -> Component.literal("已重载所有配置"), true
                            );
                            return 1;
                        }))

                .then(Commands.literal("eco")
                        .then(Commands.literal("give").requires(source -> source.hasPermission(2))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                                .executes(ctx -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                                    SellBoxEconomy.addBalance(target, amount);
                                                    ModNetwork.sendBalanceToPlayer(target);
                                                    ctx.getSource().sendSuccess(() -> Component.literal("已给予 " + target.getName().getString() + " " + SellBoxEconomy.formatMoneyStatic(amount)), true);
                                                    return 1;
                                                }))))
                        .then(Commands.literal("set").requires(source -> source.hasPermission(2))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                                .executes(ctx -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                                    SellBoxEconomy.setBalance(target, amount);
                                                    ModNetwork.sendBalanceToPlayer(target);
                                                    ctx.getSource().sendSuccess(() -> Component.literal("已设置 " + target.getName().getString() + " 余额为 " + SellBoxEconomy.formatMoneyStatic(amount)), true);
                                                    return 1;
                                                }))))

                    .then(Commands.literal("pay")
                            .then(Commands.argument("id", StringArgumentType.word())
                                    .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.0))
                                            .executes(ctx -> {
                                                ServerPlayer from = ctx.getSource().getPlayerOrException();
                                                ServerPlayer target = findOnlineById(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                                                double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                                if (target == null) { ctx.getSource().sendFailure(Component.literal("找不到玩家")); return 0; }
                                                if (target == from) { ctx.getSource().sendFailure(Component.literal("不能给自己转账")); return 0; }
                                                if (amount <= 0.0D) { ctx.getSource().sendFailure(Component.literal("金额必须大于 0")); return 0; }
                                                if (!SellBoxEconomy.tryDeductBalanceExact(from, amount)) { ctx.getSource().sendFailure(Component.literal("余额不足")); return 0; }
                                                SellBoxEconomy.addBalanceExact(target, amount);
                                                ModNetwork.sendBalanceToPlayer(from);
                                                ModNetwork.sendBalanceToPlayer(target);
                                                ctx.getSource().sendSuccess(() -> Component.literal("已转账 " + com.sellbox.mod.util.MoneyFormat.format(amount)
                                                        + " 给 " + target.getName().getString()), true);
                                                return 1;
                                            }))))
                    .then(Commands.literal("del")
                            .requires(source -> source.hasPermission(2))
                            .then(Commands.argument("id", StringArgumentType.word())
                                    .then(Commands.argument("amount", DoubleArgumentType.doubleArg(0.0))
                                            .executes(ctx -> {
                                                ServerPlayer target = findOnlineById(ctx.getSource(), StringArgumentType.getString(ctx, "id"));
                                                double amount = DoubleArgumentType.getDouble(ctx, "amount");
                                                if (target == null) { ctx.getSource().sendFailure(Component.literal("找不到玩家")); return 0; }
                                                if (amount <= 0.0D) { ctx.getSource().sendFailure(Component.literal("金额必须大于 0")); return 0; }
                                                if (!SellBoxEconomy.tryDeductBalanceExact(target, amount)) { ctx.getSource().sendFailure(Component.literal("目标余额不足")); return 0; }
                                                ModNetwork.sendBalanceToPlayer(target);
                                                ctx.getSource().sendSuccess(() -> Component.literal("已扣除 " + target.getName().getString()
                                                        + " " + com.sellbox.mod.util.MoneyFormat.format(amount)), true);
                                                return 1;
                                            }))))
                        )


                .then(Commands.literal("rate")
                        .executes(ctx -> {
                            double mult = com.sellbox.mod.shop.MarketRateConfig.multiplier();
                            double change = com.sellbox.mod.shop.MarketRateConfig.changePercent();
                            ctx.getSource().sendSuccess(() -> Component.literal(
                                    "当前倍率: " + String.format("%.2f", mult)
                                            + "  当前波动: " + String.format("%+.2f%%", change)), false);
                            return 1;
                        }))
                .then(Commands.literal("SDMShop")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            var src = ctx.getSource();
                            boolean loaded = SDMShopIntegration.isLoaded();
                            src.sendSuccess(() -> Component.literal("§eSDMShop: §f"
                                    + (loaded ? "§a已探测" : "§c未探测到")), false);
                            src.sendSuccess(() -> Component.literal("§eAPI 版本: §f"
                                    + SDMShopIntegration.getApiVersion()), false);
                            src.sendSuccess(() -> Component.literal("§e当前开关: §f"
                                    + (SellBoxConfig.isSdmCurrencyEnabled() ? "开启" : "关闭")
                                    + " §7（/sellbox SDMShop <true|false> 切换）"), false);
                            return 1;
                        })
                        .then(Commands.argument("value", BoolArgumentType.bool())
                                .executes(ctx -> {
                                    boolean value = BoolArgumentType.getBool(ctx, "value");
                                    if (value && !SDMShopIntegration.isLoaded()) {
                                        ctx.getSource().sendFailure(Component.literal("未安装SDMShop模组，无法切换到SDMShop经济系统"));
                                        return 0;
                                    }
                                    SellBoxConfig.setSdmCurrencyEnabled(value);
                                    if (value) {
                                        SellBoxConfig.setShopOverrideEnabled(false);
                                    } else {
                                        SellBoxConfig.setShopOverrideEnabled(true);
                                    }
                                    var server = ctx.getSource().getServer();
                                    for (var p : server.getPlayerList().getPlayers()) {
                                        ModNetwork.sendBalanceToPlayer(p);
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.literal("SDMShop经济已" + (value ? "启用" : "禁用") + "，使用 " + (value ? "SDMShop" : "SellBox内置") + " 经济系统"), true);
                                    broadcastShopConfig(server);
                                    return 1;
                                })))

                .then(Commands.literal("ViScriptShop")
                        .requires(source -> source.hasPermission(2))
                        .executes(ctx -> {
                            var src = ctx.getSource();
                            boolean loaded = VSSIntegration.isLoaded();
                            src.sendSuccess(() -> Component.literal("\u00a7eViScriptShop: \u00a7f"
                                    + (loaded ? "\u00a7a已探测" : "\u00a7c未探测到")), false);
                            src.sendSuccess(() -> Component.literal("\u00a7eAPI 版本: \u00a7f"
                                    + VSSIntegration.getApiVersion()), false);
                            src.sendSuccess(() -> Component.literal("\u00a7e当前开关: \u00a7f"
                                    + (SellBoxConfig.isVssCurrencyEnabled() ? "开启" : "关闭")
                                    + " \u00a77（/sellbox ViScriptShop <true|false> 切换）"), false);
                            return 1;
                        })
                        .then(Commands.argument("value", BoolArgumentType.bool())
                                .executes(ctx -> {
                                    boolean value = BoolArgumentType.getBool(ctx, "value");
                                    if (value && !VSSIntegration.isLoaded()) {
                                        ctx.getSource().sendFailure(Component.literal("\u00a7c未探测到 ViScriptShop，无法切换到 VSS 经济系统"));
                                        return 0;
                                    }
                                    if (value) {
                                        // VSS 与 SDM 互斥
                                        SellBoxConfig.setSdmCurrencyEnabled(false);
                                        SellBoxConfig.setShopOverrideEnabled(false);
                                    } else {
                                        SellBoxConfig.setShopOverrideEnabled(true);
                                    }
                                    SellBoxConfig.setVssCurrencyEnabled(value);
                                    var server = ctx.getSource().getServer();
                                    for (var p : server.getPlayerList().getPlayers()) {
                                        ModNetwork.sendBalanceToPlayer(p);
                                    }
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "\u00a7aVSS 经济已" + (value ? "启用" : "禁用") + "，使用 "
                                                    + (value ? "ViScriptShop" : "SellBox内置") + " 经济系统"), true);
                                    broadcastShopConfig(server);
                                    return 1;
                                })))

                .then(Commands.literal("theme")
                        .executes(ctx -> {
                            var source = ctx.getSource();
                            source.sendSuccess(() -> Component.literal("§e当前主题: §f"
                                    + com.sellbox.mod.gui.GuiTheme.getCurrentDisplayName()
                                    + " §7(" + com.sellbox.mod.gui.GuiTheme.getCurrentName() + ")"), false);
                            source.sendSuccess(() -> Component.literal("§7可用主题: "
                                    + String.join(", ", com.sellbox.mod.gui.GuiTheme.getRegistry().keySet())), false);
                            source.sendSuccess(() -> Component.literal("§7使用 /sellbox theme <名称> 切换主题"), false);
                            return 1;
                        })
                        .then(Commands.argument("name", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    for (String name : com.sellbox.mod.gui.GuiTheme.getRegistry().keySet()) {
                                        builder.suggest(name);
                                    }
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    String name = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "name");
                                    var registry = com.sellbox.mod.gui.GuiTheme.getRegistry();
                                    if (!registry.containsKey(name.toLowerCase())) {
                                        ctx.getSource().sendFailure(Component.literal("§c未知主题: " + name
                                                + "，可用: " + String.join(", ", registry.keySet())));
                                        return 0;
                                    }
                                    com.sellbox.mod.gui.GuiTheme.setByName(name.toLowerCase());
                                    ctx.getSource().sendSuccess(() -> Component.literal("§a主题已切换为: §f"
                                            + com.sellbox.mod.gui.GuiTheme.getCurrentDisplayName()), true);
                                    return 1;
                                })))

                .then(Commands.literal("playershop")
                        .then(Commands.literal("edit")
                                .requires(source -> source.hasPermission(2))
                                .executes(ctx -> {
                                    ShopConfig.toggleAdminEdit();
                                    boolean enabled = ShopConfig.isAdminEditEnabled();
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            enabled ? "§a管理员编辑模式已开启" : "§a管理员编辑模式已关闭"), true);
                                    broadcastAdminEdit(ctx.getSource().getServer());
                                    return 1;
                                }))));
    }

    @SuppressWarnings("resource")
    private static void broadcastBlacklist(net.minecraft.server.MinecraftServer server) {
        var payload = new ModNetwork.SyncBlacklistPacket(
                com.sellbox.mod.playershop.PlayerShopBlacklist.getAsStringSet());
        for (var player : server.getPlayerList().getPlayers()) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
        }
    }

    private static void broadcastAdminEdit(net.minecraft.server.MinecraftServer server) {
        var payload = new ModNetwork.SyncAdminEditPacket(ShopConfig.isAdminEditEnabled());
        for (var player : server.getPlayerList().getPlayers()) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
        }
    }

    /** 开关整个扩展功能（默认开启） */
    private static int toggleExtras(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx, Boolean force) {
        boolean on = force != null ? force : !SellBoxConfig.isExtrasEnabled();
        SellBoxConfig.setExtrasEnabled(on);
        broadcastShopConfig(ctx.getSource().getServer());
        ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                on ? "§a扩展功能已开启" : "§7扩展功能已关闭"), true);
        return 1;
    }

    /** 开关扩展面板的管理员模式；不给值时按当前状态取反 */
    private static int toggleAdmin(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx, Boolean force) {
        var src = ctx.getSource();
        var player = src.getPlayer();
        if (player == null) {
            src.sendFailure(net.minecraft.network.chat.Component.literal("\u00a7c该指令只能由玩家执行"));
            return 0;
        }
        boolean on = force != null ? force : !com.sellbox.mod.extras.ExtrasServer.isAdminMode(player);
        com.sellbox.mod.extras.ExtrasServer.setAdminMode(player, on);
        src.sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                on ? "\u00a7a扩展面板管理员模式已开启" : "\u00a77扩展面板管理员模式已关闭"), false);
        return 1;
    }

    private static int createCode(com.mojang.brigadier.context.CommandContext<CommandSourceStack> ctx,
                                  String code, int money, int maxUses) {
        var c = new com.sellbox.mod.extras.ExtrasConfigFile.RedeemCode();
        c.code = code;
        c.title = code;
        c.money = money;
        c.maxUses = maxUses;
        com.sellbox.mod.extras.ExtrasConfigFile.putCode(c);
        ctx.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(
                "\u00a7a已创建兑换码 " + c.code + "（金币 " + money
                        + "，次数 " + (maxUses < 0 ? "不限" : maxUses) + "）"), true);
        return 1;
    }
}
