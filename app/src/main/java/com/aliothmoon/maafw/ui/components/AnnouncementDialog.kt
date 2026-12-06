package com.aliothmoon.maafw.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.aliothmoon.maafw.R
import com.aliothmoon.maafw.announcement.Announcement
import com.aliothmoon.maafw.theme.MaaDesignTokens
import com.aliothmoon.maafw.theme.OpaqueTheme

/**
 * 公告弹窗：极简卡片，标题 + 分隔线 + 正文，只有一个「知道了」
 *
 * 正文按 `format` 分支渲染：markdown / html 走 [MaaMarkdown]（Markwon 自带 HtmlPlugin），
 * xml 等宽直出，text 直接排版。正文限高滚动，长公告不会把按钮顶出屏幕
 */
@Composable
fun AnnouncementDialog(announcement: Announcement, onDismiss: () -> Unit) {
    OpaqueTheme {
        Dialog(onDismissRequest = onDismiss) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(MaaDesignTokens.CornerRadius.card),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    MaaDesignTokens.Border.selected,
                    MaterialTheme.colorScheme.outlineVariant,
                ),
                shadowElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = MaaDesignTokens.Spacing.xxl,
                        vertical = MaaDesignTokens.Spacing.xl,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.announcement_dialog_label),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.height(MaaDesignTokens.Spacing.sm))
                    Text(
                        text = announcement.title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(MaaDesignTokens.Spacing.md))
                    HorizontalDivider(
                        thickness = MaaDesignTokens.Separator.thickness,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    Spacer(Modifier.height(MaaDesignTokens.Spacing.md))

                    if (announcement.body.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            AnnouncementBody(announcement)
                        }
                    }

                    Spacer(Modifier.height(MaaDesignTokens.Spacing.sm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(
                                text = stringResource(R.string.dialog_confirm),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementBody(announcement: Announcement) {
    val bodyStyle = MaterialTheme.typography.bodyMedium.copy(lineHeight = 24.sp)
    val onSurface = MaterialTheme.colorScheme.onSurface
    when (announcement.format) {
        // Markwon 自带 HtmlPlugin，纯 HTML 正文走同一条路径，不另起 WebView
        "markdown", "html" -> MaaMarkdown(
            text = announcement.body,
            style = bodyStyle,
            color = onSurface,
        )

        // XML 是代码不是富文本：等宽直出，避免标签被当 HTML 吞掉
        "xml" -> Text(
            text = announcement.body.trim(),
            modifier = Modifier.fillMaxWidth(),
            style = bodyStyle.copy(fontFamily = FontFamily.Monospace),
            color = onSurface,
        )

        else -> Text(
            text = announcement.body.trim(),
            modifier = Modifier.fillMaxWidth(),
            style = bodyStyle,
            color = onSurface,
        )
    }
}
