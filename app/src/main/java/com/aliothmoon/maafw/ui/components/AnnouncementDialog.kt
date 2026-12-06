package com.aliothmoon.maafw.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.aliothmoon.maafw.R
import com.aliothmoon.maafw.announcement.Announcement
import com.aliothmoon.maafw.theme.MaaDesignTokens
import com.aliothmoon.maafw.theme.OpaqueTheme

/**
 * GitHub 公告弹窗：标题 + Markdown 正文，只有一个「知道了」
 *
 * 正文限高滚动，长公告不会把按钮顶出屏幕；关掉后同一条 id 不再出现
 */
@Composable
fun AnnouncementDialog(announcement: Announcement, onDismiss: () -> Unit) {
    OpaqueTheme {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Campaign,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(MaaDesignTokens.IconSize.md),
                )
            },
            title = {
                Text(
                    text = announcement.title,
                    color = MaterialTheme.colorScheme.primary,
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (announcement.body.isNotBlank()) {
                        when (announcement.format) {
                            // Markwon 本身就带 HtmlPlugin，纯 HTML 正文按同样路径渲染，不另起一套 WebView
                            "markdown", "html" -> MaaMarkdown(
                                text = announcement.body,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            // XML 是代码不是富文本：等宽直出，避免标签被当 HTML 吞掉
                            "xml" -> Text(
                                text = announcement.body.trim(),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            else -> Text(
                                text = announcement.body.trim(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.dialog_confirm))
                }
            },
        )
    }
}
