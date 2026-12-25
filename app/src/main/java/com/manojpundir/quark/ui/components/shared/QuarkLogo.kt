package com.manojpundir.quark.ui.components.shared

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.manojpundir.quark.R

private const val LOGO_ASPECT = 1f
private const val FULL_COLOR_LOGO_INSET = 0.14f

/**
 * The app's logo mark. Uses the full-color Quark icon on a white masked surface by default, or a
 * tinted badge + silhouette glyph when callers supply explicit [shapeColor] and [glyphColor].
 */
@Composable
fun QuarkLogo(
    modifier: Modifier = Modifier,
    shapeColor: Color = Color.Unspecified,
    glyphColor: Color = Color.Unspecified,
) {
    val useTintedMask = shapeColor != Color.Unspecified || glyphColor != Color.Unspecified
    if (useTintedMask) {
        val resolvedShape = if (shapeColor != Color.Unspecified) shapeColor else MaterialTheme.colorScheme.primary
        val resolvedGlyph = if (glyphColor != Color.Unspecified) glyphColor else MaterialTheme.colorScheme.onPrimary
        Box(modifier.aspectRatio(LOGO_ASPECT)) {
            Icon(
                painter = painterResource(R.drawable.ic_quark_badge_shape),
                contentDescription = null,
                tint = resolvedShape,
                modifier = Modifier.fillMaxSize(),
            )
            Icon(
                painter = painterResource(R.drawable.ic_quark_badge_glyph),
                contentDescription = null,
                tint = resolvedGlyph,
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        Surface(
            modifier = modifier.aspectRatio(LOGO_ASPECT),
            shape = MaterialTheme.shapes.large,
            color = Color.White,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.drawable.ic_quark_logo),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(1f - FULL_COLOR_LOGO_INSET).padding(2.dp),
                )
            }
        }
    }
}
