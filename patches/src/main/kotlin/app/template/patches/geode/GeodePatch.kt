package app.template.patches.geode

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.rawResourcePatch

// 1) Geode .so dosyasini APK'ya ekler.
//    Kaynak: patches/src/main/resources/geode/arm64-v8a/Geode.android64.so
val geodeLibsPatch = rawResourcePatch(
    name = "Geode libs",
    description = "Geode kutuphanesini APK'ya ekler.",
) {
    execute {
        val abi = "arm64-v8a"
        val source = "Geode.android64.so" // resources icindeki ad
        val target = "libGeode.so"         // APK icindeki ad (loadLibrary icin)

        val input = object {}.javaClass.getResourceAsStream("/geode/$abi/$source")
            ?: throw PatchException("$source resources/geode/$abi/ altinda bulunamadi")

        val file = get("lib/$abi/$target")
        file.parentFile?.mkdirs()
        input.use { src -> file.outputStream().use { src.copyTo(it) } }
    }
}

// 2) Oyun acilirken Geode'u yukler.
//    Hook: org.cocos2dx.cpp.AppActivity static init (jadx ile dogrula).
val geodeLoadPatch = bytecodePatch(
    name = "Load Geode",
    description = "Geometry Dash acilirken Geode'u da baslatir.",
) {
    dependsOn(geodeLibsPatch)

    execute {
        val clinit = mutableClassDefBy("Lorg/cocos2dx/cpp/AppActivity;")
            .methods.firstOrNull { it.name == "<clinit>" }
            ?: throw PatchException("AppActivity.<clinit> bulunamadi; hook'u onCreate'e tasi")

        clinit.addInstructions(
            0,
            """
            const-string v0, "Geode"
            invoke-static {v0}, Ljava/lang/System;->loadLibrary(Ljava/lang/String;)V
            """,
        )
    }
}
