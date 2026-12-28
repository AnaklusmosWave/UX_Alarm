package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.CustomRingtoneEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class SystemRingtoneItem(
    val uri: String,
    val title: String
)

object RingtoneHelper {

    fun getSystemAlarmRingtones(context: Context): List<SystemRingtoneItem> {
        val results = mutableListOf<SystemRingtoneItem>()
        val defaultUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        if (defaultUri != null) {
            val defaultTitle = runCatching {
                RingtoneManager.getRingtone(context, defaultUri)?.getTitle(context)
            }.getOrNull().orEmpty().ifBlank { "預設鬧鐘鈴聲" }
            results.add(SystemRingtoneItem(uri = defaultUri.toString(), title = "$defaultTitle（預設）"))
        }

        runCatching {
            val manager = RingtoneManager(context).apply {
                setType(RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_RINGTONE)
            }
            val cursor = manager.cursor
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    val title = cursor.getString(RingtoneManager.TITLE_COLUMN_INDEX) ?: continue
                    val uri = manager.getRingtoneUri(cursor.position)?.toString() ?: continue
                    if (results.none { it.uri == uri }) {
                        results.add(SystemRingtoneItem(uri = uri, title = title))
                    }
                    if (results.size >= 25) break
                }
            }
        }

        if (results.isEmpty()) {
            results.add(SystemRingtoneItem(uri = "", title = "預設鬧鐘鈴聲"))
        }
        return results
    }

    fun resolveAlarmUri(context: Context, uriString: String): Uri? {
        if (uriString.isNotBlank()) {
            val parsed = runCatching {
                if (uriString.startsWith("/")) Uri.fromFile(File(uriString)) else Uri.parse(uriString)
            }.getOrNull()
            if (parsed != null) {
                if (parsed.scheme == "file") {
                    val f = File(parsed.path.orEmpty())
                    if (f.exists() && f.length() > 0) return parsed
                } else {
                    return parsed
                }
            }
        }
        return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }

    suspend fun importAudioFile(
        context: Context,
        sourceUri: Uri
    ): Result<CustomRingtoneEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = queryDisplayName(context, sourceUri)
                ?.substringBeforeLast('.')
                ?.trim()
                .orEmpty()
                .ifBlank { "自訂鈴聲" }

            val ext = queryDisplayName(context, sourceUri)
                ?.substringAfterLast('.', "")
                ?.lowercase()
                ?.takeIf { it.length in 2..5 && it.all(Char::isLetterOrDigit) }
                ?: "audio"

            val ringtoneDir = File(context.filesDir, "ringtones").apply { mkdirs() }
            val destFile = File(ringtoneDir, "tone_${UUID.randomUUID()}.$ext")

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: error("無法開啟選取的音訊檔案")

            if (!destFile.exists() || destFile.length() == 0L) {
                destFile.delete()
                error("音訊檔案內容為空")
            }

            // Quick verification that MediaPlayer / MetadataRetriever can parse duration
            val durationMs = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(destFile.absolutePath)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0L
                } finally {
                    retriever.release()
                }
            }.getOrDefault(0L)

            CustomRingtoneEntity(
                displayName = displayName,
                localFilePath = destFile.absolutePath,
                durationMs = durationMs
            )
        }
    }

    fun deleteCustomAudioFile(path: String) {
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    fun formatDurationMs(ms: Long): String {
        if (ms <= 0L) return ""
        val totalSec = ms / 1000L
        val m = totalSec / 60L
        val s = totalSec % 60L
        return if (m > 0) "${m}:${s.toString().padStart(2, '0')}" else "${s} 秒"
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }
}

class RingtonePreviewPlayer(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    var activeUri: String? = null
        private set

    fun play(
        uriString: String,
        volume: Float = 0.85f,
        looping: Boolean = true,
        onError: () -> Unit = {}
    ) {
        stop()
        val uri = RingtoneHelper.resolveAlarmUri(context, uriString) ?: run {
            onError()
            return
        }
        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = looping
                setVolume(volume.coerceIn(0.05f, 1.0f), volume.coerceIn(0.05f, 1.0f))
                prepare()
                start()
            }
            mediaPlayer = player
            activeUri = uriString
        }.onFailure {
            stop()
            onError()
        }
    }

    fun setVolume(volume: Float) {
        val v = volume.coerceIn(0.05f, 1.0f)
        runCatching { mediaPlayer?.setVolume(v, v) }
    }

    fun stop() {
        activeUri = null
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
    }
}
