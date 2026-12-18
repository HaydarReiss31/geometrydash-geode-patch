package app.morphe.patches.geode

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.rawResourcePatch

// Geometry Dash Android paket adi
private const val GD_PACKAGE = "com.robtopx.geometryjump"

// NOT: Import ve DSL isimleri sablondaki ornek yamalara gore degisebilir.
// Derleme hatasi alirsan Actions log'unu bana at, duzeltelim.

// 1) Geode .so dosyalarini APK'ya ekler.
//    Kaynak: patches/src/main/resources/geode/arm64-v8a/*.so
val geodeLibsPatch = rawResourcePatch(
    name = "Geode libs",
    description = "Geode kutuphanelerini APK'ya ekler.",
) {
    compatibleWith(GD_PACKAGE)

    execute {
        val abi = "arm64-v8a"
        val libs = listOf("libGeode.so") // Geode release'indeki gercek dosya adlariyla degistir

        libs.forEach { name ->
            val input = object {}.javaClass.getResourceAsStream("/geode/$abi/$name")
                ?: throw PatchException("$name resources/geode/$abi/ altinda bulunamadi")

            val target = get("lib/$abi/$name")
            target.parentFile?.mkdirs()
            input.use { src -> target.outputStream().use { src.copyTo(it) } }
        }
    }
}

// 2) Oyun acilirken Geode'u yukler.
//    Hook: org.cocos2dx.cpp.AppActivity static init (jadx ile dogrula).
val geodeLoadPatch = bytecodePatch(
    name = "Load Geode",
    description = "Geometry Dash acilirken Geode'u da baslatir.",
) {
    dependsOn(geodeLibsPatch)
    compatibleWith(GD_PACKAGE)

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
