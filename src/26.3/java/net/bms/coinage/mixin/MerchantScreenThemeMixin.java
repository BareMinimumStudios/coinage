package net.bms.coinage.mixin;

import net.bms.coinage.client.MerchantTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.resources.Identifier;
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
    @Shadow @Final private static Identifier SCROLLER_DISABLED_SPRITE;
    @Shadow private int shopItem;
    @Shadow private int scrollOff;

    @Redirect(method = "extractBackground", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
    private void coinage$woodPanel(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier texture, int x, int y, float u, float v,
                                   int width, int height, int atlasWidth, int atlasHeight) {
        MerchantTheme.background(graphics, ((MerchantScreen) (Object) this).getMenu(),
            x, y, width, height, shopItem, scrollOff);
    }

    @Redirect(method = "extractScroller", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void coinage$merchantThumb(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
        MerchantTheme.scrollbarThumb(graphics, x, y, width, height, !SCROLLER_DISABLED_SPRITE.equals(sprite));
    }

    @ModifyArg(method = "extractLabels", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V"),
        index = 4)
    private int coinage$lightLabel(int original) {
        return 0xFFFFF0DD;
    }

    @Inject(method = "extractLabels", at = @At("TAIL"))
    private void coinage$tradeLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo callback) {
        MerchantTheme.labels(graphics, ((MerchantScreen) (Object) this).getMenu(), shopItem);
    }
}
