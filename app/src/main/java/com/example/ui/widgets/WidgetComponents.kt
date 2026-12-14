package com.example.ui.widgets

import android.appwidget.AppWidgetHostView
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.example.data.LauncherWidgetHostManager
import com.example.data.WidgetProviderEntry
import com.example.i18n.LocalLauncherStrings
import com.example.model.HomeItem

@Composable
fun AndroidAppWidgetCard(
  item: HomeItem.AppWidgetItem,
  widgetHostManager: LauncherWidgetHostManager,
  isEditMode: Boolean,
  onEditClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalLauncherStrings.current
  val context = LocalContext.current
  val providerInfo = remember(item.appWidgetId, item.providerPackage, item.providerClass) {
    widgetHostManager.getAppWidgetInfo(item.appWidgetId)
      ?: widgetHostManager.findProvider(item.providerPackage, item.providerClass)
  }

  val shape = RoundedCornerShape(18.dp)

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .clip(shape)
      .then(
        if (isEditMode) {
          Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f), shape)
        } else {
          Modifier
        }
      ),
  ) {
    val widthDp = maxWidth.value.toInt().coerceAtLeast(48)
    val heightDp = maxHeight.value.toInt().coerceAtLeast(48)

    if (providerInfo == null) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
          .clickable { onEditClick() }
          .padding(12.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = strings.widgetUnavailable,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      val hostView = remember(item.appWidgetId, providerInfo) {
        widgetHostManager.createHostView(context, item.appWidgetId, providerInfo)
      }

      AndroidView(
        factory = { hostView },
        update = { view: AppWidgetHostView ->
          widgetHostManager.updateWidgetSizeOptions(view, widthDp, heightDp)
        },
        modifier = Modifier.fillMaxSize(),
      )

      if (isEditMode) {
        // Protective overlay during Edit Mode so tapping opens Move/Resize/Configure/Remove
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.22f))
            .clickable(onClick = onEditClick),
        )
      }
    }
  }
}

@Composable
fun WidgetPickerDialog(
  widgets: List<WidgetProviderEntry>,
  widgetHostManager: LauncherWidgetHostManager,
  onSelectWidget: (WidgetProviderEntry) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalLauncherStrings.current
  var query by remember { mutableStateOf("") }

  val filtered = remember(widgets, query) {
    val q = query.trim()
    if (q.isEmpty()) widgets
    else widgets.filter {
      it.label.contains(q, ignoreCase = true) ||
        it.appName.contains(q, ignoreCase = true) ||
        it.packageName.contains(q, ignoreCase = true)
    }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 620.dp),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(strings.widgetPickerTitle, style = MaterialTheme.typography.titleLarge)
          TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }

        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          singleLine = true,
          placeholder = { Text(strings.searchWidgetsHint) },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_picker_search"),
        )

        if (filtered.isEmpty()) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(160.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = strings.noWidgetsFound,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(filtered, key = { "${it.packageName}/${it.className}" }) { entry ->
              val previewDrawable: Drawable? = remember(entry.packageName, entry.className) {
                widgetHostManager.loadProviderPreview(entry.info)
              }
              Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { onSelectWidget(entry) },
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                  if (previewDrawable != null) {
                    AndroidView(
                      factory = { ctx ->
                        ImageView(ctx).apply {
                          scaleType = ImageView.ScaleType.FIT_CENTER
                          setImageDrawable(previewDrawable)
                        }
                      },
                      update = { iv -> iv.setImageDrawable(previewDrawable) },
                      modifier = Modifier.size(56.dp),
                    )
                  } else {
                    Box(
                      modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                      contentAlignment = Alignment.Center,
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Widgets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                    }
                  }

                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = entry.label,
                      style = MaterialTheme.typography.titleMedium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = entry.appName,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }

                  Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                  ) {
                    Text(
                      text = "${entry.defaultColSpan}×${entry.defaultRowSpan}",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun ResizeItemDialog(
  item: HomeItem,
  maxCols: Int,
  maxRows: Int,
  onResize: (colSpan: Int, rowSpan: Int) -> Boolean,
  onDismiss: () -> Unit,
) {
  val strings = LocalLauncherStrings.current
  var colSpan by remember(item.id) { mutableStateOf(item.colSpan) }
  var rowSpan by remember(item.id) { mutableStateOf(item.rowSpan) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.resizeItemTitle) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SpanStepperRow(
          label = strings.widthColumnsLabel,
          value = colSpan,
          range = 1..maxCols,
          onStep = { next ->
            if (onResize(next, rowSpan)) {
              colSpan = next
            }
          },
        )
        SpanStepperRow(
          label = strings.heightRowsLabel,
          value = rowSpan,
          range = 1..maxRows,
          onStep = { next ->
            if (onResize(colSpan, next)) {
              rowSpan = next
            }
          },
        )
        Spacer(modifier = Modifier.height(4.dp))
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text(strings.done) }
    },
  )
}
