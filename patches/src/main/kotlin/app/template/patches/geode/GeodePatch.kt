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
        val clinit = mutableClassDefBy("Lorg/cocos2dx/cpp/AppActivity;")
            .methods.firstOrNull { it.name == "<clinit>" }
            ?: throw PatchException("AppActivity.<clinit> bulunamadi")

        clinit.addInstructions(
            0,
            """
            const-string v0, "Geode"
            invoke-static {v0}, Ljava/lang/System;->loadLibrary(Ljava/lang/String;)V
            """,
        )
    }
}
