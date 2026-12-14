package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.i18n.LocalLauncherStrings
import com.example.model.AppInfo
import com.example.model.IconPackInfo

@Composable
fun IconPickerDialog(
  app: AppInfo,
  hasCustomOverride: Boolean,
  installedIconPacks: List<IconPackInfo>,
  activePackPackage: String?,
  getCachedIcon: (String) -> ImageBitmap?,
  loadIcon: suspend (String) -> ImageBitmap?,
  loadIconPackDrawables: suspend (String) -> List<String>,
  loadPackPreviewIcon: suspend (String, String) -> ImageBitmap?,
  onPickImageUri: (Uri) -> Unit,
  onSelectPackIcon: (packPackage: String, drawableName: String) -> Unit,
  onResetToDefault: () -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalLauncherStrings.current
  val iconShape = LocalIconShape.current

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      onPickImageUri(uri)
    }
  }

  var selectedPackPkg by remember(activePackPackage, installedIconPacks) {
    mutableStateOf(
      activePackPackage?.takeIf { pkg -> installedIconPacks.any { it.packageName == pkg } }
        ?: installedIconPacks.firstOrNull()?.packageName
    )
  }
  var packDrawables by remember { mutableStateOf<List<String>>(emptyList()) }
  var searchQuery by remember { mutableStateOf("") }

  LaunchedEffect(selectedPackPkg) {
    packDrawables = if (selectedPackPkg != null) {
      loadIconPackDrawables(selectedPackPkg!!)
    } else {
      emptyList()
    }
  }

  val filteredDrawables = remember(packDrawables, searchQuery) {
    val q = searchQuery.trim()
    val list = if (q.isEmpty()) packDrawables else packDrawables.filter {
      it.contains(q, ignoreCase = true)
    }
    list.take(150)
  }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      tonalElevation = 6.dp,
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 600.dp),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          CachedAppIcon(
            componentKey = app.componentKey,
            contentDescription = app.label,
            getCached = getCachedIcon,
            loadIcon = loadIcon,
            size = 52.dp,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.changeAppIcon,
              style = MaterialTheme.typography.titleLarge,
            )
            Text(
              text = app.label,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          TextButton(onClick = onDismiss) {
            Text(strings.cancel)
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilledTonalButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            modifier = Modifier
              .weight(1f)
              .testTag("pick_gallery_icon_button"),
          ) {
            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(strings.pickImageFromGallery, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }

          if (hasCustomOverride) {
            OutlinedButton(
              onClick = onResetToDefault,
              modifier = Modifier.testTag("reset_app_icon_button"),
            ) {
              Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(strings.resetIconToDefault, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
          }
        }

        HorizontalDivider()

        Text(
          text = strings.pickFromIconPack,
          style = MaterialTheme.typography.titleMedium,
        )

        if (installedIconPacks.isEmpty()) {
          Text(
            text = strings.noIconPacksInstalled,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp),
          )
        } else {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(installedIconPacks, key = { it.packageName }) { pack ->
              FilterChip(
                selected = selectedPackPkg == pack.packageName,
                onClick = { selectedPackPkg = pack.packageName },
                label = { Text(pack.label) },
              )
            }
          }

          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            placeholder = { Text(strings.searchIconPackIcons) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
          )

          val activePack = selectedPackPkg
          if (activePack != null) {
            LazyVerticalGrid(
              columns = GridCells.Fixed(5),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp, max = 260.dp),
            ) {
              items(filteredDrawables, key = { "$activePack:$it" }) { drawableName ->
                var preview by remember(activePack, drawableName) {
                  mutableStateOf<ImageBitmap?>(null)
                }
                LaunchedEffect(activePack, drawableName) {
                  preview = loadPackPreviewIcon(activePack, drawableName)
                }
                Box(
                  modifier = Modifier
                    .size(52.dp)
                    .clip(shapeFor(iconShape))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    .clickable { onSelectPackIcon(activePack, drawableName) },
                  contentAlignment = Alignment.Center,
                ) {
                  val bmp = preview
                  if (bmp != null) {
                    Image(
                      bitmap = bmp,
                      contentDescription = drawableName,
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxSize(),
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
