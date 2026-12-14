package com.sellbox.mod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;

/** SellBox 界面音效统一入口。 */
public final class SoundUtil {
    private SoundUtil() {
    }

    /** 所有按钮统一：紫水晶簇放置音效 */
    public static void buttonClick() {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.playSound(SoundEvents.AMETHYST_CLUSTER_PLACE, 0.35F, 1.15F);
        }
    }

    /** 点击商品：紫水晶簇破坏音效 */
    public static void productClick() {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.4F, 1.1F);
        }
    }

    /** 生存背包打开商店：木桶打开音效 */
    public static void openShop() {
        var player = Minecraft.getInstance().player;
        if (player != null) {
            player.playSound(SoundEvents.BARREL_OPEN, 0.7F, 1.0F);
        }
    }
}
