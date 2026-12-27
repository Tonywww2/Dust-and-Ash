// Turns the shared resources, which have the format of Forge 1.20.1, into those of the NeoForge version that is built.
// build-neoforge.gradle.kts applies it; docs/MULTIVERSION.md explains it.
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.language.jvm.tasks.ProcessResources

val minecraft = property("deps.minecraft").toString()
val packFormats = property("vers.packFormat").toString().split("..")

/** 26.1 and later: short ingredients, item definitions, equipment models and other folders for GeckoLib. */
val modern = minecraft.substringBefore('.').toInt() >= 26
val namespace = "dustandash"

// ---- names -----------------------------------------------------------------------------------------------------------

/** Vanilla items that got another name after 1.20.1. */
val renamedItems = buildMap {
    put("minecraft:grass", "minecraft:short_grass")
    put("minecraft:scute", "minecraft:turtle_scute")
    if (modern) put("minecraft:chain", "minecraft:iron_chain")
}

/** Common tags that have another name than on Forge. The others only move from "forge" to "c". */
val renamedTags = mapOf(
    "cobblestone" to "cobblestones",
    "glass" to "glass_blocks",
    "gravel" to "gravels",
    "obsidian" to "obsidians",
    "sand" to "sands",
    "stone" to "stones",
)

fun commonTag(path: String) = "c:" + (renamedTags[path] ?: path)

fun rename(name: String): String = when {
    name.startsWith("#forge:") -> "#" + commonTag(name.removePrefix("#forge:"))
    name.startsWith("forge:") -> commonTag(name.removePrefix("forge:"))
    else -> renamedItems[name] ?: name
}

/** Renames items and tags wherever they stand as a whole string. */
fun renameAll(value: Any?): Any? = when (value) {
    is String -> rename(value)
    is List<*> -> value.map(::renameAll)
    is Map<*, *> -> value.mapValues { renameAll(it.value) }
    else -> value
}

// ---- recipes ---------------------------------------------------------------------------------------------------------

/** The item data that the recipes ask for, as components. */
fun components(nbt: String): Map<String, Any> = when {
    nbt.matches(Regex("\\{Damage:[0-9]+}")) -> mapOf("minecraft:damage" to nbt.removePrefix("{Damage:").removeSuffix("}").toInt())
    nbt.startsWith("{Potion:\"") -> mapOf("minecraft:potion_contents" to mapOf("potion" to nbt.removePrefix("{Potion:\"").removeSuffix("\"}")))
    nbt.startsWith("{\"patchouli:book\":") -> mapOf("patchouli:book" to nbt.removePrefix("{\"patchouli:book\":\"").removeSuffix("\"}"))
    else -> error("There is no conversion for the item data $nbt")
}

fun ingredient(value: Any?): Any? {
    if (value is List<*>) return value.map(::ingredient)
    val json = value as Map<*, *>
    val type = if (modern) "neoforge:ingredient_type" else "type"
    return when (json["type"]) {
        // From 26.1 on "strict" would also ask for every component that the item has by default.
        "forge:nbt" -> mapOf(type to "neoforge:components", "items" to listOf(rename(json["item"].toString())),
            "components" to components(json["nbt"].toString()), "strict" to !modern)
        "forge:partial_nbt" -> if (json["item"] == "patchouli:guide_book") mapOf(type to "neoforge:components", "items" to listOf(json["item"]),
            "components" to components(json["nbt"].toString()), "strict" to false)
        // Vanilla's components cannot ask for a part of the mod's own data.
        else mapOf(type to "$namespace:custom_data", "base" to ingredient(mapOf("item" to json["item"])), "nbt" to json["nbt"])
        null -> when {
            !modern -> renameAll(json)
            "tag" in json -> "#" + rename(json["tag"].toString())
            else -> rename(json["item"].toString())
        }
        else -> error("There is no conversion for the ingredient $json")
    }
}

fun result(value: Any?, count: Any?): Map<String, Any?> = when (value) {
    is Map<*, *> -> value.entries.associate { (key, entry) -> (if (key == "item") "id" else key.toString()) to renameAll(entry) }
    else -> mapOf("id" to rename(value.toString())) + (if (count == null) emptyMap() else mapOf("count" to count))
}

/** An ingredient of the bombardment chamber with its count. */
fun part(value: Any?): Map<*, *> = (value as Map<*, *>).mapValues { (key, entry) -> if (key == "ingredient") ingredient(entry) else entry }

/** One or a list of them. */
fun condition(value: Any?): Any? = when (value) {
    is List<*> -> value.map(::condition)
    is Map<*, *> -> value.mapValues { condition(it.value) }
    else -> value.toString().replace("forge:", "neoforge:")
}

fun recipe(value: Map<*, *>): Map<String, Any?> {
    if (value["type"] == "forge:conditional") {
        val entry = (value["recipes"] as List<*>).single() as Map<*, *>
        return recipe(entry["recipe"] as Map<*, *>) + ("neoforge:conditions" to condition(entry["conditions"]))
    }
    val json = value.entries.associate { it.key.toString() to it.value }.toMutableMap()
    for (key in listOf("ingredient", "template", "base", "addition")) json[key]?.let { json[key] = ingredient(it) }
    (json["ingredients"] as? List<*>)?.let { json["ingredients"] = it.map(::ingredient) }
    (json["outputs"] as? List<*>)?.let { json["outputs"] = it.map(::ingredient) }
    json["material"]?.let { json["material"] = part(it) }
    (json["additions"] as? List<*>)?.let { json["additions"] = it.map(::part) }
    (json["key"] as? Map<*, *>)?.let { json["key"] = it.mapValues { (_, symbol) -> ingredient(symbol) } }
    if (json["type"] == "patchouli:shapeless_book_recipe") {
        json["type"] = "minecraft:crafting_shapeless"
        json["result"] = mapOf("id" to "patchouli:guide_book", "components" to mapOf("patchouli:book" to json.remove("book")))
        json["neoforge:conditions"] = listOf(mapOf("type" to "neoforge:mod_loaded", "modid" to "patchouli"))
    } else if (json["type"].toString().startsWith("minecraft:")) {
        // Before 1.20.5 the stonecutter had the number of items beside the result.
        json["result"] = result(json["result"], json.remove("count"))
    }
    if ((json["result"] as? Map<*, *>)?.get("id") == "$namespace:placeholder") {
        // Forge's recipe gives a stack that the item's own limit allows only here.
        json["result"] = (json["result"] as Map<*, *>) + ("components" to mapOf("minecraft:max_stack_size" to 2))
    }
    return json
}

// ---- other data ------------------------------------------------------------------------------------------------------

fun advancement(value: Map<*, *>): Map<*, *> {
    val display = (value["display"] as Map<*, *>).toMutableMap()
    val icon = display["icon"] as Map<*, *>
    display["icon"] = mapOf("id" to rename(icon["item"].toString())) + (icon["nbt"]?.let { mapOf("components" to components(it.toString())) } ?: emptyMap())
    if (modern) (display["background"] as? String)?.let { display["background"] = it.replace("textures/", "").removeSuffix(".png") }
    return value.mapValues { renameAll(it.value) } + ("display" to display)
}

// ---- assets of 26.1 and later ----------------------------------------------------------------------------------------

fun write(file: File, json: Any) {
    file.parentFile.mkdirs()
    file.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(json)), Charsets.UTF_8)
}

fun move(from: File, to: File) {
    to.parentFile.mkdirs()
    check(from.renameTo(to)) { "Could not move $from" }
}

/**
 * Every item needs a definition that names its model. GeckoLib draws the items whose model was left to the code. Unless the
 * definition allows it, the game cuts off what does not fit into a slot; that only happens to models that are not flat.
 */
fun itemDefinitions(assets: File) {
    for (file in assets.resolve("models/item").listFiles().orEmpty().sorted()) {
        val name = "$namespace:item/${file.nameWithoutExtension}"
        val model = JsonSlurper().parse(file) as Map<*, *>
        val drawnByCode = model["parent"] == "builtin/entity"
        // The parent brought the light of flat pictures along.
        if (drawnByCode) write(file, model - "parent" + ("gui_light" to "front"))
        // What Forge loads with the parent of the model, the game now has in the definition of the item.
        val outsideIcon = model["parent"] == "$namespace:outside_icon"
        if (outsideIcon) write(file, model + ("parent" to "minecraft:item/generated"))
        val flat = model["parent"].toString().removePrefix("minecraft:") in listOf("item/generated", "item/handheld") && "display" !in model
        write(assets.resolve("items/${file.name}"), mapOf("model" to if (drawnByCode) {
            mapOf("type" to "minecraft:special", "base" to name, "model" to mapOf("type" to "geckolib:geckolib"))
        } else {
            mapOf("type" to if (outsideIcon) "$namespace:outside_icon" else "minecraft:model", "model" to name)
        }) + if (flat || outsideIcon) emptyMap() else mapOf("oversized_in_gui" to true))
    }
    check(assets.resolve("models/outside_icon.json").delete())
}

/** The game no longer loads a model with a face that takes its picture from outside the texture. */
fun checkModels(assets: File) {
    for (file in assets.resolve("models").walkTopDown().filter { it.extension == "json" }) {
        val elements = (JsonSlurper().parse(file) as Map<*, *>)["elements"] as? List<*> ?: continue
        val faces = elements.flatMap { ((it as Map<*, *>)["faces"] as Map<*, *>).values }
        val outside = faces.mapNotNull { (it as Map<*, *>)["uv"] as? List<*> }.filter { uv -> uv.any { (it as Number).toDouble() !in 0.0..16.0 } }
        check(outside.isEmpty()) { "$file has faces outside the texture: $outside" }
    }
}

/** Worn armor has a definition of its own, and its two pictures have other folders. */
fun equipment(assets: File) {
    val textures = assets.resolve("textures/models/armor")
    for (file in textures.listFiles().orEmpty().filter { it.name.endsWith("_layer_1.png") }) {
        val name = file.name.removeSuffix("_layer_1.png")
        move(file, assets.resolve("textures/entity/equipment/humanoid/$name.png"))
        move(textures.resolve("${name}_layer_2.png"), assets.resolve("textures/entity/equipment/humanoid_leggings/$name.png"))
        val layer = listOf(mapOf("texture" to "$namespace:$name"))
        write(assets.resolve("equipment/$name.json"), mapOf("layers" to mapOf("humanoid" to layer, "humanoid_leggings" to layer)))
    }
    textures.deleteRecursively()
}

fun geckoLib(assets: File) {
    move(assets.resolve("geo/item"), assets.resolve("geckolib/models/item"))
    move(assets.resolve("animations/item"), assets.resolve("geckolib/animations/item"))
    assets.resolve("geo").delete()
    assets.resolve("animations").delete()
}

// ---- the task --------------------------------------------------------------------------------------------------------

/** 1.21 named the data folders in the singular. */
val dataFolders = mapOf("recipes" to "recipe", "loot_tables" to "loot_table", "advancements" to "advancement", "functions" to "function")
val tagFolders = mapOf("items" to "item", "blocks" to "block", "entity_types" to "entity_type", "fluids" to "fluid",
    "game_events" to "game_event", "functions" to "function")

tasks.named<ProcessResources>("processResources") {
    inputs.property("minecraft", minecraft)
    inputs.property("packFormats", packFormats)
    eachFile {
        if (path.startsWith("data/")) {
            val segments = path.split('/').toMutableList()
            if (segments[1] == "forge") segments[1] = "c"
            segments[2] = dataFolders[segments[2]] ?: segments[2]
            if (segments[2] == "tags" && segments.size > 3) segments[3] = tagFolders[segments[3]] ?: segments[3]
            path = segments.joinToString("/")
        }
    }
    doLast {
        val slurper = JsonSlurper()
        for (file in destinationDir.resolve("data").walkTopDown().filter { it.extension == "json" }) {
            val json = slurper.parse(file)
            write(file, when (file.relativeTo(destinationDir).invariantSeparatorsPath.split('/')[2]) {
                "recipe" -> recipe(json as Map<*, *>)
                "advancement" -> advancement(json as Map<*, *>)
                else -> renameAll(json)!!
            })
        }
        for (file in destinationDir.resolve("assets/$namespace/patchouli_books").walkTopDown().filter { it.extension == "json" }) {
            // The texts name common tags, too.
            write(file, renameAll(slurper.parseText(file.readText().replace("$(thing)forge:", "$(thing)c:")))!!)
        }

        val pack = (slurper.parse(destinationDir.resolve("pack.mcmeta")) as Map<*, *>)["pack"] as Map<*, *>
        // From the format of resources to the format of data. Versions are written as [major, minor].
        fun version(text: String) = text.split('.').map(String::toInt).let { if (it.size == 1) it + 0 else it }
        write(destinationDir.resolve("pack.mcmeta"), mapOf("pack" to mapOf("description" to pack["description"]) + if (modern) {
            mapOf("min_format" to version(packFormats.first()), "max_format" to version(packFormats.last()))
        } else {
            mapOf("pack_format" to packFormats.single().toInt())
        }))

        if (modern) {
            val assets = destinationDir.resolve("assets/$namespace")
            checkModels(assets)
            itemDefinitions(assets)
            equipment(assets)
            geckoLib(assets)
        }
    }
}
