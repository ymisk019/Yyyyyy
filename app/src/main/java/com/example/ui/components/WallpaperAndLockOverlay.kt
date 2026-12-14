package com.example.ui.components

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.os.Build
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.i18n.LocalLauncherStrings
import com.example.model.GradientDirection
import com.example.model.WallpaperSettings
import com.example.model.WallpaperType
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WallpaperBackdrop(
  wallpaper: WallpaperSettings,
  loadWallpaperBitmap: suspend (String, Int) -> ImageBitmap?,
  getVideoFile: (String) -> File?,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize()) {
    when (wallpaper.type) {
      WallpaperType.SYSTEM_WALLPAPER -> Unit

      WallpaperType.SOLID_COLOR -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(Color(wallpaper.solidColorArgb).copy(alpha = wallpaper.opacity)),
        )
      }

      WallpaperType.GRADIENT -> {
        val start = Color(wallpaper.gradientStartArgb).copy(alpha = wallpaper.opacity)
        val end = Color(wallpaper.gradientEndArgb).copy(alpha = wallpaper.opacity)
        val brush = when (wallpaper.gradientDirection) {
          GradientDirection.VERTICAL -> Brush.verticalGradient(listOf(start, end))
          GradientDirection.HORIZONTAL -> Brush.horizontalGradient(listOf(start, end))
          GradientDirection.DIAGONAL -> Brush.linearGradient(listOf(start, end))
        }
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(brush),
        )
      }

      WallpaperType.IMAGE -> {
        var bitmap by remember(wallpaper.mediaFileName, wallpaper.blurRadius) {
          mutableStateOf<ImageBitmap?>(null)
        }
        LaunchedEffect(wallpaper.mediaFileName, wallpaper.blurRadius) {
          val fileName = wallpaper.mediaFileName
          bitmap = if (fileName != null) {
            loadWallpaperBitmap(fileName, wallpaper.blurRadius)
          } else null
        }

        val currentBitmap = bitmap
        if (currentBitmap != null) {
          Image(
            bitmap = currentBitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = wallpaper.opacity,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(
                    Color(wallpaper.gradientStartArgb),
                    Color(wallpaper.gradientEndArgb),
                  )
                )
              ),
          )
        }
      }

      WallpaperType.VIDEO -> {
        val videoFile = remember(wallpaper.mediaFileName) {
          wallpaper.mediaFileName?.let(getVideoFile)?.takeIf { it.exists() }
        }
        if (videoFile != null) {
          val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && wallpaper.blurRadius > 0) {
            Modifier.blur((wallpaper.blurRadius * 0.7f).dp)
          } else {
            Modifier
          }
          LightweightVideoWallpaper(
            videoFile = videoFile,
            modifier = Modifier
              .fillMaxSize()
              .alpha(wallpaper.opacity)
              .then(blurModifier),
          )
        } else {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(
                    Color(wallpaper.gradientStartArgb),
                    Color(wallpaper.gradientEndArgb),
                  )
                )
              ),
          )
        }
      }
    }

    if (wallpaper.dimAlpha > 0.01f) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.Black.copy(alpha = wallpaper.dimAlpha.coerceIn(0f, 0.85f))),
      )
    }
  }
}

@Composable
private fun LightweightVideoWallpaper(
  videoFile: File,
  modifier: Modifier = Modifier,
) {
  val lifecycleOwner = LocalLifecycleOwner.current
  var mediaPlayer by remember(videoFile.absolutePath) { mutableStateOf<MediaPlayer?>(null) }

  DisposableEffect(lifecycleOwner, videoFile.absolutePath) {
    val observer = LifecycleEventObserver { _, event ->
      val mp = mediaPlayer ?: return@LifecycleEventObserver
      when (event) {
        Lifecycle.Event.ON_START -> runCatching { if (!mp.isPlaying) mp.start() }
        Lifecycle.Event.ON_STOP -> runCatching { if (mp.isPlaying) mp.pause() }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      runCatching {
        mediaPlayer?.stop()
        mediaPlayer?.release()
      }
      mediaPlayer = null
    }
  }

  AndroidView(
    modifier = modifier,
    factory = { context ->
      TextureView(context).apply {
        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
          override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
            val surface = Surface(surfaceTexture)
            runCatching {
              val player = MediaPlayer().apply {
                setDataSource(videoFile.absolutePath)
                setSurface(surface)
                isLooping = true
                setVolume(0f, 0f)
                setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT_WITH_CROPPING)
                setOnPreparedListener { it.start() }
                prepareAsync()
              }
              mediaPlayer = player
            }
          }

          override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit

          override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
            runCatching {
              mediaPlayer?.stop()
              mediaPlayer?.release()
            }
            mediaPlayer = null
            return true
          }

          override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
        }
      }
    },
  )
}

@Composable
fun LockScreenOverlay(
  onUnlock: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val strings = LocalLauncherStrings.current
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  var dragAccum by remember { mutableFloatStateOf(0f) }

  BackHandler(enabled = true) {
    // Require swipe-up, double-tap, or unlock button to exit Lock Screen
  }

  LaunchedEffect(Unit) {
    while (true) {
      nowMillis = System.currentTimeMillis()
      delay(5_000L)
    }
  }

  val locale = if (strings.isRtl) Locale("ar") else Locale.getDefault()
  val timeText = remember(nowMillis, strings.isRtl) {
    SimpleDateFormat("HH:mm", locale).format(Date(nowMillis))
  }
  val dateText = remember(nowMillis, strings.isRtl) {
    SimpleDateFormat("EEEE, d MMMM", locale).format(Date(nowMillis))
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          listOf(
            Color(0xEE050914),
            Color(0xF50A1428),
          )
        )
      )
      .pointerInput(Unit) {
        detectTapGestures(
          onDoubleTap = { onUnlock() },
        )
      }
      .pointerInput(Unit) {
        detectVerticalDragGestures(
          onDragStart = { dragAccum = 0f },
          onVerticalDrag = { _, dragAmount -> dragAccum += dragAmount },
          onDragEnd = {
            if (dragAccum < -90f) {
              onUnlock()
            }
            dragAccum = 0f
          },
        )
      }
      .windowInsetsPadding(WindowInsets.safeDrawing)
      .padding(32.dp)
      .testTag("lock_screen_overlay"),
  ) {
    Column(
      modifier = Modifier
        .align(Alignment.Center)
        .padding(bottom = 48.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.Lock,
        contentDescription = strings.lockScreenTitle,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(36.dp),
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = timeText,
        fontSize = 72.sp,
        fontWeight = FontWeight.Light,
        color = Color.White,
      )
      Text(
        text = dateText,
        style = MaterialTheme.typography.titleLarge,
        color = Color.White.copy(alpha = 0.78f),
        textAlign = TextAlign.Center,
      )
    }

    Surface(
      shape = RoundedCornerShape(24.dp),
      color = Color.White.copy(alpha = 0.12f),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .clip(RoundedCornerShape(24.dp))
        .clickable(onClick = onUnlock)
        .testTag("unlock_screen_button"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.KeyboardArrowUp,
          contentDescription = null,
          tint = Color.White,
        )
        Text(
          text = strings.lockScreenUnlockHint,
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White,
        )
      }
    }
  }
}
