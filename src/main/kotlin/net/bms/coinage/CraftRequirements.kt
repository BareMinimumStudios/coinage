package net.bms.coinage

import com.mojang.serialization.JsonOps
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.item.BowItem
import net.minecraft.world.item.CrossbowItem
import net.minecraft.world.item.ItemStack

// Only compare the properties the buyer selected. Maker, reforge history, luck and
// recipe rolls stay on the delivered item and never form part of a quality rule.
internal object CraftRequirements {
    private val grades = listOf("rough", "serviceable", "fine", "superior", "masterwork")
    private val qualities = listOf("ruined", "poor", "crude", "standard", "refined", "superior", "masterwork")
    private val vessels = setOf("tonic", "antidote", "salve", "tincture", "medicinal_tea", "spirit", "infusion",
        "oil", "teacup", "tea_glass", "jug")
    private val recipeId = Regex("[a-z0-9_.-]+:[a-z0-9_./-]+")
    private val forge by lazy { BuiltInRegistries.ITEM.keySet().any { it.namespace == "temperandtang" } }
    private val remedies by lazy { BuiltInRegistries.DATA_COMPONENT_TYPE.keySet().any { it.toString() == "rootandremedy:batch" } }

    fun options(stack: ItemStack): Map<String, List<String>> {
        val key = BuiltInRegistries.ITEM.getKey(stack.item)
        if (key.namespace == "rootandremedy" && key.path in vessels && remedies)
            return mapOf("quality" to qualities.drop(1), "recipe" to emptyList())
        if (!stack.isDamageableItem || !forge) return emptyMap()
        val kind = key.path.substringAfterLast('_')
        val crossbow = stack.item is CrossbowItem || kind == "crossbow"
        if (crossbow || stack.item is BowItem || kind == "bow") return buildMap {
            put("bow", emptyList())
            put("bow_trait", listOf("uncommon", "rare", "exceptional"))
            if (crossbow) put("fittings", listOf("ratchet_lock:3"))
        }
        val armor = kind in setOf("helmet", "chestplate", "leggings", "boots")
        val tool = kind in setOf("axe", "pickaxe", "shovel", "hoe")
        val shield = kind == "shield"
        val weapon = kind in setOf("sword", "axe", "mace", "trident", "spear", "dagger", "blade", "hammer", "greatsword")
        if (!armor && !tool && !shield && !weapon) return emptyMap()
        return buildMap {
            put("grade", grades)
            put("trait", when {
                shield -> listOf("sturdy", "banded", "staunch", "bulwark")
                armor -> listOf("sturdy", "reinforced", "supple", "riveted", "featherlight", "adamant")
                tool -> listOf("sturdy", "industrious", "balanced", "well_made", "tireless", "earthshaper")
                else -> listOf("sturdy", "honed", "balanced", "nimble", "heavy", "peerless")
            })
            val geometry = buildList {
                if (weapon) add("keen:5")
                if (tool) add("optimized:5")
                if (weapon && !tool) addAll(listOf("precision_dressing:3", "hardened_point:4"))
                if (kind == "sword") add("beveled_edge:3")
            }
            if (geometry.isNotEmpty()) put("geometry", geometry)
            put("treatment", buildList {
                add("tempered:3")
                if (armor) addAll(listOf("plated:4", "refractory_lining:4", "shock_padding:4", "angled_plating:4", "spiked_plating:3"))
            })
            val fittings = buildList {
                if (weapon) add("weighted:2")
                if (weapon || armor) add("lightened:1")
                when (kind) {
                    "boots" -> addAll(listOf("cushioned:4", "hydrodynamic_fins:3", "insulated_soles:2", "reinforced_treads:3"))
                    "helmet" -> addAll(listOf("diving_apparatus:3", "divers_visor:1"))
                    "leggings" -> add("silent_stitching:3")
                    "mace" -> add("rebound_head:3")
                }
            }
            if (fittings.isNotEmpty()) put("fittings", fittings)
        }
    }

    fun valid(stack: ItemStack, rules: Map<String, String>): Boolean {
        if (rules.isEmpty()) return true
        val options = options(stack)
        return rules.all { (key, value) ->
            val choices = options[key] ?: return@all false
            when (key) {
                "recipe" -> value.length <= 80 && recipeId.matches(value)
                "bow" -> value.toIntOrNull() in 1..100
                "geometry", "fittings", "treatment" -> choices.any {
                    it.substringBefore(':') == value.substringBefore(':') &&
                        value.substringAfter(':', "").toIntOrNull() in 1..it.substringAfter(':').toInt()
                }
                else -> value in choices
            }
        }
    }

    private fun meets(order: List<String>, actual: String, required: String): Boolean {
        val minimum = order.indexOf(required)
        return minimum >= 0 && order.indexOf(actual) >= minimum
    }

    fun matches(stack: ItemStack, rules: Map<String, String>): Boolean {
        if (rules.isEmpty()) return true
        if ("quality" in rules || "recipe" in rules) {
            val component = stack.components.firstOrNull {
                BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(it.type()).toString() == "rootandremedy:batch"
            } ?: return false
            val batch = component.encodeValue(JsonOps.INSTANCE).result().orElse(null)?.takeIf { it.isJsonObject }
                ?.asJsonObject ?: return false
            val index = batch.get("quality")?.toString()?.toIntOrNull() ?: return false
            val quality = qualities.getOrNull(index) ?: return false
            return rules.all { (key, value) ->
                when (key) {
                    "quality" -> meets(qualities, quality, value)
                    "recipe" -> batch.get("recipe")?.asString == value
                    else -> false
                }
            }
        }
        val data = stack.get(DataComponents.CUSTOM_DATA)?.copyTag() ?: return false
        val root = data.child("temperandtang")
        val bow = data.child("temperandtang:bowyer")
        return rules.all { (key, value) ->
            when (key) {
                "grade" -> {
                    val grade = root.child("craftsmanship").stringValue("grade").lowercase()
                    meets(grades, if (grade == "exceptional") "masterwork" else grade, value)
                }
                "trait" -> root.stringValue("trait") == value
                "bow" -> bow.intValue("quality") in (value.toIntOrNull() ?: return false)..100
                "bow_trait" -> bow.stringValue("trait") == value
                "geometry", "fittings", "treatment" -> {
                    val finish = root.child("finishes").child(key)
                    val rank = value.substringAfter(':').toIntOrNull() ?: return false
                    val id = value.substringBefore(':')
                    if (root.contains("finishes")) finish.stringValue("id") == id && finish.intValue("rank") >= rank
                    else rank == 1 && root.stringValue("finish") == id
                }
                else -> false
            }
        }
    }
}
