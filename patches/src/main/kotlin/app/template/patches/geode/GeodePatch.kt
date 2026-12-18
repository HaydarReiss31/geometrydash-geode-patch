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

        // onCreate(Bundle): p0 (this) + p1 (Bundle) = 2 parametre register'i.
        // registerCount 3 veya daha fazlaysa v0 bos, metodun basinda guvenle kullanilir.
        val onCreate = hookClasses.firstNotNullOfOrNull { cls ->
            try {
                mutableClassDefBy(cls).methods.firstOrNull { m ->
                    m.name == "onCreate" &&
                        m.parameterTypes.size == 1 &&
                        (m.implementation?.registerCount ?: 0) >= 3
                }
            } catch (e: PatchException) {
                null
            }
        } ?: throw PatchException("Bos register'li onCreate bulunamadi. Denenenler: $hookClasses")

        onCreate.addInstructions(
            0,
            """
            const-string v0, "Geode"
            invoke-static {v0}, Ljava/lang/System;->loadLibrary(Ljava/lang/String;)V
            """,
        )
    }
}
