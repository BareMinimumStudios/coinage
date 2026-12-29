package net.bms.coinage

import net.bms.coinage.client.PurseAmountClient
import net.bms.coinage.client.PursePopupClient
import net.bms.coinage.client.PurseClient
import net.bms.coinage.client.ShopClient
import net.neoforged.fml.ModList
import net.bms.coinage.client.ShopDisplayRenderer
import net.minecraft.client.Minecraft
import net.neoforged.api.distmarker.Dist
import net.neoforged.bus.api.IEventBus
import net.neoforged.fml.common.Mod
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent
import net.neoforged.neoforge.client.event.ClientTickEvent
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent
import net.neoforged.neoforge.client.event.EntityRenderersEvent
import net.neoforged.neoforge.client.event.RenderGuiEvent
import net.neoforged.neoforge.client.event.ScreenEvent
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.client.network.ClientPacketDistributor

@Mod(value = MOD_ID, dist = [Dist.CLIENT])
class CoinageNeoForgeClient(modBus: IEventBus) {
    init {
        modBus.addListener { event: EntityRenderersEvent.RegisterRenderers ->
            event.registerBlockEntityRenderer(CoinageBlocks.shopType, ::ShopDisplayRenderer)
        }
        modBus.addListener { event: FMLClientSetupEvent -> event.enqueueWork { PurseClient.initialize(); PurseAmountClient.initialize(); ShopClient.initialize(ModList.get().isLoaded("emi")) } }
        modBus.addListener { event: RegisterKeyMappingsEvent -> event.registerCategory(PurseClient.key.category); event.register(PurseClient.key) }
        PurseAmountClient.available = { Minecraft.getInstance().connection?.hasChannel(PurseWithdrawPayloads.WITHDRAW) == true }
        PurseAmountClient.send = { ClientPacketDistributor.sendToServer(it) }
        PursePopupClient.selectionAvailable = { Minecraft.getInstance().connection?.hasChannel(PurseWithdrawPayloads.SELECTED) == true }
        PursePopupClient.selected = { ClientPacketDistributor.sendToServer(it) }
        PursePopupClient.quickAvailable = { Minecraft.getInstance().connection?.hasChannel(PurseWithdrawPayloads.QUICK) == true }
        PursePopupClient.quick = { ClientPacketDistributor.sendToServer(it) }
        ShopClient.available = { Minecraft.getInstance().connection?.hasChannel(ShopEditPayloads.EDIT) == true }
        ShopClient.send = { ClientPacketDistributor.sendToServer(it) }
        ShopEditPayloads.commissionsAvailable = { Minecraft.getInstance().connection?.hasChannel(ShopEditPayloads.COMMISSION) == true }
        ShopEditPayloads.sendCommission = { ClientPacketDistributor.sendToServer(it) }
        PurseClient.requestOpen = {
            if (Minecraft.getInstance().connection?.hasChannel(PursePayloads.OPEN) == true)
                ClientPacketDistributor.sendToServer(PursePayloads.Open())
        }
        NeoForge.EVENT_BUS.addListener { event: ClientPlayerNetworkEvent.LoggingIn ->
            PurseClient.reset()
            if (Minecraft.getInstance().connection?.hasChannel(PursePayloads.HELLO) == true)
                ClientPacketDistributor.sendToServer(PursePayloads.Hello())
        }
        NeoForge.EVENT_BUS.addListener { event: ClientPlayerNetworkEvent.LoggingOut -> PurseClient.reset() }
        NeoForge.EVENT_BUS.addListener { event: ClientTickEvent.Post -> PurseClient.tick(); PurseAmountClient.tick(); ShopClient.tick() }
        NeoForge.EVENT_BUS.addListener { event: RenderGuiEvent.Post -> PurseClient.render(event.guiGraphics) }
        NeoForge.EVENT_BUS.addListener { event: ScreenEvent.KeyPressed.Pre ->
            if (PurseClient.onScreenKeyPressed(event.screen, event.keyEvent)) event.isCanceled = true
        }
        NeoForge.EVENT_BUS.addListener { event: ScreenEvent.KeyReleased.Pre ->
            PurseClient.onScreenKeyReleased(event.keyEvent)
        }
        NeoForge.EVENT_BUS.addListener { event: ScreenEvent.Render.Post ->
            PursePopupClient.active(event.screen)?.render(event.guiGraphics, event.mouseX, event.mouseY, event.partialTick)
        }
        NeoForge.EVENT_BUS.addListener { event: ScreenEvent.MouseButtonPressed.Pre ->
            if (PursePopupClient.click(event.screen, event.mouseX, event.mouseY, event.button)) event.isCanceled = true
        }
        NeoForge.EVENT_BUS.addListener { event: ScreenEvent.Init.Post ->
            PurseClient.inventoryButtons(event.screen).forEach(event::addListener)
            PurseAmountClient.buttons(event.screen).forEach(event::addListener)
        }
    }
}
