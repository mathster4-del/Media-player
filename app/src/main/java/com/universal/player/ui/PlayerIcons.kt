package com.universal.player.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Lightweight custom vector icons so we never need material-icons-extended (~7 MB APK savings).
 */
object PlayerIcons {

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    val Play: ImageVector by lazy {
        icon("Play") {
            path(fill = SolidColor(Color.White)) {
                moveTo(8f, 5.14f)
                verticalLineTo(18.86f)
                curveTo(8f, 19.65f, 8.87f, 20.13f, 9.54f, 19.71f)
                lineTo(19.91f, 12.85f)
                curveTo(20.51f, 12.45f, 20.51f, 11.55f, 19.91f, 11.15f)
                lineTo(9.54f, 4.29f)
                curveTo(8.87f, 3.87f, 8f, 4.35f, 8f, 5.14f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            path(fill = SolidColor(Color.White)) {
                moveTo(6f, 5f)
                horizontalLineTo(10f)
                verticalLineTo(19f)
                horizontalLineTo(6f)
                close()
                moveTo(14f, 5f)
                horizontalLineTo(18f)
                verticalLineTo(19f)
                horizontalLineTo(14f)
                close()
            }
        }
    }

    val Rewind10: ImageVector by lazy {
        icon("Rewind10") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 5f)
                lineTo(7f, 8f)
                lineTo(11f, 11f)
                moveTo(7.5f, 8f)
                horizontalLineTo(13.5f)
                curveTo(16.54f, 8f, 19f, 10.46f, 19f, 13.5f)
                curveTo(19f, 16.54f, 16.54f, 19f, 13.5f, 19f)
                horizontalLineTo(7f)
            }
        }
    }

    val Forward10: ImageVector by lazy {
        icon("Forward10") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 5f)
                lineTo(17f, 8f)
                lineTo(13f, 11f)
                moveTo(16.5f, 8f)
                horizontalLineTo(10.5f)
                curveTo(7.46f, 8f, 5f, 10.46f, 5f, 13.5f)
                curveTo(5f, 16.54f, 7.46f, 19f, 10.5f, 19f)
                horizontalLineTo(17f)
            }
        }
    }

    val VolumeUp: ImageVector by lazy {
        icon("VolumeUp") {
            path(fill = SolidColor(Color.White)) {
                moveTo(3f, 9f)
                verticalLineTo(15f)
                horizontalLineTo(7f)
                lineTo(12f, 20f)
                verticalLineTo(4f)
                lineTo(7f, 9f)
                horizontalLineTo(3f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(15.5f, 8.5f)
                curveTo(17f, 10f, 17f, 14f, 15.5f, 15.5f)
                moveTo(18.5f, 5.5f)
                curveTo(21.5f, 8.5f, 21.5f, 15.5f, 18.5f, 18.5f)
            }
        }
    }

    val VolumeOff: ImageVector by lazy {
        icon("VolumeOff") {
            path(fill = SolidColor(Color.White)) {
                moveTo(3f, 9f)
                verticalLineTo(15f)
                horizontalLineTo(7f)
                lineTo(12f, 20f)
                verticalLineTo(4f)
                lineTo(7f, 9f)
                horizontalLineTo(3f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(16f, 9f)
                lineTo(21f, 15f)
                moveTo(21f, 9f)
                lineTo(16f, 15f)
            }
        }
    }

    val Brightness: ImageVector by lazy {
        icon("Brightness") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 2f)
                verticalLineTo(4.5f)
                moveTo(12f, 19.5f)
                verticalLineTo(22f)
                moveTo(4.93f, 4.93f)
                lineTo(6.7f, 6.7f)
                moveTo(17.3f, 17.3f)
                lineTo(19.07f, 19.07f)
                moveTo(2f, 12f)
                horizontalLineTo(4.5f)
                moveTo(19.5f, 12f)
                horizontalLineTo(22f)
                moveTo(4.93f, 19.07f)
                lineTo(6.7f, 17.3f)
                moveTo(17.3f, 6.7f)
                lineTo(19.07f, 4.93f)
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 7.5f)
                curveTo(9.51f, 7.5f, 7.5f, 9.51f, 7.5f, 12f)
                curveTo(7.5f, 14.49f, 9.51f, 16.5f, 12f, 16.5f)
                curveTo(14.49f, 16.5f, 16.5f, 14.49f, 16.5f, 12f)
                curveTo(16.5f, 9.51f, 14.49f, 7.5f, 12f, 7.5f)
                close()
            }
        }
    }

    val Subtitles: ImageVector by lazy {
        icon("Subtitles") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 6f)
                horizontalLineTo(21f)
                verticalLineTo(18f)
                horizontalLineTo(3f)
                close()
            }
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(6.5f, 11.5f)
                horizontalLineTo(10.5f)
                moveTo(13.5f, 11.5f)
                horizontalLineTo(17.5f)
                moveTo(6.5f, 14.5f)
                horizontalLineTo(14.5f)
            }
        }
    }

    val AudioTrack: ImageVector by lazy {
        icon("AudioTrack") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4f, 10f)
                verticalLineTo(14f)
                moveTo(8f, 6f)
                verticalLineTo(18f)
                moveTo(12f, 3f)
                verticalLineTo(21f)
                moveTo(16f, 7f)
                verticalLineTo(17f)
                moveTo(20f, 10f)
                verticalLineTo(14f)
            }
        }
    }

    val Speed: ImageVector by lazy {
        icon("Speed") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(4f, 16f)
                curveTo(4f, 11.58f, 7.58f, 8f, 12f, 8f)
                curveTo(16.42f, 8f, 20f, 11.58f, 20f, 16f)
                moveTo(12f, 16f)
                lineTo(16f, 11f)
            }
        }
    }

    val AspectRatio: ImageVector by lazy {
        icon("AspectRatio") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5f)
                horizontalLineTo(21f)
                verticalLineTo(19f)
                horizontalLineTo(3f)
                close()
                moveTo(7f, 11f)
                verticalLineTo(9f)
                horizontalLineTo(9f)
                moveTo(17f, 13f)
                verticalLineTo(15f)
                horizontalLineTo(15f)
            }
        }
    }

    val PictureInPicture: ImageVector by lazy {
        icon("PictureInPicture") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5f)
                horizontalLineTo(21f)
                verticalLineTo(19f)
                horizontalLineTo(3f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(12f, 11.5f)
                horizontalLineTo(19f)
                verticalLineTo(16.5f)
                horizontalLineTo(12f)
                close()
            }
        }
    }

    val Headphones: ImageVector by lazy {
        icon("Headphones") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 14f)
                verticalLineTo(12f)
                curveTo(4f, 7.58f, 7.58f, 4f, 12f, 4f)
                curveTo(16.42f, 4f, 20f, 7.58f, 20f, 12f)
                verticalLineTo(14f)
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(3f, 13f)
                horizontalLineTo(6.5f)
                verticalLineTo(19f)
                horizontalLineTo(3f)
                close()
                moveTo(17.5f, 13f)
                horizontalLineTo(21f)
                verticalLineTo(19f)
                horizontalLineTo(17.5f)
                close()
            }
        }
    }

    val Lock: ImageVector by lazy {
        icon("Lock") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 11f)
                horizontalLineTo(18f)
                verticalLineTo(20f)
                horizontalLineTo(6f)
                close()
                moveTo(8.5f, 11f)
                verticalLineTo(8f)
                curveTo(8.5f, 6.07f, 10.07f, 4.5f, 12f, 4.5f)
                curveTo(13.93f, 4.5f, 15.5f, 6.07f, 15.5f, 8f)
                verticalLineTo(11f)
            }
        }
    }

    val Unlock: ImageVector by lazy {
        icon("Unlock") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 11f)
                horizontalLineTo(18f)
                verticalLineTo(20f)
                horizontalLineTo(6f)
                close()
                moveTo(8.5f, 11f)
                verticalLineTo(8f)
                curveTo(8.5f, 6.07f, 10.07f, 4.5f, 12f, 4.5f)
                curveTo(13.4f, 4.5f, 14.6f, 5.3f, 15.1f, 6.5f)
            }
        }
    }

    val RotateScreen: ImageVector by lazy {
        icon("RotateScreen") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 4f)
                horizontalLineTo(15f)
                verticalLineTo(16f)
                horizontalLineTo(7f)
                close()
                moveTo(15f, 19f)
                horizontalLineTo(19f)
                verticalLineTo(11f)
            }
        }
    }

    val Usb: ImageVector by lazy {
        icon("Usb") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                verticalLineTo(19f)
                moveTo(9.5f, 5.5f)
                lineTo(12f, 3f)
                lineTo(14.5f, 5.5f)
                moveTo(12f, 15f)
                lineTo(7f, 11.5f)
                verticalLineTo(9f)
                moveTo(12f, 13f)
                lineTo(17f, 10f)
                verticalLineTo(8f)
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(10f, 18.5f)
                horizontalLineTo(14f)
                verticalLineTo(21.5f)
                horizontalLineTo(10f)
                close()
            }
        }
    }

    val Folder: ImageVector by lazy {
        icon("Folder") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 6f)
                horizontalLineTo(9.5f)
                lineTo(11.5f, 8.5f)
                horizontalLineTo(21f)
                verticalLineTo(19f)
                horizontalLineTo(3f)
                close()
            }
        }
    }

    val Stream: ImageVector by lazy {
        icon("Stream") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 12f)
                lineTo(12.01f, 12f)
                moveTo(8.5f, 8.5f)
                curveTo(6.6f, 10.4f, 6.6f, 13.6f, 8.5f, 15.5f)
                moveTo(15.5f, 8.5f)
                curveTo(17.4f, 10.4f, 17.4f, 13.6f, 15.5f, 15.5f)
                moveTo(5.5f, 5.5f)
                curveTo(2f, 9f, 2f, 15f, 5.5f, 18.5f)
                moveTo(18.5f, 5.5f)
                curveTo(22f, 9f, 22f, 15f, 18.5f, 18.5f)
            }
        }
    }

    val Film: ImageVector by lazy {
        icon("Film") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5f)
                horizontalLineTo(21f)
                verticalLineTo(19f)
                horizontalLineTo(3f)
                close()
                moveTo(7f, 5f)
                verticalLineTo(19f)
                moveTo(17f, 5f)
                verticalLineTo(19f)
                moveTo(3f, 9.5f)
                horizontalLineTo(7f)
                moveTo(3f, 14.5f)
                horizontalLineTo(7f)
                moveTo(17f, 9.5f)
                horizontalLineTo(21f)
                moveTo(17f, 14.5f)
                horizontalLineTo(21f)
            }
        }
    }

    val MusicNote: ImageVector by lazy {
        icon("MusicNote") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 17f)
                verticalLineTo(6f)
                lineTo(19f, 4f)
                verticalLineTo(15f)
                moveTo(9f, 17f)
                curveTo(9f, 18.66f, 7.66f, 20f, 6f, 20f)
                curveTo(4.34f, 20f, 3f, 18.66f, 3f, 17f)
                curveTo(3f, 15.34f, 4.34f, 14f, 6f, 14f)
                curveTo(7.66f, 14f, 9f, 15.34f, 9f, 17f)
                close()
                moveTo(19f, 15f)
                curveTo(19f, 16.66f, 17.66f, 18f, 16f, 18f)
                curveTo(14.34f, 18f, 13f, 16.66f, 13f, 15f)
                curveTo(13f, 13.34f, 14.34f, 12f, 16f, 12f)
                curveTo(17.66f, 12f, 19f, 13.34f, 19f, 15f)
                close()
            }
        }
    }

    val Storage: ImageVector by lazy {
        icon("Storage") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 5f)
                horizontalLineTo(20f)
                verticalLineTo(11f)
                horizontalLineTo(4f)
                close()
                moveTo(4f, 13f)
                horizontalLineTo(20f)
                verticalLineTo(19f)
                horizontalLineTo(4f)
                close()
            }
            path(fill = SolidColor(Color.White)) {
                moveTo(7f, 7.2f)
                horizontalLineTo(9f)
                verticalLineTo(8.8f)
                horizontalLineTo(7f)
                close()
                moveTo(7f, 15.2f)
                horizontalLineTo(9f)
                verticalLineTo(16.8f)
                horizontalLineTo(7f)
                close()
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 12f)
                horizontalLineTo(5f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12.5f)
                lineTo(9.5f, 17f)
                lineTo(19f, 7.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val Info: ImageVector by lazy {
        icon("Info") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 3f)
                curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
                curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
                curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
                curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
                close()
                moveTo(12f, 11f)
                verticalLineTo(16f)
                moveTo(12f, 8f)
                verticalLineTo(8.2f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 11f)
                curveTo(19.5f, 7f, 16.1f, 4f, 12f, 4f)
                curveTo(7.58f, 4f, 4f, 7.58f, 4f, 12f)
                curveTo(4f, 16.42f, 7.58f, 20f, 12f, 20f)
                curveTo(15.2f, 20f, 17.95f, 18.12f, 19.22f, 15.4f)
                moveTo(20f, 5f)
                verticalLineTo(11f)
                horizontalLineTo(14f)
            }
        }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(10.5f, 4f)
                curveTo(6.91f, 4f, 4f, 6.91f, 4f, 10.5f)
                curveTo(4f, 14.09f, 6.91f, 17f, 10.5f, 17f)
                curveTo(14.09f, 17f, 17f, 14.09f, 17f, 10.5f)
                curveTo(17f, 6.91f, 14.09f, 4f, 10.5f, 4f)
                close()
                moveTo(15.5f, 15.5f)
                lineTo(20f, 20f)
            }
        }
    }
}
