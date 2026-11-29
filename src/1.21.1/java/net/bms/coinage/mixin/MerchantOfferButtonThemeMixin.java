package net.bms.coinage.mixin;

import net.bms.coinage.client.MerchantTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(targets = "net.minecraft.client.gui.screens.inventory.MerchantScreen$TradeOfferButton")
abstract class MerchantOfferButtonThemeMixin extends AbstractWidget {
    private MerchantOfferButtonThemeMixin(int x, int y, int width, int height, Component label) {
        super(x, y, width, height, label);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (isHoveredOrFocused()) {
            MerchantTheme.highlightOffer(graphics, getX(), getY(), getWidth(), getHeight());
        }
    }
}
