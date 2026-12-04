package com.sftwr.cleandevelopment.musicplayer.designsystem.icon

import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.vector.ImageVector

val CaptionSearch: ImageVector
    get() {
        if (_captionSearch != null) {
            return _captionSearch!!
        }
        _captionSearch = materialIcon(name = "Filled.CaptionSearch") {
            materialPath(pathFillType = PathFillType.EvenOdd) {
                // Outer Caption Card Frame
                moveTo(5.0f, 3.0f)
                horizontalLineTo(17.0f)
                curveTo(18.1f, 3.0f, 19.0f, 3.9f, 19.0f, 5.0f)
                verticalLineTo(9.5f)
                curveTo(17.8f, 9.0f, 16.4f, 9.0f, 15.0f, 9.0f)
                curveTo(11.7f, 9.0f, 9.0f, 11.7f, 9.0f, 15.0f)
                curveTo(9.0f, 15.7f, 9.1f, 16.4f, 9.4f, 17.0f)
                horizontalLineTo(5.0f)
                curveTo(3.9f, 17.0f, 3.0f, 16.1f, 3.0f, 15.0f)
                verticalLineTo(5.0f)
                curveTo(3.0f, 3.9f, 3.9f, 3.0f, 5.0f, 3.0f)
                close()

                // Caption Line 1 (Top)
                moveTo(5.5f, 5.5f)
                horizontalLineTo(16.5f)
                curveTo(17.05f, 5.5f, 17.5f, 5.95f, 17.5f, 6.5f)
                curveTo(17.5f, 7.05f, 17.05f, 7.5f, 16.5f, 7.5f)
                horizontalLineTo(5.5f)
                curveTo(4.95f, 7.5f, 4.5f, 7.05f, 4.5f, 6.5f)
                curveTo(4.5f, 5.95f, 4.95f, 5.5f, 5.5f, 5.5f)
                close()

                // Caption Line 2 (Middle)
                moveTo(5.5f, 9.5f)
                horizontalLineTo(11.5f)
                curveTo(12.05f, 9.5f, 12.5f, 9.95f, 12.5f, 10.5f)
                curveTo(12.5f, 11.05f, 12.05f, 11.5f, 11.5f, 11.5f)
                horizontalLineTo(5.5f)
                curveTo(4.95f, 11.5f, 4.5f, 11.05f, 4.5f, 10.5f)
                curveTo(4.5f, 9.95f, 4.95f, 9.5f, 5.5f, 9.5f)
                close()

                // Caption Line 3 (Bottom short tag)
                moveTo(5.5f, 13.5f)
                horizontalLineTo(8.0f)
                curveTo(8.55f, 13.5f, 9.0f, 13.95f, 9.0f, 14.5f)
                curveTo(9.0f, 15.05f, 8.55f, 15.5f, 8.0f, 15.5f)
                horizontalLineTo(5.5f)
                curveTo(4.95f, 15.5f, 4.5f, 15.05f, 4.5f, 14.5f)
                curveTo(4.5f, 13.95f, 4.95f, 13.5f, 5.5f, 13.5f)
                close()
            }
            materialPath(pathFillType = PathFillType.EvenOdd) {
                // Magnifying Glass Outer Lens & Handle
                moveTo(15.0f, 10.5f)
                curveTo(17.48f, 10.5f, 19.5f, 12.52f, 19.5f, 15.0f)
                curveTo(19.5f, 16.12f, 19.09f, 17.15f, 18.41f, 17.94f)
                lineTo(21.47f, 21.0f)
                lineTo(20.06f, 22.41f)
                lineTo(17.0f, 19.35f)
                curveTo(16.42f, 19.76f, 15.74f, 20.0f, 15.0f, 20.0f)
                curveTo(12.24f, 20.0f, 10.0f, 17.76f, 10.0f, 15.0f)
                curveTo(10.0f, 12.24f, 12.24f, 10.5f, 15.0f, 10.5f)
                close()

                // Magnifying Glass Inner Lens Cutout
                moveTo(15.0f, 12.5f)
                curveTo(13.62f, 12.5f, 12.5f, 13.62f, 12.5f, 15.0f)
                curveTo(12.5f, 16.38f, 13.62f, 17.5f, 15.0f, 17.5f)
                curveTo(16.38f, 17.5f, 17.5f, 16.38f, 17.5f, 15.0f)
                curveTo(17.5f, 13.62f, 16.38f, 12.5f, 15.0f, 12.5f)
                close()
            }
        }
        return _captionSearch!!
    }

private var _captionSearch: ImageVector? = null
