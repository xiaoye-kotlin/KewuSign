/*
 * kewu 全局控件层（2026-12-08 重构）
 *
 * 目的：把 CSF 里残留的 Material3 控件真正替换为 coui 原生组件，并统一套上
 * kewu 的液态玻璃质感（半透明玻璃底 + 双峰棱边高光 + 按压 Tint）。
 * 这里保留 M3 同名参数（shape/colors/elevation/…）以兼容既有调用点，
 * 但内部一律走 `io.github.suqi8.coui.kmp.basic.*`，不再是 M3 控件。
 */
package com.kewu.app.kewuui.coui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.theme.COUITheme
import com.kewu.app.kewuui.KewuHapticKind
import com.kewu.app.kewuui.kewuCardColors
import com.kewu.app.kewuui.kewuHaptic
import io.github.suqi8.coui.kmp.basic.Card as CouiCard
import io.github.suqi8.coui.kmp.basic.Button as CouiButton
import io.github.suqi8.coui.kmp.basic.Icon as CouiIcon
import io.github.suqi8.coui.kmp.basic.IconButton as CouiIconButton

/** coui 卡片表面：干净白底 + 顶部极淡高光（对齐 coui Card 的 squircle 质感，不做蓝色调）。 */
fun Modifier.kewuGlassRim(radius: Dp = 18.dp): Modifier = this.drawBehind {
    val r = radius.toPx()
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.55f),
                Color.White.copy(alpha = 0.12f),
                Color.Transparent,
            ),
        ),
        cornerRadius = CornerRadius(r),
    )
}

/** coui 卡片（替换 M3 Card）。shape/elevation/colors 参数保留兼容，内部用 coui + 玻璃棱边。 */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    colors: Any? = null,
    elevation: Any? = null,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val radius = 18.dp
    CouiCard(
        modifier = modifier.kewuGlassRim(radius),
        cornerRadius = radius,
        colors = kewuCardColors(),
        onClick = if (onClick != null) {
            {
                kewuHaptic(KewuHapticKind.Tick)
                onClick()
            }
        } else null,
        content = content,
    )
}

/** coui 主按钮（替换 M3 Button）。 */
@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    colors: Any? = null,
    elevation: Any? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    CouiButton(
        onClick = {
            kewuHaptic(KewuHapticKind.Light)
            onClick()
        },
        modifier = modifier,
        enabled = enabled,
        cornerRadius = 14.dp,
        minHeight = 46.dp,
        // 调用方显式指定了容器色（旧版把整块按钮染成品牌青/粉/橙）→ 按 kewu 风格降为
        // 白底次要按钮，避免整屏彩色大色块；只有未指定颜色的主操作才用品牌主色。
        colors = if (colors != null) ButtonDefaults.buttonColors()
        else ButtonDefaults.buttonColorsPrimary(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

/** coui 次按钮（替换 M3 OutlinedButton / TextButton）。 */
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    colors: Any? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    elevation: Any? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    CouiButton(
        onClick = {
            kewuHaptic(KewuHapticKind.Tick)
            onClick()
        },
        modifier = modifier,
        enabled = enabled,
        cornerRadius = 14.dp,
        minHeight = 42.dp,
        colors = ButtonDefaults.buttonColors(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    colors: Any? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    elevation: Any? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick, modifier = modifier, enabled = enabled,
        shape = shape, colors = colors, border = null,
        contentPadding = contentPadding, interactionSource = interactionSource,
        content = content,
    )
}

/** coui 图标（替换 M3 Icon）。 */
@Composable
fun Icon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = COUITheme.colorScheme.onSurface,
) {
    CouiIcon(painter, contentDescription, modifier, tint)
}

@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = COUITheme.colorScheme.onSurface,
) {
    CouiIcon(imageVector, contentDescription, modifier, tint)
}

/** coui 图标按钮（替换 M3 IconButton）。 */
@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: Any? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    CouiIconButton(
        onClick = {
            kewuHaptic(KewuHapticKind.Tick)
            onClick()
        },
        modifier = modifier,
        enabled = enabled,
        content = content,
    )
}

// ───────────────────────── 输入框（coui 配色 + 玻璃棱边） ─────────────────────────

/**
 * 全局输入框：内部仍用 M3 OutlinedTextField 承载 label/placeholder/trailingIcon 等
 * 复杂槽位（coui TextField 无这些槽位），但**容器、描边、标签、光标、圆角全部改为
 * coui 色板 + 玻璃棱边**，视觉与 kewu 的 coui TextField 一致，且与 coui 卡片同风格。
 */
@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: androidx.compose.ui.text.TextStyle? = null,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation =
        androidx.compose.ui.text.input.VisualTransformation.None,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions =
        androidx.compose.foundation.text.KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions =
        androidx.compose.foundation.text.KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: MutableInteractionSource? = null,
    shape: Shape = RoundedCornerShape(14.dp),
    colors: Any? = null,
) {
    val cs = COUITheme.colorScheme
    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.kewuGlassRim(14.dp),
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle ?: androidx.compose.material3.LocalTextStyle.current,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            // coui TextFieldMode.Rectangle：无描边、浅色填充、圆角，聚焦时才显示品牌色
            focusedBorderColor = com.kewu.app.kewuui.KewuBlue,
            unfocusedBorderColor = Color.Transparent,
            disabledBorderColor = Color.Transparent,
            focusedLabelColor = com.kewu.app.kewuui.KewuBlue,
            unfocusedLabelColor = cs.onSurfaceSecondary,
            cursorColor = com.kewu.app.kewuui.KewuBlue,
            focusedContainerColor = cs.surfaceContainer,
            unfocusedContainerColor = cs.surfaceContainer,
            disabledContainerColor = cs.surfaceContainer,
        ),
    )
}

// ───────────────────────── 其余控件：全部走 coui 原生实现 ─────────────────────────

/** coui Switch（替换 M3 Switch）。 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: Any? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    io.github.suqi8.coui.kmp.basic.Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}

/** coui Checkbox（替换 M3 Checkbox）。 */
@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: Any? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    io.github.suqi8.coui.kmp.basic.Checkbox(
        state = androidx.compose.ui.state.ToggleableState(checked),
        onClick = { onCheckedChange?.invoke(!checked) },
        modifier = modifier,
        enabled = enabled,
    )
}

/** coui RadioButton（替换 M3 RadioButton）。 */
@Composable
fun RadioButton(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: Any? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    io.github.suqi8.coui.kmp.basic.RadioButton(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
    )
}

/** coui FAB（替换 M3 FloatingActionButton）。 */
@Composable
fun FloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color = COUITheme.colorScheme.primary,
    contentColor: Color = COUITheme.colorScheme.onPrimary,
    elevation: Any? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable () -> Unit,
) {
    io.github.suqi8.coui.kmp.basic.FloatingActionButton(
        onClick = {
            kewuHaptic(KewuHapticKind.Tick)
            onClick()
        },
        modifier = modifier,
        shape = shape,
        containerColor = containerColor,
        content = content,
    )
}

/** coui 次按钮（替换 M3 FilledTonalButton）。 */
@Composable
fun FilledTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(14.dp),
    colors: Any? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick, modifier = modifier, enabled = enabled, shape = shape,
        colors = colors, contentPadding = contentPadding,
        interactionSource = interactionSource, content = content,
    )
}

/** coui 竖向分割线（替换 M3 VerticalDivider）。 */
@Composable
fun VerticalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = 1.dp,
    color: Color = COUITheme.colorScheme.dividerLine,
) {
    io.github.suqi8.coui.kmp.basic.VerticalDivider(
        modifier = modifier, thickness = thickness, color = color,
    )
}

/** coui Badge（替换 M3 Badge）。 */
@Composable
fun Badge(
    modifier: Modifier = Modifier,
    containerColor: Color = COUITheme.colorScheme.error,
    contentColor: Color = COUITheme.colorScheme.onError,
    content: (@Composable () -> Unit)? = null,
) {
    io.github.suqi8.coui.kmp.basic.Badge(modifier = modifier)
}

/** coui BadgedBox（替换 M3 BadgedBox）：Badge 叠在内容右上角。 */
@Composable
fun BadgedBox(
    badge: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    androidx.compose.foundation.layout.Box(modifier = modifier) {
        content()
        androidx.compose.foundation.layout.Box(
            Modifier.align(Alignment.TopEnd)
        ) { badge() }
    }
}

/** coui 风格 TextField（替换 M3 TextField，保留 label/placeholder 等复杂槽位）。 */
@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation =
        androidx.compose.ui.text.input.VisualTransformation.None,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions =
        androidx.compose.foundation.text.KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions =
        androidx.compose.foundation.text.KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = RoundedCornerShape(14.dp),
    colors: Any? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, modifier = modifier,
        enabled = enabled, readOnly = readOnly, label = label,
        placeholder = placeholder, leadingIcon = leadingIcon,
        trailingIcon = trailingIcon, supportingText = supportingText,
        isError = isError, visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions, keyboardActions = keyboardActions,
        singleLine = singleLine, maxLines = maxLines, minLines = minLines,
        shape = shape, colors = colors, interactionSource = interactionSource,
    )
}
