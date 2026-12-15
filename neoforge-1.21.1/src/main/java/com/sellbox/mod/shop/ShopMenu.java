package com.sellbox.mod.shop;

import com.sellbox.mod.network.ModPayloads;
import com.sellbox.mod.registry.ModMenuTypes;
import com.sellbox.mod.shop.network.ShopDataPayload;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class ShopMenu extends AbstractContainerMenu {
    private final Player player;
    private String currentCategory = "";

    public ShopMenu(int id, Inventory playerInv, FriendlyByteBuf buf) {
        super(ModMenuTypes.SHOP.get(), id);
        this.player = playerInv.player;
    }

    public ShopMenu(int id, Inventory playerInv) {
        super(ModMenuTypes.SHOP.get(), id);
        this.player = playerInv.player;
    }

    public String getCurrentCategory() { return currentCategory; }

    public void openCategory(String category) {
        currentCategory = category;
        List<ShopEntry> entries = ShopConfig.getCategory(category);

        if (player instanceof ServerPlayer serverPlayer) {
            int balance = SellBoxEconomy.getBalance(serverPlayer);
            PacketDistributor.sendToPlayer(serverPlayer, new ShopDataPayload(
                    category, entries != null ? entries : List.of(), balance,
                    ShopConfig.getCategoryNames(),
                    com.sellbox.mod.shop.TradeLimitTracker.snapshotUsed(entries, category, serverPlayer.getUUID())));
        }
    }

    public void handleTrade(ShopEntry entry, int quantity) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;

        long totalPriceCents = com.sellbox.mod.util.MoneyFormat.toCents(entry.price()) * quantity;

        if ("barter".equals(entry.entryType()) && entry.barterItemId() != null) {
            int offerQtyPerUnit = Math.max(1, entry.barterItemQty());
            int goodsQtyPerUnit = Math.max(1, entry.quantity());
            int needOffer = offerQtyPerUnit * quantity;
            ItemStack offerTemplate = entry.createBarterOfferStack();
            net.minecraft.world.item.Item offerItem = offerTemplate.getItem();
            int available = 0;
            for (ItemStack stack : serverPlayer.getInventory().items) {
                if (!stack.isEmpty() && stack.is(offerItem)) available += stack.getCount();
            }
            int actualOffer = Math.min(needOffer, available);
            if (actualOffer <= 0) return;
            int actualUnits = actualOffer / offerQtyPerUnit;
            int actualGiveOffer = actualUnits * offerQtyPerUnit;
            int toRemove = actualGiveOffer;
            for (ItemStack stack : serverPlayer.getInventory().items) {
                if (toRemove <= 0) break;
                if (!stack.isEmpty() && stack.is(offerItem)) {
                    int r = Math.min(toRemove, stack.getCount());
                    stack.shrink(r);
                    toRemove -= r;
                }
            }
            ItemStack goodsStack = entry.createStack();
            if (!entry.customName().isEmpty()) {
                goodsStack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                        net.minecraft.network.chat.Component.literal(entry.customName()));
            }
            int maxGoodsStack = goodsStack.getMaxStackSize();
            int toGiveGoods = actualUnits * goodsQtyPerUnit;
            while (toGiveGoods > 0) {
                int chunk = Math.min(toGiveGoods, maxGoodsStack);
                serverPlayer.getInventory().placeItemBackInInventory(goodsStack.copyWithCount(chunk));
                toGiveGoods -= chunk;
            }
            int excessOffer = actualOffer - actualGiveOffer;
            if (excessOffer > 0) {
                serverPlayer.getInventory().placeItemBackInInventory(offerTemplate.copyWithCount(excessOffer));
            }
            return;
        }

        if ("command".equals(entry.entryType())) {
            if (!SellBoxEconomy.tryDeductBalanceCents(serverPlayer, totalPriceCents)) return;
            ModPayloads.sendBalanceToPlayer(serverPlayer);
            if (entry.requireOp()) {
                serverPlayer.getServer().getCommands().performPrefixedCommand(
                        serverPlayer.getServer().createCommandSourceStack().withPermission(4),
                        entry.extraData()
                );
            } else {
                serverPlayer.getServer().getCommands().performPrefixedCommand(
                        serverPlayer.createCommandSourceStack(),
                        entry.extraData()
                );
            }
            return;
        }

        if ("xp".equals(entry.entryType())) {
            if (!SellBoxEconomy.tryDeductBalanceCents(serverPlayer, totalPriceCents)) return;
            ModPayloads.sendBalanceToPlayer(serverPlayer);
            int xpPerBottle;
            try { xpPerBottle = Integer.parseInt(entry.extraData()); } catch (NumberFormatException e) { return; }
            int totalXp = xpPerBottle * quantity;
            serverPlayer.giveExperiencePoints(totalXp);
            return;
        }

        if (entry.tradeType() == ShopEntry.TradeType.BUY) {
            if (!SellBoxEconomy.tryDeductBalanceCents(serverPlayer, totalPriceCents)) return;
            ModPayloads.sendBalanceToPlayer(serverPlayer);
            ItemStack template = entry.createStack();
            int totalItems = quantity * entry.quantity();
            if (!entry.customName().isEmpty()) {
                template.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                        net.minecraft.network.chat.Component.literal(entry.customName()));
            }
            int maxStack = template.getMaxStackSize();
            while (totalItems > 0) {
                int chunk = Math.min(totalItems, maxStack);
                serverPlayer.getInventory().placeItemBackInInventory(template.copyWithCount(chunk));
                totalItems -= chunk;
            }
        } else if (entry.tradeType() == ShopEntry.TradeType.SELL) {
            int qtyPerUnit = Math.max(1, entry.quantity());
            int needed = quantity * qtyPerUnit;
            int available = 0;
            var access = serverPlayer.registryAccess();
            for (ItemStack stack : serverPlayer.getInventory().items) {
                if (!stack.isEmpty() && entry.matchesStack(stack, access)) {
                    available += stack.getCount();
                }
            }
            int toSell = Math.min(needed, available);
            if (toSell <= 0) return;
            int toRemove = toSell;
            for (ItemStack stack : serverPlayer.getInventory().items) {
                if (toRemove <= 0) break;
                if (!stack.isEmpty() && entry.matchesStack(stack, access)) {
                    int r = Math.min(toRemove, stack.getCount());
                    stack.shrink(r);
                    toRemove -= r;
                }
            }
            int actualQty = toSell / qtyPerUnit;
            double earnedExact = entry.price() * actualQty;
            long earnedCents = com.sellbox.mod.util.MoneyFormat.toCents(earnedExact);
            if (earnedCents > 0) {
                SellBoxEconomy.addBalanceCents(serverPlayer, earnedCents);
                ModPayloads.sendBalanceToPlayer(serverPlayer);
            }
            com.sellbox.mod.extras.ExtrasMailbox.record(serverPlayer, "sale",
                    com.sellbox.mod.extras.ExtrasMailbox.SRC_SHOP, entry.itemId().toString(),
                    actualQty * qtyPerUnit, earnedCents);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }
}
