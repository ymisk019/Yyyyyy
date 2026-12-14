package com.example.ui.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalLauncherStrings
import com.example.model.AppInfo
import com.example.model.AppSortOrder
import com.example.model.LauncherFolder
import com.example.ui.components.CachedAppIcon
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.FolderPreviewIcon
import com.example.ui.components.LauncherIconTile
import com.example.ui.theme.SlateBackdropTop
import com.example.viewmodel.DrawerTab
import com.example.viewmodel.LauncherUiState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
  state: LauncherUiState,
  getCachedIcon: (String) -> ImageBitmap?,
  loadIcon: suspend (String) -> ImageBitmap?,
  onClose: () -> Unit,
  onOpenSettings: () -> Unit,
  onSearchChanged: (String) -> Unit,
  onTabSelected: (DrawerTab) -> Unit,
  onSortOrderSelected: (AppSortOrder) -> Unit,
  onLaunchApp: (AppInfo) -> Unit,
  onAddToHome: (String) -> Unit,
  onDragToHomeCell: (AppInfo) -> Unit,
  onAddToDock: (String) -> Unit,
  onToggleHidden: (String) -> Unit,
  onOpenAppInfo: (String) -> Unit,
  onUninstallApp: (String) -> Unit,
  onChangeAppIcon: (AppInfo) -> Unit,
  onCreateFolder: (String, String?) -> Unit,
  onAddAppToFolder: (String, String) -> Unit,
  onOpenFolder: (String) -> Unit,
) {
  val strings = LocalLauncherStrings.current
  val prefs = state.preferences
  val grid = prefs.grid

  BackHandler(onBack = onClose)

  var showSortMenu by remember { mutableStateOf(false) }
  var showCreateFolder by remember { mutableStateOf(false) }
  var pendingFolderAppKey by remember { mutableStateOf<String?>(null) }
  var selectedAppForMenu by remember { mutableStateOf<AppInfo?>(null) }
  var appToPickFolderFor by remember { mutableStateOf<AppInfo?>(null) }

  Surface(
    color = SlateBackdropTop.copy(alpha = 0.96f),
    modifier = Modifier.fillMaxSize(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
      // Top search & tools bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 960.dp)
          .align(Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = state.drawerSearchQuery,
          onValueChange = onSearchChanged,
          singleLine = true,
          placeholder = { Text(strings.searchAppsHint) },
          leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null)
          },
          trailingIcon = {
            if (state.drawerSearchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchChanged("") }) {
                Icon(Icons.Rounded.Close, contentDescription = strings.cancel)
              }
            }
          },
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("drawer_search_input"),
        )

        Box {
          IconButton(
            onClick = { showSortMenu = true },
            modifier = Modifier.testTag("drawer_sort_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.Sort,
              contentDescription = strings.sortTitle,
              tint = Color.White,
            )
          }
          DropdownMenu(
            expanded = showSortMenu,
            onDismissRequest = { showSortMenu = false },
          ) {
            SortMenuEntry(
              label = strings.sortNameAsc,
              selected = prefs.sortOrder == AppSortOrder.NAME_ASC,
              onClick = {
                onSortOrderSelected(AppSortOrder.NAME_ASC)
                showSortMenu = false
              },
            )
            SortMenuEntry(
              label = strings.sortNameDesc,
              selected = prefs.sortOrder == AppSortOrder.NAME_DESC,
              onClick = {
                onSortOrderSelected(AppSortOrder.NAME_DESC)
                showSortMenu = false
              },
            )
            SortMenuEntry(
              label = strings.sortRecent,
              selected = prefs.sortOrder == AppSortOrder.RECENTLY_UPDATED,
              onClick = {
                onSortOrderSelected(AppSortOrder.RECENTLY_UPDATED)
                showSortMenu = false
              },
            )
            SortMenuEntry(
              label = strings.sortMostUsed,
              selected = prefs.sortOrder == AppSortOrder.MOST_USED,
              onClick = {
                onSortOrderSelected(AppSortOrder.MOST_USED)
                showSortMenu = false
              },
            )
          }
        }

        IconButton(
          onClick = {
            pendingFolderAppKey = null
            showCreateFolder = true
          },
          modifier = Modifier.testTag("drawer_new_folder_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CreateNewFolder,
            contentDescription = strings.createFolder,
            tint = Color.White,
          )
        }

        IconButton(
          onClick = onOpenSettings,
          modifier = Modifier.testTag("drawer_settings_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = strings.settingsTitle,
            tint = Color.White,
          )
        }

        IconButton(
          onClick = onClose,
          modifier = Modifier.testTag("drawer_close_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = strings.done,
            tint = Color.White,
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Filter chips: All Apps, Folders, Hidden
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 960.dp)
          .align(Alignment.CenterHorizontally),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChip(
          selected = state.drawerTab == DrawerTab.ALL,
          onClick = { onTabSelected(DrawerTab.ALL) },
          label = { Text("${strings.allAppsTab} (${state.filteredDrawerApps.size})") },
          modifier = Modifier.testTag("drawer_tab_all"),
        )
        FilterChip(
          selected = state.drawerTab == DrawerTab.FOLDERS,
          onClick = { onTabSelected(DrawerTab.FOLDERS) },
          label = { Text("${strings.foldersSection} (${prefs.folders.size})") },
          modifier = Modifier.testTag("drawer_tab_folders"),
        )
        FilterChip(
          selected = state.drawerTab == DrawerTab.HIDDEN,
          onClick = { onTabSelected(DrawerTab.HIDDEN) },
          label = { Text("${strings.hiddenAppsTab} (${state.hiddenAppsList.size})") },
          modifier = Modifier.testTag("drawer_tab_hidden"),
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      // Drawer grid content
      when (state.drawerTab) {
        DrawerTab.ALL -> {
          if (state.filteredDrawerApps.isEmpty()) {
            EmptyDrawerState(message = strings.noAppsFound)
          } else {
            LazyVerticalGrid(
              columns = GridCells.Fixed(grid.drawerColumns),
              contentPadding = PaddingValues(bottom = 24.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxSize(),
            ) {
              items(
                items = state.filteredDrawerApps,
                key = { it.componentKey },
              ) { app ->
                LauncherIconTile(
                  label = app.label,
                  iconSizeDp = grid.iconSizeDp,
                  labelSizeSp = grid.labelSizeSp,
                  hideLabel = grid.hideDrawerLabels,
                  isEditMode = false,
                  isSelectedForMove = false,
                  onClick = { onLaunchApp(app) },
                  onLongClick = { selectedAppForMenu = app },
                  testTag = "drawer_app_${app.packageName}",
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
        }

        DrawerTab.FOLDERS -> {
          LazyVerticalGrid(
            columns = GridCells.Fixed(grid.drawerColumns.coerceAtMost(6)),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(
              items = prefs.folders,
              key = { it.id },
            ) { folder ->
              LauncherIconTile(
                label = folder.name,
                iconSizeDp = grid.iconSizeDp + 4,
                labelSizeSp = grid.labelSizeSp,
                hideLabel = false,
                isEditMode = false,
                isSelectedForMove = false,
                onClick = { onOpenFolder(folder.id) },
                onLongClick = { onOpenFolder(folder.id) },
                testTag = "drawer_folder_${folder.id}",
              ) { size ->
                FolderPreviewIcon(
                  folder = folder,
                  getCached = getCachedIcon,
                  loadIcon = loadIcon,
                  size = size,
                )
              }
            }
          }
        }

        DrawerTab.HIDDEN -> {
          if (state.hiddenAppsList.isEmpty()) {
            EmptyDrawerState(message = strings.noHiddenApps)
          } else {
            LazyVerticalGrid(
              columns = GridCells.Fixed(grid.drawerColumns),
              contentPadding = PaddingValues(bottom = 24.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxSize(),
            ) {
              items(
                items = state.hiddenAppsList,
                key = { it.componentKey },
              ) { app ->
                LauncherIconTile(
                  label = app.label,
                  iconSizeDp = grid.iconSizeDp,
                  labelSizeSp = grid.labelSizeSp,
                  hideLabel = grid.hideDrawerLabels,
                  isEditMode = false,
                  isSelectedForMove = false,
                  onClick = { onLaunchApp(app) },
                  onLongClick = { selectedAppForMenu = app },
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
        }
      }
    }
  }

  // App action dialog on long-press
  val menuApp = selectedAppForMenu
  if (menuApp != null) {
    val isHidden = menuApp.componentKey in prefs.hiddenAppKeys
    AlertDialog(
      onDismissRequest = { selectedAppForMenu = null },
      title = { Text(menuApp.label) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          DrawerActionRow(
            icon = Icons.Rounded.AddToHomeScreen,
            label = strings.addToHome,
            onClick = {
              selectedAppForMenu = null
              onAddToHome(menuApp.componentKey)
            },
          )
          DrawerActionRow(
            icon = Icons.Rounded.OpenWith,
            label = "${strings.dropHerePrompt} (${strings.selectTargetCell})",
            onClick = {
              selectedAppForMenu = null
              onDragToHomeCell(menuApp)
            },
          )
          DrawerActionRow(
            icon = Icons.Rounded.Dock,
            label = strings.addToDock,
            onClick = {
              selectedAppForMenu = null
              onAddToDock(menuApp.componentKey)
            },
          )
          DrawerActionRow(
            icon = Icons.Rounded.Folder,
            label = strings.addToFolder,
            onClick = {
              selectedAppForMenu = null
              appToPickFolderFor = menuApp
            },
          )
          DrawerActionRow(
            icon = if (isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
            label = if (isHidden) strings.unhideApp else strings.hideApp,
            onClick = {
              selectedAppForMenu = null
              onToggleHidden(menuApp.componentKey)
            },
          )
          DrawerActionRow(
            icon = Icons.Rounded.Palette,
            label = strings.changeAppIcon,
            onClick = {
              selectedAppForMenu = null
              onChangeAppIcon(menuApp)
            },
          )
          DrawerActionRow(
            icon = Icons.Rounded.Info,
            label = strings.appInfo,
            onClick = {
              selectedAppForMenu = null
              onOpenAppInfo(menuApp.packageName)
            },
          )
          DrawerActionRow(
            icon = Icons.Rounded.DeleteOutline,
            label = strings.uninstall,
            tint = MaterialTheme.colorScheme.error,
            onClick = {
              selectedAppForMenu = null
              onUninstallApp(menuApp.packageName)
            },
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { selectedAppForMenu = null }) {
          Text(strings.cancel)
        }
      },
    )
  }

  // Pick folder for app dialog
  val folderPickApp = appToPickFolderFor
  if (folderPickApp != null) {
    AlertDialog(
      onDismissRequest = { appToPickFolderFor = null },
      title = { Text(strings.addToFolder) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          prefs.folders.forEach { folder ->
            DrawerActionRow(
              icon = Icons.Rounded.Folder,
              label = folder.name,
              onClick = {
                onAddAppToFolder(folder.id, folderPickApp.componentKey)
                appToPickFolderFor = null
              },
            )
          }
          DrawerActionRow(
            icon = Icons.Rounded.CreateNewFolder,
            label = strings.createFolder,
            tint = MaterialTheme.colorScheme.primary,
            onClick = {
              pendingFolderAppKey = folderPickApp.componentKey
              appToPickFolderFor = null
              showCreateFolder = true
            },
          )
        }
      },
      confirmButton = {
        TextButton(onClick = { appToPickFolderFor = null }) {
          Text(strings.cancel)
        }
      },
    )
  }

  if (showCreateFolder) {
    CreateFolderDialog(
      onDismiss = {
        showCreateFolder = false
        pendingFolderAppKey = null
      },
      onCreate = { name ->
        onCreateFolder(name, pendingFolderAppKey)
        pendingFolderAppKey = null
      },
    )
  }
}

@Composable
private fun EmptyDrawerState(message: String) {
  Box(
    modifier = Modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.titleMedium,
      color = Color.White.copy(alpha = 0.65f),
    )
  }
}

@Composable
private fun SortMenuEntry(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  DropdownMenuItem(
    text = {
      Text(
        text = if (selected) "✓ $label" else label,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
      )
    },
    onClick = onClick,
  )
}

@Composable
private fun DrawerActionRow(
  icon: ImageVector,
  label: String,
  tint: Color = MaterialTheme.colorScheme.onSurface,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(icon, contentDescription = null, tint = tint)
    Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
  }
}
