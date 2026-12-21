package hu.ulpifex.nagyanyacsavar.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.ulpifex.nagyanyacsavar.R

/** Icons that the small Material icon set does not have (paths from the Material icons, Apache 2.0). */
object GameIcons {
    val Undo: ImageVector by lazy {
        icon("M12.5,8c-2.65,0 -5.05,0.99 -6.9,2.6L2,7v9h9l-3.62,-3.62c1.39,-1.16 3.16,-1.88 5.12,-1.88 3.54,0 6.55,2.31 7.6,5.5l2.37,-0.78C21.08,11.03 17.15,8 12.5,8z")
    }
    val Bulb: ImageVector by lazy {
        icon("M9,21c0,0.55 0.45,1 1,1h4c0.55,0 1,-0.45 1,-1v-1L9,20v1zM12,2C8.14,2 5,5.14 5,9c0,2.38 1.19,4.47 3,5.74L8,17c0,0.55 0.45,1 1,1h6c0.55,0 1,-0.45 1,-1v-2.26c1.81,-1.27 3,-3.36 3,-5.74 0,-3.86 -3.14,-7 -7,-7z")
    }

    private fun icon(pathData: String) = ImageVector.Builder(
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).addPath(pathData = addPathNodes(pathData), fill = SolidColor(Color.Black)).build()
}

/** A large, high-contrast button: a filled one for the main action, an outlined one for the others. */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    icon: ImageVector? = null,
    subtitle: String? = null,
    minHeight: Dp = 80.dp,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(20.dp)
    val content = if (primary) p.onPrimary else p.text
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clip(shape)
            .background(if (primary) p.primary else Color.Transparent)
            .border(BorderStroke(3.dp, if (primary) p.primary else p.secondaryBorder), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(38.dp))
            Spacer(Modifier.width(14.dp))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text,
                color = content,
                fontSize = 27.sp,
                lineHeight = 31.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            if (subtitle != null) {
                Text(subtitle, color = content, fontSize = 21.sp, lineHeight = 25.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

/** The bar at the top of the menu screens: a big back button and the title. */
@Composable
fun ScreenHeader(title: String, onBack: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .background(p.bar)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BarButton(stringResource(R.string.back), Icons.AutoMirrored.Filled.ArrowBack, onBack)
        Spacer(Modifier.width(16.dp))
        Text(title, color = p.text, fontSize = 28.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** A compact outlined button for the top bars. */
@Composable
fun BarButton(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .heightIn(min = 58.dp)
            .clip(shape)
            .border(3.dp, p.secondaryBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = p.text, modifier = Modifier.size(30.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = p.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}
