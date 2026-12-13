package net.bms.coinage

import com.google.gson.JsonObject
import com.mojang.serialization.JsonOps
import io.netty.buffer.Unpooled
import net.minecraft.SharedConstants
import net.minecraft.core.RegistryAccess
import net.minecraft.server.Bootstrap
import net.minecraft.network.RegistryFriendlyByteBuf
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class PiggyBankColoringRecipeTest {
    @Test
    fun loadedRecipeSurvivesNetworkSyncAfterReload() {
        SharedConstants.tryDetectVersion()
        Bootstrap.bootStrap()
        val serializer = PiggyBankColoringRecipe.SERIALIZER
        val buffer = RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY)
        try {
            repeat(2) {
                val recipe = serializer.codec().codec().parse(JsonOps.INSTANCE, JsonObject()).getOrThrow()
                serializer.streamCodec().encode(buffer, recipe)
                assertSame(recipe, serializer.streamCodec().decode(buffer))
            }
        } finally {
            buffer.release()
        }
    }
}
