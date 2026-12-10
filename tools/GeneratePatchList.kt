/* SPDX-License-Identifier: GPL-3.0-or-later */
import app.morphe.patcher.patch.loadPatchesFromJar
import java.io.File
import java.util.jar.JarFile
import kotlinx.serialization.json.*

private fun json(value: Any?): JsonElement = when (value) {
    null -> JsonNull
    is String -> JsonPrimitive(value)
    is Boolean -> JsonPrimitive(value)
    is Number -> JsonPrimitive(value)
    is Map<*, *> -> buildJsonObject {
        value.forEach { (key, item) -> put(key.toString(), json(item)) }
    }
    is Iterable<*> -> JsonArray(value.map(::json))
    is Array<*> -> JsonArray(value.map(::json))
    else -> error("Unsupported patch metadata value: ${value.javaClass.name}")
}

fun main(args: Array<String>) {
    require(args.size == 2) { "Usage: GeneratePatchList <bundle.mpp> <patches-list.json>" }
    val bundle = File(args[0])
    val version = JarFile(bundle).use {
        it.manifest.mainAttributes.getValue("Version")
    } ?: error("Bundle has no version")
    val patches = loadPatchesFromJar(setOf(bundle)).sortedBy { it.name }
    require(patches.isNotEmpty()) { "Bundle contains no patches" }
    val index = buildJsonObject {
        put("version", version)
        put("patches", JsonArray(patches.map { patch ->
            buildJsonObject {
                put("name", requireNotNull(patch.name))
                put("description", json(patch.description))
                put("default", patch.default)
                put("category", json(patch.category))
                put("compatiblePackages", patch.compatibility?.let { packages ->
                    JsonArray(packages.map { compatible ->
                        buildJsonObject {
                            put("packageName", requireNotNull(compatible.packageName))
                            put("name", json(compatible.name))
                            put("description", json(compatible.description))
                            put("apkFileType", json(compatible.apkFileType?.name))
                            put("appIconColor", json(compatible.appIconColor?.let { "#%06X".format(it) }))
                            put("signatures", json(compatible.signatures))
                            put("formFactor", json(compatible.formFactor?.name))
                            put("targets", JsonArray(compatible.targets.map { target ->
                                buildJsonObject {
                                    put("version", json(target.version))
                                    put("versionCodes", json(target.versionCodes?.mapKeys { it.key.name }))
                                    put("isExperimental", target.isExperimental)
                                    put("minSdk", json(target.minSdk))
                                    put("description", json(target.description))
                                }
                            }))
                        }
                    })
                } ?: JsonNull)
                put("options", JsonArray(patch.options.values.map { option ->
                    buildJsonObject {
                        put("key", option.key)
                        put("title", json(option.title))
                        put("description", json(option.description))
                        put("required", option.required)
                        put("type", option.type.toString())
                        put("default", json(option.default))
                        put("values", json(option.values))
                    }
                }))
            }
        }))
    }
    File(args[1]).writeText(Json { prettyPrint = true }.encodeToString(JsonObject.serializer(), index) + "\n")
    println("Generated ${patches.size} patches for bundle $version")
}
