package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.i18n.LocalLauncherStrings
import com.example.model.AppInfo
import com.example.model.GridSettings
import com.example.model.LauncherFolder

@Composable
fun FolderOverlayDialog(
  folder: LauncherFolder,
  allApps: List<AppInfo>,
  appByKey: Map<String, AppInfo>,
  grid: GridSettings,
  getCachedIcon: (String) -> ImageBitmap?,
  loadIcon: suspend (String) -> ImageBitmap?,
  onDismiss: () -> Unit,
  onLaunchApp: (AppInfo) -> Unit,
  onRenameFolder: (String) -> Unit,
  onAddAppToFolder: (String) -> Unit,
  onRemoveAppFromFolder: (String) -> Unit,
  onPinFolderToHome: () -> Unit,
  onDeleteFolder: () -> Unit,
) {
  val strings = LocalLauncherStrings.current
  var isRenaming by remember { mutableStateOf(false) }
  var renameValue by remember(folder.name) { mutableStateOf(folder.name) }
  var showAppPicker by remember { mutableStateOf(false) }
  var isEditingApps by remember { mutableStateOf(false) }

  val folderApps = remember(folder.appKeys, appByKey) {
    folder.appKeys.mapNotNull { appByKey[it] }
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 560.dp),
    ) {
      Column(modifier = Modifier.padding(20.dp)) {
        if (isRenaming) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = renameValue,
              onValueChange = { renameValue = it },
              singleLine = true,
              label = { Text(strings.folderNameHint) },
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = {
                onRenameFolder(renameValue)
                isRenaming = false
              },
              modifier = Modifier.testTag("save_folder_name_button"),
            ) {
              Icon(Icons.Rounded.Check, contentDescription = strings.save)
            }
          }
        } else {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = folder.name,
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = { isRenaming = true },
              modifier = Modifier.testTag("rename_folder_button"),
            ) {
              Icon(Icons.Rounded.Edit, contentDescription = strings.renameFolder)
            }
            IconButton(
              onClick = onPinFolderToHome,
              modifier = Modifier.testTag("pin_folder_button"),
            ) {
              Icon(Icons.Rounded.PushPin, contentDescription = strings.pinFolderToHome)
            }
            IconButton(
              onClick = onDeleteFolder,
              modifier = Modifier.testTag("delete_folder_button"),
            ) {
              Icon(
                Icons.Rounded.Delete,
                contentDescription = strings.deleteFolder,
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(12.dp))

        if (folderApps.isEmpty()) {
          Text(
            text = strings.folderEmpty,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 24.dp),
          )
        } else {
          LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 320.dp),
          ) {
            items(folderApps, key = { it.componentKey }) { app ->
              LauncherIconTile(
                label = app.label,
                iconSizeDp = (grid.iconSizeDp - 4).coerceAtLeast(40),
                labelSizeSp = grid.labelSizeSp,
                hideLabel = false,
                isEditMode = isEditingApps,
                isSelectedForMove = false,
                labelColor = MaterialTheme.colorScheme.onSurface,
                onClick = {
                  if (!isEditingApps) {
                    onDismiss()
                    onLaunchApp(app)
                  }
                },
                onLongClick = { isEditingApps = !isEditingApps },
                onRemoveClick = { onRemoveAppFromFolder(app.componentKey) },
              ) { size ->
                CachedAppIcon(
                  componentKey = app.componentKey,
                  contentDescription = app.label,
                  getCached = getCachedIcon,
                  loadIcon = loadIcon,
                  size = size,
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilledTonalButton(
            onClick = { showAppPicker = true },
            modifier = Modifier.testTag("folder_add_apps_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.addAppsToFolder)
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (folderApps.isNotEmpty()) {
              TextButton(onClick = { isEditingApps = !isEditingApps }) {
                Text(if (isEditingApps) strings.done else strings.editModeTitle)
              }
            }
            TextButton(onClick = onDismiss) {
              Text(strings.done)
            }
          }
        }
      }
    }
  }

  if (showAppPicker) {
    val availableApps = remember(allApps, folder.appKeys) {
      val currentSet = folder.appKeys.toSet()
      allApps.filter { it.componentKey !in currentSet }
    }
    AlertDialog(
      onDismissRequest = { showAppPicker = false },
      title = { Text(strings.addAppsToFolder) },
      text = {
        LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
          items(availableApps, key = { it.componentKey }) { app ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clickable {
                  onAddAppToFolder(app.componentKey)
                }
                .padding(vertical = 8.dp, horizontal = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CachedAppIcon(
                componentKey = app.componentKey,
                contentDescription = null,
                getCached = getCachedIcon,
                loadIcon = loadIcon,
                size = 38.dp,
              )
              Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showAppPicker = false }) {
          Text(strings.done)
        }
      },
    )
  }
}

@Composable
fun CreateFolderDialog(
  onDismiss: () -> Unit,
  onCreate: (String) -> Unit,
) {
  val strings = LocalLauncherStrings.current
  var name by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(strings.createFolder) },
    text = {
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        singleLine = true,
        label = { Text(strings.folderNameHint) },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("create_folder_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = {
          onCreate(name.ifBlank { strings.foldersSection })
          onDismiss()
        },
        modifier = Modifier.testTag("confirm_create_folder_button"),
      ) {
        Text(strings.create)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel)
      }
    },
  )
}
