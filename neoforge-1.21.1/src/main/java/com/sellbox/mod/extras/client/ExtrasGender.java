package com.sellbox.mod.extras.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** BIO 性别图标（卫生间标识风格）。 */
public final class ExtrasGender {
    private ExtrasGender() {}

    private static final ResourceLocation MALE =
            ResourceLocation.tryParse("sellbox:textures/gui/gender_male.png");
    private static final ResourceLocation FEMALE =
            ResourceLocation.tryParse("sellbox:textures/gui/gender_female.png");
    private static final ResourceLocation RADIO_OFF =
            ResourceLocation.tryParse("sellbox:textures/gui/gender_radio_off.png");
    private static final ResourceLocation RADIO_MALE =
            ResourceLocation.tryParse("sellbox:textures/gui/gender_radio_male.png");
    private static final ResourceLocation RADIO_FEMALE =
            ResourceLocation.tryParse("sellbox:textures/gui/gender_radio_female.png");

    public static void draw(GuiGraphics g, String gender, int x, int y, int size) {
        ResourceLocation tex = "male".equals(gender) ? MALE
                : ("female".equals(gender) ? FEMALE : null);
        if (tex != null) g.blit(tex, x, y, size, size, 0, 0, 64, 64, 64, 64);
    }

    public static void drawRadio(GuiGraphics g, String option, boolean selected, int x, int y, int size) {
        ResourceLocation tex = selected ? ("male".equals(option) ? RADIO_MALE : RADIO_FEMALE) : RADIO_OFF;
        g.blit(tex, x, y, size, size, 0, 0, 64, 64, 64, 64);
    }
}
