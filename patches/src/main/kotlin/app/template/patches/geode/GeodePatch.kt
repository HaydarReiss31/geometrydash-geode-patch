package app.template.patches.geode

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.rawResourcePatch
import app.template.patches.shared.Constants.COMPATIBILITY_GD

val geodeLibsPatch = rawResourcePatch(
    name = "Geode libs",
    description = "Geode kutuphanesini APK'ya ekler.",
) {
    compatibleWith(COMPATIBILITY_GD)

    execute {
        val abi = "arm64-v8a"
        val source = "Geode.android64.so"
        val target = "libGeode.so"

        val input = object {}.javaClass.getResourceAsStream("/geode/$abi/$source")
            ?: throw PatchException("$source resources/geode/$abi/ altinda bulunamadi")

        val file = get("lib/$abi/$target")
        file.parentFile?.mkdirs()
        input.use { src -> file.outputStream().use { src.copyTo(it) } }
    }
}

val geodeLoadPatch = bytecodePatch(
    name = "Load Geode",
    description = "Geometry Dash acilirken Geode'u da baslatir.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_GD)
    dependsOn(geodeLibsPatch)

    execute {
        val hookClasses = listOf(
            "Lcom/robtopx/geometryjump/GeometryJump;",
            "Lorg/cocos2dx/lib/Cocos2dxActivity;",
        )
        val preferred = listOf("onCreate", "onStart", "onResume", "attachBaseContext")

        val allMethods = hookClasses.flatMap { cls ->
            try {
                mutableClassDefBy(cls).methods.toList()
            } catch (e: PatchException) {
                emptyList()
            }
        }

        // Boş yerel register (v0) olan metotlar: registerCount - parametre register'ları >= 1
        val usable = allMethods.filter { m ->
            val impl = m.implementation
            val isStatic = (m.accessFlags and 0x8) != 0
            val paramRegs = (if (isStatic) 0 else 1) +
                m.parameterTypes.sumOf { t ->
                    if (t.toString() == "J" || t.toString() == "D") 2 else 1
                }
            impl != null && impl.registerCount - paramRegs >= 1 && m.name in preferred
        }

        val hook = preferred.firstNotNullOfOrNull { n -> usable.firstOrNull { it.name == n } }
            ?: throw PatchException(
                "Uygun hook bulunamadi. Metotlar: " +
                    allMethods.joinToString { "${it.name}:${it.implementation?.registerCount}" }
            )

        hook.addInstructions(
            0,
            """
            const-string v0, "Geode"
            invoke-static {v0}, Ljava/lang/System;->loadLibrary(Ljava/lang/String;)V
            """,
        )
    }
}
