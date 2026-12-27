package com.nelocut.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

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

/**
 * Optional online asset downloader & local cache manager for:
 * - Free TTF/OTF fonts (Google Fonts GitHub raw)
 * - Royalty-free music tracks (MP3/OGG public/open-license tracks)
 * - Vector/PNG stickers (Twemoji PNG via jsDelivr CDN)
 *
 * Uses only Android SDK HttpURLConnection so no extra networking dependencies are needed.
 * All downloaded files are cached locally under cacheDir/online_assets/ for 100% offline reuse.
 */
object OnlineAssetManager {

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000

    private fun rootDir(context: Context): File =
        File(context.cacheDir, "online_assets").apply { mkdirs() }

    private fun fontsDir(context: Context): File =
        File(rootDir(context), "fonts").apply { mkdirs() }

    private fun musicDir(context: Context): File =
        File(rootDir(context), "music").apply { mkdirs() }

    private fun stickersDir(context: Context): File =
        File(rootDir(context), "stickers").apply { mkdirs() }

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
        OnlineStickerItem("fire", "Fire", "Reactions", "fire hot trending flame", "1f525.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f525.png"),
        OnlineStickerItem("sparkles", "Sparkles", "Glow", "sparkles magic star shine", "2728.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/2728.png"),
        OnlineStickerItem("heart", "Red Heart", "Reactions", "love heart like", "2764.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/2764.png"),
        OnlineStickerItem("rocket", "Rocket", "Action", "rocket launch fast boost", "1f680.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f680.png"),
        OnlineStickerItem("camera", "Clapper", "Video", "movie film action cut", "1f3ac.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f3ac.png"),
        OnlineStickerItem("mic", "Studio Mic", "Audio", "music podcast voiceover", "1f399.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f399.png"),
        OnlineStickerItem("crown", "Crown", "Badges", "king queen vip best top", "1f451.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f451.png"),
        OnlineStickerItem("bolt", "Lightning", "Action", "zap energy power fast", "26a1.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/26a1.png"),
        OnlineStickerItem("check", "Checkmark", "Badges", "done verified ok", "2705.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/2705.png"),
        OnlineStickerItem("star", "Glowing Star", "Glow", "star favorite rating", "1f31f.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f31f.png"),
        OnlineStickerItem("headphones", "Headphones", "Audio", "music sound beat listen", "1f3a7.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f3a7.png"),
        OnlineStickerItem("eyes", "Eyes", "Reactions", "look watch see", "1f440.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f440.png"),
        OnlineStickerItem("party", "Party Popper", "Glow", "celebrate confetti fun", "1f389.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f389.png"),
        OnlineStickerItem("sunglasses", "Cool", "Reactions", "cool sunglasses vibe", "1f60e.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f60e.png"),
        OnlineStickerItem("100", "100 Points", "Badges", "hundred perfect score", "1f4af.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f4af.png"),
        OnlineStickerItem("bell", "Bell", "Badges", "subscribe notify alert", "1f514.png", "https://cdn.jsdelivr.net/gh/twitter/twemoji@14.0.2/assets/72x72/1f514.png")
    )

    // ---- Cache lookup helpers ----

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

    // ---- Download with local cache ----

    suspend fun downloadFont(context: Context, font: OnlineFontItem): Result<File> =
        downloadToFile(font.url, File(fontsDir(context), font.fileName), minBytes = 1024L)

    suspend fun downloadMusic(context: Context, track: OnlineMusicItem): Result<File> =
        downloadToFile(track.url, File(musicDir(context), track.fileName), minBytes = 4096L)

    suspend fun downloadSticker(context: Context, sticker: OnlineStickerItem): Result<File> =
        downloadToFile(sticker.url, File(stickersDir(context), sticker.fileName), minBytes = 256L)

    private suspend fun downloadToFile(
        urlString: String,
        targetFile: File,
        minBytes: Long
    ): Result<File> = withContext(Dispatchers.IO) {
        if (targetFile.exists() && targetFile.length() >= minBytes) {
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
                setRequestProperty("User-Agent", "NeloCut/3.0 Android")
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext Result.failure(IllegalStateException("HTTP $code"))
            }
            connection.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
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
            Result.success(targetFile)
        } catch (e: Throwable) {
            runCatching { tmpFile.delete() }
            Result.failure(e)
        } finally {
            runCatching { connection?.disconnect() }
        }
    }
}
