package com.nelocut.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

@Immutable
data class OnlineFontItem(
    val id: String,
    val name: String,
    val category: String,
    val fileName: String,
    val url: String
)

@Immutable
data class OnlineMusicItem(
    val id: String,
    val title: String,
    val artist: String,
    val genre: String,
    val durationSec: Int,
    val fileName: String,
    val url: String
)

@Immutable
data class OnlineStickerItem(
    val id: String,
    val name: String,
    val category: String,
    val tags: String,
    val fileName: String,
    val url: String
)

@Immutable
data class GiphyGifItem(
    val id: String,
    val title: String,
    val previewUrl: String,
    val fullUrl: String,
    val width: Int = 200,
    val height: Int = 200,
    val fileName: String = "giphy_$id.gif"
)

/**
 * Optional online asset downloader & local cache manager for:
 * - Free TTF/OTF fonts (Google Fonts GitHub raw)
 * - Royalty-free music tracks (MP3/OGG public/open-license tracks)
 * - Transparent PNG stickers (arrows, highlights, reactions, memes, badges)
 * - Trending & searchable GIPHY GIFs (public beta endpoint)
 *
 * Uses only Android SDK HttpURLConnection so no extra networking dependencies are needed.
 * All downloaded files are cached locally under cacheDir/online_assets/ for 100% offline reuse.
 */
object OnlineAssetManager {

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val GIPHY_PUBLIC_KEY = "dc6zaTOxFJmzC"

    private fun rootDir(context: Context): File =
        File(context.cacheDir, "online_assets").apply { mkdirs() }

    private fun fontsDir(context: Context): File =
        File(rootDir(context), "fonts").apply { mkdirs() }

    private fun musicDir(context: Context): File =
        File(rootDir(context), "music").apply { mkdirs() }

    private fun stickersDir(context: Context): File =
        File(rootDir(context), "stickers").apply { mkdirs() }

    private fun gifsDir(context: Context): File =
        File(rootDir(context), "gifs").apply { mkdirs() }

    private fun gifPreviewsDir(context: Context): File =
        File(rootDir(context), "gif_previews").apply { mkdirs() }

    fun isNetworkAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    // ---- Curated Catalogs ----

    val curatedFonts: List<OnlineFontItem> = listOf(
        OnlineFontItem(
            id = "roboto_slab",
            name = "Roboto Slab",
            category = "Serif",
            fileName = "RobotoSlab-Bold.ttf",
            url = "https://raw.githubusercontent.com/google/fonts/main/apache/robotoslab/RobotoSlab%5Bwght%5D.ttf"
        ),
        OnlineFontItem(
            id = "montserrat",
            name = "Montserrat",
            category = "Modern",
            fileName = "Montserrat.ttf",
            url = "https://raw.githubusercontent.com/google/fonts/main/ofl/montserrat/Montserrat%5Bwght%5D.ttf"
        ),
        OnlineFontItem(
            id = "playfair_display",
            name = "Playfair Display",
            category = "Editorial",
            fileName = "PlayfairDisplay.ttf",
            url = "https://raw.githubusercontent.com/google/fonts/main/ofl/playfairdisplay/PlayfairDisplay%5Bwght%5D.ttf"
        ),
        OnlineFontItem(
            id = "bebas_neue",
            name = "Bebas Neue",
            category = "Headline",
            fileName = "BebasNeue-Regular.ttf",
            url = "https://raw.githubusercontent.com/google/fonts/main/ofl/bebasneue/BebasNeue-Regular.ttf"
        ),
        OnlineFontItem(
            id = "oswald",
            name = "Oswald",
            category = "Condensed",
            fileName = "Oswald.ttf",
            url = "https://raw.githubusercontent.com/google/fonts/main/ofl/oswald/Oswald%5Bwght%5D.ttf"
        ),
        OnlineFontItem(
            id = "pacifico",
            name = "Pacifico",
            category = "Script",
            fileName = "Pacifico-Regular.ttf",
            url = "https://raw.githubusercontent.com/google/fonts/main/ofl/pacifico/Pacifico-Regular.ttf"
        ),
        OnlineFontItem(
            id = "bangers",
            name = "Bangers",
            category = "Comic",
            fileName = "Bangers-Regular.ttf",
            url = "https://raw.githubusercontent.com/google/fonts/main/ofl/bangers/Bangers-Regular.ttf"
        ),
        OnlineFontItem(
            id = "jetbrains_mono",
            name = "JetBrains Mono",
            category = "Mono",
            fileName = "JetBrainsMono.ttf",
            url = "https://raw.githubusercontent.com/google/fonts/main/ofl/jetbrainsmono/JetBrainsMono%5Bwght%5D.ttf"
        ),
        OnlineFontItem(
            id = "poppins",
            name = "Poppins Bold",
            category = "Clean",
            fileName = "Poppins-Bold.ttf",
            url = "https://raw.githubusercontent.com/google/fonts/main/ofl/poppins/Poppins-Bold.ttf"
        ),
        OnlineFontItem(
            id = "dancing_script",
            name = "Dancing Script",
            category = "Handwriting",
            fileName = "DancingScript.ttf",
            url = "https://raw.githubusercontent.com/google/fonts/main/ofl/dancingscript/DancingScript%5Bwght%5D.ttf"
        )
    )

    val curatedMusic: List<OnlineMusicItem> = listOf(
        OnlineMusicItem(
            id = "lofi_dream",
            title = "Midnight Lo-Fi",
            artist = "SoundHelix (CC)",
            genre = "Lo-Fi",
            durationSec = 372,
            fileName = "midnight_lofi.mp3",
            url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3"
        ),
        OnlineMusicItem(
            id = "upbeat_vlog",
            title = "Sunny Vlog Groove",
            artist = "SoundHelix (CC)",
            genre = "Upbeat",
            durationSec = 425,
            fileName = "sunny_vlog_groove.mp3",
            url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3"
        ),
        OnlineMusicItem(
            id = "chill_drive",
            title = "Night Drive Synth",
            artist = "SoundHelix (CC)",
            genre = "Electronic",
            durationSec = 343,
            fileName = "night_drive_synth.mp3",
            url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3"
        ),
        OnlineMusicItem(
            id = "ambient_horizon",
            title = "Ambient Horizon",
            artist = "SoundHelix (CC)",
            genre = "Ambient",
            durationSec = 302,
            fileName = "ambient_horizon.mp3",
            url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3"
        ),
        OnlineMusicItem(
            id = "energetic_reel",
            title = "Pulse Energy",
            artist = "SoundHelix (CC)",
            genre = "Reels",
            durationSec = 353,
            fileName = "pulse_energy.mp3",
            url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3"
        ),
        OnlineMusicItem(
            id = "cinematic_focus",
            title = "Cinematic Focus",
            artist = "SoundHelix (CC)",
            genre = "Cinematic",
            durationSec = 329,
            fileName = "cinematic_focus.mp3",
            url = "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-10.mp3"
        )
    )

    val curatedStickers: List<OnlineStickerItem> = listOf(
        // Arrows & Highlights
        OnlineStickerItem("arrow_right", "Red Arrow", "Arrows", "arrow right point red", "27a1.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/27a1.png"),
        OnlineStickerItem("arrow_up_right", "Arrow Up", "Arrows", "arrow up right trend stonks", "2197.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/2197.png"),
        OnlineStickerItem("arrow_down", "Point Down", "Arrows", "arrow down look here", "2b07.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/2b07.png"),
        OnlineStickerItem("point_left", "Point Left", "Arrows", "hand point left look", "1f448.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f448.png"),
        OnlineStickerItem("red_circle", "Red Circle", "Arrows", "circle highlight focus red", "2b55.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/2b55.png"),
        OnlineStickerItem("cross_mark", "Wrong X", "Arrows", "no wrong red x cross", "274c.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/274c.png"),
        OnlineStickerItem("bullseye", "Target", "Arrows", "target bullseye focus dart", "1f3af.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f3af.png"),
        OnlineStickerItem("pin", "Pin Here", "Arrows", "pushpin highlight marker", "1f4cc.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f4cc.png"),

        // Subscribe / Like / Buttons
        OnlineStickerItem("thumbs_up", "Like", "Buttons", "like thumbs up subscribe", "1f44d.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f44d.png"),
        OnlineStickerItem("bell", "Subscribe", "Buttons", "subscribe notify bell alert", "1f514.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f514.png"),
        OnlineStickerItem("heart", "Love", "Buttons", "love heart like red", "2764.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/2764.png"),
        OnlineStickerItem("play_btn", "Play", "Buttons", "play button video watch", "25b6.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/25b6.png"),
        OnlineStickerItem("check", "Verified", "Buttons", "done verified check ok", "2705.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/2705.png"),
        OnlineStickerItem("new_badge", "NEW", "Buttons", "new badge fresh alert", "1f195.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f195.png"),
        OnlineStickerItem("top_badge", "TOP", "Buttons", "top viral trending", "1f51d.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f51d.png"),
        OnlineStickerItem("sos_badge", "ALERT", "Buttons", "warning alert sos", "26a0.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/26a0.png"),

        // Meme Cats & Animals
        OnlineStickerItem("cat_laugh", "Cat LOL", "Memes", "meme cat laugh funny lol", "1f639.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f639.png"),
        OnlineStickerItem("cat_love", "Cat Heart", "Memes", "meme cat love eyes cute", "1f63b.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f63b.png"),
        OnlineStickerItem("cat_shock", "Cat Shock", "Memes", "meme cat scream shocked omg", "1f640.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f640.png"),
        OnlineStickerItem("cat_smirk", "Cat Smirk", "Memes", "meme cat smirk sus", "1f63c.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f63c.png"),
        OnlineStickerItem("doge", "Doge Meme", "Memes", "meme dog shiba doge", "1f436.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f436.png"),
        OnlineStickerItem("clown", "Clown", "Memes", "meme clown funny fail", "1f921.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f921.png"),
        OnlineStickerItem("skull", "Skull LOL", "Memes", "meme dead skull funny", "1f480.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f480.png"),
        OnlineStickerItem("moai", "Sigma", "Memes", "meme moai stone chad sigma", "1f5ff.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f5ff.png"),

        // Expressive Reactions
        OnlineStickerItem("fire", "Fire", "Reactions", "fire hot trending flame", "1f525.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f525.png"),
        OnlineStickerItem("mind_blown", "Mind Blown", "Reactions", "explode head wow omg", "1f92f.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f92f.png"),
        OnlineStickerItem("rofl", "ROFL", "Reactions", "laugh funny crying lol", "1f923.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f923.png"),
        OnlineStickerItem("eyes", "Eyes", "Reactions", "look watch see sus", "1f440.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f440.png"),
        OnlineStickerItem("sunglasses", "Cool", "Reactions", "cool sunglasses vibe", "1f60e.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f60e.png"),
        OnlineStickerItem("crying", "Loud Cry", "Reactions", "cry sad meme dramatic", "1f62d.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f62d.png"),
        OnlineStickerItem("clap", "Clap", "Reactions", "applause bravo clap", "1f44f.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f44f.png"),
        OnlineStickerItem("100", "100 Points", "Reactions", "hundred perfect score", "1f4af.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f4af.png"),

        // Glow, Action & Studio
        OnlineStickerItem("sparkles", "Sparkles", "Glow", "sparkles magic star shine", "2728.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/2728.png"),
        OnlineStickerItem("star", "Star", "Glow", "star favorite rating", "1f31f.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f31f.png"),
        OnlineStickerItem("party", "Confetti", "Glow", "celebrate party fun", "1f389.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f389.png"),
        OnlineStickerItem("rocket", "Rocket", "Action", "rocket launch fast boost", "1f680.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f680.png"),
        OnlineStickerItem("bolt", "Lightning", "Action", "zap energy power fast", "26a1.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/26a1.png"),
        OnlineStickerItem("crown", "Crown", "Badges", "king queen vip best top", "1f451.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f451.png"),
        OnlineStickerItem("camera", "Clapper", "Video", "movie film action cut", "1f3ac.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f3ac.png"),
        OnlineStickerItem("mic", "Studio Mic", "Audio", "music podcast voiceover", "1f399.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f399.png"),
        OnlineStickerItem("headphones", "Headphones", "Audio", "music sound beat listen", "1f3a7.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f3a7.png")
    )

    // ---- Cache lookup & management helpers ----

    fun getCachedFontFile(context: Context, font: OnlineFontItem): File? {
        val f = File(fontsDir(context), font.fileName)
        return if (f.exists() && f.length() > 1024L) f else null
    }

    fun getCachedMusicFile(context: Context, track: OnlineMusicItem): File? {
        val f = File(musicDir(context), track.fileName)
        return if (f.exists() && f.length() > 4096L) f else null
    }

    fun getCachedStickerFile(context: Context, sticker: OnlineStickerItem): File? {
        val f = File(stickersDir(context), sticker.fileName)
        return if (f.exists() && f.length() > 256L) f else null
    }

    fun getCachedGifFile(context: Context, gif: GiphyGifItem): File? {
        val f = File(gifsDir(context), gif.fileName)
        return if (f.exists() && f.length() > 512L) f else null
    }

    fun getOnlineCacheSizeBytes(context: Context): Long {
        return runCatching {
            folderSize(rootDir(context))
        }.getOrDefault(0L)
    }

    fun clearOnlineCache(context: Context): Boolean {
        return runCatching {
            rootDir(context).deleteRecursively()
            rootDir(context).mkdirs()
            true
        }.getOrDefault(false)
    }

    private fun folderSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { folderSize(it) } ?: 0L
    }

    // ---- GIPHY Public API ----

    suspend fun fetchTrendingGifs(limit: Int = 24): Result<List<GiphyGifItem>> =
        fetchGiphyEndpoint("https://api.giphy.com/v1/gifs/trending?api_key=$GIPHY_PUBLIC_KEY&limit=$limit&rating=g")

    suspend fun searchGifs(query: String, limit: Int = 24): Result<List<GiphyGifItem>> {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return fetchGiphyEndpoint("https://api.giphy.com/v1/gifs/search?api_key=$GIPHY_PUBLIC_KEY&q=$encoded&limit=$limit&rating=g")
    }

    private suspend fun fetchGiphyEndpoint(urlString: String): Result<List<GiphyGifItem>> =
        withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL(urlString)
                connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    instanceFollowRedirects = true
                    requestMethod = "GET"
                    setRequestProperty("User-Agent", "NeloCut/4.0 Android")
                }
                val code = connection.responseCode
                if (code !in 200..299) {
                    return@withContext Result.failure(IllegalStateException("GIPHY HTTP $code"))
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val data = json.optJSONArray("data") ?: return@withContext Result.success(emptyList())
                val items = buildList {
                    for (i in 0 until data.length()) {
                        val obj = data.optJSONObject(i) ?: continue
                        val id = obj.optString("id").ifBlank { continue }
                        val title = obj.optString("title", "GIF").ifBlank { "GIF" }
                        val images = obj.optJSONObject("images") ?: continue
                        val previewObj = images.optJSONObject("fixed_width_small_still")
                            ?: images.optJSONObject("fixed_width_still")
                            ?: images.optJSONObject("downsized_still")
                            ?: images.optJSONObject("fixed_width_small")
                            ?: continue
                        val fullObj = images.optJSONObject("fixed_width")
                            ?: images.optJSONObject("downsized")
                            ?: images.optJSONObject("original")
                            ?: previewObj
                        val previewUrl = previewObj.optString("url").ifBlank { continue }
                        val fullUrl = fullObj.optString("url").ifBlank { previewUrl }
                        val w = previewObj.optString("width", "200").toIntOrNull() ?: 200
                        val h = previewObj.optString("height", "200").toIntOrNull() ?: 200
                        add(
                            GiphyGifItem(
                                id = id,
                                title = title.take(28),
                                previewUrl = previewUrl,
                                fullUrl = fullUrl,
                                width = w,
                                height = h
                            )
                        )
                    }
                }
                Result.success(items)
            } catch (e: Throwable) {
                Result.failure(e)
            } finally {
                runCatching { connection?.disconnect() }
            }
        }

    // ---- Download with local cache ----

    suspend fun downloadFont(context: Context, font: OnlineFontItem): Result<File> =
        downloadToFile(font.url, File(fontsDir(context), font.fileName), minBytes = 1024L)

    suspend fun downloadMusic(
        context: Context,
        track: OnlineMusicItem,
        onProgress: (Float) -> Unit = {}
    ): Result<File> =
        downloadToFile(
            urlString = track.url,
            targetFile = File(musicDir(context), track.fileName),
            minBytes = 4096L,
            onProgress = onProgress
        )

    suspend fun downloadSticker(context: Context, sticker: OnlineStickerItem): Result<File> =
        downloadToFile(sticker.url, File(stickersDir(context), sticker.fileName), minBytes = 256L)

    suspend fun downloadGif(context: Context, gif: GiphyGifItem): Result<File> =
        downloadToFile(gif.fullUrl, File(gifsDir(context), gif.fileName), minBytes = 512L)

    suspend fun downloadGifPreview(context: Context, gif: GiphyGifItem): Result<File> =
        downloadToFile(gif.previewUrl, File(gifPreviewsDir(context), "prev_${gif.id}.bin"), minBytes = 256L)

    private suspend fun downloadToFile(
        urlString: String,
        targetFile: File,
        minBytes: Long,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        if (targetFile.exists() && targetFile.length() >= minBytes) {
            onProgress(1f)
            return@withContext Result.success(targetFile)
        }
        val tmpFile = File(targetFile.parentFile, "${targetFile.name}.tmp")
        var connection: HttpURLConnection? = null
        try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", "NeloCut/5.0 Android")
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("HTTP $code"))
            }
            val totalLength = connection.contentLengthLong.takeIf { it > 0L } ?: -1L
            var downloaded = 0L
            onProgress(0.02f)
            connection.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalLength > 0L) {
                            onProgress((downloaded.toFloat() / totalLength.toFloat()).coerceIn(0.02f, 0.99f))
                        }
                    }
                    output.flush()
                }
            }
            if (tmpFile.length() < minBytes) {
                tmpFile.delete()
                return@withContext Result.failure(IllegalStateException("Downloaded file is empty or incomplete"))
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            onProgress(1f)
            Result.success(targetFile)
        } catch (e: Throwable) {
            runCatching { tmpFile.delete() }
            Result.failure(e)
        } finally {
            runCatching { connection?.disconnect() }
        }
    }
}
