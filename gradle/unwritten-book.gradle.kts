// Makes the guide book that pure darkness has eaten through: the entries of the mod's own book, and black pages behind six of them.
// Both build scripts apply it, build-neoforge.gradle.kts after the conversion of the resources. content.boss.client.ChapterPages
// draws the pages.
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import org.gradle.language.jvm.tasks.ProcessResources

/** The entries with a leaf, in the order of compat.patchouli.ChapterBook.HOSTS. */
val hosts = listOf("dust/dust_source", "ash/ash_collector", "equipment/crystal", "material/gem", "fission_reactor/neutron", "beginning/ch0")

fun leaf(page: String) = mapOf("type" to "dustandash:leaf", "page" to page)

tasks.named<ProcessResources>("processResources") {
    inputs.property("unwrittenBookHosts", hosts)
    doLast {
        val books = destinationDir.resolve("assets/dustandash/patchouli_books")
        val guide = books.resolve("dustandash_guide_book")
        val found = mutableSetOf<String>()
        for (file in guide.walkTopDown().filter { it.extension == "json" }) {
            val path = file.relativeTo(guide).invariantSeparatorsPath
            val json = (JsonSlurper().parse(file, "UTF-8") as Map<*, *>).toMutableMap()
            if ("/entries/" in path) {
                // Whoever makes this book has already read the other one.
                json["read_by_default"] = true
                val host = path.substringAfter("/entries/").removeSuffix(".json")
                val number = hosts.indexOf(host) + 1
                if (number > 0) {
                    found += host
                    // A leaf begins on the left.
                    val pages = json["pages"] as List<*>
                    json["pages"] = pages + (if (pages.size % 2 == 0) emptyList() else listOf(leaf("gap$number"))) + leaf("verse$number") + leaf("doing$number")
                }
            }
            val copy = books.resolve("unwritten_book/$path")
            copy.parentFile.mkdirs()
            copy.writeText(JsonOutput.toJson(json), Charsets.UTF_8)
        }
        check(found == hosts.toSet()) { "The guide book has no entries ${hosts - found}" }
    }
}
