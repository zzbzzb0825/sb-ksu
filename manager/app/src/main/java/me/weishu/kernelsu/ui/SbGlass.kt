package me.weishu.kernelsu.ui

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import me.weishu.kernelsu.R

/**
 * 惡名6 个性化：液态玻璃、自定义背景、背景音乐。
 * 背景图与音乐都由用户在 App 内从自己手机里选一次，复制到 App 私有目录保存，
 * 不打包任何外部图片/音频进仓库。之后每次打开管理器（过卡密门后）自动播放。
 */
private const val SB_PREFS = "sb_customize"
private const val KEY_BG_PATH = "bg_path"
private const val KEY_BGM_PATH = "bgm_path"
private const val KEY_BGM_NAME = "bgm_name"
private const val KEY_BGM_ENABLED = "bgm_enabled"

object SbCustomState {
    var bgPath by mutableStateOf<String?>(null)
    var bgmName by mutableStateOf<String?>(null)
    var bgmPlaying by mutableStateOf(false)
    var bgmEnabled by mutableStateOf(true)
    private var initialized = false

    fun init(context: Context) {
        if (initialized) return
        initialized = true
        val prefs = context.getSharedPreferences(SB_PREFS, Context.MODE_PRIVATE)
        bgPath = prefs.getString(KEY_BG_PATH, null)?.takeIf { File(it).exists() }
        bgmName = prefs.getString(KEY_BGM_NAME, null)
        bgmEnabled = prefs.getBoolean(KEY_BGM_ENABLED, true)
    }

    fun prefs(context: Context) = context.getSharedPreferences(SB_PREFS, Context.MODE_PRIVATE)
}

/** 液态玻璃：半透明渐变底 + 1dp 高光渐变描边 + 大圆角，模拟毛玻璃质感。 */
fun Modifier.sbGlass(cornerDp: Int = 28, tint: Color = Color.White): Modifier {
    val shape = RoundedCornerShape(cornerDp.dp)
    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(
                    tint.copy(alpha = 0.22f),
                    Color.White.copy(alpha = 0.08f),
                    Color(0xFFFF7A93).copy(alpha = 0.10f),
                )
            )
        )
        .border(
            width = 1.dp,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.65f),
                    Color.White.copy(alpha = 0.15f),
                    Color(0xFFFF7A93).copy(alpha = 0.35f),
                )
            ),
            shape = shape,
        )
}

/** 首页背景层：默认樱花粉黑渐变 + 红眼图低透明度 + 花瓣；用户选图后用用户图。 */
@Composable
fun SbBackdrop(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    remember { SbCustomState.init(context); true }
    val bgPath = SbCustomState.bgPath
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, bgPath) {
        value = if (bgPath == null) null else withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(bgPath, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 1440 || bounds.outHeight / sample > 2560) sample *= 2
                BitmapFactory.decodeFile(
                    bgPath,
                    BitmapFactory.Options().apply { inSampleSize = sample }
                )?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier = modifier.background(Color(0xFF0B0508))) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF2B0D16), Color(0xFF12060B), Color(0xFF050305))
                        )
                    )
            )
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_foreground_sb),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.16f,
                modifier = Modifier.fillMaxSize(),
            )
            Canvas(Modifier.fillMaxSize()) {
                val petals = listOf(
                    Offset(0.12f, 0.10f) to 26f, Offset(0.82f, 0.16f) to 34f,
                    Offset(0.65f, 0.34f) to 20f, Offset(0.22f, 0.46f) to 30f,
                    Offset(0.90f, 0.58f) to 24f, Offset(0.40f, 0.72f) to 18f,
                    Offset(0.75f, 0.86f) to 30f, Offset(0.08f, 0.90f) to 22f,
                )
                petals.forEach { (pos, r) ->
                    drawOval(
                        color = Color(0xFFFFB7C5).copy(alpha = 0.20f),
                        topLeft = Offset(size.width * pos.x - r, size.height * pos.y - r * 0.6f),
                        size = Size(r * 2f, r * 1.2f),
                    )
                }
            }
        }
        // 压暗渐变，保证玻璃卡上的文字可读
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.18f),
                            Color.Black.copy(alpha = 0.38f),
                        )
                    )
                )
        )
    }
}

object SbMusic {
    private var player: MediaPlayer? = null
    private var loadedPath: String? = null

    private fun ensurePlayer(context: Context): MediaPlayer? {
        SbCustomState.init(context)
        val path = SbCustomState.prefs(context).getString(KEY_BGM_PATH, null)
            ?.takeIf { File(it).exists() } ?: return null
        if (player != null && loadedPath == path) return player
        release()
        return runCatching {
            MediaPlayer().apply {
                setDataSource(path)
                isLooping = true
                setVolume(0.7f, 0.7f)
                prepare()
            }
        }.onSuccess {
            player = it
            loadedPath = path
        }.getOrNull()
    }

    fun play(context: Context) {
        if (!SbCustomState.bgmEnabled) return
        val p = ensurePlayer(context) ?: return
        runCatching { if (!p.isPlaying) p.start() }
        SbCustomState.bgmPlaying = runCatching { p.isPlaying }.getOrDefault(false)
    }

    fun pause() {
        runCatching { if (player?.isPlaying == true) player?.pause() }
        SbCustomState.bgmPlaying = false
    }

    fun toggle(context: Context) {
        SbCustomState.init(context)
        val enable = !SbCustomState.bgmEnabled
        SbCustomState.bgmEnabled = enable
        SbCustomState.prefs(context).edit().putBoolean(KEY_BGM_ENABLED, enable).apply()
        if (enable) play(context) else pause()
    }

    fun loadAndPlay(context: Context, path: String, name: String) {
        SbCustomState.prefs(context).edit()
            .putString(KEY_BGM_PATH, path)
            .putString(KEY_BGM_NAME, name)
            .putBoolean(KEY_BGM_ENABLED, true)
            .apply()
        SbCustomState.bgmName = name
        SbCustomState.bgmEnabled = true
        release()
        play(context)
    }

    private fun release() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        loadedPath = null
        SbCustomState.bgmPlaying = false
    }
}

/** 进入主界面后自动播放，切后台暂停、回前台恢复。放在卡密门内的 content 里调用。 */
@Composable
fun SbMusicEffect() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        SbCustomState.init(context)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> SbMusic.play(context)
                Lifecycle.Event.ON_PAUSE -> SbMusic.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            SbMusic.pause()
        }
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String {
    var name: String? = null
    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) name = cursor.getString(idx)
        }
    }
    return name ?: uri.lastPathSegment ?: "已选文件"
}

private suspend fun copyToInternal(context: Context, uri: Uri, fileName: String): File? =
    withContext(Dispatchers.IO) {
        runCatching {
            val dest = File(context.filesDir, fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            dest
        }.getOrNull()
    }

/** 首页「个性化」玻璃卡：换背景 / 恢复默认 / 选歌 / 播放暂停。两套 UI 共用。 */
@Composable
fun SbCustomizeCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    remember { SbCustomState.init(context); true }

    val bgLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val file = copyToInternal(context, uri, "sb_background.img") ?: return@launch
            SbCustomState.prefs(context).edit().putString(KEY_BG_PATH, file.absolutePath).apply()
            SbCustomState.bgPath = file.absolutePath
        }
    }
    val bgmLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = queryDisplayName(context, uri)
        scope.launch {
            val file = copyToInternal(context, uri, "sb_bgm.audio") ?: return@launch
            SbMusic.loadAndPlay(context, file.absolutePath, name)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .sbGlass()
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Text("个性化", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (SbCustomState.bgmName == null)
                "选一次你手机里的《樱花树下的重逢》，之后打开管理器自动播放"
            else
                "背景音乐：${SbCustomState.bgmName}" +
                    if (SbCustomState.bgmPlaying) "（播放中）" else "（已暂停）",
            color = Color(0xFFFFC9D4),
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SbPillButton("换背景") { bgLauncher.launch("image/*") }
            SbPillButton("恢复默认") {
                SbCustomState.prefs(context).edit().remove(KEY_BG_PATH).apply()
                SbCustomState.bgPath = null
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SbPillButton(if (SbCustomState.bgmName == null) "选择背景音乐" else "换歌") {
                bgmLauncher.launch("audio/*")
            }
            if (SbCustomState.bgmName != null) {
                SbPillButton(if (SbCustomState.bgmEnabled) "暂停音乐" else "播放音乐") {
                    SbMusic.toggle(context)
                }
            }
        }
    }
}

@Composable
private fun SbPillButton(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .sbGlass(cornerDp = 999, tint = Color(0xFFFF7A93))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
    ) {
        Text(text, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
