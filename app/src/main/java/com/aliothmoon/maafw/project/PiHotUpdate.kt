package com.aliothmoon.maafw.project

import android.content.Context
import com.aliothmoon.maafw.util.HttpClientHelper
import com.aliothmoon.maafw.util.boolean
import com.aliothmoon.maafw.util.readBody
import com.aliothmoon.maafw.util.parseJsonObject
import com.aliothmoon.maafw.util.string
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.zip.ZipInputStream
import kotlin.coroutines.cancellation.CancellationException

/**
 * PI 资源热更：仓库根目录的 `pi_patch.json` 指一个 zip（PI 根目录结构的打包），
 * 启动时若 id 与本地记录不符就下载、校验 sha256、覆盖到已解包 PI 上，不用重装 APK。
 *
 * ```json
 * { "id": "pi-2026-12-07-1", "url": "https://.../pi-2026-12-07-1.zip",
 *   "sha256": "…", "enabled": true }
 * ```
 *
 * 换 APK 后包内 PI 会被重解，versionCode 变了就再套一次补丁。
 */
class PiHotUpdate(
    private val helper: HttpClientHelper,
    context: Context,
) {

    private val prefs = context.getSharedPreferences("maa_pi_patch", Context.MODE_PRIVATE)

    suspend fun apply(piRoot: File): Boolean = withContext(Dispatchers.IO) {
        try {
            val patch = fetchPatch() ?: return@withContext false
            val appliedId = prefs.getString(KEY_ID, null)
            val appliedVersion = prefs.getInt(KEY_VERSION, -1)
            if (patch.id == appliedId && appliedVersion == com.aliothmoon.maafw.BuildConfig.VERSION_CODE) {
                return@withContext false
            }
            val bytes = download(patch.url) ?: return@withContext false
            if (patch.sha256.isNotBlank() && !sha256(bytes).equals(patch.sha256, ignoreCase = true)) {
                Timber.tag(TAG).w("patch sha256 mismatch, dropped %s", patch.id)
                return@withContext false
            }
            unpack(piRoot, bytes)
            prefs.edit()
                .putString(KEY_ID, patch.id)
                .putInt(KEY_VERSION, com.aliothmoon.maafw.BuildConfig.VERSION_CODE)
                .apply()
            Timber.tag(TAG).i("applied patch %s", patch.id)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(TAG).w(e, "hot update failed")
            false
        }
    }

    private data class Patch(val id: String, val url: String, val sha256: String)

    private suspend fun fetchPatch(): Patch? {
        val root = URLS.firstNotNullOfOrNull { url ->
            runCatching {
                val response = helper.get(url)
                if (response.code !in 200..299) null else parseJsonObject(response.readBody())
            }.getOrNull()
        } ?: return null
        if (root.boolean("enabled") == false) return null
        val id = root.string("id")?.takeIf(String::isNotBlank) ?: return null
        val url = root.string("url")?.takeIf(String::isNotBlank) ?: return null
        return Patch(id, url, root.string("sha256").orEmpty())
    }

    private suspend fun download(url: String): ByteArray? {
        val response = helper.get(url)
        if (response.code !in 200..299) return null
        return response.body?.bytes()
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256")
        .digest(bytes)
        .joinToString("") { "%02x".format(it) }

    private fun unpack(dest: File, bytes: ByteArray) {
        val destCanon = dest.canonicalFile
        val roots = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory) {
                    zip.closeEntry()
                    continue
                }
                val name = entry.name.replace('\\', '/').trimStart('/')
                if (name.isEmpty() || ".." in name) throw IOException("illegal patch entry: ${entry.name}")
                val out = File(dest, name)
                val outCanon = out.canonicalFile
                if (outCanon != destCanon && !outCanon.path.startsWith(destCanon.path + File.separator)) {
                    throw IOException("illegal patch entry: $name")
                }
                val top = name.substringBefore('/')
                if (roots.add(top)) File(dest, top).deleteRecursively()
                out.parentFile?.mkdirs()
                out.outputStream().use { zip.copyTo(it) }
                zip.closeEntry()
            }
        }
        if (!File(dest, "interface.json").isFile) throw IOException("patch without interface.json")
    }

    private companion object {
        const val TAG = "PiHotUpdate"
        const val KEY_ID = "applied_id"
        const val KEY_VERSION = "applied_version"
        val URLS = listOf(
            "https://cdn.jsdelivr.net/gh/mmmx1016-gif/MaaFwApp@main/pi_patch.json",
            "https://raw.githubusercontent.com/mmmx1016-gif/MaaFwApp/main/pi_patch.json",
        )
    }
}
