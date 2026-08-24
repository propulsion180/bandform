package xyz.wmmp.bandform_android.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Squared, boxy corners matching the web app (nearly everything uses --radius-xs
// = 2px; --sm 4, --md 8, --lg 16). Cards/inputs/chips/dialogs pick these up from
// the theme; buttons/FABs take `shape = MaterialTheme.shapes.small` explicitly.
val BandformShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)
