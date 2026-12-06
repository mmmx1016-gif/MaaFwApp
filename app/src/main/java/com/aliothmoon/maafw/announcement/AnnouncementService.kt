package com.aliothmoon.maafw.announcement

import android.content.Context
import com.aliothmoon.maafw.util.HttpClientHelper
import com.aliothmoon.maafw.util.boolean
import com.aliothmoon.maafw.util.parseJsonObject
import com.aliothmoon.maafw.util.readBody
import com.aliothmoon.maafw.util.string
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import kotlin.coroutines.cancellation.CancellationException

/**
 * 应用公告：放在仓库根目录的 `announcement.json`，走 raw.githubusercontent 直读
 *
 * 不依赖任何应用商店 / 推送 SDK，改一次文件、push 一次就完成下发；`enabled=false` 即下线
 *
 * ```json
 * {
 *   "id": "2026-12-07-1",
 *   "title": "公告标题",
 *   "body": "支持 **Markdown** 的正文",
 *   "enabled": true,
 *   "expire_at": "2026-12-31"
 * }
 * ```
 */
data class Announcement(
    val id: String,
    val title: String,
    val body: String,
    val enabled: Boolean,
    val expireAt: String?,
    /** 正文格式：markdown / html / xml / text；缺省按 markdown 处理（Markwon 同时透传 HTML 子集） */
    val format: String = "markdown",
)

/**
 * 拉取与去重
 *
 * 同一条公告（id 相同）只弹一次，用户点「知道了」后记在本地；换 id 才会再次出现
 */
class AnnouncementService(
    private val helper: HttpClientHelper,
    context: Context,
) {
    private val prefs = context.getSharedPreferences("maa_announcement", Context.MODE_PRIVATE)

    suspend fun fetch(ignoreSeen: Boolean = false): Announcement? = withContext(Dispatchers.IO) {
        try {
            // raw.githubusercontent 在部分网络不可达，jsDelivr 是同一份文件的 CDN 镜像
            val root = URLS.firstNotNullOfOrNull { url ->
                runCatching {
                    val response = helper.get(url)
                    if (response.code !in 200..299) {
                        Timber.tag("Announcement").w("fetch %s http=%d", url, response.code)
                        null
                    } else {
                        parseJsonObject(response.readBody())
                    }
                }.getOrNull()
            } ?: return@withContext null
            val id = root.string("id")?.takeIf(String::isNotBlank) ?: return@withContext null
            val title = root.string("title")?.takeIf(String::isNotBlank) ?: return@withContext null
            val body = root.string("body").orEmpty()
            val enabled = root.boolean("enabled") ?: true
            if (!enabled) return@withContext null
            if (!ignoreSeen && id == prefs.getString(KEY_SEEN_ID, null)) return@withContext null
            Announcement(
                id = id,
                title = title,
                body = body,
                enabled = enabled,
                expireAt = root.string("expire_at"),
                format = normalizeFormat(root.string("format")),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag("Announcement").w(e, "fetch failed")
            null
        }
    }

    private fun normalizeFormat(raw: String?): String = when (raw?.trim()?.lowercase()) {
        null, "", "md", "markdown" -> "markdown"
        "htm", "html" -> "html"
        "xml" -> "xml"
        "txt", "text", "plain" -> "text"
        // 认不出的格式按 markdown 渲染：Markdown 对纯文本是恒等输出，不会把标记直出给用户
        else -> "markdown"
    }

    fun markSeen(id: String) {
        prefs.edit().putString(KEY_SEEN_ID, id).apply()
    }

    private companion object {
        // 国内网络对 raw 与主 CDN 各有拦法，按可用性依次退：jsDelivr 三个节点 → raw → 两个 GitHub 加速代理
        const val PATH = "/gh/mmmx1016-gif/MaaFwApp@main/announcement.json"
        const val RAW = "https://raw.githubusercontent.com/mmmx1016-gif/MaaFwApp/main/announcement.json"
        val URLS = listOf(
            "https://cdn.jsdelivr.net$PATH",
            "https://fastly.jsdelivr.net$PATH",
            "https://gcore.jsdelivr.net$PATH",
            "https://testingcf.jsdelivr.net$PATH",
            RAW,
            "https://ghfast.top/$RAW",
            "https://gh-proxy.com/$RAW",
        )
        const val KEY_SEEN_ID = "seen_id"
    }
}
