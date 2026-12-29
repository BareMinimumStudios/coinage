"""Check the release artifacts built by the selected loader modules."""

from io import BytesIO
import json
import os
import struct
try:
    import tomllib
except ModuleNotFoundError:
    raise SystemExit("Release verification requires Python 3.11 or newer.")
from pathlib import Path
from zipfile import ZipFile


mod_id = "coinage"
studio = "pokesmells, Bare Minimum Studios"
metadata_paths = {"fabric": "fabric.mod.json", "neoforge": "META-INF/neoforge.mods.toml"}


def verify_displays(archive, target):
    assets = "assets/coinage/"
    states = json.loads(archive.read(assets + "blockstates/shop.json"))["variants"]
    models = {entry["model"] for entry in states.values()}
    models.discard("coinage:block/shop")
    if len(models) != 52:
        raise SystemExit(f"Expected 52 display finishes, found {len(models)}")
    overrides = json.loads(archive.read(assets + "models/item/shop.json"))["overrides"]
    previews = {row["predicate"]["custom_model_data"]: row["model"] for row in overrides}
    if len(previews) != len(models) or set(previews.values()) != models:
        raise SystemExit("Shop preview models differ from the available block designs")
    for style, model in previews.items():
        if states[f"facing=north,style={style}"]["model"] != model:
            raise SystemExit(f"Misaligned shop preview for style {style}")
    if target == "26.3":
        files = {name for name in archive.namelist() if name.startswith(assets + "items/display_")}
        if files != {assets + f"items/display_{style}.json" for style in previews}:
            raise SystemExit("Missing or unused shop item definition")
        for style, model in previews.items():
            definition = json.loads(archive.read(assets + f"items/display_{style}.json"))
            if definition["model"]["model"] != model:
                raise SystemExit(f"Incorrect item model for shop style {style}")

    used = set()
    while models:
        model = models.pop()
        path = assets + "models/" + model.removeprefix("coinage:") + ".json"
        if path in used:
            continue
        used.add(path)
        data = json.loads(archive.read(path))
        parent = data.get("parent", "")
        if parent.startswith("coinage:block/display/"):
            models.add(parent)
        for texture in data.get("textures", {}).values():
            if texture.startswith("coinage:block/display/"):
                used.add(assets + "textures/" + texture.removeprefix("coinage:") + ".png")
    for name in archive.namelist():
        if name.startswith((assets + "models/block/display/", assets + "textures/block/display/")):
            if name.endswith((".png", ".json")) and name not in used:
                raise SystemExit(f"Unused shop asset: {name}")


def verify(loader):
    target = os.getenv("COINAGE_TARGET", "1.21.1")
    if target not in {"1.21.1", "26.3"} or loader not in metadata_paths:
        raise SystemExit(f"Unsupported release target: {target}/{loader}")
    pins = dict(line.split("=", 1) for line in Path("targets", target + ".properties").read_text(encoding="utf-8").splitlines() if "=" in line and not line.startswith("#"))
    directory = Path("build", target, loader, "libs")
    jar = directory / f"coinage-{loader}-{pins['mod_version']}.jar"
    if not jar.is_file():
        raise SystemExit(f"Expected release JAR at {jar}.")
    with ZipFile(jar) as archive:
        entries = archive.namelist()
        names = set(entries)
        # Incremental resource copies can retain deleted sprites from an older build.
        gui = "assets/coinage/textures/gui/"
        roots = (Path("src"), Path(loader, "src"))
        expected = {
            file.relative_to(resources).as_posix()
            for root in roots for version in ("main", target)
            for resources in (root / version / "resources",)
            for file in (resources / gui).rglob("*.png")
        }
        packaged = {name for name in names if name.startswith(gui) and name.endswith(".png")}
        if packaged != expected:
            raise SystemExit(f"{loader} GUI textures differ from source. Clean and rebuild: {sorted(packaged ^ expected)}")

        if len(entries) != len(names):
            raise SystemExit(f"{loader} contains duplicate archive entries")
        required = {
            "LICENSE", "LICENSE-UPSTREAM", "NOTICE.md", metadata_paths[loader], "coinage.mixins.json",
            "net/bms/coinage/PurseLedger.class",
            "net/bms/coinage/PurseDeathDropsKt.class",
            "net/bms/coinage/PiggyBankItem.class",
            "net/bms/coinage/PiggyBankColoringRecipe.class",
            "net/bms/coinage/PiggyBankEffects.class",
            "net/bms/coinage/BankTransactions.class",
            "assets/coinage/sounds/piggy_bank_break.ogg",
            "data/coinage/recipe/piggy_bank_coloring.json",
            "net/bms/coinage/PurseMenu.class",
            "net/bms/coinage/PurseTransactions.class",
            "net/bms/coinage/MerchantPayments.class",
            "net/bms/coinage/MerchantBagPricing.class",
            "net/bms/coinage/mixin/MerchantBagPricingMixin.class",
            "net/bms/coinage/mixin/VillagerBagDiscountMixin.class",
            "net/bms/coinage/mixin/MerchantPaymentsMixin.class",
            "net/bms/coinage/CoinageCreative.class",
            "net/bms/coinage/ShopEntity.class",
            "net/bms/coinage/ExplorerMaps.class",
            "data/c/tags/worldgen/structure/on_woodland_explorer_maps.json",
            "data/c/tags/worldgen/structure/end_cities.json",
            "net/bms/coinage/ShopOffer.class",
            "net/bms/coinage/ShopClickGuard.class",
            "net/bms/coinage/ShopEditing.class",
            "net/bms/coinage/ShopEditPayloads.class",
            "net/bms/coinage/ShopEditorData.class",
            "net/bms/coinage/client/ShopClient.class",
            "net/bms/coinage/client/ShopEditScreen.class",
            "net/bms/coinage/mixin/ShopClickGuardMixin.class",
            "net/bms/coinage/CurrencyInteractions.class",
            "net/bms/coinage/CurrencyPayment.class",
            "net/bms/coinage/mixin/ItemStackCountMixin.class",
            "net/bms/coinage/mixin/StackSizeComponentMixin.class",
            "net/bms/coinage/mixin/ContainerStackLimitMixin.class",
            "net/bms/coinage/EconomyConfig.class",
            "net/bms/coinage/ChestLootConfig.class",
            "net/bms/coinage/ChestCurrencyLoot.class",
            "net/bms/coinage/SetMoneyFunction.class",
            "data/coinage/advancement/recipes/shop.json",
            "data/coinage/advancement/recipes/contract.json",
            "data/coinage/recipe/contract.json",
            "assets/coinage/models/item/contract.json",
            "assets/coinage/textures/item/contract.png",
            "assets/coinage/font/shop_alerts.json",
            "assets/coinage/textures/gui/payment_warning.png",
            "assets/coinage/textures/gui/stock_warning.png",
            "assets/coinage/textures/gui/low_warning.png",
            "data/coinage/tags/item/coins.json",
            "data/coinage/tags/entity_type/currency_drops.json",
            "data/coinage/tags/block/piggy_banks.json",
            "data/minecraft/tags/block/mineable/pickaxe.json",
            "data/minecraft/tags/block/needs_stone_tool.json",
            "assets/coinage/textures/gui/purse_panel.png",
            "assets/coinage/font/purse_coins.json",
        }
        required.update("net/bms/coinage/" + name + ".class" for name in (
            "PurseWithdrawal", "PurseWithdrawPayloads", "PurseSelection", "client/PurseAmountClient", "client/PurseAmountScreen",
            "client/PursePopupClient", "client/PurseOverlay", "client/ShopTips", "client/PurseDraw", "CurrencyTooltip",
            "client/ShopDisplayRenderer", "client/SignContractScreen", "client/BalanceHudKt",
            "mixin/ContainerScreenAccessor", "mixin/CreativeScreenAccessor", "mixin/PurseHoverMixin",
            "ShopStock", "TradeCatalog", "TradeDefinition", "TradePlatform", "TradeSpecializations", "MerchantCommands",
            "PurseSync", "PursePayloads", "PurseClientConfig", "ClientPurseState", "client/PurseClient",
            "CoinageFabric" if loader == "fabric" else "CoinageNeoForge",
            "CoinageFabricClient" if loader == "fabric" else "CoinageNeoForgeClient",
            "CoinageFabricNetwork" if loader == "fabric" else "CoinageNeoForgeNetwork",
            "ShopFabricAutomation" if loader == "fabric" else "ShopNeoForgeAutomation"
        ))
        if missing := required - names:
            raise SystemExit(f"{loader} is missing {', '.join(sorted(missing))}")
        mixin_files = {"coinage.mixins.json": {"CoinPickupMixin", "CoinBundleMixin"}}
        if loader == "fabric":
            optional_file = "coinage.fabric.mixins.json"
            mixin_files[optional_file] = set()
            optional_config = json.loads(archive.read(optional_file))
            plugin = "net.bms.coinage.FabricCompatibilityMixins"
            optional_classes = {
                plugin.replace(".", "/") + ".class",
                "net/bms/coinage/mixin/YigdInventoryMixin.class",
            }
            if optional_config.get("plugin") != plugin or optional_config.get("mixins") or not optional_classes <= names:
                raise SystemExit("Fabric must conditionally register its packaged grave compatibility mixin")
            fabric_metadata = json.loads(archive.read(metadata_paths[loader]))
            if set(fabric_metadata["mixins"]) != set(mixin_files):
                raise SystemExit("Fabric must register its shared and optional mixin configurations")
        for file, required_mixins in mixin_files.items():
            mixin_config = json.loads(archive.read(file))
            if missing := required_mixins - set(mixin_config.get("mixins", [])):
                raise SystemExit(f"{loader} is missing server-side hooks in {file}: {', '.join(sorted(missing))}")
            if mixin_config["compatibilityLevel"] != f"JAVA_{pins['java_version']}":
                raise SystemExit(f"{loader} has the wrong Java compatibility in {file}")
            mixin_root = mixin_config["package"].replace(".", "/")
            mixin_classes = {f"{mixin_root}/{name}.class" for side in ("mixins", "client", "server")
                             for name in mixin_config.get(side, [])}
            if missing := mixin_classes - names:
                raise SystemExit(f"{loader} is missing declared mixins: {', '.join(sorted(missing))}")
        forbidden = ("io/wispforest/", "org/ladysnake/cca/", "dev/onyxstudios/cca/",
                     "redempt/crunch/", "net/bms/coinage/internal/crunch/")
        if any(name.startswith(forbidden) for name in names):
            raise SystemExit(f"{loader} contains a removed or unpacked runtime dependency")
        if loader == "fabric":
            declared = json.loads(archive.read(metadata_paths[loader])).get("jars", [])
            crunch_jars = [entry["file"] for entry in declared if Path(entry["file"]).name.startswith("Crunch-")]
        else:
            declared = json.loads(archive.read("META-INF/jarjar/metadata.json"))["jars"]
            crunch_jars = [
                entry["path"] for entry in declared
                if entry["identifier"] == {"group": "com.github.boxbeam", "artifact": "Crunch"}
            ]
        if len(crunch_jars) != 1 or crunch_jars[0] not in names:
            raise SystemExit(f"{loader} must declare and bundle one Crunch jar")
        with ZipFile(BytesIO(archive.read(crunch_jars[0]))) as crunch:
            if "redempt/crunch/Crunch.class" not in crunch.namelist():
                raise SystemExit(f"{loader} has an invalid nested Crunch jar")
        expected_major = int(pins["java_version"]) + 44
        for name in sorted(names):
            if name.startswith("net/bms/coinage/") and name.endswith(".class") and not name.startswith("net/bms/coinage/internal/"):
                header = archive.read(name)[:8]
                if header[:4] != b"\xca\xfe\xba\xbe" or struct.unpack(">H", header[6:8])[0] != expected_major:
                    raise SystemExit(f"Wrong Java class version in {name}")
            if name.endswith(".json") and name.startswith(("assets/coinage/", "data/coinage/")):
                json.loads(archive.read(name))
        woodland_tag = "minecraft:on_woodland_mansion_maps" if target == "26.3" else "minecraft:on_woodland_explorer_maps"
        expected_tags = {
            "on_woodland_explorer_maps": ["#" + woodland_tag],
            "end_cities": ["minecraft:end_city"],
        }
        for tag, values in expected_tags.items():
            path = f"data/c/tags/worldgen/structure/{tag}.json"
            if json.loads(archive.read(path)) != {"replace": False, "values": values}:
                raise SystemExit(f"Incorrect shared structure tag for {target}: {tag}")
        verify_displays(archive, target)

        def check_model_references(value, source):
            if isinstance(value, dict):
                for key, entry in value.items():
                    if key in {"parent", "model"} and isinstance(entry, str) and entry.startswith("coinage:"):
                        expected = "assets/coinage/models/" + entry.split(":", 1)[1] + ".json"
                        if expected not in names:
                            raise SystemExit(f"Missing model {entry} referenced by {source}")
                    if key == "textures" and isinstance(entry, dict):
                        for texture in entry.values():
                            if isinstance(texture, str) and texture.startswith("coinage:"):
                                expected = "assets/coinage/textures/" + texture.split(":", 1)[1] + ".png"
                                if expected not in names:
                                    raise SystemExit(f"Missing texture {texture} referenced by {source}")
                    check_model_references(entry, source)
            elif isinstance(value, list):
                for entry in value:
                    check_model_references(entry, source)

        for name in sorted(names):
            if name.startswith("assets/coinage/") and name.endswith(".json"):
                check_model_references(json.loads(archive.read(name)), name)
        for notice in ("LICENSE", "LICENSE-UPSTREAM", "NOTICE.md"):
            packaged = archive.read(notice).replace(b"\r\n", b"\n")
            if packaged != Path(notice).read_bytes().replace(b"\r\n", b"\n"):
                raise SystemExit(f"{loader} contains a stale {notice}")
        purse_texture = archive.read("assets/coinage/textures/gui/purse_widget.png")
        if purse_texture[:8] != b"\x89PNG\r\n\x1a\n" or struct.unpack(">II", purse_texture[16:24]) != (128, 64):
            raise SystemExit("Missing or invalid original purse widget texture")
        panel_path = "assets/coinage/textures/gui/purse_panel.png"
        panel_texture = archive.read(panel_path)
        if panel_texture != Path("src/main/resources", panel_path).read_bytes():
            raise SystemExit(f"{loader} contains a stale purse panel texture")
        if panel_texture[:8] != b"\x89PNG\r\n\x1a\n" or struct.unpack(">II", panel_texture[16:24]) != (64, 128):
            raise SystemExit("Invalid purse panel texture dimensions")
        tiers = {"bronze", "silver", "gold", "platinum"}
        font_providers = json.loads(archive.read("assets/coinage/font/purse_coins.json"))["providers"]
        font_files = {provider["file"] for provider in font_providers if provider["type"] == "bitmap"}
        if font_files != {f"coinage:item/{tier}_coin.png" for tier in tiers}:
            raise SystemExit("Purse tooltip font must use all four coin item sprites")
        coins_tag = json.loads(archive.read("data/coinage/tags/item/coins.json"))
        if coins_tag["replace"] or set(coins_tag["values"]) != {f"coinage:{tier}_coin" for tier in tiers}:
            raise SystemExit("Coin tag must include all four denominations")
        shop_advancement = json.loads(archive.read("data/coinage/advancement/recipes/shop.json"))
        recipe_field = "recipes" if target == "26.3" else "recipe"
        if (shop_advancement["criteria"]["has_recipe"]["conditions"] != {recipe_field: "coinage:shop"}
                or shop_advancement["rewards"]["recipes"] != ["coinage:shop"]
                or shop_advancement["criteria"]["has_coin"]["conditions"]["items"] != [{"items": "#coinage:coins"}]):
            raise SystemExit(f"Invalid shop recipe unlock for {target}")
        for tier in tiers:
            for suffix in ("", "_0", "_1", "_2", "_3"):
                texture = f"assets/coinage/textures/item/{tier}_coin{suffix}.png"
                if texture not in names:
                    raise SystemExit(f"Missing coin sprite: {texture}")
                png = archive.read(texture)
                if png[:8] != b"\x89PNG\r\n\x1a\n" or struct.unpack(">II", png[16:24]) != (16, 16):
                    raise SystemExit(f"Coin sprite must preserve the original 16x16 grid: {texture}")
        model_root = "assets/coinage/items/" if target == "26.3" else "assets/coinage/models/item/"
        coin_models = {name[len(model_root):-len("_coin.json")] for name in names if name.startswith(model_root) and name.endswith("_coin.json")}
        if coin_models != tiers:
            raise SystemExit(f"Unexpected currency tiers: {sorted(coin_models)}")
        profiles = [name for name in names if name.startswith("data/coinage/villager_trades/") and name.endswith(".json")]
        definitions = sum(len(level) for name in profiles for level in json.loads(archive.read(name))["trades"].values())
        if len(profiles) != 14 or definitions != 272:
            raise SystemExit(f"Incomplete default merchant catalog: {len(profiles)} profiles / {definitions} trades")
        cartographer = json.loads(archive.read("data/coinage/villager_trades/cartographer.json"))
        ocean_tag = "minecraft:on_ocean_monument_maps" if target == "26.3" else "minecraft:on_ocean_explorer_maps"
        if cartographer["trades"]["apprentice"][1]["tag"] != ocean_tag:
            raise SystemExit(f"Incorrect ocean map destination tag for {target}")
        metadata = archive.read(metadata_paths[loader]).decode("utf-8")
        if "${" in metadata:
            raise SystemExit(f"Unexpanded metadata in {loader}")
        if loader == "fabric":
            mod = json.loads(metadata)
            expected = {"fabricloader", "fabric-api", "minecraft", "java", "fabric-language-kotlin", "fzzy_config"}
            if mod["id"] != mod_id or mod["name"] != "Coinage" or mod["license"] != "BML-1.1" or mod["authors"] != studio.split(", ") or set(mod["depends"]) != expected:
                raise SystemExit("Unexpected Fabric metadata")
            if mod["version"] != pins["mod_version"] or mod["depends"]["minecraft"] != target or mod["depends"]["java"] != ">=" + pins["java_version"]:
                raise SystemExit("Fabric version constraints do not match the selected target")
            for side, entrypoint in (("main", "CoinageFabric"), ("client", "CoinageFabricClient")):
                if mod.get("entrypoints", {}).get(side) != [{"adapter": "kotlin", "value": "net.bms.coinage." + entrypoint}]:
                    raise SystemExit(f"Incorrect Fabric {side} entrypoint")
        else:
            mod = tomllib.loads(metadata)
            if mod["modLoader"] != "kotlinforforge" or mod["license"] != "BML-1.1":
                raise SystemExit("Incorrect NeoForge Kotlin loader or license")
            declaration = mod["mods"]
            if len(declaration) != 1 or declaration[0]["modId"] != mod_id or declaration[0]["displayName"] != "Coinage" or declaration[0]["authors"] != studio or declaration[0]["version"] != pins["mod_version"]:
                raise SystemExit("Unexpected NeoForge metadata")
            dependencies = {entry["modId"]: entry for entry in mod["dependencies"][mod_id]}
            if set(dependencies) != {"neoforge", "minecraft", "fzzy_config"} or dependencies["minecraft"]["versionRange"] != f"[{target}]":
                raise SystemExit("Unexpected NeoForge runtime dependencies")
            if any(entry["type"] != "required" or entry["side"] != "BOTH" for entry in dependencies.values()):
                raise SystemExit("Incorrect NeoForge dependency requirements")
    print(f"Verified {jar}")


if __name__ == "__main__":
    selected = os.getenv("RELEASE_LOADER")
    for target in (selected,) if selected else metadata_paths:
        verify(target)
