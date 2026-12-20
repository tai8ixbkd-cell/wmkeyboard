package com.wasimaster.wmkeyboard.app.siya

import android.app.Application
import com.wasimaster.wmkeyboard.core.input.composer.CjkDictStore
import com.wasimaster.wmkeyboard.core.input.rime.RimeRuntime
import com.wasimaster.wmkeyboard.core.input.rime.RimeSchemaCatalog
import com.wasimaster.wmkeyboard.core.input.rime.RimeStore
import com.wasimaster.wmkeyboard.core.modules.NativeDelivery
import java.io.File

/**
 * [siya-custom] item d: RIME and the 雾凇拼音 (Rime Ice) schema pack bundled in the APK.
 *
 * Upstream fetches librime (libwmrime.so) and the RIME packs on first use from
 * its GitHub data repository, which is slow or unreachable from mainland China.
 * This build carries the same files, byte for byte, under assets/siya_seed/ and
 * copies them into the places a finished download would have left them, the
 * first time the app starts:
 *
 *  - natives/libwmrime.so -> NativeDelivery's store, through NativeStore.install,
 *    which checks the pinned size and SHA-256 exactly as a download is checked;
 *  - rime/rime_base.zip, rime/rime_ice.zip -> filesDir/cjk_dicts/<id>/<file>,
 *    the layout CjkDictStore reads ("presence == valid"); each is checked
 *    against the SHA-256 in RimeSchemaCatalog first.
 *
 * RIME then compiles ("deploys") the schemas on the phone by itself, as it does
 * after a download. Anything that fails here just leaves the normal download
 * path in place.
 */
object SiyaBundledSeeds {

    private const val ROOT = "siya_seed"

    fun seed(app: Application) {
        // Off the main thread: the pack is ~11 MB to copy and hash, once.
        Thread({
            runCatching { seedNatives(app) }
            runCatching { seedRimePacks(app) }
            runCatching { deployIfNeeded(app) }
        }, "siya-seed").start()
    }

    /**
     * Compiles the seeded schemas once, the way the RIME settings row does after
     * a download, so the first Chinese keystroke already converts on RIME.
     */
    private fun deployIfNeeded(app: Application) {
        val dir = app.filesDir
        val desired = RimeStore.desiredToken(dir)
        if (desired.isEmpty() || RimeStore.deployed(dir)?.first == desired) {
            RimeRuntime.prepare(app)
            return
        }
        RimeRuntime.deploy(app)
    }

    private fun seedNatives(app: Application) {
        val store = NativeDelivery.store() ?: return
        val names = app.assets.list("$ROOT/natives")?.toSet().orEmpty()
        var any = false
        for (pin in NativeDelivery.pins()) {
            if (pin.name !in names || store.installed(pin)) continue
            val staged = File(app.cacheDir, "siya-${pin.name}")
            app.assets.open("$ROOT/natives/${pin.name}").use { input -> staged.outputStream().use { input.copyTo(it) } }
            if (store.install(pin, staged)) any = true
        }
        if (any) NativeDelivery.refreshAll()
    }

    private fun seedRimePacks(app: Application) {
        val names = app.assets.list("$ROOT/rime")?.toSet().orEmpty()
        val packs = listOf(RimeSchemaCatalog.BASE) + RimeSchemaCatalog.schemaPacks.map { it.pack }
        for (pack in packs) {
            if (pack.fileName !in names || CjkDictStore.isDownloaded(app.filesDir, pack)) continue
            val target = CjkDictStore.packFile(app.filesDir, pack)
            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, "${pack.fileName}.siya")
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            app.assets.open("$ROOT/rime/${pack.fileName}").use { input ->
                temp.outputStream().use { out ->
                    val buf = ByteArray(1 shl 16)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        digest.update(buf, 0, n)
                        out.write(buf, 0, n)
                    }
                }
            }
            val hex = digest.digest().joinToString("") { "%02x".format(it) }
            if (hex.equals(pack.sha256, ignoreCase = true)) temp.renameTo(target) else temp.delete()
        }
    }
}
