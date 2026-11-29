package net.bms.coinage.mixin;

import net.bms.coinage.client.MerchantTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MerchantScreen.class)
abstract class MerchantScreenThemeMixin {
    @Shadow @Final private static ResourceLocation SCROLLER_DISABLED_SPRITE;
    @Shadow private int shopItem;
    @Shadow int scrollOff;

    @Redirect(method = "renderBg", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIFFIIII)V"))
    private void coinage$woodPanel(GuiGraphics graphics, ResourceLocation texture, int x, int y, int z, float u, float v,
                                   int width, int height, int atlasWidth, int atlasHeight) {
        MerchantTheme.background(graphics, ((MerchantScreen) (Object) this).getMenu(),
            x, y, width, height, shopItem, scrollOff);
    }

    @Redirect(method = "renderScroller", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIII)V"))
    private void coinage$merchantThumb(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int z, int width, int height) {
        MerchantTheme.scrollbarThumb(graphics, x, y, width, height, !SCROLLER_DISABLED_SPRITE.equals(sprite));
    }

    @ModifyArg(method = "renderLabels", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I"),
        index = 4)
    private int coinage$lightLabel(int original) {
        return 0xFFFFF0DD;
    }

    @Inject(method = "renderLabels", at = @At("TAIL"))
    private void coinage$tradeLabels(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo callback) {
        MerchantTheme.labels(graphics, ((MerchantScreen) (Object) this).getMenu(), shopItem);
    }
}
