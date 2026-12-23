package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.NuvioTab
import com.example.ui.theme.CatCodeBg
import com.example.ui.theme.CatCodeFg
import com.example.ui.theme.CatHomeBg
import com.example.ui.theme.CatHomeFg
import com.example.ui.theme.CatPersonalBg
import com.example.ui.theme.CatPersonalFg
import com.example.ui.theme.CatStudyBg
import com.example.ui.theme.CatStudyFg
import com.example.ui.theme.CatWorkBg
import com.example.ui.theme.CatWorkFg
import com.example.ui.theme.CatWritingBg
import com.example.ui.theme.CatWritingFg
import com.example.ui.theme.JetBrainsMono
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun NuvioCircleIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    testTag: String = "",
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun NuvioBrandBadge(
    size: Dp = 36.dp,
    filled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val bg = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
    val fg = if (filled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (filled) Icons.Rounded.ChatBubbleOutline else Icons.Outlined.ChatBubbleOutline,
            contentDescription = "Nuvio",
            tint = fg,
            modifier = Modifier.size(size * 0.5f)
        )
    }
}

@Composable
fun NuvioBottomBar(
    activeTab: NuvioTab,
    onSelectTab: (NuvioTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    selected = activeTab == NuvioTab.CHATS,
                    selectedIcon = Icons.Rounded.ChatBubble,
                    unselectedIcon = Icons.Outlined.ChatBubbleOutline,
                    contentDescription = "Chats",
                    testTag = "nav_chats",
                    onClick = { onSelectTab(NuvioTab.CHATS) }
                )
                BottomNavItem(
                    selected = activeTab == NuvioTab.PROMPTS,
                    selectedIcon = Icons.Rounded.Bookmark,
                    unselectedIcon = Icons.Outlined.BookmarkBorder,
                    contentDescription = "Indicaciones",
                    testTag = "nav_prompts",
                    onClick = { onSelectTab(NuvioTab.PROMPTS) }
                )
                BottomNavItem(
                    selected = activeTab == NuvioTab.PROFILE,
                    selectedIcon = Icons.Rounded.Person,
                    unselectedIcon = Icons.Outlined.PersonOutline,
                    contentDescription = "Perfil",
                    testTag = "nav_profile",
                    onClick = { onSelectTab(NuvioTab.PROFILE) }
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    val pillColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
        animationSpec = tween(180),
        label = "navPill"
    )
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .width(72.dp)
            .height(48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .width(56.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(pillColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = contentDescription,
                tint = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}

@Composable
fun NuvioComposerBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onSend: () -> Unit,
    onAttachClick: () -> Unit,
    onMicClick: () -> Unit,
    isGenerating: Boolean = false,
    onStopClick: () -> Unit = {},
    attachment: Bitmap? = null,
    onRemoveAttachment: () -> Unit = {},
    showMicInsideWhenEmpty: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (attachment != null) {
            Box(
                modifier = Modifier
                    .padding(bottom = 8.dp, start = 4.dp)
                    .size(72.dp)
            ) {
                Image(
                    bitmap = attachment.asImageBitmap(),
                    contentDescription = "Imagen adjunta",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                )
                IconButton(
                    onClick = onRemoveAttachment,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("remove_attachment_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Quitar imagen",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showMicInsideWhenEmpty) {
                NuvioCircleIconButton(
                    onClick = onAttachClick,
                    icon = Icons.Rounded.Add,
                    contentDescription = "Adjuntar imagen",
                    testTag = "composer_attach_button",
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            }

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (showMicInsideWhenEmpty) 16.dp else 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!showMicInsideWhenEmpty) {
                        IconButton(
                            onClick = onAttachClick,
                            modifier = Modifier.testTag("composer_attach_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Adjuntar imagen",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = onValueChange,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (value.isNotBlank() || attachment != null) onSend()
                            }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("composer_input")
                        )
                    }

                    if (showMicInsideWhenEmpty) {
                        IconButton(
                            onClick = onMicClick,
                            modifier = Modifier.testTag("composer_mic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Dictar por voz",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    } else {
                        val hasContent = value.isNotBlank() || attachment != null
                        if (isGenerating) {
                            IconButton(
                                onClick = onStopClick,
                                modifier = Modifier.testTag("composer_stop_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Stop,
                                        contentDescription = "Detener respuesta",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else if (hasContent) {
                            IconButton(
                                onClick = onSend,
                                modifier = Modifier.testTag("composer_send_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowUpward,
                                        contentDescription = "Enviar mensaje",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            IconButton(
                                onClick = onMicClick,
                                modifier = Modifier.testTag("composer_mic_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Mic,
                                        contentDescription = "Dictar por voz",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (showMicInsideWhenEmpty) {
                if (isGenerating) {
                    NuvioCircleIconButton(
                        onClick = onStopClick,
                        icon = Icons.Rounded.Stop,
                        contentDescription = "Detener respuesta",
                        testTag = "composer_stop_button",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    NuvioCircleIconButton(
                        onClick = onSend,
                        icon = Icons.Rounded.ArrowUpward,
                        contentDescription = "Enviar mensaje",
                        testTag = "composer_send_button",
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

data class CategoryVisual(
    val background: Color,
    val foreground: Color,
    val icon: ImageVector
)

fun categoryVisualFor(category: String): CategoryVisual = when (category) {
    "Escritura" -> CategoryVisual(CatWritingBg, CatWritingFg, Icons.Outlined.Edit)
    "Trabajo" -> CategoryVisual(CatWorkBg, CatWorkFg, Icons.Outlined.Email)
    "Estudio" -> CategoryVisual(CatStudyBg, CatStudyFg, Icons.Outlined.AutoStories)
    "Código" -> CategoryVisual(CatCodeBg, CatCodeFg, Icons.Outlined.Code)
    "Hogar" -> CategoryVisual(CatHomeBg, CatHomeFg, Icons.Outlined.Eco)
    "Personal" -> CategoryVisual(CatPersonalBg, CatPersonalFg, Icons.Rounded.CardGiftcard)
    else -> CategoryVisual(CatWritingBg, CatWritingFg, Icons.Outlined.Edit)
}

private sealed interface MarkdownBlock {
    data class Heading(val text: String) : MarkdownBlock
    data class Bullet(val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data class CodeBlock(val code: String) : MarkdownBlock
    data object SpacerBlock : MarkdownBlock
}

private fun parseMarkdownBlocks(markdown: String): List<MarkdownBlock> {
    val lines = markdown.replace("\r\n", "\n").split("\n")
    val blocks = mutableListOf<MarkdownBlock>()
    var inCodeBlock = false
    val codeBuffer = mutableListOf<String>()

    fun flushCode() {
        if (codeBuffer.isNotEmpty()) {
            blocks.add(MarkdownBlock.CodeBlock(codeBuffer.joinToString("\n")))
            codeBuffer.clear()
        }
    }

    lines.forEach { rawLine ->
        val trimmed = rawLine.trim()
        if (trimmed.startsWith("```")) {
            if (inCodeBlock) {
                flushCode()
                inCodeBlock = false
            } else {
                inCodeBlock = true
            }
            return@forEach
        }
        if (inCodeBlock) {
            codeBuffer.add(rawLine)
            return@forEach
        }
        when {
            trimmed.isEmpty() -> blocks.add(MarkdownBlock.SpacerBlock)
            trimmed.startsWith("### ") || trimmed.startsWith("## ") || trimmed.startsWith("# ") -> {
                blocks.add(MarkdownBlock.Heading(trimmed.trimStart('#').trim()))
            }
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ") -> {
                blocks.add(MarkdownBlock.Bullet(trimmed.drop(2).trim()))
            }
            else -> blocks.add(MarkdownBlock.Paragraph(trimmed))
        }
    }
    if (inCodeBlock) {
        flushCode()
    }
    return blocks
}

@Composable
fun NuvioMarkdownText(
    markdown: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val blocks = parseMarkdownBlocks(markdown)
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                MarkdownBlock.SpacerBlock -> Spacer(modifier = Modifier.height(2.dp))
                is MarkdownBlock.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = block.code,
                            fontFamily = JetBrainsMono,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                is MarkdownBlock.Heading -> {
                    Text(
                        text = parseInlineMarkdown(block.text),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        ),
                        color = color,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                is MarkdownBlock.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = color,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                        Text(
                            text = parseInlineMarkdown(block.text),
                            style = MaterialTheme.typography.bodyLarge,
                            color = color,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = parseInlineMarkdown(block.text),
                        style = MaterialTheme.typography.bodyLarge,
                        color = color
                    )
                }
            }
        }
    }
}

private fun parseInlineMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end != -1) {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end != -1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = JetBrainsMono,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    ) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

// --- Timestamp formatting helpers ---

fun formatClockTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Ahora"
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
}

fun formatRelativeLabel(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Hoy"
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { time = date }
    val clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)

    val dayDiff = daysBetween(target, now)
    return when {
        dayDiff == 0 -> "Hoy · $clock"
        dayDiff == 1 -> "Ayer · $clock"
        dayDiff in 2..6 -> "Hace $dayDiff días"
        else -> SimpleDateFormat("d MMM", Locale("es")).format(date)
    }
}

fun formatCompactTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return "Ahora"
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { time = date }
    val dayDiff = daysBetween(target, now)
    return when {
        dayDiff <= 1 -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
        dayDiff in 2..6 -> "Hace $dayDiff días"
        else -> SimpleDateFormat("d MMM", Locale("es")).format(date)
    }
}

fun historyBucketLabel(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { time = date }
    val dayDiff = daysBetween(target, now)
    return when {
        dayDiff <= 0 -> "Hoy"
        dayDiff == 1 -> "Ayer"
        dayDiff in 2..7 -> "Últimos 7 días"
        else -> "Anteriores"
    }
}

private fun daysBetween(from: Calendar, to: Calendar): Int {
    val start = from.clone() as Calendar
    val end = to.clone() as Calendar
    start.set(Calendar.HOUR_OF_DAY, 0)
    start.set(Calendar.MINUTE, 0)
    start.set(Calendar.SECOND, 0)
    start.set(Calendar.MILLISECOND, 0)
    end.set(Calendar.HOUR_OF_DAY, 0)
    end.set(Calendar.MINUTE, 0)
    end.set(Calendar.SECOND, 0)
    end.set(Calendar.MILLISECOND, 0)
    val diffMs = end.timeInMillis - start.timeInMillis
    return (diffMs / (1000L * 60L * 60L * 24L)).toInt().coerceAtLeast(0)
}

fun loadScaledBitmap(contentResolver: android.content.ContentResolver, uri: Uri, maxDim: Int = 1024): Bitmap? {
    return try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = false
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(contentResolver, uri)
        }
        val largest = maxOf(raw.width, raw.height)
        if (largest <= maxDim) {
            raw
        } else {
            val scale = maxDim.toFloat() / largest.toFloat()
            Bitmap.createScaledBitmap(
                raw,
                (raw.width * scale).toInt().coerceAtLeast(1),
                (raw.height * scale).toInt().coerceAtLeast(1),
                true
            )
        }
    } catch (_: Exception) {
        null
    }
}
