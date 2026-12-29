package net.bms.coinage.mixin;

import java.util.BitSet;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ToastComponent.class)
public interface ToastSlotsAccessor {
    @Accessor("occupiedSlots") BitSet coinage$getOccupiedSlots();
}
