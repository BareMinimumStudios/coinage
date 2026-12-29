package net.bms.coinage.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.bms.coinage.client.PurseOverlay;
import net.bms.coinage.client.PursePopupClient;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractContainerScreen.class)
abstract class PurseHoverMixin {
    @ModifyReturnValue(method = "isHovering(Lnet/minecraft/world/inventory/Slot;DD)Z", at = @At("RETURN"))
    private boolean coinage$hideCoveredSlot(boolean hovered, Slot slot, double mouseX, double mouseY) {
        if (!hovered) return false;
        PurseOverlay purse = PursePopupClient.INSTANCE.active((AbstractContainerScreen<?>) (Object) this);
        return purse == null || !purse.contains(mouseX, mouseY);
    }
}
