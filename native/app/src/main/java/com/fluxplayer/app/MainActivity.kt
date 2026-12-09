@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)

package com.fluxplayer.app

import android.Manifest
import android.app.Activity
import android.app.DownloadManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import kotlin.random.Random

sealed interface Screen {
    data class Home(val tab: Int = 0) : Screen
    data class Detail(
        val playlist: Boolean,
        val id: String,
        val name: String,
        val artist: String,
        val coverId: String?,
        val demoRes: Int?,
        val count: Int,
    ) : Screen

    data object Player : Screen
    data class Artist(
        val id: String,
        val name: String,
        val coverId: String?,
        val demoRes: Int?,
    ) : Screen
    data object Settings : Screen
    data object Login : Screen
    data object Search : Screen
    data class Genre(val name: String) : Screen
}

class MainActivity : ComponentActivity() {

    private var controller by mutableStateOf<MediaController?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        AppSettings.init(this)
        restoreLibrary()

        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        future.addListener(
            {
                val c = try {
                    future.get()
                } catch (e: Exception) {
                    null
                }
                controller = c
                if (c != null) Now.bind(c)
            },
            ContextCompat.getMainExecutor(this),
        )

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 9)
        }

        setContent {
            val dark = when (AppSettings.themeMode) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            FluxTheme(dark = dark, accent = currentAccent()) {
                AppRoot(controller = controller)
            }
        }
    }

    override fun onDestroy() {
        controller?.release()
        controller = null
        super.onDestroy()
    }

    private fun restoreLibrary() {
        Repo.attachCache(java.io.File(filesDir, "library.json"))
        if (AppSettings.demo) {
            Repo.fillDemo()
            return
        }
        if (AppSettings.server.isNotEmpty()) {
            Repo.api = Subsonic(AppSettings.server, AppSettings.user, AppSettings.pass)
        }
        Repo.loadCache()
    }
}


@Composable
fun AppRoot(controller: MediaController?) {
    val context = LocalContext.current
    val c = colors()
    val scope = rememberCoroutineScope()
    var stack by remember { mutableStateOf(listOf<Screen>(Screen.Home(0))) }
    // 首页搜索词提到这里，去播放页再回来不会丢
    var homeQuery by remember { mutableStateOf("") }
    var queueOpen by remember { mutableStateOf(false) }
    var miniLines by remember { mutableStateOf<List<LyricLine>>(emptyList()) }
    val current = stack.last()
    val dark = when (AppSettings.themeMode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }

    LaunchedEffect(Now.mediaId, AppSettings.miniLyric) {
        val id = Now.mediaId
        miniLines = if (id == null || !AppSettings.miniLyric) {
            emptyList()
        } else {
            LyricBook.load(Repo.api, id, Now.artist, Now.title)
        }
    }

    val miniLine = if (miniLines.isEmpty()) {
        ""
    } else {
        val idx = miniLines.indexOfLast { it.timeMs <= Now.position + AppSettings.lyricOffsetMs }
        if (idx >= 0) miniLines[idx].text else ""
    }

    // 前台可见才算“播放页开着”：从播放页直接退出到桌面时，悬浮歌词要重新出现
    val act = context as? android.app.Activity
    var appVisible by remember { mutableStateOf(true) }
    DisposableEffect(act) {
        val owner = act as? androidx.lifecycle.LifecycleOwner
        if (owner == null) {
            onDispose { }
        } else {
            val obs = androidx.lifecycle.LifecycleEventObserver { _, ev ->
                when (ev) {
                    androidx.lifecycle.Lifecycle.Event.ON_RESUME -> appVisible = true
                    androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> appVisible = false
                    else -> Unit
                }
            }
            owner.lifecycle.addObserver(obs)
            onDispose { owner.lifecycle.removeObserver(obs) }
        }
    }

    // 全屏播放页开在前台时，桌面悬浮歌词自动隐藏
    LaunchedEffect(stack, appVisible) {
        OverlayState.playerOpen = appVisible && stack.any { it is Screen.Player }
        LyricWindow.sync(context)
    }

    LaunchedEffect(AppSettings.ovOn) {
        LyricWindow.sync(context)
    }

    LaunchedEffect(controller) {
        var tick = 0
        while (true) {
            delay(120)
            val p = controller ?: continue
            val target = Now.seekTarget
            if (target != null) {
                // 跳转后给播放器 1.2 秒去真的走位，期间不信它报旧位置
                if (System.currentTimeMillis() - Now.seekAt > 1200) {
                    Now.seekTarget = null
                } else {
                    continue
                }
            }
            Now.position = p.currentPosition
            if (p.duration > 0) Now.duration = p.duration
            Now.playing = p.isPlaying
            Now.buffering = p.playbackState == Player.STATE_BUFFERING
            // 兜底：当前曲目变了就直接整份同步，避免某次事件没收到导致标题/歌词停在上一首
            if (p.currentMediaItem?.mediaId != Now.mediaId) Now.sync(p)
            // 每 5 秒记一次播放现场，供“自动播放上次列表”恢复
            tick++
            if (tick % 8 == 0) runCatching { LyricWindow.sync(context) }
            if (tick % 42 == 0 && p.mediaItemCount > 0 && Now.queue.isNotEmpty()) {
                AppSettings.saveResumeQueue(Now.queue, p.currentMediaItemIndex, p.currentPosition)
            }
        }
    }

    // 换歌/队列变化时立刻落一次现场，避免杀进程太快导致上次列表没存上
    LaunchedEffect(Now.mediaId, Now.queue.size, controller) {
        val p = controller ?: return@LaunchedEffect
        if (!AppSettings.autoResume || p.mediaItemCount == 0 || Now.queue.isEmpty()) return@LaunchedEffect
        AppSettings.saveResumeQueue(Now.queue, p.currentMediaItemIndex, p.currentPosition)
    }

    // 启动后恢复上次的播放列表与进度：优先用落盘的队列元数据，不再依赖歌曲缓存
    var resumeDone by remember { mutableStateOf(false) }
    LaunchedEffect(controller, Repo.songs.size, Repo.songsDone, Repo.demo) {
        if (resumeDone) return@LaunchedEffect
        val p = controller ?: return@LaunchedEffect
        if (!AppSettings.autoResume || Repo.demo) return@LaunchedEffect
        if (p.mediaItemCount > 0) {
            resumeDone = true
            return@LaunchedEffect
        }
        if (Repo.api == null) return@LaunchedEffect
        resumeDone = true

        val saved = AppSettings.readResumeQueue()
        if (saved.isNotEmpty()) {
            val idx = AppSettings.resumeIndex.coerceIn(0, saved.lastIndex)
            startPlayResume(p, saved, idx, AppSettings.resumePos)
            return@LaunchedEffect
        }

        // 老版本只存了 id，兜底回查服务器
        val ids = AppSettings.resumeIds.split("|").filter { it.isNotBlank() }
        if (ids.isEmpty()) return@LaunchedEffect
        val cached = Repo.songs.associateBy { it.id }
        val fetched = if (Repo.api == null) {
            emptyMap()
        } else {
            ids.filter { cached[it] == null }
                .mapNotNull { id -> runCatching { Repo.api?.song(id) }.getOrNull() }
                .associateBy { it.id }
        }
        val tracks = ids.mapNotNull { (cached + fetched)[it] }
        if (tracks.isEmpty()) return@LaunchedEffect
        val targetId = ids.getOrNull(AppSettings.resumeIndex) ?: ids.first()
        val idx = tracks.indexOfFirst { it.id == targetId }.coerceAtLeast(0)
        startPlayAt(p, tracks, idx, AppSettings.resumePos)
    }

    LaunchedEffect(Now.sleepUntil) {
        val until = Now.sleepUntil ?: return@LaunchedEffect
        while (true) {
            delay(1000)
            if (System.currentTimeMillis() >= until) {
                controller?.pause()
                Now.sleepUntil = null
                break
            }
        }
    }

    LaunchedEffect(current) {
        if (current is Screen.Home && Repo.api != null && !Repo.loaded && !Repo.loading) {
            runCatching { Repo.load() }
        }
    }

    // 曲库一就绪就把专辑分页拉全、歌曲拉完；曲库命中本地索引时只补专辑分页
    LaunchedEffect(Repo.loaded, Repo.demo) {
        if (Repo.loaded && Repo.api != null && !Repo.demo && (!Repo.songsDone || !Repo.albumsComplete)) {
            runCatching { Repo.loadAllSongs() }
        }
    }

    BackHandler(enabled = stack.size > 1) { stack = stack.dropLast(1) }

    val playerOpen = current is Screen.Player
    // 大屏/车机排版：按屏幕宽度自动判断，换设备不用再手调
    val cfg = LocalConfiguration.current
    val carUi = UiMode.shouldUseCar(cfg)
    if (UiMode.car != carUi) UiMode.car = carUi
    // 车机模式：锁横屏；内容整块避开系统栏（横屏时侧边键常在左侧，绝不压在按钮上）
    LaunchedEffect(carUi) {
        val act = context as? Activity ?: return@LaunchedEffect
        act.requestedOrientation = if (carUi) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }
    // 车机上开车途中不能自己熄屏
    DisposableEffect(carUi) {
        val window = (context as? Activity)?.window
        if (carUi && window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    SideEffect {
        val window = (context as Activity).window
        val light = !playerOpen && !dark
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(if (playerOpen && !carUi) c.playerBg else c.page)
            .then(
                if (carUi && !playerOpen) {
                    Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                } else {
                    Modifier
                }
            )
    ) {
        Box(
            Modifier
                .fillMaxSize()
                // 车机左侧那排系统键是车厂浮层，不算 inset，只能自己让一条边出来；
                // 播放页要整屏融合，背景自己铺满，只让内容避让
                .padding(
                    start = if (carUi && !playerOpen) 52.dp else 0.dp,
                    end = if (carUi && !playerOpen) 8.dp else 0.dp,
                )
                .then(if (playerOpen || carUi) Modifier else Modifier.statusBarsPadding().navigationBarsPadding())
        ) {
            when (current) {
            is Screen.Home -> HomeScreen(
                tab = current.tab,
                query = homeQuery,
                onQuery = { homeQuery = it },
                controller = controller,
                onTab = { t -> stack = stack.dropLast(1) + Screen.Home(t) },
                onServer = { stack = stack + Screen.Login },
                onSettings = { stack = stack + Screen.Settings },
                onAlbum = { a ->
                    stack = stack + Screen.Detail(false, a.id, a.name, a.artist, a.coverId, a.demoRes, a.count)
                },
                onPlaylist = { p ->
                    stack = stack + Screen.Detail(true, p.id, p.name, "", p.coverId, p.demoRes, p.count)
                },
                onArtist = { a ->
                    stack = stack + Screen.Artist(a.id, a.name, a.coverId, a.demoRes)
                },
                onGenre = { g ->
                    stack = stack + Screen.Genre(g.name)
                },
            )

            is Screen.Genre -> GenreScreen(
                name = current.name,
                controller = controller,
                onBack = { stack = stack.dropLast(1) },
            )

            is Screen.Artist -> ArtistScreen(
                screen = current,
                controller = controller,
                onBack = { stack = stack.dropLast(1) },
                onAlbum = { al ->
                    stack = stack + Screen.Detail(false, al.id, al.name, al.artist, al.coverId, al.demoRes, al.count)
                },
            )

            is Screen.Login -> LoginScreen(
                onDone = { stack = listOf(Screen.Home(0)) },
                onBack = { stack = stack.dropLast(1) },
            )

            is Screen.Detail -> DetailScreen(
                screen = current,
                controller = controller,
                onBack = { stack = stack.dropLast(1) },
            )

            Screen.Player -> if (carUi) {
                CarPlayerScreen(
                    controller = controller,
                    onBack = { stack = stack.dropLast(1) },
                    onQueue = { queueOpen = true },
                )
            } else PlayerScreen(
                controller = controller,
                onBack = { stack = stack.dropLast(1) },
                onSettings = { stack = stack + Screen.Settings },
                onQueue = { queueOpen = true },
                onOpenArtist = { name ->
                    scope.launch {
                        val a = Repo.findArtist(name)
                        if (a == null) {
                            toast(context, "没找到艺术家“$name”")
                        } else {
                            stack = stack.filterNot { it is Screen.Player } +
                                Screen.Artist(a.id, a.name, a.coverId, a.demoRes)
                        }
                    }
                },
                onOpenAlbum = { name ->
                    scope.launch {
                        val al = Repo.findAlbum(name)
                        if (al == null) {
                            toast(context, "没找到专辑“$name”")
                        } else {
                            stack = stack.filterNot { it is Screen.Player } +
                                Screen.Detail(false, al.id, al.name, al.artist, al.coverId, al.demoRes, al.count)
                        }
                    }
                },
            )

            Screen.Search -> Unit

            Screen.Settings -> {
                // 车机屏大、视距远，设置页整体字号放大
                val d = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(d.density, d.fontScale * if (carUi) 1.35f else 1f),
                ) {
                    SettingsScreen(
                        controller = controller,
                        onBack = { stack = stack.dropLast(1) },
                        onLogin = { stack = stack + Screen.Login },
                    )
                }
            }
        }
        }

        if (!playerOpen && AppSettings.showMiniPlayer && Now.title.isNotEmpty() && controller != null) {
            MiniPlayer(
                controller = controller,
                lyric = if (AppSettings.miniLyric) miniLine else "",
                modifier = Modifier.align(Alignment.BottomCenter),
                onClick = { stack = stack + Screen.Player },
                onQueue = { queueOpen = true },
            )
        }
    }

    if (queueOpen) {
        QueueSheet(controller = controller, onClose = { queueOpen = false })
    }
}

// ---------------------------------------------------------------- 首页

@Composable
fun SearchField(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 42.dp,
    fontSize: Float = 14f,
) {
    val c = colors()
    val keyboard = LocalSoftwareKeyboardController.current
    Surface(
        shape = RoundedCornerShape(height / 2),
        color = c.field,
        modifier = modifier.height(height),
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = c.sub, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = TextStyle(fontSize = fontSize.sp, color = c.ink, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                decorationBox = { inner ->
                    if (value.isEmpty()) {
                        Text(
                            "搜索歌曲、专辑、艺术家",
                            fontSize = fontSize.sp,
                            color = c.sub,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                },
            )
            if (value.isNotEmpty()) {
                IconButton(onClick = { onChange("") }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "清空", tint = c.sub, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

/** 搜索结果列表，直接铺在首页里，不占用独立页面。 */
@Composable
fun SearchResults(
    controller: MediaController?,
    query: String,
    hit: SearchHit?,
    loading: Boolean,
    onAlbum: (Album) -> Unit,
    onArtist: (Artist) -> Unit,
) {
    val c = colors()
    val context = LocalContext.current
    Box(Modifier.fillMaxSize()) {
        when {
            hit == null -> Box(
                Modifier.fillMaxWidth().padding(top = 40.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = c.accent, strokeWidth = 2.dp)
            }

            hit.isEmpty -> EmptyBox("没搜到「$query」")

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (AppSettings.showMiniPlayer) 96.dp else 16.dp),
            ) {
                if (hit.songs.isNotEmpty()) {
                    item { GroupTitle("歌曲") }
                    items(hit.songs, key = { "s" + it.id }) { t ->
                        TrackRow(t, Now.mediaId == t.id, controller) {
                            startPlay(controller, hit.songs, hit.songs.indexOf(t), context)
                        }
                    }
                }
                if (hit.albums.isNotEmpty()) {
                    item { GroupTitle("专辑") }
                    items(hit.albums, key = { "a" + it.id }) { a ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onAlbum(a) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CoverImage(a.coverId, a.demoRes, Modifier.size(44.dp), 8.dp)
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${a.artist} · ${a.count} 首", fontSize = 11.sp, color = c.sub, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                            }
                            Icon(Icons.Rounded.Album, contentDescription = null, tint = c.sub, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                if (hit.artists.isNotEmpty()) {
                    item { GroupTitle("艺术家") }
                    items(hit.artists, key = { "r" + it.id }) { a ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onArtist(a) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CoverImage(a.coverId, a.demoRes, Modifier.size(44.dp), 22.dp)
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(a.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${a.count} 张专辑", fontSize = 11.sp, color = c.sub, modifier = Modifier.padding(top = 2.dp))
                            }
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = c.sub, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GenreRow(g: Genre, stat: Pair<Int, Int>?, onClick: () -> Unit) {
    val c = colors()
    val car = UiMode.car
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = if (car) 12.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(if (car) 52.dp else 44.dp).clip(RoundedCornerShape(8.dp)).background(c.field),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = c.accent, modifier = Modifier.size(if (car) 24.dp else 20.dp))
        }
        Spacer(Modifier.width(if (car) 14.dp else 11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                g.name,
                fontSize = if (car) 15.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = when {
                stat == null -> "正在统计…"
                stat.second > 0 -> "${stat.second} 张专辑 · ${stat.first} 首"
                else -> "${stat.first} 首"
            }
            Text(
                sub,
                fontSize = if (car) 12.sp else 11.sp,
                color = c.sub,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
fun GenreScreen(
    name: String,
    controller: MediaController?,
    onBack: () -> Unit,
) {
    val c = colors()
    val context = LocalContext.current
    var songs by remember { mutableStateOf<List<Track>?>(null) }

    LaunchedEffect(name) {
        songs = Repo.cachedGenreSongs(name) ?: Repo.genreSongs(name)
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "返回", tint = c.ink, modifier = Modifier.size(17.dp))
            }
            Text(
                name,
                modifier = Modifier.weight(1f),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = c.ink,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.width(38.dp))
        }
        Spacer(Modifier.height(10.dp))
        val list = songs
        when {
            list == null -> EmptyBox("正在读取这个流派的歌…")
            list.isEmpty() -> EmptyBox("这个流派下面没有歌")
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (AppSettings.showMiniPlayer) 96.dp else 20.dp),
            ) {
                item {
                    Text("共 ${list.size} 首", fontSize = 11.sp, color = c.sub, modifier = Modifier.padding(bottom = 6.dp))
                }
                itemsIndexed(list) { index, t ->
                    TrackRow(t, Now.mediaId == t.id, controller) {
                        startPlay(controller, list, index, context)
                    }
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    tab: Int,
    query: String,
    onQuery: (String) -> Unit,
    controller: MediaController?,
    onTab: (Int) -> Unit,
    onServer: () -> Unit,
    onSettings: () -> Unit,
    onAlbum: (Album) -> Unit,
    onPlaylist: (Playlist) -> Unit,
    onArtist: (Artist) -> Unit,
    onGenre: (Genre) -> Unit,
) {
    val c = colors()
    val tabs = listOf("歌曲", "歌单", "专辑", "艺术家", "流派", "随机电台", "收藏")

    val q = query
    var hit by remember { mutableStateOf<SearchHit?>(null) }
    var searching by remember { mutableStateOf(false) }

    // 边打边搜：停手 350ms 就在当前页出结果，不跳页
    LaunchedEffect(q) {
        val term = q.trim()
        if (term.isEmpty()) {
            hit = null
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(350)
        val r = Repo.search(term)
        if (q.trim() == term) {
            hit = r
            searching = false
        }
    }

    // 搜索状态下的返回：先清搜索，别把整个 App 退掉（手势右滑就是系统返回）
    BackHandler(enabled = q.isNotBlank()) {
        onQuery("")
    }

    LaunchedEffect(tab) {
        if (tab == 0 && Repo.api != null && !Repo.demo && !Repo.songsDone) {
            runCatching { Repo.loadAllSongs() }
        }
    }

    if (UiMode.car) {
        // 车机模式：tab 竖排在左侧，内容在右；尺寸随屏宽等比缩放
        val s = carScale()
        Row(Modifier.fillMaxSize().padding(start = (10 * s).dp, end = (14 * s).dp)) {
            Column(
                Modifier
                    .width((136 * s).dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = (12 * s).dp),
                verticalArrangement = Arrangement.spacedBy((10 * s).dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy((4 * s).dp, Alignment.CenterHorizontally),
                ) {
                    IconButton(onClick = onSettings, modifier = Modifier.size((56 * s).dp)) {
                        Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = c.sub, modifier = Modifier.size((24 * s).dp))
                    }
                }
                Spacer(Modifier.height((2 * s).dp))
                tabs.forEachIndexed { i, n ->
                    val on = tab == i
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (on) c.accent else c.field,
                        onClick = {
                            if (q.isNotBlank()) onQuery("")
                            onTab(i)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            n,
                            modifier = Modifier.padding(vertical = (14 * s).dp),
                            fontSize = (16 * s).sp,
                            fontWeight = FontWeight.Bold,
                            color = if (on) Color.White else c.sub,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Spacer(Modifier.width((14 * s).dp))
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Spacer(Modifier.height((12 * s).dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SearchField(
                        value = q,
                        onChange = { onQuery(it) },
                        modifier = Modifier.weight(1f),
                        height = (44 * s).dp,
                        fontSize = 14f * s,
                    )
                    Spacer(Modifier.width((10 * s).dp))
                    ServerChip(connected = Repo.api != null, demo = Repo.demo, onClick = onServer)
                }
                Spacer(Modifier.height((12 * s).dp))
                if (q.isNotBlank()) {
                    SearchResults(controller, q.trim(), hit, searching, onAlbum, onArtist)
                } else {
                    HomeContent(tab, controller, onAlbum, onPlaylist, onArtist, onGenre)
                }
            }
        }
    } else {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                SearchField(
                    value = q,
                    onChange = { onQuery(it) },
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                IconButton(onClick = onSettings, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Rounded.Settings, contentDescription = "设置", tint = c.sub, modifier = Modifier.size(20.dp))
                }
                ServerChip(connected = Repo.api != null, demo = Repo.demo, onClick = onServer)
            }
            if (q.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                SearchResults(controller, q.trim(), hit, searching, onAlbum, onArtist)
            } else {
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    tabs.forEachIndexed { i, n ->
                        val on = tab == i
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (on) c.accent else c.field,
                            onClick = { onTab(i) },
                            modifier = Modifier.padding(end = 6.dp),
                        ) {
                            Text(
                                n,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (on) Color.White else c.sub,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                HomeContent(tab, controller, onAlbum, onPlaylist, onArtist, onGenre)
            }
        }
    }
}

@Composable
fun ServerChip(connected: Boolean, demo: Boolean, onClick: () -> Unit) {
    val c = colors()
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (connected) c.accentSoft else c.field,
        onClick = onClick,
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(if (connected) c.accent else c.sub))
            Spacer(Modifier.width(5.dp))
            Text(
                when {
                    demo -> "演示"
                    connected -> "已连接"
                    else -> "未连接"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (connected) c.accent else c.sub,
            )
        }
    }
}

@Composable
fun HomeContent(
    tab: Int,
    controller: MediaController?,
    onAlbum: (Album) -> Unit,
    onPlaylist: (Playlist) -> Unit,
    onArtist: (Artist) -> Unit,
    onGenre: (Genre) -> Unit,
) {
    val c = colors()
    val context = LocalContext.current
        when {
            Repo.api == null && !Repo.demo -> EmptyBox("还没有连接服务器\n点右上角“服务器”填入地址后就能看到你的曲库")
            Repo.loading -> EmptyBox("正在从服务器读取…")
            tab == 0 -> {
                val list = Repo.songs.toList()
                val scope = rememberCoroutineScope()
                when {
                    list.isEmpty() && Repo.songsLoading ->
                        EmptyBox("正在读取歌曲…\n先把专辑列表翻完，再一张张取歌")

                    list.isEmpty() && Repo.songsDone -> EmptyBox("曲库里还没有歌")

                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = if (AppSettings.showMiniPlayer) 96.dp else 20.dp),
                    ) {
                        item {
                            val text = when {
                                Repo.songsLoading ->
                                    "读取中 · ${Repo.songs.size} 首" +
                                        if (Repo.songsExpected > 0) " / 共 ${Repo.songsExpected} 首" else ""

                                Repo.songsFailed > 0 ->
                                    "已读 ${Repo.songs.size} 首 · ${Repo.songsFailed} 张专辑没收全，点此重试"

                                else -> "共 ${Repo.songs.size} 首 · ${Repo.songsTotal} 张专辑"
                            }
                            Text(
                                text,
                                fontSize = 11.sp,
                                color = if (Repo.songsFailed > 0) c.accent else c.sub,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !Repo.songsLoading && Repo.songsFailed > 0) {
                                        Repo.retrySongs()
                                        scope.launch { runCatching { Repo.loadAllSongs() } }
                                    }
                                    .padding(bottom = 6.dp),
                            )
                        }
                        itemsIndexed(list) { index, track ->
                            TrackRow(track, Now.mediaId == track.id, controller) {
                                startPlay(controller, list, index, context)
                            }
                        }
                    }
                }
            }

            tab == 3 -> {
                val list = Repo.artists.toList()
                if (list.isEmpty()) {
                    EmptyBox("还没有艺术家信息\n连上服务器后会自动读取")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = if (AppSettings.showMiniPlayer) 96.dp else 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        items(list.size) { index ->
                            val ar = list[index]
                            ArtistCard(ar) { onArtist(ar) }
                        }
                    }
                }
            }

            tab == 6 -> {
                val fs = Repo.starredSongs.toList()
                val fa = Repo.starred.toList()
                if (fs.isEmpty() && fa.isEmpty()) {
                    EmptyBox("还没有收藏的歌曲和专辑")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(AppSettings.gridColumns.coerceIn(2, 3)),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = if (AppSettings.showMiniPlayer) 96.dp else 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (fa.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                SectionLabel("收藏专辑 · ${fa.size} 张")
                            }
                            items(fa.size) { index ->
                                AlbumCard(fa[index], onAlbum)
                            }
                        }
                        if (fs.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                SectionLabel("收藏歌曲 · ${fs.size} 首")
                            }
                            items(count = fs.size, span = { GridItemSpan(maxLineSpan) }) { index ->
                                TrackRow(fs[index], Now.mediaId == fs[index].id, controller) {
                                    startPlay(controller, fs, index, context)
                                }
                            }
                        }
                    }
                }
            }

            tab == 4 -> {
                var genres by remember { mutableStateOf<List<Genre>?>(null) }
                var stats by remember { mutableStateOf<Map<String, Pair<Int, Int>>>(emptyMap()) }
                LaunchedEffect(Unit) {
                    if (genres == null) genres = Repo.genreList()
                }
                val gs = genres
                LaunchedEffect(gs) {
                    val list = gs ?: return@LaunchedEffect
                    val m = HashMap<String, Pair<Int, Int>>()
                    if (stats.isEmpty()) {
                        for (g in list) {
                            val songs = Repo.cachedGenreSongs(g.name) ?: Repo.genreSongs(g.name)
                            val albums = songs.map { it.albumId ?: it.album }.distinct().size
                            m[g.name] = songs.size to albums
                            stats = HashMap(m)
                        }
                    }
                }
                when {
                    gs == null -> EmptyBox("正在读取流派…")
                    gs.isEmpty() -> EmptyBox("服务器没有返回流派分类")
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = if (AppSettings.showMiniPlayer) 96.dp else 20.dp),
                    ) {
                        item {
                            Text(
                                "共 ${gs.size} 个流派",
                                fontSize = 11.sp,
                                color = c.sub,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                        }
                        items(gs, key = { it.name }) { g ->
                            GenreRow(g, stats[g.name]) { onGenre(g) }
                        }
                    }
                }
            }

            tab == 5 -> {
                var songs by remember { mutableStateOf<List<Track>>(emptyList()) }
                var loading by remember { mutableStateOf(false) }
                var seed by remember { mutableIntStateOf(0) }
                LaunchedEffect(seed) {
                    loading = true
                    songs = Repo.randomSongs(60)
                    loading = false
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = if (AppSettings.showMiniPlayer) 96.dp else 20.dp),
                ) {
                    item {
                        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (loading) "正在取随机歌曲…" else "随机电台 · ${songs.size} 首",
                                fontSize = 11.sp,
                                color = c.sub,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(shape = RoundedCornerShape(16.dp), color = c.field, onClick = { seed++ }) {
                                Text(
                                    "换一批",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.sub,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    if (songs.isEmpty() && !loading) {
                        item { Text("服务器没返回随机歌曲", fontSize = 12.sp, color = c.sub) }
                    }
                    itemsIndexed(songs) { index, t ->
                        TrackRow(t, Now.mediaId == t.id, controller) {
                            startPlay(controller, songs, index, context)
                        }
                    }
                }
            }

            else -> {
                val items: List<Any> = when (tab) {
                    1 -> Repo.playlists.toList()
                    else -> Repo.albums.toList()
                }
                if (items.isEmpty()) {
                    EmptyBox("这里是空的")
                } else {
                    val gridState = rememberLazyGridState()
                    val lastVisible = remember {
                        derivedStateOf { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
                    }
                    LaunchedEffect(tab) {
                        while (true) {
                            delay(400)
                            if (tab == 2 && Repo.api != null && !Repo.demo &&
                                lastVisible.value >= Repo.albums.size - 6
                            ) {
                                runCatching { Repo.loadMoreAlbums() }
                            }
                        }
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(AppSettings.gridColumns.coerceIn(2, 3)),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = if (AppSettings.showMiniPlayer) 96.dp else 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        items(items.size) { index ->
                            when (val item = items[index]) {
                                is Album -> AlbumCard(item, onAlbum)
                                is Playlist -> PlaylistCard(item, onPlaylist)
                            }
                        }
                    }
                }
            }
        }
}

@Composable
fun SectionLabel(text: String) {
    val c = colors()
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = c.sub,
        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
    )
}

@Composable
fun AlbumCard(album: Album, onClick: (Album) -> Unit) {
    val c = colors()
    Column(Modifier.clickable { onClick(album) }) {
        Box {
            CoverImage(album.coverId, album.demoRes, Modifier.fillMaxWidth().aspectRatio(1f))
            Badge("专辑", Modifier.align(Alignment.BottomStart).padding(8.dp))
        }
        Spacer(Modifier.height(9.dp))
        Text(
            album.name,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            if (album.artist.isEmpty()) "${album.count} 首" else "${album.artist} · ${album.count} 首",
            fontSize = 11.sp,
            color = c.sub,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PlaylistCard(playlist: Playlist, onClick: (Playlist) -> Unit) {
    val c = colors()
    Column(Modifier.clickable { onClick(playlist) }) {
        Box {
            CoverImage(playlist.coverId, playlist.demoRes, Modifier.fillMaxWidth().aspectRatio(1f))
            Badge("歌单", Modifier.align(Alignment.BottomStart).padding(8.dp))
        }
        Spacer(Modifier.height(9.dp))
        Text(
            playlist.name,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text("${playlist.count} 首", fontSize = 11.sp, color = c.sub, maxLines = 1)
    }
}

@Composable
fun Badge(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier
            .background(Color(0x66000000), RoundedCornerShape(7.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        color = Color.White,
        fontSize = 10.sp,
    )
}

@Composable
fun CoverImage(coverId: String?, demoRes: Int?, modifier: Modifier = Modifier, radius: Dp? = null) {
    val c = colors()
    val r = radius ?: AppSettings.coverRadius.dp
    val base = modifier.clip(RoundedCornerShape(r)).background(c.placeholder)
    when {
        demoRes != null -> Image(
            painter = painterResource(demoRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = base,
        )

        coverId != null -> AsyncImage(
            model = Repo.coverUrl(coverId),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = base,
        )

        else -> Box(base)
    }
}

@Composable
fun ArtistCard(a: Artist, onClick: () -> Unit) {
    val c = colors()
    Column(
        Modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CoverImage(a.coverId, a.demoRes, Modifier.fillMaxWidth().aspectRatio(1f), radius = 200.dp)
        Spacer(Modifier.height(9.dp))
        Text(
            a.name,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = c.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text("${a.count} 张专辑", fontSize = 11.sp, color = c.sub, maxLines = 1)
    }
}

// ---------------------------------------------------------------- 详情

@Composable
fun DetailScreen(screen: Screen.Detail, controller: MediaController?, onBack: () -> Unit) {
    val c = colors()
    val context = LocalContext.current
    var songs by remember(screen.id) { mutableStateOf(Repo.cachedSongs(screen.playlist, screen.id)) }
    var error by remember(screen.id) { mutableStateOf<String?>(null) }
    var loading by remember(screen.id) { mutableStateOf(false) }

    LaunchedEffect(screen.id) {
        if (Repo.demo) {
            songs = Repo.demoSongs(screen.name, screen.artist, screen.demoRes)
        } else if (songs == null) {
            loading = true
            try {
                songs = Repo.songs(screen.playlist, screen.id)
            } catch (e: Exception) {
                error = e.message
            }
            loading = false
        }
    }

    val list = songs

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                Modifier.size(34.dp, 40.dp).clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "返回", tint = c.ink, modifier = Modifier.size(18.dp))
            }
            Text(
                screen.name,
                modifier = Modifier.weight(1f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.width(34.dp))
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverImage(screen.coverId, screen.demoRes, Modifier.size(80.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    screen.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (screen.artist.isNotEmpty()) {
                    Text(
                        screen.artist,
                        fontSize = 12.sp,
                        color = c.sub,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                Text(
                    "${list?.size ?: screen.count} 首 · ${AppSettings.bitrateText()}",
                    fontSize = 11.sp,
                    color = c.sub,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }

        Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = {
                    if (list.isNullOrEmpty()) {
                        toast(context, "曲目还没加载出来")
                    } else {
                        startPlay(controller, list, 0, context)
                    }
                },
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = c.accent),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("播放全部", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(10.dp))
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = c.field,
                onClick = {
                    if (list.isNullOrEmpty()) {
                        toast(context, "曲目还没加载出来")
                    } else {
                        startPlay(controller, list, 0, context, shuffle = true)
                    }
                },
                modifier = Modifier.height(44.dp),
            ) {
                Row(
                    Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = c.ink, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("随机", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        when {
            list == null && loading -> EmptyBox("正在加载曲目…")
            list == null && error != null -> EmptyBox("读取曲目失败：$error")
            list.isNullOrEmpty() -> EmptyBox("这个列表里没有歌曲")
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (AppSettings.showMiniPlayer) 96.dp else 20.dp),
            ) {
                items(list) { track ->
                    val index = list.indexOf(track)
                    TrackRow(
                        track = track,
                        playing = Now.mediaId == track.id,
                        controller = controller,
                        onClick = { startPlay(controller, list, index, context) },
                    )
                }
            }
        }
    }
}

@Composable
fun ArtistScreen(
    screen: Screen.Artist,
    controller: MediaController?,
    onBack: () -> Unit,
    onAlbum: (Album) -> Unit,
) {
    val c = colors()
    var albums by remember(screen.id) { mutableStateOf(Repo.cachedArtistAlbums(screen.id)) }
    var loading by remember(screen.id) { mutableStateOf(false) }

    LaunchedEffect(screen.id) {
        if (Repo.demo) {
            albums = Repo.albums.filter { it.artist == screen.name }
        } else {
            loading = true
            albums = Repo.artistAlbums(screen.id)
            loading = false
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                Icon(
                    Icons.Rounded.ArrowBackIosNew,
                    contentDescription = "返回",
                    tint = c.ink,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    screen.name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${albums?.size ?: 0} 张专辑",
                    fontSize = 11.sp,
                    color = c.sub,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        val data = albums
        when {
            loading && data.isNullOrEmpty() -> EmptyBox("正在读取专辑…")
            data.isNullOrEmpty() -> EmptyBox("这位艺术家还没有专辑")
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(AppSettings.gridColumns.coerceIn(2, 3)),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 96.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                items(data.size) { index -> AlbumCard(data[index], onAlbum) }
            }
        }
    }
}

@Composable
fun TrackRow(track: Track, playing: Boolean, controller: MediaController? = null, onClick: () -> Unit) {
    val c = colors()
    val car = UiMode.car
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = { menu = true })
            .padding(vertical = if (car) 12.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            CoverImage(track.coverId, track.demoRes, Modifier.size(if (car) 52.dp else 44.dp), 8.dp)
            if (playing) {
                Box(
                    Modifier.size(if (car) 52.dp else 44.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x55000000)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.White, modifier = Modifier.size(if (car) 21.dp else 18.dp))
                }
            }
        }
        Spacer(Modifier.width(if (car) 14.dp else 11.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                fontSize = if (car) 15.sp else 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (playing) c.accent else c.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                track.artist,
                fontSize = if (car) 12.sp else 11.sp,
                color = c.sub,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Text(mmss(track.duration * 1000L), fontSize = if (car) 12.sp else 11.sp, color = c.sub)
    }
    if (menu) SongActionSheet(track, controller, onClose = { menu = false })
}

/** 长按歌曲出来的操作面板（不放“导入到曲库”）。 */
@Composable
fun SongActionSheet(track: Track, controller: MediaController?, onClose: () -> Unit) {
    val c = colors()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showInfo by remember { mutableStateOf(false) }
    var showPickList by remember { mutableStateOf(false) }
    val starred = Repo.starredSongs.any { it.id == track.id }

    fun playNow() {
        startPlay(controller, listOf(track), 0, context)
        onClose()
    }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.card,
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverImage(track.coverId, track.demoRes, Modifier.size(54.dp), 12.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        track.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        listOf(track.artist, track.album.ifEmpty { "[Unknown Album]" }).filter { it.isNotBlank() }.joinToString(" • "),
                        fontSize = 11.sp,
                        color = c.sub,
                        modifier = Modifier.padding(top = 3.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(shape = CircleShape, color = c.field, onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = c.sub, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = c.page,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            ) {
                Column {
                    MoreRow(Icons.Rounded.Info, "歌曲信息") { showInfo = true }
                    MoreDivider()
                    MoreRow(Icons.Rounded.PlaylistPlay, "下一首播放") {
                        val p = controller
                        if (p == null) {
                            playNow()
                        } else {
                            val item = mediaItems(listOf(track)).first()
                            if (p.mediaItemCount == 0) {
                                startPlay(controller, listOf(track), 0, context)
                            } else {
                                p.addMediaItem((p.currentMediaItemIndex + 1).coerceAtMost(p.mediaItemCount), item)
                                toast(context, "已插到下一首")
                            }
                            onClose()
                        }
                    }
                    MoreDivider()
                    MoreRow(Icons.Rounded.QueueMusic, "添加到正在播放") {
                        val p = controller
                        if (p == null || p.mediaItemCount == 0) {
                            playNow()
                        } else {
                            p.addMediaItem(mediaItems(listOf(track)).first())
                            toast(context, "已加到播放队列末尾")
                            onClose()
                        }
                    }
                    MoreDivider()
                    MoreRow(
                        if (starred) Icons.Rounded.Check else Icons.Rounded.Add,
                        if (starred) "从我的最爱移除" else "添加到我的最爱",
                        accent = !starred,
                    ) {
                        onClose()
                        scope.launch {
                            val on = runCatching { Repo.toggleStar(track) }.getOrDefault(false)
                            toast(context, if (on) "已添加到我的最爱" else "已从我的最爱移除")
                        }
                    }
                    MoreDivider()
                    MoreRow(Icons.Rounded.Add, "添加到播放列表") {
                        if (Repo.playlists.isEmpty()) {
                            toast(context, "歌单还没加载好，稍后再试")
                        } else {
                            showPickList = true
                        }
                    }
                    MoreDivider()
                    MoreRow(Icons.Rounded.Search, "下载文件") {
                        val url = Repo.downloadUrl(track)
                        if (url == null) {
                            toast(context, "还没连上服务器")
                        } else {
                            val ext = track.suffix.ifBlank { "mp3" }
                            val name = track.title.replace(Regex("[\\\\/:*?\"<>|]"), "_") + "." + ext
                            runCatching {
                                val req = DownloadManager.Request(Uri.parse(url))
                                    .setTitle(track.title)
                                    .setDescription(track.artist)
                                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                    .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_MUSIC, "FluxPlayer/$name")
                                (context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
                            }.onSuccess { toast(context, "开始下载：$name") }
                                .onFailure { toast(context, "下载失败：${it.message ?: "未知错误"}") }
                        }
                        onClose()
                    }
                }
            }
        }
    }

    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text("歌曲信息") },
            text = {
                Column {
                    InfoLine("歌名", track.title, c.ink, c.sub)
                    InfoLine("艺术家", track.artist.ifBlank { "未知" }, c.ink, c.sub)
                    InfoLine("专辑", track.album.ifBlank { "[Unknown Album]" }, c.ink, c.sub)
                    InfoLine("时长", mmss(track.duration * 1000L), c.ink, c.sub)
                    InfoLine("格式", track.suffix.ifBlank { "未知" }, c.ink, c.sub)
                    InfoLine("ID", track.id, c.ink, c.sub)
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text("关闭") }
            },
            containerColor = c.card,
            titleContentColor = c.ink,
            textContentColor = c.ink,
        )
    }

    if (showPickList) {
        AlertDialog(
            onDismissRequest = { showPickList = false },
            title = { Text("添加到歌单") },
            text = {
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(Repo.playlists.size) { i ->
                        val pl = Repo.playlists[i]
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showPickList = false
                                    onClose()
                                    scope.launch {
                                        val api = Repo.api
                                        if (api != null) {
                                            runCatching { api.addToPlaylist(pl.id, track.id) }
                                                .onSuccess { toast(context, "已添加到「${pl.name}」") }
                                                .onFailure { toast(context, "添加失败：${it.message ?: "未知错误"}") }
                                        }
                                    }
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(pl.name, fontSize = 13.sp, color = c.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${pl.count} 首", fontSize = 11.sp, color = c.sub)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPickList = false }) { Text("取消") }
            },
            containerColor = c.card,
            titleContentColor = c.ink,
            textContentColor = c.ink,
        )
    }
}

// ---------------------------------------------------------------- 播放页

@Composable
fun LegacyPlayerScreen(
    controller: MediaController?,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onQueue: () -> Unit,
) {
    val c = colors()
    val context = LocalContext.current
    var showSleep by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    var lyricLines by remember(Now.mediaId) { mutableStateOf<List<LyricLine>>(emptyList()) }
    var lyricLoading by remember(Now.mediaId) { mutableStateOf(false) }

    val duration = Now.duration
    val position = if (dragging) dragValue.toLong() else Now.position
    val rp = c.playerInk
    val rsub = c.playerSub

    LaunchedEffect(Now.mediaId) {
        val id = Now.mediaId ?: return@LaunchedEffect
        lyricLines = emptyList()
        lyricLoading = true
        lyricLines = LyricBook.load(Repo.api, id, Now.artist, Now.title, Now.duration)
        lyricLoading = false
    }

    Column(Modifier.fillMaxSize().background(c.playerBg).padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "返回", tint = rp, modifier = Modifier.size(17.dp))
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("正在播放", fontSize = 11.sp, color = rsub)
                Text(
                    Now.album.ifEmpty { "FluxPlayer" },
                    fontSize = 12.sp,
                    color = rp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onQueue, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.QueueMusic, contentDescription = "播放队列", tint = rp, modifier = Modifier.size(20.dp))
            }
        }

        Spacer(Modifier.height(10.dp))

        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (Now.artwork != null) {
                AsyncImage(
                    model = Now.artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth(0.60f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF161A22)),
                )
            } else {
                Box(
                    Modifier.fillMaxWidth(0.60f).aspectRatio(1f)
                        .clip(RoundedCornerShape(24.dp)).background(Color(0xFF161A22)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFF39404E), modifier = Modifier.size(48.dp))
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            Now.title.ifEmpty { "还没有正在播放的歌" },
            modifier = Modifier.fillMaxWidth(),
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = rp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            Now.artist,
            modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
            fontSize = 12.sp,
            color = rsub,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth()) {
            Text(mmss(position), fontSize = 10.sp, color = rsub, modifier = Modifier.weight(1f))
            Text("-" + mmss((duration - position).coerceAtLeast(0)), fontSize = 10.sp, color = rsub)
        }
        Slider(
            value = if (duration > 0) position.toFloat().coerceIn(0f, duration.toFloat()) else 0f,
            valueRange = 0f..(if (duration > 0) duration.toFloat() else 1f),
            onValueChange = {
                dragging = true
                dragValue = it
            },
            onValueChangeFinished = {
                val target = dragValue.toLong()
                controller?.seekTo(target)
                Now.markSeek(target)
                dragging = false
            },
            colors = SliderDefaults.colors(
                thumbColor = rp,
                activeTrackColor = c.accent,
                inactiveTrackColor = Color(0xFF2A303C),
            ),
            modifier = Modifier.fillMaxWidth().height(30.dp),
        )

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val shuffleOn = Now.shuffle
            IconButton(onClick = {
                controller?.shuffleModeEnabled = !shuffleOn
            }) {
                Icon(
                    Icons.Rounded.Shuffle,
                    contentDescription = "随机",
                    tint = if (shuffleOn) c.accent else Color(0xFF7E8798),
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            IconButton(onClick = { controller?.seekToPreviousMediaItem() }, modifier = Modifier.size(46.dp)) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", tint = rp, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(10.dp))
            FilledIconButton(
                onClick = {
                    val p = controller ?: return@FilledIconButton
                    when {
                        p.isPlaying -> p.pause()
                        p.playbackState == Player.STATE_ENDED -> {
                            p.seekTo(0)
                            p.play()
                        }

                        else -> p.play()
                    }
                },
                modifier = Modifier.size(64.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = c.accent),
            ) {
                if (Now.buffering) {
                    CircProgress()
                } else {
                    Icon(
                        if (Now.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "播放/暂停",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            IconButton(onClick = { controller?.seekToNextMediaItem() }, modifier = Modifier.size(46.dp)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", tint = rp, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(10.dp))
            IconButton(onClick = {
                controller?.repeatMode = when (Now.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
            }) {
                Icon(
                    if (Now.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "循环",
                    tint = if (Now.repeatMode == Player.REPEAT_MODE_OFF) Color(0xFF7E8798) else c.accent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DarkPill("音质 ${AppSettings.bitrateText()}") { onSettings() }
            DarkPill("${formatSpeed(Now.speed)}×") {
                val next = SpeedOptions[(SpeedOptions.indexOfFirst { it == Now.speed }.let { if (it < 0) 1 else it } + 1) % SpeedOptions.size]
                AppSettings.speed = next
                AppSettings.persist()
                controller?.setPlaybackSpeed(next)
            }
            DarkPill("-${AppSettings.seekStep}s") {
                val t = (Now.position - AppSettings.seekStep * 1000L).coerceAtLeast(0)
                controller?.seekTo(t)
                Now.markSeek(t)
            }
            DarkPill("+${AppSettings.seekStep}s") {
                val t = (Now.position + AppSettings.seekStep * 1000L).let { if (duration > 0) it.coerceAtMost(duration) else it }
                controller?.seekTo(t)
                Now.markSeek(t)
            }
            DarkPill(
                text = if (Now.sleepUntil != null) "定时 ${sleepLeftText()}" else "定时",
                active = Now.sleepUntil != null,
            ) { showSleep = true }
            DarkPill("歌词 ${if (AppSettings.showLyricPanel) "开" else "关"}", active = AppSettings.showLyricPanel) {
                AppSettings.showLyricPanel = !AppSettings.showLyricPanel
                AppSettings.persist()
            }
        }

        if (AppSettings.showLyricPanel) {
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().weight(1f)) {
                if (lyricLines.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            if (lyricLoading) "正在取歌词…" else "这首歌没有歌词",
                            fontSize = 12.sp,
                            color = rsub,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    val offset = AppSettings.lyricOffsetMs
                    val active = lyricLines.indexOfLast { it.timeMs <= position + offset }
                    val ls = rememberLazyListState()
                    LaunchedEffect(active) {
                        if (active >= 1) ls.animateScrollToItem(active - 1)
                    }
                    LazyColumn(
                        state = ls,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 18.dp),
                    ) {
                        items(lyricLines) { line ->
                            val idx = lyricLines.indexOf(line)
                            val on = idx == active
                            Text(
                                line.text,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val t = (line.timeMs - offset).coerceAtLeast(0)
                                        controller?.seekTo(t)
                                        Now.markSeek(t)
                                    }
                                    .padding(vertical = 7.dp),
                                fontSize = (if (on) AppSettings.lyricSize + 3 else AppSettings.lyricSize).sp,
                                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                                color = if (on) rp else rsub.copy(alpha = 0.62f),
                                textAlign = if (AppSettings.lyricCenter) TextAlign.Center else TextAlign.Start,
                            )
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text("点上面“歌词 开”显示逐行歌词", fontSize = 12.sp, color = rsub.copy(alpha = 0.7f))
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showSleep) {
        val minutes = listOf(15, 30, 45, 60)
        AlertDialog(
            onDismissRequest = { showSleep = false },
            title = { Text("睡眠定时") },
            text = {
                Column {
                    Text("到点自动暂停播放。", fontSize = 12.sp, color = c.sub)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        minutes.forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = c.accentSoft,
                                onClick = {
                                    Now.sleepUntil = System.currentTimeMillis() + m * 60_000L
                                    showSleep = false
                                },
                            ) {
                                Text(
                                    "${m}分",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.accent,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { Now.sleepUntil = null; showSleep = false }) {
                    Text("关闭定时")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSleep = false }) { Text("取消") }
            },
            containerColor = c.card,
            titleContentColor = c.ink,
            textContentColor = c.ink,
        )
    }
}

private fun sleepLeftText(): String {
    val until = Now.sleepUntil ?: return ""
    val left = ((until - System.currentTimeMillis()) / 60000L).coerceAtLeast(0)
    return "${left}分"
}

@Composable
fun DarkPill(text: String, active: Boolean = false, onClick: () -> Unit) {
    val c = colors()
    Surface(
        shape = RoundedCornerShape(15.dp),
        color = if (active) c.accent.copy(alpha = 0.22f) else Color(0x14FFFFFF),
        onClick = onClick,
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) c.accent else c.playerSub,
        )
    }
}

@Composable
fun MiniPlayer(
    controller: MediaController,
    lyric: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onQueue: () -> Unit,
) {
    val c = colors()
    val big = UiMode.car
    val dur = Now.duration
    val frac = if (dur > 0) (Now.position.toFloat() / dur.toFloat()).coerceIn(0f, 1f) else 0f
    var dragX by remember { mutableFloatStateOf(0f) }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Now.mediaId) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragX < -70f) {
                            controller.seekToNextMediaItem()
                        } else if (dragX > 70f) {
                            controller.seekToPreviousMediaItem()
                        }
                        dragX = 0f
                    },
                    onDragCancel = { dragX = 0f },
                ) { _, dx -> dragX += dx }
            },
        color = c.card,
        shadowElevation = 10.dp,
    ) {
        Column {
            LinearProgressIndicator(
                progress = { frac },
                modifier = Modifier.fillMaxWidth().height(2.dp),
                color = c.accent,
                trackColor = c.divider,
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 10.dp, end = 2.dp, top = if (big) 8.dp else 6.dp, bottom = if (big) 8.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AsyncImage(
                        model = Now.artwork,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(if (big) 56.dp else 42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(c.placeholder),
                    )
                    if (Now.buffering) {
                        Box(
                            Modifier.size(if (big) 56.dp else 42.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x66000000)),
                            contentAlignment = Alignment.Center,
                        ) { CircProgress(16.dp) }
                    }
                }
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        Now.title,
                        fontSize = (if (big) 19 else 13).sp,
                        fontWeight = FontWeight.Bold,
                        color = c.ink,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(),
                    )
                    Text(
                        lyric.ifEmpty { Now.artist },
                        fontSize = (if (big) 17 else 11).sp,
                        color = if (lyric.isNotEmpty()) lyricColor() else c.sub,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee().padding(top = 1.dp),
                    )
                }
                IconButton(
                    onClick = { if (Now.playing) controller.pause() else controller.play() },
                    modifier = Modifier.size(40.dp),
                ) {
                    if (Now.buffering) {
                        CircProgress(20.dp, c.accent)
                    } else {
                        Icon(
                            if (Now.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "播放/暂停",
                            tint = c.accent,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                IconButton(onClick = onQueue, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = "播放列表", tint = c.sub, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
fun CircProgress(size: Dp = 26.dp, color: Color = Color.White) {
    CircularProgressIndicator(
        modifier = Modifier.size(size),
        color = color,
        strokeWidth = 2.dp,
    )
}

@Composable
fun QueueSheet(controller: MediaController?, onClose: () -> Unit) {
    val c = colors()
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF12161E),
        contentColor = Color(0xFFE9EDF5),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "播放队列 ${Now.queue.size} 首",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF3F6FB),
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { controller?.clearMediaItems() }) {
                    Text("清空", fontSize = 12.sp, color = Color(0xFF98A1B2))
                }
            }
            LazyColumn(Modifier.fillMaxWidth().height(400.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(Now.queue) { entry ->
                    val i = Now.queue.indexOf(entry)
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable {
                                controller?.seekTo(i, 0L)
                                onClose()
                            }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            if (i == Now.index) "▶" else "${i + 1}",
                            fontSize = 11.sp,
                            color = if (i == Now.index) c.accent else Color(0xFF7E8798),
                            modifier = Modifier.width(26.dp),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                entry.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (i == Now.index) c.accent else Color(0xFFE9EDF5),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                entry.artist,
                                fontSize = 11.sp,
                                color = Color(0xFF98A1B2),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 设置

@Composable
fun SettingsScreen(controller: MediaController?, onBack: () -> Unit, onLogin: () -> Unit) {
    val c = colors()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showEq by remember { mutableStateOf(false) }
    var showLyricMore by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "返回", tint = c.ink, modifier = Modifier.size(17.dp))
            }
            Text("设置", modifier = Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = c.ink, textAlign = TextAlign.Center)
            Spacer(Modifier.width(38.dp))
        }
        Spacer(Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (AppSettings.showMiniPlayer) 100.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                GroupTitle("服务器")
                SettingCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("连接", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                            Text(
                                when {
                                    Repo.demo -> "演示模式（不能播放）"
                                    AppSettings.server.isEmpty() -> "未连接"
                                    else -> AppSettings.server
                                },
                                fontSize = 11.sp,
                                color = c.sub,
                                modifier = Modifier.padding(top = 3.dp),
                            )
                        }
                        SwChip("修改", true) { onLogin() }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.divider)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("重新读取曲库", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                            Text("清掉当前列表，重新拉一次", fontSize = 11.sp, color = c.sub, modifier = Modifier.padding(top = 3.dp))
                        }
                        IconButton(onClick = {
                            scope.launch {
                                Repo.reset()
                                runCatching { Repo.load() }.onFailure {
                                    toast(context, "读取失败：${it.message ?: "未知错误"}")
                                }
                            }
                        }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "重新读取", tint = c.accent)
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.divider)
                    SwitchRow(
                        title = "演示数据",
                        desc = "只用来预览界面，不能播放",
                        checked = AppSettings.demo,
                        onChange = { on ->
                            if (on) {
                                Repo.fillDemo()
                                AppSettings.demo = true
                                AppSettings.persist()
                            } else {
                                if (AppSettings.server.isEmpty()) {
                                    toast(context, "先连接你的 Navidrome")
                                } else {
                                    Repo.demo = false
                                    AppSettings.demo = false
                                    AppSettings.persist()
                                    Repo.api = Subsonic(AppSettings.server, AppSettings.user, AppSettings.pass)
                                    Repo.reset()
                                }
                            }
                        },
                    )
                }
            }

            item {
                GroupTitle("用户界面")
                SettingCard {
                    Text("深色模式", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("跟随系统", "浅色", "深色").forEachIndexed { i, n ->
                            SwChip(n, AppSettings.themeMode == i) {
                                AppSettings.themeMode = i
                                AppSettings.persist()
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SwitchRow(
                        title = "自动适配屏幕",
                        desc = "宽屏设备（车机、平板）自动横屏并切到车机布局，换手机换车都不用再调",
                        checked = AppSettings.carAuto,
                        onChange = {
                            AppSettings.carAuto = it
                            AppSettings.persist()
                            UiMode.car = false
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SwitchRow(
                        title = "强制车机模式",
                        desc = "手机上也想用横屏大按钮时打开；关闭则交给上面的自动判断",
                        checked = AppSettings.carMode,
                        onChange = {
                            AppSettings.carMode = it
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SwitchRow(
                        title = "车载歌词",
                        desc = "把当前歌词行写进媒体会话的文字位，车机 HUD 才读得到；开启后车机那边显示的是歌词不是歌名",
                        checked = AppSettings.carLyric,
                        onChange = {
                            AppSettings.carLyric = it
                            AppSettings.persist()
                            context.sendBroadcast(Intent(PlaybackService.ACTION_RELOAD).setPackage(context.packageName))
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SwitchRow(
                        title = "仪表盘卡片",
                        desc = "把歌名、歌手、封面、进度推给车机仪表盘那块多媒体卡；车机没有这套服务时此项无效果",
                        checked = AppSettings.clusterPush,
                        onChange = {
                            AppSettings.clusterPush = it
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SwitchRow(
                        title = "开机自启",
                        desc = "车机开机后自动打开 FluxPlayer",
                        checked = AppSettings.bootAuto,
                        onChange = {
                            AppSettings.bootAuto = it
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    Text("主题色", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        AccentPalette.forEachIndexed { i, pair ->
                            val on = AppSettings.accentIndex == i
                            Box(
                                Modifier.size(28.dp)
                                    .clip(CircleShape)
                                    .background(pair.first)
                                    .clickable {
                                        AppSettings.accentIndex = i
                                        AppSettings.persist()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (on) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SliderRow(
                        title = "封面圆角",
                        value = "${AppSettings.coverRadius}dp",
                        valueFloat = AppSettings.coverRadius.toFloat(),
                        range = 0f..26f,
                        onChange = {
                            AppSettings.coverRadius = it.toInt()
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    Text("网格列数", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 3).forEach { n ->
                            SwChip("$n 列", AppSettings.gridColumns == n) {
                                AppSettings.gridColumns = n
                                AppSettings.persist()
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SwitchRow(
                        title = "迷你播放条",
                        desc = "列表页底部的正在播放条",
                        checked = AppSettings.showMiniPlayer,
                        onChange = {
                            AppSettings.showMiniPlayer = it
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SwitchRow(
                        title = "播放页频谱",
                        desc = "黑胶下方显示动态频谱条",
                        checked = AppSettings.showSpectrum,
                        onChange = {
                            AppSettings.showSpectrum = it
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    ChevronRow(
                        title = "均衡器",
                        desc = "调整播放音效",
                        onClick = { showEq = true },
                    )
                }
            }


            item {
                GroupTitle("悬浮窗歌词")
                SettingCard {
                    SwitchRow(
                        title = "桌面悬浮歌词",
                        desc = "只显示当前这一句，换句时旧句向上滚走；进入播放页自动隐藏，可上下拖动",
                        checked = AppSettings.ovOn,
                        onChange = { on ->
                            if (on && !LyricWindow.allowed(context)) {
                                LyricWindow.requestPermission(context)
                                toast(context, "先允许「显示在其他应用的上层」，回来再打开开关")
                            } else {
                                AppSettings.ovOn = on
                                AppSettings.persist()
                                LyricWindow.sync(context)
                            }
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SliderRow(
                        title = "左右位置",
                        value = "${AppSettings.ovX}%",
                        valueFloat = AppSettings.ovX.toFloat(),
                        range = 0f..100f,
                        onChange = {
                            AppSettings.ovX = it.roundToInt()
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SliderRow(
                        title = "宽度",
                        value = "${AppSettings.ovW}dp",
                        valueFloat = AppSettings.ovW.toFloat(),
                        range = 120f..420f,
                        onChange = {
                            AppSettings.ovW = it.roundToInt()
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SliderRow(
                        title = "悬浮窗字号",
                        value = "${AppSettings.ovSize}sp",
                        valueFloat = AppSettings.ovSize.toFloat(),
                        range = 12f..44f,
                        onChange = {
                            AppSettings.ovSize = it.roundToInt()
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    ColorRow(
                        title = "歌词颜色",
                        selected = AppSettings.ovColor,
                        swatches = listOf(
                            0xFFFFFFFF.toInt(),
                            0xFFFFE48A.toInt(),
                            0xFFFFB05A.toInt(),
                            0xFFFF9FB6.toInt(),
                            0xFF9BD1FF.toInt(),
                            0xFF7FE7DF.toInt(),
                            0xFFA6EFA6.toInt(),
                            0xFFC6A8FF.toInt(),
                            0xFFCFCFCF.toInt(),
                            0xFFFF8A8A.toInt(),
                        ),
                        onPick = {
                            AppSettings.ovColor = it
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SliderRow(
                        title = "悬浮窗底色",
                        value = "${AppSettings.ovAlpha}%",
                        valueFloat = AppSettings.ovAlpha.toFloat(),
                        range = 0f..100f,
                        onChange = {
                            AppSettings.ovAlpha = it.roundToInt()
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SwitchRow(
                        title = "拖动调整位置",
                        desc = "打开后悬浮窗才接触摸，可以上下拖；松手自动关掉，平时不挡任何点击",
                        checked = AppSettings.ovDrag,
                        onChange = { on ->
                            AppSettings.ovDrag = on
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    ChevronRow(
                        title = "悬浮权限",
                        desc = "系统里把「显示在其他应用的上层」关了时，点这里重新授权",
                        onClick = { LyricWindow.requestPermission(context) },
                    )
                }
            }

            item {
                GroupTitle("歌词")
                SettingCard {
                    SliderRow(
                        title = "字号",
                        value = "${AppSettings.lyricSize}sp",
                        valueFloat = AppSettings.lyricSize.toFloat(),
                        range = 12f..26f,
                        onChange = {
                            AppSettings.lyricSize = it.toInt()
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    Text("对齐", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SwChip("居中", AppSettings.lyricCenter) {
                            AppSettings.lyricCenter = true
                            AppSettings.persist()
                        }
                        SwChip("左对齐", !AppSettings.lyricCenter) {
                            AppSettings.lyricCenter = false
                            AppSettings.persist()
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SliderRow(
                        title = "时间偏移",
                        value = String.format("%+.1fs", AppSettings.lyricOffsetMs / 1000f),
                        valueFloat = AppSettings.lyricOffsetMs.toFloat(),
                        range = -1500f..1500f,
                        onChange = {
                            AppSettings.lyricOffsetMs = (it / 100f).toInt() * 100
                            AppSettings.persist()
                        },
                    )
                    Text(
                        "歌词比人声早出现就调大偏移，晚了就调小。",
                        fontSize = 11.sp,
                        color = c.sub,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    Text("高亮颜色", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                    Text(
                        "歌词当前行走自己的颜色，不跟主题色。",
                        fontSize = 11.sp,
                        color = c.sub,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LyricPalette.forEachIndexed { i, pair ->
                            val on = AppSettings.lyricColorIndex == i
                            Box(
                                Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(pair.first)
                                    .clickable {
                                        AppSettings.lyricColorIndex = i
                                        AppSettings.persist()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (on) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF10131A),
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        "当前：${LyricPalette[AppSettings.lyricColorIndex.coerceIn(0, LyricPalette.lastIndex)].second}",
                        fontSize = 11.sp,
                        color = c.sub,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    ChevronRow(
                        title = "更多歌词设置",
                        desc = "行间距、卡拉 OK、虚化等",
                        onClick = { showLyricMore = true },
                    )
                }
            }


            item {
                GroupTitle("音质")
                SettingCard {
                    Text("码率上限", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                    Text(
                        "高于这个值的歌会让服务器转码；原始表示不转码，直接播文件。",
                        fontSize = 11.sp,
                        color = c.sub,
                        modifier = Modifier.padding(top = 3.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BitrateOptions.forEach { (k, label) ->
                            SwChip(label, AppSettings.bitrate == k) {
                                AppSettings.bitrate = k
                                AppSettings.persist()
                                toast(context, "下一首开始生效")
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SwitchRow(
                        title = "强制 MP3 转码",
                        desc = "遇到 FLAC/ALAC 播不动时打开，兼容性优先",
                        checked = AppSettings.forceMp3,
                        onChange = {
                            AppSettings.forceMp3 = it
                            AppSettings.persist()
                            toast(context, "下一首开始生效")
                        },
                    )
                }
            }

            item {
                GroupTitle("播放")
                SettingCard {
                    Text("播放速度", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SpeedOptions.forEach { s ->
                            SwChip("${formatSpeed(s)}×", AppSettings.speed == s) {
                                AppSettings.speed = s
                                AppSettings.persist()
                                controller?.setPlaybackSpeed(s)
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    Text("快进/快退步长", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SeekStepOptions.forEach { s ->
                            SwChip("${s}s", AppSettings.seekStep == s) {
                                AppSettings.seekStep = s
                                AppSettings.persist()
                            }
                        }
                    }
                    Text(
                        "步长在播放页用 -10s / +10s 按钮触发，重启后系统上一首/下一首也会用它。",
                        fontSize = 11.sp,
                        color = c.sub,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = c.divider)
                    SwitchRow(
                        title = "拔耳机自动暂停",
                        desc = "重新打开应用后生效",
                        checked = AppSettings.noisyPause,
                        onChange = {
                            AppSettings.noisyPause = it
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.divider)
                    SwitchRow(
                        title = "被来电打断后自动继续",
                        desc = "音频焦点重新拿到时恢复播放",
                        checked = AppSettings.focusResume,
                        onChange = {
                            AppSettings.focusResume = it
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.divider)
                    SwitchRow(
                        title = "音量平衡",
                        desc = "压平忽大忽小的峰值；设备不支持时会自动跳过",
                        checked = AppSettings.balance,
                        onChange = {
                            AppSettings.balance = it
                            pushPlaybackSettings(context)
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.divider)
                    SwitchRow(
                        title = "淡入淡出",
                        desc = "开歌淡入、结尾淡出，切歌不再“咚”一下",
                        checked = AppSettings.fade,
                        onChange = {
                            AppSettings.fade = it
                            pushPlaybackSettings(context)
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.divider)
                    SwitchRow(
                        title = "无缝播放",
                        desc = "跳过曲间空白，一首接一首不断档",
                        checked = AppSettings.gapless,
                        onChange = {
                            AppSettings.gapless = it
                            pushPlaybackSettings(context)
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.divider)
                    SwitchRow(
                        title = "当前歌曲播放结束后暂停",
                        desc = "不自动跳下一首，停下等你手动继续",
                        checked = AppSettings.pauseAfterTrack,
                        onChange = {
                            AppSettings.pauseAfterTrack = it
                            pushPlaybackSettings(context)
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.divider)
                    SwitchRow(
                        title = "启动后自动播放上次列表",
                        desc = "打开 App 就接着上次的歌单和进度播",
                        checked = AppSettings.autoResume,
                        onChange = {
                            AppSettings.autoResume = it
                            AppSettings.persist()
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.divider)
                    SwitchRow(
                        title = "与其他音频共同播放",
                        desc = "不抢音频焦点，可和视频/播客同时出声",
                        checked = AppSettings.mixWithOthers,
                        onChange = {
                            AppSettings.mixWithOthers = it
                            pushPlaybackSettings(context)
                        },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.divider)
                    SwitchRow(
                        title = "迷你播放器显示歌词",
                        desc = "关闭后迷你条第二行只显示歌手",
                        checked = AppSettings.miniLyric,
                        onChange = {
                            AppSettings.miniLyric = it
                            AppSettings.persist()
                        },
                    )
                }
            }

            item {
                GroupTitle("关于")
                SettingCard {
                    Text("FluxPlayer ${BuildConfig.VERSION_NAME}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                    Text(
                        "Navidrome / Subsonic 客户端 · ExoPlayer(Media3) 内核 · 全部实时串流，不做离线缓存",
                        fontSize = 11.sp,
                        color = c.sub,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }

    if (showEq) {
        EqDialog(onClose = { showEq = false })
    }
    if (showLyricMore) {
        LyricMoreDialog(onClose = { showLyricMore = false })
    }
}

@Composable
fun ChevronRow(title: String, desc: String, onClick: () -> Unit) {
    val c = colors()
    Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                Text(desc, fontSize = 11.sp, color = c.sub, modifier = Modifier.padding(top = 3.dp))
            }
            Icon(
                Icons.Rounded.ArrowBackIosNew,
                contentDescription = null,
                tint = c.sub,
                modifier = Modifier.size(15.dp).rotate(180f),
            )
        }
    }
}

@Composable
fun EqDialog(onClose: () -> Unit) {
    val c = colors()
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = c.card,
        titleContentColor = c.ink,
        textContentColor = c.sub,
        title = { Text("均衡器", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("启用均衡器", modifier = Modifier.weight(1f), fontSize = 13.sp, color = c.ink)
                    Switch(
                        checked = AppSettings.eqOn,
                        onCheckedChange = {
                            AppSettings.eqOn = it
                            AppSettings.persist()
                            Eq.apply()
                            context.sendBroadcast(Intent(PlaybackService.ACTION_RELOAD).setPackage(context.packageName))
                        },
                    )
                }
                if (!Eq.available) {
                    Text(
                        "先播放一首歌再打开这里调，设备的音频会话还没建立。部分车机/手机不支持系统均衡器，此时这项不起作用。",
                        fontSize = 11.sp,
                        color = c.sub,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                } else {
                    if (Eq.presets.isNotEmpty()) {
                        Text(
                            "预设",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.sub,
                            modifier = Modifier.padding(top = 12.dp),
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Eq.presets.forEach { (idx, name) ->
                                val on = Eq.preset == idx
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (on) c.accent else c.field,
                                    onClick = { Eq.usePreset(idx) },
                                ) {
                                    Text(
                                        name,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (on) Color.White else c.sub,
                                    )
                                }
                            }
                        }
                        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.divider)
                    }
                    Eq.bands.coerceAtLeast(0).let { n ->
                        for (b in 0 until n) {
                            val levelDb = Eq.gainMb(b) / 1000f
                            Column(Modifier.padding(top = 12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (Eq.centerHz(b) >= 1000) "${Eq.centerHz(b) / 1000}kHz" else "${Eq.centerHz(b)}Hz",
                                        modifier = Modifier.weight(1f),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = c.ink,
                                    )
                                    Text(
                                        String.format("%+.1f dB", levelDb),
                                        fontSize = 12.sp,
                                        color = c.accent,
                                    )
                                }
                                Slider(
                                    value = levelDb.coerceIn((Eq.minLevel / 1000L).toFloat(), (Eq.maxLevel / 1000L).toFloat()),
                                    valueRange = ((Eq.minLevel / 1000L).toFloat())..((Eq.maxLevel / 1000L).toFloat()),
                                    onValueChange = { Eq.setGainMb(b, (it * 1000).roundToInt()) },
                                    colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent),
                                )
                            }
                        }
                        if (n > 0) {
                            TextButton(onClick = {
                                AppSettings.eqGains = ""
                                AppSettings.persist()
                                Eq.apply()
                            }) { Text("全部归零", color = c.accent, fontSize = 12.sp) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("完成", color = c.accent) }
        },
    )
}

@Composable
fun LyricMoreDialog(onClose: () -> Unit) {
    val c = colors()
    AlertDialog(
        onDismissRequest = onClose,
        containerColor = c.card,
        titleContentColor = c.ink,
        textContentColor = c.sub,
        title = { Text("更多歌词设置", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).verticalScroll(rememberScrollState())) {
                SliderRow(
                    title = "歌词行间距",
                    value = "%.1f".format(AppSettings.lyricLineSpacing),
                    valueFloat = AppSettings.lyricLineSpacing,
                    range = 1.0f..3.0f,
                    onChange = {
                        AppSettings.lyricLineSpacing = (it * 10).roundToInt() / 10f
                        AppSettings.persist()
                    },
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
                SliderRow(
                    title = "当前句放大倍率",
                    value = "%.2f".format(AppSettings.lyricCurrentScale),
                    valueFloat = AppSettings.lyricCurrentScale,
                    range = 1.0f..1.8f,
                    onChange = {
                        AppSettings.lyricCurrentScale = (it * 100).roundToInt() / 100f
                        AppSettings.persist()
                    },
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
                SliderRow(
                    title = "字体粗细",
                    value = "${AppSettings.lyricWeight}",
                    valueFloat = AppSettings.lyricWeight.toFloat(),
                    range = 200f..900f,
                    onChange = {
                        AppSettings.lyricWeight = (it / 50).roundToInt() * 50
                        AppSettings.persist()
                    },
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
                SwitchRow(
                    title = "歌词远景虚化",
                    desc = "远处歌词真模糊，突出当前句",
                    checked = AppSettings.lyricBlur,
                    onChange = {
                        AppSettings.lyricBlur = it
                        AppSettings.persist()
                    },
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
                SwitchRow(
                    title = "逐字卡拉 OK",
                    desc = "当前句随播放进度从左往右染色",
                    checked = AppSettings.lyricKaraoke,
                    onChange = {
                        AppSettings.lyricKaraoke = it
                        AppSettings.persist()
                    },
                )
                HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
                SwitchRow(
                    title = "交错滚动效果",
                    desc = "上下句左右错开显示",
                    checked = AppSettings.lyricStagger,
                    onChange = {
                        AppSettings.lyricStagger = it
                        AppSettings.persist()
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text("完成", color = c.accent) }
        },
    )
}

@Composable
fun GroupTitle(text: String) {
    val c = colors()
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = c.sub,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
    )
}

@Composable
fun SettingCard(content: @Composable ColumnScope.() -> Unit) {
    val c = colors()
    Surface(shape = RoundedCornerShape(16.dp), color = c.card, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), content = content)
    }
}

@Composable
fun SwitchRow(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val c = colors()
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
            Text(desc, fontSize = 11.sp, color = c.sub, modifier = Modifier.padding(top = 3.dp))
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** 一排色点，点一下就换颜色。 */
@Composable
fun ColorRow(title: String, selected: Int, swatches: List<Int>, onPick: (Int) -> Unit) {
    val c = colors()
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = c.ink,
            modifier = Modifier.weight(1f),
        )
        Row {
            swatches.forEach { v ->
                Box(
                    Modifier
                        .padding(start = 6.dp)
                        .size(17.dp)
                        .clip(CircleShape)
                        .background(Color(v))
                        .border(
                            if (v == selected) 2.dp else 0.5.dp,
                            if (v == selected) c.accent else c.divider,
                            CircleShape,
                        )
                        .clickable { onPick(v) },
                )
            }
        }
    }
}

@Composable
fun SliderRow(
    title: String,
    value: String,
    valueFloat: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    val c = colors()
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink, modifier = Modifier.weight(1f))
            Text(value, fontSize = 12.sp, color = c.accent)
        }
        Slider(
            value = valueFloat.coerceIn(range.start, range.endInclusive),
            valueRange = range,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth().height(28.dp),
            colors = SliderDefaults.colors(thumbColor = c.accent, activeTrackColor = c.accent),
            track = { state ->
                SliderDefaults.Track(
                    sliderState = state,
                    modifier = Modifier.height(3.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = c.accent,
                        activeTrackColor = c.accent,
                        inactiveTrackColor = c.divider,
                    ),
                )
            },
        )
    }
}

@Composable
fun SwChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val c = colors()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) c.accentSoft else c.field,
        onClick = onClick,
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) c.accent else c.sub,
        )
    }
}

// ---------------------------------------------------------------- 登录

@Composable
fun LoginScreen(onDone: () -> Unit, onBack: () -> Unit) {
    val c = colors()
    val scope = rememberCoroutineScope()
    val keyboard = LocalSoftwareKeyboardController.current
    var server by remember { mutableStateOf(AppSettings.server) }
    var user by remember { mutableStateOf(AppSettings.user) }
    var pass by remember { mutableStateOf(AppSettings.pass) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun explain(e: Throwable?): String = when (e) {
        null -> "连接超时：服务器没有响应，检查地址、端口和网络"
        is java.net.UnknownHostException -> "找不到这个地址，检查域名或 IP 是否写错"
        is java.net.SocketTimeoutException -> "连接超时，检查地址、端口和网络"
        is java.net.ConnectException -> "连不上这个地址，端口可能没开放"
        is javax.net.ssl.SSLException -> "HTTPS 握手失败，确认地址是 https 且证书正常"
        else -> e.message ?: e.javaClass.simpleName
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "返回", tint = c.ink, modifier = Modifier.size(17.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
        Text("FluxPlayer", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = c.ink, letterSpacing = 0.5.sp)
        Text("连接你的 Navidrome", fontSize = 13.sp, color = c.sub, modifier = Modifier.padding(top = 6.dp))

        OutlinedTextField(
            value = server,
            onValueChange = { server = it },
            label = { Text("服务器地址，如 192.168.1.10:4533") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        )
        OutlinedTextField(
            value = user,
            onValueChange = { user = it },
            label = { Text("用户名") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        )
        OutlinedTextField(
            value = pass,
            onValueChange = { pass = it },
            label = { Text("密码") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
        )

        Button(
            onClick = {
                if (busy) return@Button
                val s = server.trim()
                if (s.isEmpty() || user.isBlank()) {
                    message = "地址和用户名都要填"
                    return@Button
                }
                keyboard?.hide()
                busy = true
                message = "正在连接，最长等 25 秒…"
                scope.launch {
                    try {
                        val api = Subsonic(s, user.trim(), pass)
                        val ok = withTimeoutOrNull(25_000) {
                            api.ping()
                            true
                        }
                        if (ok == null) {
                            message = "连接超时：服务器 25 秒没响应，检查地址、端口和网络"
                            return@launch
                        }
                        Repo.demo = false
                        Repo.api = api
                        Repo.reset()
                        AppSettings.server = s
                        AppSettings.user = user.trim()
                        AppSettings.pass = pass
                        AppSettings.demo = false
                        AppSettings.persist()
                        LyricBook.clear()
                        runCatching { Repo.load() }
                        message = null
                        onDone()
                    } catch (e: Exception) {
                        message = "连接失败：" + explain(e)
                    } finally {
                        busy = false
                    }
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().padding(top = 22.dp).height(48.dp),
            shape = RoundedCornerShape(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = c.accent,
                disabledContainerColor = c.accent.copy(alpha = 0.55f),
            ),
        ) {
            if (busy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(if (busy) "连接中…" else "连接", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }

        TextButton(
            onClick = {
                Repo.fillDemo()
                AppSettings.demo = true
                AppSettings.persist()
                onDone()
            },
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        ) {
            Text("先看看界面（演示模式）", color = c.accent, fontSize = 13.sp)
        }

        message?.let {
            Text(it, color = Color(0xFFD14343), fontSize = 12.sp, modifier = Modifier.padding(top = 12.dp))
        }

        Text(
            "支持 Navidrome / Airsonic 等 Subsonic 服务。\n地址可以带端口，例如 http://192.168.1.10:4533 或 https://music.example.com:38454。\nHTTP 明文已放行，局域网可直接用。",
            fontSize = 11.sp,
            color = c.sub,
            modifier = Modifier.padding(top = 22.dp, bottom = 28.dp),
        )
    }
}


/** 车机布局按屏宽等比缩放：1280dp 为基准，限制在 0.85~1.45 之间。 */
@Composable
fun carScale(): Float {
    val w = LocalConfiguration.current.screenWidthDp
    return (w / 1280f).coerceIn(0.85f, 1.45f)
}

@Composable
fun EmptyBox(text: String) {
    val c = colors()

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 13.sp, color = c.sub, textAlign = TextAlign.Center, lineHeight = 20.sp)
    }
}

// ---------------------------------------------------------------- 工具

private fun mediaItems(list: List<Track>): List<MediaItem> = list.map { t ->
    MediaItem.Builder()
        .setMediaId(t.id)
        .setUri(Repo.streamUrl(t))
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(t.title)
                .setArtist(t.artist)
                .setAlbumTitle(t.album)
                .setArtworkUri(Repo.coverUrl(t.coverId)?.let(Uri::parse))
                .build(),
        )
        .build()
}

/** 按指定序号与进度直接开播（用于启动后恢复上次列表）。 */
private fun startPlayAt(controller: MediaController, list: List<Track>, index: Int, positionMs: Long) {
    if (list.isEmpty()) return
    val items = mediaItems(list)
    controller.shuffleModeEnabled = false
    controller.setMediaItems(items, index.coerceIn(0, items.lastIndex), positionMs.coerceAtLeast(0L))
    controller.prepare()
    controller.play()
}

/** 用落盘的队列元数据还原现场：不查服务器详情，索引和进度都是原样。 */
private fun startPlayResume(
    controller: MediaController,
    entries: List<QueueEntry>,
    index: Int,
    positionMs: Long,
) {
    if (entries.isEmpty()) return
    val items = entries.map { e ->
        val art = e.artwork?.takeIf { it.isNotBlank() }?.let(Uri::parse)
        MediaItem.Builder()
            .setMediaId(e.id)
            .setUri(Repo.streamUrlById(e.id))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(e.title)
                    .setArtist(e.artist)
                    .setAlbumTitle(e.album)
                    .setArtworkUri(art)
                    .build(),
            )
            .build()
    }
    controller.shuffleModeEnabled = false
    controller.setMediaItems(items, index.coerceIn(0, items.lastIndex), positionMs.coerceAtLeast(0L))
    controller.prepare()
    controller.play()
}

private fun startPlay(
    controller: MediaController?,
    list: List<Track>,
    index: Int,
    context: Context,
    shuffle: Boolean = false,
) {
    if (Repo.demo) {
        toast(context, "演示模式不能播放，先连接你的 Navidrome")
        return
    }
    if (Repo.api == null) {
        toast(context, "还没连接服务器，先点首页右上角“服务器”")
        return
    }
    if (controller == null) {
        toast(context, "播放器还没准备好，稍后再试")
        return
    }
    if (list.isEmpty()) return
    val items = list.map { t ->
        MediaItem.Builder()
            .setMediaId(t.id)
            .setUri(Repo.streamUrl(t))
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(t.title)
                    .setArtist(t.artist)
                    .setAlbumTitle(t.album)
                    .setArtworkUri(Repo.coverUrl(t.coverId)?.let(Uri::parse))
                    .build(),
            )
            .build()
    }
    controller.shuffleModeEnabled = shuffle
    val start = if (shuffle) Random.nextInt(items.size) else index.coerceIn(0, items.lastIndex)
    controller.setMediaItems(items, start, 0L)
    controller.prepare()
    controller.play()
}

private fun toast(context: Context, msg: String) {
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}

private fun mmss(ms: Long): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return "$m:" + if (s < 10) "0$s" else "$s"
}

private fun formatSpeed(v: Float): String =
    if (v == v.toInt().toFloat()) "${v.toInt()}.0" else v.toString()

// ---------------------------------------------------------------- 1.4 播放器（黑胶 / 左滑歌词页）

private fun pushPlaybackSettings(context: Context) {
    AppSettings.persist()
    context.sendBroadcast(Intent(PlaybackService.ACTION_RELOAD).setPackage(context.packageName))
}

/** 车机模式：横屏双栏、超大触控区，全部内容避开系统栏（不压左侧返回/导航键）。 */
@Composable
fun CarPlayerScreen(
    controller: MediaController?,
    onBack: () -> Unit,
    onQueue: () -> Unit,
) {
    val c = colors()
    var lines by remember(Now.mediaId) { mutableStateOf<List<LyricLine>>(emptyList()) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    var showLyricSettings by remember { mutableStateOf(false) }

    LaunchedEffect(Now.mediaId) {
        val id = Now.mediaId ?: return@LaunchedEffect
        lines = LyricBook.load(Repo.api, id, Now.artist, Now.title, Now.duration)
    }

    val dur = Now.duration
    val frac = when {
        dragging -> dragValue
        dur > 0 -> (Now.position.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val idx = lines.indexOfLast { it.timeMs <= Now.position + AppSettings.lyricOffsetMs }
    val ink = Color(0xFFF2F5FB)
    val dim = Color(0x8FFFFFFF)

    val s = carScale()
    // 背景铺满整屏，内容自己让出状态栏与左侧系统键
    val safe = WindowInsets.safeDrawing.asPaddingValues()
    val padTop = maxOf(44.dp, safe.calculateTopPadding())
    val padStart = maxOf(48.dp, safe.calculateStartPadding(LocalLayoutDirection.current))

    // 整屏铺满，跟状态栏融为一体；内容自己往上/往左让出系统栏高度
    Box(Modifier.fillMaxSize().background(Color(0xFF0B0E14))) {
        if (Now.artwork != null) {
            AsyncImage(
                model = Now.artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.34f,
                modifier = if (Build.VERSION.SDK_INT >= 31) {
                    Modifier.fillMaxSize().blur(70.dp)
                } else {
                    Modifier.fillMaxSize()
                },
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to Color(0xF20A0D12),
                    0.5f to Color(0xE60A0D12),
                    1f to Color(0xD90A0D12),
                ),
            ),
        )

        Row(
            Modifier.fillMaxSize().padding(
                start = (20 * s).dp + padStart,
                end = (24 * s).dp,
                top = (10 * s).dp + padTop,
                bottom = (24 * s).dp,
            ),
            horizontalArrangement = Arrangement.spacedBy((24 * s).dp),
        ) {
            Column(Modifier.weight(0.54f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size((52 * s).dp)) {
                        Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = "返回", tint = ink, modifier = Modifier.size((22 * s).dp))
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    CarDisc(Now.artwork, Now.playing, (152 * s).dp)
                    Spacer(Modifier.width((20 * s).dp))
                    Column(Modifier.widthIn(max = (320 * s).dp)) {
                        Text(
                            Now.title.ifEmpty { "未在播放" },
                            fontSize = (26 * s).sp,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            Now.artist,
                            fontSize = (15 * s).sp,
                            color = dim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = (6 * s).dp),
                        )
                    }
                }

                Column {
                    if (AppSettings.showSpectrum) {
                        SpectrumBars(active = Now.playing, color = c.accent, height = (20 * s).dp)
                        Spacer(Modifier.height((6 * s).dp))
                    }
                    ThinSeekBar(
                        frac = frac,
                        color = c.accent,
                        onScrub = {
                            dragging = true
                            dragValue = it
                        },
                        onCommit = {
                            val target = (dragValue * dur).toLong()
                            Now.markSeek(target)
                            controller?.seekTo(target)
                            dragging = false
                        },
                        large = true,
                    )
                    Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                        Text(mmss(if (dragging) (dragValue * dur).toLong() else Now.position), fontSize = (12 * s).sp, color = dim)
                        Spacer(Modifier.weight(1f))
                        Text(mmss(dur), fontSize = (12 * s).sp, color = dim)
                    }
                }

                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((12 * s).dp, Alignment.CenterHorizontally),
                ) {
                    FlatBtn((58 * s).dp, { controller?.seekToPreviousMediaItem() }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", tint = ink, modifier = Modifier.size((38 * s).dp))
                    }
                    Surface(
                        onClick = { if (Now.playing) controller?.pause() else controller?.play() },
                        shape = CircleShape,
                        color = c.accent,
                        modifier = Modifier.size((94 * s).dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (Now.buffering) {
                                CircProgress((34 * s).dp, Color.White)
                            } else {
                                Icon(
                                    if (Now.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "播放/暂停",
                                    tint = Color.White,
                                    modifier = Modifier.size((50 * s).dp),
                                )
                            }
                        }
                    }
                    FlatBtn((58 * s).dp, { controller?.seekToNextMediaItem() }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", tint = ink, modifier = Modifier.size((38 * s).dp))
                    }
                    Spacer(Modifier.width((16 * s).dp))
                    FlatBtn((52 * s).dp, { cyclePlayMode(controller) }) {
                        val modeIcon = when {
                            Now.shuffle -> Icons.Rounded.Shuffle
                            Now.repeatMode == Player.REPEAT_MODE_ONE -> Icons.Rounded.RepeatOne
                            else -> Icons.Rounded.Repeat
                        }
                        Icon(
                            modeIcon,
                            contentDescription = "播放模式",
                            tint = if (Now.shuffle || Now.repeatMode != Player.REPEAT_MODE_OFF) c.accent else dim,
                            modifier = Modifier.size((30 * s).dp),
                        )
                    }
                    FlatBtn((56 * s).dp, onQueue) {
                        Icon(Icons.Rounded.QueueMusic, contentDescription = "播放列表", tint = dim, modifier = Modifier.size((30 * s).dp))
                    }
                    FlatBtn((52 * s).dp, { showLyricSettings = true }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "歌词设置", tint = dim, modifier = Modifier.size((28 * s).dp))
                    }
                }
            }

            // 歌词：不要卡片底色，整列随播放滚动，当前行放大高亮，远处渐隐
            Column(Modifier.weight(0.46f).fillMaxHeight()) {
            if (lines.isEmpty()) {
                Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text("暂无歌词", fontSize = 22.sp, color = Color(0x66FFFFFF))
                }
            } else {
                val ls = rememberLazyListState()
                val cur = idx.coerceAtLeast(0)
                LyricFollow(ls, cur, lines.size, 0.40f, (44 * s).dp)
                LazyColumn(
                    state = ls,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(end = 6.dp),
                    contentPadding = PaddingValues(top = 80.dp, bottom = 24.dp),
                ) {
                    items(lines.size) { i ->
                        val on = i == idx
                        val dist = if (idx >= 0) kotlin.math.abs(i - idx) else 10
                        val lineStart = lines[i].timeMs
                        val lineEnd = lineStart + karaokeSpan(lineStart, lines[i].text, lines.getOrNull(i + 1)?.timeMs)
                        // 卡拉OK逐字：当前行按行内进度做渐变扫色
                        val kf = if (on && AppSettings.lyricKaraoke && lineEnd > lineStart) {
                            ((Now.position + AppSettings.lyricOffsetMs - lineStart).toFloat() /
                                (lineEnd - lineStart).toFloat()).coerceIn(0f, 1f)
                        } else {
                            1f
                        }
                        val base = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val t = lines[i].timeMs
                                Now.markSeek(t)
                                controller?.seekTo(t)
                            }
                            .padding(vertical = (8 * s).dp)
                        val fs = if (on) (32 * s).sp else (20 * s).sp
                        val lh = if (on) (44 * s).sp else (28 * s).sp
                        val fw = if (on) FontWeight.Bold else FontWeight.Normal
                        val ta = if (AppSettings.lyricCenter) TextAlign.Center else TextAlign.Start
                        if (on && AppSettings.lyricKaraoke) {
                            Text(
                                karaokeText(lines[i].text, kf, lyricColor(), Color(0x66FFFFFF)),
                                modifier = base,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    fontSize = fs,
                                    fontWeight = fw,
                                    textAlign = ta,
                                    lineHeight = lh,
                                ),
                            )
                        } else {
                            // 远景模糊：车机跟手机同一套开关
                            val blurMod = if (AppSettings.lyricBlur && !on && Build.VERSION.SDK_INT >= 31) {
                                Modifier.blur((dist.coerceIn(1, 4) * 1.6f * s).dp)
                            } else {
                                Modifier
                            }
                            Text(
                                lines[i].text,
                                modifier = base.then(blurMod),
                                fontSize = fs,
                                fontWeight = fw,
                                lineHeight = lh,
                                color = if (on) lyricColor() else Color.White.copy(alpha = (0.58f - dist * 0.05f).coerceIn(0.12f, 0.58f)),
                                textAlign = ta,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
                // 歌词来源徽标，点开就是歌词调整
                LyricChipRow(c.accent, dim) { showLyricSettings = true }
            }
        }
    }

    if (showLyricSettings) {
        LyricSettingsSheet(onClose = { showLyricSettings = false })
    }
}

@Composable
fun PlayerScreen(
    controller: MediaController?,
    onBack: () -> Unit,
    onSettings: () -> Unit,
    onQueue: () -> Unit,
    onOpenArtist: (String) -> Unit = {},
    onOpenAlbum: (String) -> Unit = {},
) {
    val c = colors()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val accent = c.accent
    val lyricTint = lyricColor()
    var showSleep by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var showMore by remember { mutableStateOf(false) }
    var showLyricSheet by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    var lyricLines by remember(Now.mediaId) { mutableStateOf<List<LyricLine>>(emptyList()) }
    var lyricLoading by remember(Now.mediaId) { mutableStateOf(false) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var closing by remember { mutableStateOf(false) }
    val pager = rememberPagerState(pageCount = { 2 })

    LaunchedEffect(Now.mediaId) {
        val id = Now.mediaId ?: return@LaunchedEffect
        lyricLines = emptyList()
        lyricLoading = true
        lyricLines = LyricBook.load(Repo.api, id, Now.artist, Now.title, Now.duration)
        lyricLoading = false
    }

    val duration = Now.duration
    val position = if (dragging) dragValue.toLong() else Now.position
    val active = if (lyricLines.isEmpty()) {
        -1
    } else {
        lyricLines.indexOfLast { it.timeMs <= position + AppSettings.lyricOffsetMs }
    }
    val ink = Color(0xFFF2F5FB)
    val dim = Color(0x8FFFFFFF)

    fun seekTo(ms: Long) {
        val t = if (duration > 0) ms.coerceIn(0, duration) else ms.coerceAtLeast(0)
        controller?.seekTo(t)
        Now.markSeek(t)
    }

    BackHandler(enabled = pager.currentPage == 1) {
        scope.launch { pager.animateScrollToPage(0) }
    }

    Box(
        Modifier
            .fillMaxSize()
            .offset { IntOffset(0, dragY.roundToInt()) }
            .background(c.playerBg)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        val close = dragY > 140f
                        dragY = 0f
                        if (close) onBack()
                    },
                    onDragCancel = { dragY = 0f },
                ) { change, dy ->
                    if (dy > 0f || dragY > 0f) {
                        dragY = (dragY + dy).coerceAtLeast(0f)
                        change.consume()
                    }
                }
            },
    ) {
        if (Now.artwork != null) {
            AsyncImage(
                model = Now.artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.55f,
                modifier = if (Build.VERSION.SDK_INT >= 31) {
                    Modifier.fillMaxSize().blur(60.dp)
                } else {
                    Modifier.fillMaxSize()
                },
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color(0xB30A0D12),
                        0.45f to Color(0xE60A0D12),
                        1f to Color(0xFA0A0D12),
                    ),
                ),
        )

        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            if (page == 0) {
                Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 18.dp)) {
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            Now.title.ifEmpty { " " },
                            modifier = Modifier.weight(1f).basicMarquee(),
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            textAlign = TextAlign.Start,
                            maxLines = 1,
                        )
                    }
                    Text(
                        Now.artist.ifEmpty { " " },
                        modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                        fontSize = 11.sp,
                        color = dim,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))

                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clickable { scope.launch { pager.animateScrollToPage(1) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        CoverArt(Now.artwork)
                    }

                    Spacer(Modifier.height(4.dp))
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                scope.launch { pager.animateScrollToPage(1) }
                            }
                            .padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (lyricLines.isEmpty()) {
                            Text(
                                if (lyricLoading) "正在取歌词…" else "点这里看歌词",
                                fontSize = 12.sp,
                                color = dim,
                            )
                            Spacer(Modifier.height(34.dp))
                        } else {
                            val idx = active.coerceAtLeast(0)
                            for (k in -1..1) {
                                val i = idx + k
                                val text = if (i in lyricLines.indices) lyricLines[i].text else " "
                                Text(
                                    text,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    fontSize = if (k == 0) 18.sp else 15.sp,
                                    fontWeight = if (k == 0) FontWeight.Bold else FontWeight.Normal,
                                    color = if (k == 0) lyricTint else Color(0x59FFFFFF),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    if (AppSettings.showSpectrum) {
                        SpectrumBars(active = Now.playing, color = accent)
                        Spacer(Modifier.height(6.dp))
                    }
                    ThinSeekBar(
                        frac = if (duration > 0) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f,
                        color = accent,
                        onScrub = { f ->
                            dragging = true
                            if (duration > 0) dragValue = (f * duration.toFloat())
                        },
                        onCommit = {
                            val t = dragValue.toLong()
                            dragging = false
                            seekTo(t)
                        },
                    )
                    Row(Modifier.fillMaxWidth()) {
                        Text(mmss(position), fontSize = 10.sp, color = dim, modifier = Modifier.weight(1f))
                        Text(mmss(duration - position), fontSize = 10.sp, color = dim)
                    }

                    TransportBar(
                        controller = controller,
                        accent = accent,
                        ink = ink,
                        dim = Color(0x8FFFFFFF),
                        onQueue = onQueue,
                        onSleep = { showSleep = true },
                        onMore = { showMore = true },
                    )
                    Spacer(Modifier.navigationBarsPadding())
                    Spacer(Modifier.height(4.dp))
                }
            } else {
                Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            Now.title.ifEmpty { " " },
                            modifier = Modifier.weight(1f).basicMarquee(),
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = ink,
                            textAlign = TextAlign.Start,
                            maxLines = 1,
                        )
                    }
                    Text(
                        Now.artist.ifEmpty { " " },
                        modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                        fontSize = 11.sp,
                        color = dim,
                        textAlign = TextAlign.Start,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth().weight(1f)) {
                        if (lyricLines.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(
                                    if (lyricLoading) "正在取歌词…" else "这首歌没有歌词",
                                    fontSize = 12.sp,
                                    color = dim,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        } else {
                            val offset = AppSettings.lyricOffsetMs
                            val ls = rememberLazyListState()
                            LyricFollow(
                                ls, active, lyricLines.size, 0.42f,
                                (AppSettings.lyricSize * AppSettings.lyricLineSpacing + 18f).dp,
                            )
                            // 歌词滚到顶部还继续下拉，就把播放页整体往下拖，松手收回
                            val pullClose = remember(ls) {
                                object : NestedScrollConnection {
                                    override fun onPostScroll(
                                        consumed: Offset,
                                        available: Offset,
                                        source: NestedScrollSource,
                                    ): Offset {
                                        if (available.y > 0f &&
                                            ls.firstVisibleItemIndex == 0 &&
                                            ls.firstVisibleItemScrollOffset == 0 &&
                                            !closing
                                        ) {
                                            dragY = (dragY + available.y).coerceAtLeast(0f)
                                            if (dragY > 170f) {
                                                closing = true
                                                dragY = 0f
                                                onBack()
                                            }
                                            return Offset(0f, available.y)
                                        }
                                        return Offset.Zero
                                    }
                                }
                            }
                            LazyColumn(
                                state = ls,
                                modifier = Modifier.fillMaxSize().nestedScroll(pullClose),
                                contentPadding = PaddingValues(vertical = 60.dp),
                            ) {
                                items(lyricLines.size) { i ->
                                    val on = i == active
                                    val dist = if (active >= 0) kotlin.math.abs(i - active) else 10
                                    val dimAlpha = if (AppSettings.lyricBlur) {
                                        (0.62f - dist * 0.055f).coerceIn(0.14f, 0.62f)
                                    } else {
                                        0.52f
                                    }
                                    val blurMod = if (AppSettings.lyricBlur && !on && Build.VERSION.SDK_INT >= 31) {
                                        Modifier.blur((dist.coerceIn(1, 4) * 1.6f).dp)
                                    } else {
                                        Modifier
                                    }
                                    val fontSize = (if (on) {
                                        AppSettings.lyricSize * AppSettings.lyricCurrentScale
                                    } else {
                                        AppSettings.lyricSize.toFloat()
                                    }).sp
                                    val lineHeight = (AppSettings.lyricSize * AppSettings.lyricLineSpacing).sp
                                    val weight = if (on) {
                                        FontWeight((AppSettings.lyricWeight + 200).coerceIn(200, 900))
                                    } else {
                                        FontWeight(AppSettings.lyricWeight.coerceIn(200, 900))
                                    }
                                    val lineStart = lyricLines[i].timeMs
                                    val lineEnd = lineStart + karaokeSpan(
                                        lineStart,
                                        lyricLines[i].text,
                                        lyricLines.getOrNull(i + 1)?.timeMs,
                                    )
                                    val karaokeFrac = if (on && AppSettings.lyricKaraoke && lineEnd > lineStart) {
                                        ((position + offset - lineStart).toFloat() / (lineEnd - lineStart).toFloat())
                                            .coerceIn(0f, 1f)
                                    } else {
                                        1f
                                    }
                                    val base = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            seekTo(lyricLines[i].timeMs - offset)
                                        }
                                        .padding(
                                            start = if (AppSettings.lyricStagger && i % 2 == 1) 26.dp else 0.dp,
                                            end = if (AppSettings.lyricStagger && i % 2 == 0) 26.dp else 0.dp,
                                            top = 9.dp,
                                            bottom = 9.dp,
                                        )
                                    if (on && AppSettings.lyricKaraoke) {
                                        Text(
                                            karaokeText(lyricLines[i].text, karaokeFrac, lyricTint, Color(0x66FFFFFF)),
                                            modifier = base,
                                            style = TextStyle(
                                                fontSize = fontSize,
                                                fontWeight = weight,
                                                textAlign = if (AppSettings.lyricCenter) TextAlign.Center else TextAlign.Start,
                                                lineHeight = lineHeight,
                                            ),
                                        )
                                    } else {
                                        Text(
                                            lyricLines[i].text,
                                            modifier = base.then(blurMod),
                                            fontSize = fontSize,
                                            fontWeight = weight,
                                            color = if (on) lyricTint else Color.White.copy(alpha = dimAlpha),
                                            textAlign = if (AppSettings.lyricCenter) TextAlign.Center else TextAlign.Start,
                                            lineHeight = lineHeight,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LyricChipRow(
                        accent = accent,
                        dim = dim,
                        onOpen = { showLyricSheet = true },
                    )
                    if (AppSettings.showSpectrum) {
                        SpectrumBars(active = Now.playing, color = accent)
                        Spacer(Modifier.height(6.dp))
                    }
                    ThinSeekBar(
                        frac = if (duration > 0) (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f) else 0f,
                        color = accent,
                        onScrub = { f ->
                            dragging = true
                            if (duration > 0) dragValue = (f * duration.toFloat())
                        },
                        onCommit = {
                            val t = dragValue.toLong()
                            dragging = false
                            seekTo(t)
                        },
                    )
                    Row(Modifier.fillMaxWidth()) {
                        Text(mmss(position), fontSize = 10.sp, color = dim, modifier = Modifier.weight(1f))
                        Text(mmss(duration - position), fontSize = 10.sp, color = dim)
                    }
                    TransportBar(
                        controller = controller,
                        accent = accent,
                        ink = ink,
                        dim = Color(0x8FFFFFFF),
                        onQueue = onQueue,
                        onSleep = { showSleep = true },
                        onMore = { showMore = true },
                    )
                    Spacer(Modifier.navigationBarsPadding())
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }

    if (showSleep) {
        val minutes = listOf(15, 30, 45, 60)
        AlertDialog(
            onDismissRequest = { showSleep = false },
            title = { Text("睡眠定时") },
            text = {
                Column {
                    Text("到点自动暂停播放。", fontSize = 12.sp, color = c.sub)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        minutes.forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = c.accentSoft,
                                onClick = {
                                    Now.sleepUntil = System.currentTimeMillis() + m * 60_000L
                                    showSleep = false
                                },
                            ) {
                                Text(
                                    "${m}分",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = c.accent,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { Now.sleepUntil = null; showSleep = false }) {
                    Text("关闭定时")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSleep = false }) { Text("取消") }
            },
            containerColor = c.card,
            titleContentColor = c.ink,
            textContentColor = c.ink,
        )
    }

    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text("歌曲信息") },
            text = {
                Column {
                    InfoLine("歌名", Now.title.ifEmpty { "—" }, c.ink, c.sub)
                    InfoLine("歌手", Now.artist.ifEmpty { "—" }, c.ink, c.sub)
                    InfoLine("时长", mmss(Now.duration), c.ink, c.sub)
                    InfoLine("歌曲 ID", Now.mediaId ?: "—", c.ink, c.sub)
                    InfoLine("音质设置", AppSettings.bitrateText(), c.ink, c.sub)
                    InfoLine("均衡/淡入淡出", if (AppSettings.balance) "已开" else "已关", c.ink, c.sub)
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfo = false }) { Text("好") }
            },
            containerColor = c.card,
            titleContentColor = c.ink,
            textContentColor = c.ink,
        )
    }

    var showPlaylistPick by remember { mutableStateOf(false) }

    if (showMore) {
        ModalBottomSheet(
            onDismissRequest = { showMore = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = c.card,
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(c.field),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (Now.artwork != null) {
                            AsyncImage(
                                model = Now.artwork,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = c.sub, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(
                            Now.title.ifEmpty { "未在播放" },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = c.ink,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            listOf(Now.artist, Now.album.ifEmpty { "[Unknown Album]" }).filter { it.isNotBlank() }.joinToString(" • "),
                            fontSize = 11.sp,
                            color = c.sub,
                            modifier = Modifier.padding(top = 3.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Surface(shape = CircleShape, color = c.field, onClick = { showMore = false }, modifier = Modifier.size(32.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = c.sub, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.page,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    Column {
                        MoreRow(Icons.Rounded.Add, "添加到歌单", accent = true) {
                            if (Repo.playlists.isEmpty()) {
                                toast(context, "歌单还没加载好，稍后再试")
                            } else {
                                showMore = false
                                showPlaylistPick = true
                            }
                        }
                        MoreDivider()
                        MoreRow(Icons.Rounded.PlaylistPlay, "下一首播放") {
                            val p = controller
                            if (p != null && p.mediaItemCount > 0) {
                                p.addMediaItem(
                                    (p.currentMediaItemIndex + 1).coerceAtMost(p.mediaItemCount),
                                    p.getMediaItemAt(p.currentMediaItemIndex),
                                )
                                toast(context, "已插到下一首")
                            }
                            showMore = false
                        }
                        MoreDivider()
                        MoreRow(Icons.Rounded.Person, "艺术家", value = Now.artist, valueInline = true) {
                            showMore = false
                            if (Now.artist.isNotBlank()) onOpenArtist(Now.artist)
                        }
                        MoreDivider()
                        MoreRow(Icons.Rounded.Album, "专辑", value = Now.album.ifEmpty { "[Unknown Album]" }, valueInline = true) {
                            showMore = false
                            if (Now.album.isNotBlank()) onOpenAlbum(Now.album)
                        }
                        MoreDivider()
                        MoreRow(Icons.Rounded.Info, "歌曲信息") {
                            showMore = false
                            showInfo = true
                        }
                        MoreDivider()
                        MoreRow(Icons.Rounded.Delete, "从播放队列移除", danger = true) {
                            val p = controller
                            if (p != null && p.mediaItemCount > 1) {
                                p.removeMediaItem(p.currentMediaItemIndex)
                            } else {
                                toast(context, "队列里只剩这一首")
                            }
                            showMore = false
                        }
                    }
                }
            }
        }
    }

    if (showPlaylistPick) {
        AlertDialog(
            onDismissRequest = { showPlaylistPick = false },
            title = { Text("添加到歌单") },
            text = {
                LazyColumn(Modifier.heightIn(max = 380.dp)) {
                    items(Repo.playlists.size) { i ->
                        val pl = Repo.playlists[i]
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showPlaylistPick = false
                                    scope.launch {
                                        val api = Repo.api
                                        val id = Now.mediaId
                                        if (api != null && id != null) {
                                            runCatching { api.addToPlaylist(pl.id, id) }
                                                .onSuccess { toast(context, "已添加到「${pl.name}」") }
                                                .onFailure { toast(context, "添加失败：${it.message ?: "未知错误"}") }
                                        }
                                    }
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(pl.name, fontSize = 13.sp, color = c.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${pl.count} 首", fontSize = 11.sp, color = c.sub)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlaylistPick = false }) { Text("取消") }
            },
            containerColor = c.card,
            titleContentColor = c.ink,
            textContentColor = c.ink,
        )
    }


    if (showLyricSheet) {
        LyricSettingsSheet(onClose = { showLyricSheet = false })
    }
}

@Composable
fun MoreRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String? = null,
    valueInline: Boolean = false,
    danger: Boolean = false,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val c = colors()
    val tint = when {
        danger -> Color(0xFFE0524F)
        accent -> c.accent
        else -> c.sub
    }
    val ink = if (danger) Color(0xFFE0524F) else c.ink
    Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
            if (valueInline && value != null) {
                Text(
                    "$title：",
                    fontSize = 15.sp,
                    color = ink,
                    modifier = Modifier.padding(start = 14.dp),
                )
                Text(
                    value,
                    fontSize = 14.sp,
                    color = ink,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 8.dp).weight(1f),
                )
            } else {
                Text(
                    title,
                    fontSize = 15.sp,
                    color = ink,
                    modifier = Modifier.padding(start = 14.dp).weight(1f),
                )
                if (value != null) {
                    Text(value, fontSize = 12.sp, color = c.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun MoreDivider() {
    val c = colors()
    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = c.divider)
}

@Composable
fun SheetAction(title: String, desc: String, onClick: () -> Unit) {
    val c = colors()
    Surface(onClick = onClick, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.ink)
                Text(desc, fontSize = 11.sp, color = c.sub, modifier = Modifier.padding(top = 2.dp))
            }
            Icon(Icons.Rounded.ArrowBackIosNew, contentDescription = null, tint = c.sub, modifier = Modifier.size(14.dp).rotate(180f))
        }
    }
}

@Composable
fun LyricChipRow(accent: Color, dim: Color, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = Color(0x1FFFFFFF),
            onClick = onOpen,
        ) {
            Row(Modifier.padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("EMBEDDED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xCCFFFFFF))
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
fun InfoLine(label: String, value: String, color: Color, dim: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, fontSize = 12.sp, color = dim, modifier = Modifier.width(86.dp))
        Text(value, fontSize = 12.sp, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun QuickLyricBar(
    accent: Color,
    dim: Color,
    onSeekBack: () -> Unit,
    onSeekFwd: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DarkPill("字 -") {
            AppSettings.lyricSize = (AppSettings.lyricSize - 1).coerceIn(12, 30)
            AppSettings.persist()
        }
        DarkPill("字 +") {
            AppSettings.lyricSize = (AppSettings.lyricSize + 1).coerceIn(12, 30)
            AppSettings.persist()
        }
        DarkPill(AppSettings.lyricSize.toString(), active = false) {}
        DarkPill("歌词 -0.1s") {
            AppSettings.lyricOffsetMs -= 100
            AppSettings.persist()
        }
        DarkPill("歌词 +0.1s") {
            AppSettings.lyricOffsetMs += 100
            AppSettings.persist()
        }
        DarkPill("回退 3s", onClick = onSeekBack)
        DarkPill("前进 3s", onClick = onSeekFwd)
        DarkPill(if (AppSettings.lyricCenter) "居中" else "左对齐", active = AppSettings.lyricCenter) {
            AppSettings.lyricCenter = !AppSettings.lyricCenter
            AppSettings.persist()
        }
    }
}

/** 歌词跟随：把当前句推到视口 anchor 处再往上抬 raiseLines 行，而不是死钉在顶部第几行。 */
@Composable
fun LyricFollow(
    ls: LazyListState,
    active: Int,
    count: Int,
    anchor: Float = 0.42f,
    lineDp: Dp = 44.dp,
    raiseLines: Int = 2,
) {
    val density = LocalDensity.current
    LaunchedEffect(active, count) {
        if (active < 0 || active >= count) return@LaunchedEffect
        var h = ls.layoutInfo.viewportSize.height
        var guard = 0
        while (h <= 0 && guard < 8) {
            delay(60)
            h = ls.layoutInfo.viewportSize.height
            guard++
        }
        if (h > 0) {
            // 负偏移 = 当前句顶部留在 anchor 位置；再往上抬 raiseLines 个行高，让它更靠上
            val lift = with(density) { (lineDp * raiseLines).toPx() }
            ls.animateScrollToItem(active, (-(h * anchor) + lift).toInt())
        } else {
            ls.animateScrollToItem(active)
        }
    }
}

/** 一句的染色时长：正常句跟着下一句走，段落最后一句出现大空档时按字数收尾，不拖到下一段。 */
fun karaokeSpan(lineStart: Long, text: String, nextStart: Long?): Long {
    val chars = text.count { !it.isWhitespace() }.coerceAtLeast(1)
    val est = (chars * 260L).coerceIn(1_000L, 6_000L)
    if (nextStart == null || nextStart <= lineStart) return est
    val gap = nextStart - lineStart
    return if (gap * 4L <= est * 5L) gap else est
}

/** 卡拉OK逐字：按当前行的演唱进度给每个字符上色，换行后第二行不会提前染色。 */
fun karaokeText(text: String, progress: Float, sung: Color, unsung: Color): AnnotatedString {
    val p = progress.coerceIn(0f, 1f)
    if (text.isEmpty()) return AnnotatedString(text)
    if (p >= 0.999f) {
        return buildAnnotatedString {
            append(text)
            addStyle(SpanStyle(color = sung), 0, text.length)
        }
    }
    val n = text.length
    val lit = p * n
    val full = lit.toInt()
    val frac = lit - full
    return buildAnnotatedString {
        append(text)
        for (i in 0 until n) {
            val col = when {
                i < full -> sung
                i == full -> lerp(unsung, sung, frac)
                else -> unsung
            }
            addStyle(SpanStyle(color = col), i, i + 1)
        }
    }
}

@Composable
fun SpectrumBars(active: Boolean, color: Color, height: Dp = 22.dp) {
    val inf = rememberInfiniteTransition(label = "spec")
    val t1 by inf.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(1600, easing = LinearEasing)),
        label = "t1",
    )
    val t2 by inf.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(1000, easing = LinearEasing)),
        label = "t2",
    )
    Canvas(Modifier.fillMaxWidth().height(height)) {
        val n = 38
        val gap = 3.dp.toPx()
        val w = ((size.width - gap * (n - 1)) / n).coerceAtLeast(2f)
        for (i in 0 until n) {
            val h = if (!active) {
                0.10f
            } else {
                val a = kotlin.math.sin(i * 0.32f + t1 * 6.283f)
                val b = kotlin.math.sin(i * 0.11f - t2 * 6.283f)
                (0.14f + 0.44f * ((a + b + 2f) / 4f)).coerceIn(0.10f, 1f)
            }
            val bh = size.height * h
            drawRoundRect(
                color = color.copy(alpha = 0.22f + 0.5f * h),
                topLeft = Offset(i * (w + gap), size.height - bh),
                size = Size(w, bh),
                cornerRadius = CornerRadius(w / 2f),
            )
        }
    }
}

@Composable
fun MiniAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    ink: Color,
    dim: Color,
    onClick: () -> Unit,
) {
    FlatBtn(40.dp, onClick) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) accent else ink.copy(alpha = 0.72f),
            modifier = Modifier.size(23.dp),
        )
    }
}

/** 无涟漪、无悬停/焦点底框的图标按钮：车机上不再出现那圈方块。 */
@Composable
fun FlatBtn(size: Dp, onClick: () -> Unit, content: @Composable () -> Unit) {
    val src = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(size)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** 顺序 → 随机 → 单曲循环 三态切换，循环并进随机按钮。 */
private fun cyclePlayMode(p: MediaController?) {
    if (p == null) return
    when {
        p.repeatMode == Player.REPEAT_MODE_ONE -> {
            p.repeatMode = Player.REPEAT_MODE_OFF
            p.shuffleModeEnabled = false
        }

        p.shuffleModeEnabled -> {
            p.shuffleModeEnabled = false
            p.repeatMode = Player.REPEAT_MODE_ONE
        }

        else -> {
            p.shuffleModeEnabled = true
            p.repeatMode = Player.REPEAT_MODE_ALL
        }
    }
}

@Composable
fun TransportBar(
    controller: MediaController?,
    accent: Color,
    ink: Color,
    dim: Color,
    onQueue: () -> Unit,
    onSleep: () -> Unit,
    onMore: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 2.dp)) {
        // 第一行：上一首 / 播放 / 下一首（居中）
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FlatBtn(48.dp, { controller?.seekToPreviousMediaItem() }) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", tint = ink, modifier = Modifier.size(30.dp))
            }
            FilledIconButton(
                onClick = {
                    val p = controller ?: return@FilledIconButton
                    when {
                        p.isPlaying -> p.pause()
                        p.playbackState == Player.STATE_ENDED -> {
                            p.seekTo(0)
                            p.play()
                        }

                        else -> p.play()
                    }
                },
                modifier = Modifier.size(64.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = accent),
            ) {
                if (Now.buffering) {
                    CircProgress(24.dp)
                } else {
                    Icon(
                        if (Now.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "播放/暂停",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            FlatBtn(48.dp, { controller?.seekToNextMediaItem() }) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", tint = ink, modifier = Modifier.size(30.dp))
            }
        }

        // 第二行：模式 / 定时 / 频谱 / 播放列表 / 更多（只有图标）
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val one = Now.repeatMode == Player.REPEAT_MODE_ONE
            MiniAction(
                icon = when {
                    one -> Icons.Rounded.RepeatOne
                    Now.shuffle -> Icons.Rounded.Shuffle
                    else -> Icons.Rounded.Repeat
                },
                label = when {
                    one -> "单曲循环"
                    Now.shuffle -> "随机播放"
                    else -> "顺序播放"
                },
                active = one || Now.shuffle,
                accent = accent, ink = ink, dim = dim,
                onClick = { cyclePlayMode(controller) },
            )
            MiniAction(
                icon = Icons.Rounded.Timer,
                label = "定时",
                active = Now.sleepUntil != null,
                accent = accent, ink = ink, dim = dim,
                onClick = onSleep,
            )
            MiniAction(
                icon = Icons.Rounded.GraphicEq,
                label = "频谱",
                active = AppSettings.showSpectrum,
                accent = accent, ink = ink, dim = dim,
                onClick = {
                    AppSettings.showSpectrum = !AppSettings.showSpectrum
                    AppSettings.persist()
                },
            )
            MiniAction(
                icon = Icons.Rounded.QueueMusic,
                label = "播放列表",
                active = false,
                accent = accent, ink = ink, dim = dim,
                onClick = onQueue,
            )
            MiniAction(
                icon = Icons.Rounded.MoreHoriz,
                label = "更多",
                active = false,
                accent = accent, ink = ink, dim = dim,
                onClick = onMore,
            )
        }
    }
}

@Composable
fun CarDisc(artwork: Any?, playing: Boolean, size: Dp = 152.dp) {
    val inf = rememberInfiniteTransition(label = "cardisc")
    val angle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(22_000, easing = LinearEasing)),
        label = "angle",
    )
    Box(
        Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        listOf(
                            Color(0xFF1B4FE0),
                            Color(0xFF7A4CE0),
                            Color(0xFF12A06A),
                            Color(0xFF1B4FE0),
                        ),
                    ),
                )
                .graphicsLayer { rotationZ = if (playing) angle else 0f },
        )
        Box(Modifier.fillMaxSize().padding(3.dp).clip(CircleShape).background(Color(0xFF0B0D12)))
        if (artwork != null) {
            AsyncImage(
                model = artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(9.dp)
                    .clip(CircleShape)
                    .graphicsLayer { rotationZ = if (playing) angle else 0f },
            )
        } else {
            Box(
                Modifier.fillMaxSize().padding(9.dp).clip(CircleShape).background(Color(0xFF232833)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color(0xFF4A5262), modifier = Modifier.size(38.dp))
            }
        }
    }
}

@Composable
fun CoverArt(artwork: Any?) {
    val inf = rememberInfiniteTransition(label = "coverdisc")
    val angle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(26_000, easing = LinearEasing)),
        label = "angle",
    )
    Box(
        Modifier
            .fillMaxWidth(0.86f)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        listOf(
                            Color(0xFF1B4FE0),
                            Color(0xFF7A4CE0),
                            Color(0xFF12A06A),
                            Color(0xFF1B4FE0),
                        ),
                    ),
                )
                .graphicsLayer { rotationZ = if (Now.playing) angle else 0f },
        )
        Box(Modifier.fillMaxSize().padding(4.dp).clip(CircleShape).background(Color(0xFF0B0D12)))
        if (artwork != null) {
            AsyncImage(
                model = artwork,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
                    .clip(CircleShape)
                    .graphicsLayer { rotationZ = if (Now.playing) angle else 0f },
            )
        } else {
            Box(
                Modifier.fillMaxSize().padding(14.dp).clip(CircleShape).background(Color(0xFF202634)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color(0xFF4A5262),
                    modifier = Modifier.size(48.dp),
                )
            }
        }
    }
}
@Composable
fun ThinSeekBar(
    frac: Float,
    color: Color,
    onScrub: (Float) -> Unit,
    onCommit: () -> Unit,
    large: Boolean = false,
) {
    val bar = if (large) 4.dp else 2.5.dp
    Box(
        Modifier
            .fillMaxWidth()
            .height(if (large) 44.dp else 18.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    onScrub((down.position.x / w).coerceIn(0f, 1f))
                    drag(down.id) { change ->
                        onScrub((change.position.x / w).coerceIn(0f, 1f))
                        change.consume()
                    }
                    onCommit()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(bar)
                .clip(CircleShape)
                .background(Color(0x2EFFFFFF)),
        )
        Box(
            Modifier
                .fillMaxWidth(frac.coerceIn(0f, 1f))
                .height(bar)
                .clip(CircleShape)
                .background(color),
        )
    }
}

@Composable
fun LyricSettingsSheet(onClose: () -> Unit) {
    val c = colors()
        ModalBottomSheet(
            onDismissRequest = { onClose() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
            containerColor = c.card,
            scrimColor = Color.Transparent,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("歌词设置", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = c.ink, modifier = Modifier.weight(1f))
                    Surface(
                        shape = CircleShape,
                        color = c.field,
                        onClick = { onClose() },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, contentDescription = "关闭", tint = c.sub, modifier = Modifier.size(17.dp))
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.page,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        SliderRow(
                            title = "歌词字体大小",
                            value = "${AppSettings.lyricSize}",
                            valueFloat = AppSettings.lyricSize.toFloat(),
                            range = 12f..30f,
                            onChange = {
                                AppSettings.lyricSize = it.roundToInt()
                                AppSettings.persist()
                            },
                        )
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
                        SliderRow(
                            title = "歌词行间距",
                            value = "%.1f".format(AppSettings.lyricLineSpacing),
                            valueFloat = AppSettings.lyricLineSpacing,
                            range = 1.0f..3.0f,
                            onChange = {
                                AppSettings.lyricLineSpacing = (it * 10).roundToInt() / 10f
                                AppSettings.persist()
                            },
                        )
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
                        SliderRow(
                            title = "当前句放大倍率",
                            value = "%.2f".format(AppSettings.lyricCurrentScale),
                            valueFloat = AppSettings.lyricCurrentScale,
                            range = 1.0f..1.8f,
                            onChange = {
                                AppSettings.lyricCurrentScale = (it * 100).roundToInt() / 100f
                                AppSettings.persist()
                            },
                        )
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
                        SwitchRow(
                            title = "歌词文本居中对齐",
                            desc = "关闭后左对齐",
                            checked = AppSettings.lyricCenter,
                            onChange = {
                                AppSettings.lyricCenter = it
                                AppSettings.persist()
                            },
                        )
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
                        SliderRow(
                            title = "字体粗细",
                            value = "${AppSettings.lyricWeight}",
                            valueFloat = AppSettings.lyricWeight.toFloat(),
                            range = 200f..900f,
                            onChange = {
                                AppSettings.lyricWeight = (it / 50).roundToInt() * 50
                                AppSettings.persist()
                            },
                        )
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
                        SwitchRow(
                            title = "歌词远景虚化",
                            desc = "远处歌词真模糊，突出当前句",
                            checked = AppSettings.lyricBlur,
                            onChange = {
                                AppSettings.lyricBlur = it
                                AppSettings.persist()
                            },
                        )
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
                        SwitchRow(
                            title = "逐字卡拉 OK",
                            desc = "当前句随播放进度从左往右染色",
                            checked = AppSettings.lyricKaraoke,
                            onChange = {
                                AppSettings.lyricKaraoke = it
                                AppSettings.persist()
                            },
                        )
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = c.divider)
                        SwitchRow(
                            title = "交错滚动效果",
                            desc = "上下句左右错开显示",
                            checked = AppSettings.lyricStagger,
                            onChange = {
                                AppSettings.lyricStagger = it
                                AppSettings.persist()
                            },
                        )
                        HorizontalDivider(Modifier.padding(vertical = 10.dp), color = c.divider)
                        Text("当前句高亮色", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            LyricPalette.forEachIndexed { idx, item ->
                                val selected = AppSettings.lyricColorIndex == idx
                                Box(
                                    Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(item.first)
                                        .border(
                                            width = if (selected) 2.dp else 0.dp,
                                            color = if (selected) c.ink else Color.Transparent,
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            AppSettings.lyricColorIndex = idx
                                            AppSettings.persist()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (idx == 0) Color(0xFF111111) else Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.page,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                        Text("歌词同步偏移", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = c.ink)
                        Text(
                            "当前 ${if (AppSettings.lyricOffsetMs >= 0) "+" else ""}${AppSettings.lyricOffsetMs} ms",
                            fontSize = 11.sp,
                            color = c.sub,
                            modifier = Modifier.padding(top = 3.dp),
                        )
                        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(-500L, -100L, 100L, 500L).forEach { d ->
                                SwChip(if (d > 0) "+${d / 100}" else "${d / 100}", false) {
                                    AppSettings.lyricOffsetMs = (AppSettings.lyricOffsetMs + d.toInt()).coerceIn(-5000, 5000)
                                    AppSettings.persist()
                                }
                            }
                            SwChip("归零", false) {
                                AppSettings.lyricOffsetMs = 0
                                AppSettings.persist()
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = c.page,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("歌词来源", fontSize = 11.sp, color = c.sub)
                            Text("EMBEDDED", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = c.ink, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            }
        }
}


