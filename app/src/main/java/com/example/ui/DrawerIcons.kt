package com.example.ui

import androidx.compose.material.icons.materialIcon
import androidx.compose.material.icons.materialPath
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Lightweight inline Material vector icons replacing the multi-megabyte
 * material-icons-extended library to keep the APK compact (<3 MB release target).
 */
object DrawerIcons {

  val Apps: ImageVector by lazy {
    materialIcon(name = "Drawer.Apps") {
      materialPath {
        moveTo(4f, 8f)
        horizontalLineTo(8f)
        verticalLineTo(4f)
        horizontalLineTo(4f)
        verticalLineTo(8f)
        close()
        moveTo(10f, 20f)
        horizontalLineTo(14f)
        verticalLineTo(16f)
        horizontalLineTo(10f)
        verticalLineTo(20f)
        close()
        moveTo(4f, 20f)
        horizontalLineTo(8f)
        verticalLineTo(16f)
        horizontalLineTo(4f)
        verticalLineTo(20f)
        close()
        moveTo(4f, 14f)
        horizontalLineTo(8f)
        verticalLineTo(10f)
        horizontalLineTo(4f)
        verticalLineTo(14f)
        close()
        moveTo(10f, 14f)
        horizontalLineTo(14f)
        verticalLineTo(10f)
        horizontalLineTo(10f)
        verticalLineTo(14f)
        close()
        moveTo(16f, 4f)
        verticalLineTo(8f)
        horizontalLineTo(20f)
        verticalLineTo(4f)
        horizontalLineTo(16f)
        close()
        moveTo(10f, 8f)
        horizontalLineTo(14f)
        verticalLineTo(4f)
        horizontalLineTo(10f)
        verticalLineTo(8f)
        close()
        moveTo(16f, 14f)
        horizontalLineTo(20f)
        verticalLineTo(10f)
        horizontalLineTo(16f)
        verticalLineTo(14f)
        close()
        moveTo(16f, 20f)
        horizontalLineTo(20f)
        verticalLineTo(16f)
        horizontalLineTo(16f)
        verticalLineTo(20f)
        close()
      }
    }
  }

  val DeleteOutline: ImageVector by lazy {
    materialIcon(name = "Drawer.DeleteOutline") {
      materialPath {
        moveTo(6f, 19f)
        curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f)
        horizontalLineTo(16f)
        curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f)
        verticalLineTo(7f)
        horizontalLineTo(6f)
        verticalLineTo(19f)
        close()
        moveTo(8f, 9f)
        horizontalLineTo(16f)
        verticalLineTo(19f)
        horizontalLineTo(8f)
        verticalLineTo(9f)
        close()
        moveTo(15.5f, 4f)
        lineTo(14.5f, 3f)
        horizontalLineTo(9.5f)
        lineTo(8.5f, 4f)
        horizontalLineTo(5f)
        verticalLineTo(6f)
        horizontalLineTo(19f)
        verticalLineTo(4f)
        horizontalLineTo(15.5f)
        close()
      }
    }
  }

  val OpenWith: ImageVector by lazy {
    materialIcon(name = "Drawer.OpenWith") {
      materialPath {
        moveTo(10f, 9f)
        horizontalLineTo(14f)
        verticalLineTo(6f)
        horizontalLineTo(17f)
        lineTo(12f, 1f)
        lineTo(7f, 6f)
        horizontalLineTo(10f)
        verticalLineTo(9f)
        close()
        moveTo(9f, 10f)
        horizontalLineTo(6f)
        verticalLineTo(7f)
        lineTo(1f, 12f)
        lineTo(6f, 17f)
        verticalLineTo(14f)
        horizontalLineTo(9f)
        verticalLineTo(10f)
        close()
        moveTo(23f, 12f)
        lineTo(18f, 7f)
        verticalLineTo(10f)
        horizontalLineTo(15f)
        verticalLineTo(14f)
        horizontalLineTo(18f)
        verticalLineTo(17f)
        lineTo(23f, 12f)
        close()
        moveTo(14f, 15f)
        horizontalLineTo(10f)
        verticalLineTo(18f)
        horizontalLineTo(7f)
        lineTo(12f, 23f)
        lineTo(17f, 18f)
        horizontalLineTo(14f)
        verticalLineTo(15f)
        close()
      }
    }
  }

  val PowerSettingsNew: ImageVector by lazy {
    materialIcon(name = "Drawer.PowerSettingsNew") {
      materialPath {
        moveTo(13f, 3f)
        horizontalLineTo(11f)
        verticalLineTo(13f)
        horizontalLineTo(13f)
        verticalLineTo(3f)
        close()
        moveTo(17.83f, 5.17f)
        lineTo(16.42f, 6.58f)
        curveTo(17.99f, 7.86f, 19f, 9.81f, 19f, 12f)
        curveTo(19f, 15.87f, 15.87f, 19f, 12f, 19f)
        curveTo(8.13f, 19f, 5f, 15.87f, 5f, 12f)
        curveTo(5f, 9.81f, 6.01f, 7.86f, 7.58f, 6.58f)
        lineTo(6.17f, 5.17f)
        curveTo(4.23f, 6.82f, 3f, 9.26f, 3f, 12f)
        curveTo(3f, 16.97f, 7.03f, 21f, 12f, 21f)
        curveTo(16.97f, 21f, 21f, 16.97f, 21f, 12f)
        curveTo(21f, 9.26f, 19.77f, 6.82f, 17.83f, 5.17f)
        close()
      }
    }
  }

  val Remove: ImageVector by lazy {
    materialIcon(name = "Drawer.Remove") {
      materialPath {
        moveTo(18f, 13f)
        horizontalLineTo(6f)
        curveTo(5.45f, 13f, 5f, 12.55f, 5f, 12f)
        curveTo(5f, 11.45f, 5.45f, 11f, 6f, 11f)
        horizontalLineTo(18f)
        curveTo(18.55f, 11f, 19f, 11.45f, 19f, 12f)
        curveTo(19f, 12.55f, 18.55f, 13f, 18f, 13f)
        close()
      }
    }
  }

  val RestartAlt: ImageVector by lazy {
    materialIcon(name = "Drawer.RestartAlt") {
      materialPath {
        moveTo(12f, 5f)
        verticalLineTo(2.21f)
        curveTo(12f, 1.76f, 11.46f, 1.54f, 11.15f, 1.86f)
        lineTo(7.35f, 5.65f)
        curveTo(7.15f, 5.85f, 7.15f, 6.16f, 7.35f, 6.36f)
        lineTo(11.14f, 10.15f)
        curveTo(11.46f, 10.46f, 12f, 10.24f, 12f, 9.79f)
        verticalLineTo(7f)
        curveTo(15.73f, 7f, 18.68f, 10.42f, 17.86f, 14.29f)
        curveTo(17.39f, 16.56f, 15.55f, 18.39f, 13.29f, 18.86f)
        curveTo(9.72f, 19.61f, 6.54f, 17.16f, 6.06f, 13.85f)
        curveTo(5.99f, 13.37f, 5.57f, 13f, 5.08f, 13f)
        curveTo(4.48f, 13f, 4f, 13.53f, 4.08f, 14.13f)
        curveTo(4.7f, 18.52f, 8.88f, 21.77f, 13.61f, 20.85f)
        curveTo(16.73f, 20.24f, 19.24f, 17.73f, 19.85f, 14.61f)
        curveTo(20.84f, 9.48f, 16.94f, 5f, 12f, 5f)
        close()
      }
    }
  }

  val SettingsInputHdmi: ImageVector by lazy {
    materialIcon(name = "Drawer.SettingsInputHdmi") {
      materialPath {
        moveTo(18f, 7f)
        verticalLineTo(4f)
        curveTo(18f, 2.9f, 17.1f, 2f, 16f, 2f)
        horizontalLineTo(8f)
        curveTo(6.9f, 2f, 6f, 2.9f, 6f, 4f)
        verticalLineTo(7f)
        curveTo(5.45f, 7f, 5f, 7.45f, 5f, 8f)
        verticalLineTo(12.7f)
        curveTo(5f, 12.9f, 5.06f, 13.09f, 5.17f, 13.25f)
        lineTo(8f, 19f)
        verticalLineTo(21f)
        curveTo(8f, 21.55f, 8.45f, 22f, 9f, 22f)
        horizontalLineTo(15f)
        curveTo(15.55f, 22f, 16f, 21.55f, 16f, 21f)
        verticalLineTo(19f)
        lineTo(18.83f, 13.25f)
        curveTo(18.94f, 13.09f, 19f, 12.9f, 19f, 12.7f)
        verticalLineTo(8f)
        curveTo(19f, 7.45f, 18.55f, 7f, 18f, 7f)
        close()
        moveTo(8f, 4f)
        horizontalLineTo(16f)
        verticalLineTo(7f)
        horizontalLineTo(14f)
        verticalLineTo(5.5f)
        curveTo(14f, 5.22f, 13.78f, 5f, 13.5f, 5f)
        curveTo(13.22f, 5f, 13f, 5.22f, 13f, 5.5f)
        verticalLineTo(7f)
        horizontalLineTo(11f)
        verticalLineTo(5.5f)
        curveTo(11f, 5.22f, 10.78f, 5f, 10.5f, 5f)
        curveTo(10.22f, 5f, 10f, 5.22f, 10f, 5.5f)
        verticalLineTo(7f)
        horizontalLineTo(8f)
        verticalLineTo(4f)
        close()
      }
    }
  }

  val StarBorder: ImageVector by lazy {
    materialIcon(name = "Drawer.StarBorder") {
      materialPath {
        moveTo(19.65f, 9.04f)
        lineTo(14.81f, 8.62f)
        lineTo(12.92f, 4.17f)
        curveTo(12.58f, 3.36f, 11.42f, 3.36f, 11.08f, 4.17f)
        lineTo(9.19f, 8.63f)
        lineTo(4.36f, 9.04f)
        curveTo(3.48f, 9.11f, 3.12f, 10.21f, 3.79f, 10.79f)
        lineTo(7.46f, 13.97f)
        lineTo(6.36f, 18.69f)
        curveTo(6.16f, 19.55f, 7.09f, 20.23f, 7.85f, 19.77f)
        lineTo(12f, 17.27f)
        lineTo(16.15f, 19.78f)
        curveTo(16.91f, 20.24f, 17.84f, 19.56f, 17.64f, 18.7f)
        lineTo(16.54f, 13.97f)
        lineTo(20.21f, 10.79f)
        curveTo(20.88f, 10.21f, 20.53f, 9.11f, 19.65f, 9.04f)
        close()
        moveTo(12f, 15.4f)
        lineTo(8.24f, 17.67f)
        lineTo(9.24f, 13.39f)
        lineTo(5.92f, 10.51f)
        lineTo(10.3f, 10.13f)
        lineTo(12f, 6.1f)
        lineTo(13.71f, 10.14f)
        lineTo(18.09f, 10.52f)
        lineTo(14.77f, 13.4f)
        lineTo(15.77f, 17.68f)
        lineTo(12f, 15.4f)
        close()
      }
    }
  }

  val ViewColumn: ImageVector by lazy {
    materialIcon(name = "Drawer.ViewColumn") {
      materialPath {
        moveTo(3f, 7f)
        verticalLineTo(17f)
        curveTo(3f, 18.1f, 3.9f, 19f, 5f, 19f)
        horizontalLineTo(19f)
        curveTo(20.1f, 19f, 21f, 18.1f, 21f, 17f)
        verticalLineTo(7f)
        curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f)
        horizontalLineTo(5f)
        curveTo(3.9f, 5f, 3f, 5.9f, 3f, 7f)
        close()
        moveTo(8.33f, 17f)
        horizontalLineTo(5f)
        verticalLineTo(7f)
        horizontalLineTo(8.33f)
        verticalLineTo(17f)
        close()
        moveTo(13.67f, 17f)
        horizontalLineTo(10.34f)
        verticalLineTo(7f)
        horizontalLineTo(13.67f)
        verticalLineTo(17f)
        close()
        moveTo(19f, 17f)
        horizontalLineTo(15.67f)
        verticalLineTo(7f)
        horizontalLineTo(19f)
        verticalLineTo(17f)
        close()
      }
    }
  }

  val Visibility: ImageVector by lazy {
    materialIcon(name = "Drawer.Visibility") {
      materialPath {
        moveTo(12f, 4.5f)
        curveTo(7f, 4.5f, 2.73f, 7.61f, 1f, 12f)
        curveTo(2.73f, 16.39f, 7f, 19.5f, 12f, 19.5f)
        curveTo(17f, 19.5f, 21.27f, 16.39f, 23f, 12f)
        curveTo(21.27f, 7.61f, 17f, 4.5f, 12f, 4.5f)
        close()
        moveTo(12f, 17f)
        curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f)
        curveTo(7f, 9.24f, 9.24f, 7f, 12f, 7f)
        curveTo(14.76f, 7f, 17f, 9.24f, 17f, 12f)
        curveTo(17f, 14.76f, 14.76f, 17f, 12f, 17f)
        close()
        moveTo(12f, 9f)
        curveTo(10.34f, 9f, 9f, 10.34f, 9f, 12f)
        curveTo(9f, 13.66f, 10.34f, 15f, 12f, 15f)
        curveTo(13.66f, 15f, 15f, 13.66f, 15f, 12f)
        curveTo(15f, 10.34f, 13.66f, 9f, 12f, 9f)
        close()
      }
    }
  }

  val VisibilityOff: ImageVector by lazy {
    materialIcon(name = "Drawer.VisibilityOff") {
      materialPath {
        moveTo(12f, 6.5f)
        curveTo(14.76f, 6.5f, 17f, 8.74f, 17f, 11.5f)
        curveTo(17f, 12.01f, 16.9f, 12.5f, 16.76f, 12.96f)
        lineTo(19.82f, 16.02f)
        curveTo(21.21f, 14.79f, 22.31f, 13.25f, 23f, 11.49f)
        curveTo(21.27f, 7.1f, 17f, 3.99f, 12f, 3.99f)
        curveTo(10.73f, 3.99f, 9.51f, 4.19f, 8.36f, 4.56f)
        lineTo(10.53f, 6.73f)
        curveTo(11f, 6.59f, 11.49f, 6.5f, 12f, 6.5f)
        close()
        moveTo(2.71f, 3.16f)
        curveTo(2.32f, 3.55f, 2.32f, 4.18f, 2.71f, 4.57f)
        lineTo(4.68f, 6.54f)
        curveTo(3.06f, 7.83f, 1.77f, 9.53f, 1f, 11.5f)
        curveTo(2.73f, 15.89f, 7f, 19f, 12f, 19f)
        curveTo(13.55f, 19f, 15.03f, 18.7f, 16.38f, 18.16f)
        lineTo(16.8f, 18.58f)
        curveTo(17.19f, 18.97f, 17.82f, 18.97f, 18.21f, 18.58f)
        curveTo(18.6f, 18.19f, 18.6f, 17.56f, 18.21f, 17.17f)
        lineTo(4.12f, 3.16f)
        curveTo(3.73f, 2.77f, 3.1f, 2.77f, 2.71f, 3.16f)
        close()
        moveTo(12f, 16.5f)
        curveTo(9.24f, 16.5f, 7f, 14.26f, 7f, 11.5f)
        curveTo(7f, 10.73f, 7.18f, 10f, 7.49f, 9.36f)
        lineTo(9.06f, 10.93f)
        curveTo(9.03f, 11.11f, 9f, 11.3f, 9f, 11.5f)
        curveTo(9f, 13.16f, 10.34f, 14.5f, 12f, 14.5f)
        curveTo(12.2f, 14.5f, 12.39f, 14.47f, 12.57f, 14.44f)
        lineTo(14.14f, 16.01f)
        curveTo(13.5f, 16.32f, 12.77f, 16.5f, 12f, 16.5f)
        close()
        moveTo(14.97f, 11.17f)
        lineTo(11.83f, 8.03f)
        curveTo(11.89f, 8.02f, 11.94f, 8f, 12f, 8f)
        curveTo(13.66f, 8f, 15f, 9.34f, 15f, 11f)
        curveTo(15f, 11.06f, 14.98f, 11.11f, 14.97f, 11.17f)
        close()
      }
    }
  }

  val SystemUpdate: ImageVector by lazy {
    materialIcon(name = "Drawer.SystemUpdate") {
      materialPath {
        moveTo(17f, 1.01f)
        lineTo(7f, 1f)
        curveTo(5.9f, 1f, 5f, 1.9f, 5f, 3f)
        verticalLineTo(21f)
        curveTo(5f, 22.1f, 5.9f, 23f, 7f, 23f)
        horizontalLineTo(17f)
        curveTo(18.1f, 23f, 19f, 22.1f, 19f, 21f)
        verticalLineTo(3f)
        curveTo(19f, 1.9f, 18.1f, 1.01f, 17f, 1.01f)
        close()
        moveTo(17f, 19f)
        horizontalLineTo(7f)
        verticalLineTo(5f)
        horizontalLineTo(17f)
        verticalLineTo(19f)
        close()
        moveTo(16f, 13f)
        horizontalLineTo(13f)
        verticalLineTo(8f)
        horizontalLineTo(11f)
        verticalLineTo(13f)
        horizontalLineTo(8f)
        lineTo(12f, 17f)
        lineTo(16f, 13f)
        close()
      }
    }
  }
}
