package com.huseyindev.framesafe.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Compact inlined Material Rounded vectors for icons whose multi-contour path strings exceed
 * Android Lint's 800-character XML VectorPath threshold, keeping zero dependency on
 * `material-icons-extended`.
 */
object FpsPalVectors {
    val BugReport: ImageVector by lazy {
        ImageVector.Builder(
            name = "BugReport",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = addPathNodes(
                "M19,8h-1.81c-0.45,-0.78,-1.07,-1.45,-1.82,-1.96l0.93,-0.93c0.39,-0.39,0.39,-1.02,0,-1.41c-0.39,-0.39,-1.02,-0.39,-1.41,0l-1.47,1.47C12.96,5.06,12.49,5,12,5s-0.96,0.06,-1.41,0.17L9.11,3.7c-0.39,-0.39,-1.02,-0.39,-1.41,0c-0.39,0.39,-0.39,1.02,0,1.41l0.92,0.93C7.88,6.55,7.26,7.22,6.81,8L5,8c-0.55,0,-1,0.45,-1,1s0.45,1,1,1h1.09c-0.05,0.33,-0.09,0.66,-0.09,1v1L5,12c-0.55,0,-1,0.45,-1,1s0.45,1,1,1h1v1c0,0.34,0.04,0.67,0.09,1L5,16c-0.55,0,-1,0.45,-1,1s0.45,1,1,1h1.81c1.04,1.79,2.97,3,5.19,3s4.15,-1.21,5.19,-3L19,18c0.55,0,1,-0.45,1,-1s-0.45,-1,-1,-1h-1.09c0.05,-0.33,0.09,-0.66,0.09,-1v-1h1c0.55,0,1,-0.45,1,-1s-0.45,-1,-1,-1h-1v-1c0,-0.34,-0.04,-0.67,-0.09,-1L19,10c0.55,0,1,-0.45,1,-1s-0.45,-1,-1,-1ZM13,16h-2c-0.55,0,-1,-0.45,-1,-1s0.45,-1,1,-1h2c0.55,0,1,0.45,1,1s-0.45,1,-1,1ZM13,12h-2c-0.55,0,-1,-0.45,-1,-1s0.45,-1,1,-1h2c0.55,0,1,0.45,1,1s-0.45,1,-1,1Z"
            ),
            fill = SolidColor(Color.Black)
        ).build()
    }

    val Language: ImageVector by lazy {
        ImageVector.Builder(
            name = "Language",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = addPathNodes(
                "M11.99,2C6.47,2,2,6.48,2,12s4.47,10,9.99,10C17.52,22,22,17.52,22,12S17.52,2,11.99,2ZM18.92,8h-2.95c-0.32,-1.25,-0.78,-2.45,-1.38,-3.56c1.84,0.63,3.37,1.91,4.33,3.56ZM12,4.04c0.83,1.2,1.48,2.53,1.91,3.96h-3.82c0.43,-1.43,1.08,-2.76,1.91,-3.96ZM4.26,14C4.1,13.36,4,12.69,4,12s0.1,-1.36,0.26,-2h3.38c-0.08,0.66,-0.14,1.32,-0.14,2s0.06,1.34,0.14,2L4.26,14ZM5.08,16h2.95c0.32,1.25,0.78,2.45,1.38,3.56c-1.84,-0.63,-3.37,-1.9,-4.33,-3.56ZM8.03,8L5.08,8c0.96,-1.66,2.49,-2.93,4.33,-3.56C8.81,5.55,8.35,6.75,8.03,8ZM12,19.96c-0.83,-1.2,-1.48,-2.53,-1.91,-3.96h3.82c-0.43,1.43,-1.08,2.76,-1.91,3.96ZM14.34,14L9.66,14c-0.09,-0.66,-0.16,-1.32,-0.16,-2s0.07,-1.35,0.16,-2h4.68c0.09,0.65,0.16,1.32,0.16,2s-0.07,1.34,-0.16,2ZM14.59,19.56c0.6,-1.11,1.06,-2.31,1.38,-3.56h2.95c-0.96,1.65,-2.49,2.93,-4.33,3.56ZM16.36,14c0.08,-0.66,0.14,-1.32,0.14,-2s-0.06,-1.34,-0.14,-2h3.38c0.16,0.64,0.26,1.31,0.26,2s-0.1,1.36,-0.26,2h-3.38Z"
            ),
            fill = SolidColor(Color.Black)
        ).build()
    }

    val Crown: ImageVector by lazy {
        ImageVector.Builder(
            name = "Crown",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = addPathNodes(
                "M5,16L3,5l5.5,5L12,4l3.5,6L21,5l-2,11H5ZM5,19c0,0.55,0.45,1,1,1h12c0.55,0,1,-0.45,1,-1v-1H5v1Z"
            ),
            fill = SolidColor(Color.Black)
        ).build()
    }

    val Lock: ImageVector by lazy {
        ImageVector.Builder(
            name = "Lock",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = addPathNodes(
                "M18,8h-1V6c0,-2.76,-2.24,-5,-5,-5S7,3.24,7,6v2H6c-1.1,0,-2,0.9,-2,2v10c0,1.1,0.9,2,2,2h12c1.1,0,2,-0.9,2,-2V10c0,-1.1,-0.9,-2,-2,-2ZM9,6c0,-1.66,1.34,-3,3,-3s3,1.34,3,3v2H9V6ZM12,17c-1.1,0,-2,-0.9,-2,-2s0.9,-2,2,-2s2,0.9,2,2s-0.9,2,-2,2Z"
            ),
            fill = SolidColor(Color.Black)
        ).build()
    }

    val Snowflake: ImageVector by lazy {
        ImageVector.Builder(
            name = "Snowflake",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = addPathNodes(
                "M21,11h-3.17l1.83,-1.83c0.39,-0.39,0.39,-1.02,0,-1.41c-0.39,-0.39,-1.02,-0.39,-1.41,0L15,11h-2V9l3.25,-3.25c0.39,-0.39,0.39,-1.02,0,-1.41c-0.39,-0.39,-1.02,-0.39,-1.41,0L13,6.17V3c0,-0.55,-0.45,-1,-1,-1s-1,0.45,-1,1v3.17L9.16,4.34c-0.39,-0.39,-1.02,-0.39,-1.41,0c-0.39,0.39,-0.39,1.02,0,1.41L11,9v2H9L5.75,7.75c-0.39,-0.39,-1.02,-0.39,-1.41,0c-0.39,0.39,-0.39,1.02,0,1.41L6.17,11H3c-0.55,0,-1,0.45,-1,1s0.45,1,1,1h3.17l-1.83,1.83c-0.39,0.39,-0.39,1.02,0,1.41c0.39,0.39,1.02,0.39,1.41,0L9,13h2v2l-3.25,3.25c-0.39,0.39,-0.39,1.02,0,1.41c0.39,0.39,1.02,0.39,1.41,0L11,17.83V21c0,0.55,0.45,1,1,1s1,-0.45,1,-1v-3.17l1.83,1.83c0.39,0.39,1.02,0.39,1.41,0c0.39,-0.39,0.39,-1.02,0,-1.41L13,15v-2h2l3.25,3.25c0.39,0.39,1.02,0.39,1.41,0c0.39,-0.39,0.39,-1.02,0,-1.41L17.83,13H21c0.55,0,1,-0.45,1,-1S21.55,11,21,11Z"
            ),
            fill = SolidColor(Color.Black)
        ).build()
    }

    val BalanceScale: ImageVector by lazy {
        ImageVector.Builder(
            name = "BalanceScale",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = addPathNodes(
                "M12,3c-1.1,0,-2,0.9,-2,2H5c-0.55,0,-1,0.45,-1,1s0.45,1,1,1h1.18L3.2,13.6C3.07,13.88,3,14.19,3,14.5C3,16.43,4.57,18,6.5,18S10,16.43,10,14.5c0,-0.31,-0.07,-0.62,-0.2,-0.9L6.82,7H10v12H7c-0.55,0,-1,0.45,-1,1s0.45,1,1,1h10c0.55,0,1,-0.45,1,-1s-0.45,-1,-1,-1h-3V7h3.18l-2.98,6.6c-0.13,0.28,-0.2,0.59,-0.2,0.9c0,1.93,1.57,3.5,3.5,3.5S21,16.43,21,14.5c0,-0.31,-0.07,-0.62,-0.2,-0.9L17.82,7H19c0.55,0,1,-0.45,1,-1s-0.45,-1,-1,-1h-5C14,3.9,13.1,3,12,3ZM6.5,16c-0.83,0,-1.5,-0.67,-1.5,-1.5h3C8,15.33,7.33,16,6.5,16ZM17.5,16c-0.83,0,-1.5,-0.67,-1.5,-1.5h3C19,15.33,18.33,16,17.5,16Z"
            ),
            fill = SolidColor(Color.Black)
        ).build()
    }

    val Bolt: ImageVector by lazy {
        ImageVector.Builder(
            name = "Bolt",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).addPath(
            pathData = addPathNodes(
                "M11,21h-1l1,-7H7.5c-0.58,0,-0.57,-0.32,-0.38,-0.66c0.19,-0.34,0.05,-0.08,0.07,-0.12C8.48,10.94,10.42,7.54,13,3h1l-1,7h3.5c0.49,0,0.56,0.33,0.47,0.51l-0.07,0.15C12.96,17.55,11,21,11,21Z"
            ),
            fill = SolidColor(Color.Black)
        ).build()
    }
}
