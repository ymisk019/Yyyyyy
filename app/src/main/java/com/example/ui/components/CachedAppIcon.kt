package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IconShape
import com.example.model.LauncherFolder

val LocalIconShape = compositionLocalOf { IconShape.SQUIRCLE }
val LocalIconRevision = compositionLocalOf { 0 }

private val SquircleShape: Shape = GenericShape { size, _ ->
  val w = size.width
  val h = size.height
  val k = 0.1f
  moveTo(w * 0.5f, 0f)
  cubicTo(w * (1f - k), 0f, w, h * k, w, h * 0.5f)
  cubicTo(w, h * (1f - k), w * (1f - k), h, w * 0.5f, h)
  cubicTo(w * k, h, 0f, h * (1f - k), 0f, h * 0.5f)
  cubicTo(0f, h * k, w * k, 0f, w * 0.5f, 0f)
  close()
}

fun shapeFor(iconShape: IconShape): Shape {
  return when (iconShape) {
    IconShape.DEFAULT -> RoundedCornerShape(14.dp)
    IconShape.CIRCLE -> CircleShape
    IconShape.SQUARE -> RoundedCornerShape(4.dp)
    IconShape.ROUNDED_SQUARE -> RoundedCornerShape(18.dp)
    IconShape.SQUIRCLE -> SquircleShape
  }
}

@Composable
fun CachedAppIcon(
  componentKey: String,
  contentDescription: String?,
  getCached: (String) -> ImageBitmap?,
  loadIcon: suspend (String) -> ImageBitmap?,
  size: Dp,
  modifier: Modifier = Modifier,
) {
  val iconShape = LocalIconShape.current
  val iconRevision = LocalIconRevision.current
  var bitmap by remember(componentKey, iconRevision) { mutableStateOf(getCached(componentKey)) }

  LaunchedEffect(componentKey, iconRevision) {
    val cached = getCached(componentKey)
    if (cached != null) {
      bitmap = cached
    } else {
      bitmap = loadIcon(componentKey)
    }
  }

  val clipShape = remember(iconShape) { shapeFor(iconShape) }

  Box(
    modifier = modifier
      .size(size)
      .clip(clipShape),
    contentAlignment = Alignment.Center,
  ) {
    val currentBitmap = bitmap
    if (currentBitmap != null) {
      Image(
        bitmap = currentBitmap,
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Apps,
          contentDescription = contentDescription,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(size * 0.55f),
        )
      }
    }
  }
}

@Composable
fun FolderPreviewIcon(
  folder: LauncherFolder,
  getCached: (String) -> ImageBitmap?,
  loadIcon: suspend (String) -> ImageBitmap?,
  size: Dp,
  modifier: Modifier = Modifier,
) {
  val iconShape = LocalIconShape.current
  val previewKeys = remember(folder.appKeys) { folder.appKeys.take(4) }
  val shape = remember(iconShape) { shapeFor(iconShape) }
  Box(
    modifier = modifier
      .size(size)
      .clip(shape)
      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f))
      .border(1.dp, MaterialTheme.colorScheme.outline, shape)
      .padding(6.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (previewKeys.isEmpty()) {
      Icon(
        imageVector = Icons.Rounded.Folder,
        contentDescription = folder.name,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(size * 0.56f),
      )
    } else {
      val miniSize = (size - 16.dp) / 2f
      Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        for (row in 0..1) {
          androidx.compose.foundation.layout.Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            for (col in 0..1) {
              val idx = row * 2 + col
              val key = previewKeys.getOrNull(idx)
              if (key != null) {
                CachedAppIcon(
                  componentKey = key,
                  contentDescription = null,
                  getCached = getCached,
                  loadIcon = loadIcon,
                  size = miniSize,
                )
              } else {
                Spacer(modifier = Modifier.size(miniSize))
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherIconTile(
  label: String,
  iconSizeDp: Int,
  labelSizeSp: Int,
  hideLabel: Boolean,
  isEditMode: Boolean,
  isSelectedForMove: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  onRemoveClick: (() -> Unit)? = null,
  testTag: String = "",
  labelColor: Color = Color.White,
  iconContent: @Composable (Dp) -> Unit,
) {
  val tileShape = RoundedCornerShape(16.dp)
  val borderModifier = if (isSelectedForMove) {
    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, tileShape)
  } else {
    Modifier
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(tileShape)
      .then(borderModifier)
      .background(
        if (isSelectedForMove) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        else Color.Transparent
      )
      .combinedClickable(
        onClick = onClick,
        onLongClick = onLongClick,
      )
      .padding(horizontal = 4.dp, vertical = 6.dp)
      .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Box(contentAlignment = Alignment.TopEnd) {
        iconContent(iconSizeDp.dp)
        if (isEditMode && onRemoveClick != null) {
          IconButton(
            onClick = onRemoveClick,
            modifier = Modifier
              .size(22.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.error),
          ) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onError,
              modifier = Modifier.size(14.dp),
            )
          }
        }
      }

      if (!hideLabel) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = label,
          color = labelColor,
          fontSize = labelSizeSp.sp,
          lineHeight = (labelSizeSp + 3).sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    }
  }
}
