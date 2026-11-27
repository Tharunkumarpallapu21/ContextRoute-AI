package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.HazardCategory
import com.example.data.model.HazardLocalStatus
import com.example.data.model.HazardReport
import com.example.data.remote.BackendApiClient
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max

private val Context.hazardReportsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "contextroute_hazard_reports"
)

internal object HazardReportJsonCodec {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val listType = Types.newParameterizedType(List::class.java, HazardReport::class.java)
    private val adapter = moshi.adapter<List<HazardReport>>(listType)

    fun encode(reports: List<HazardReport>): String = adapter.toJson(reports)

    fun decode(raw: String?): List<HazardReport> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { adapter.fromJson(raw).orEmpty() }.getOrDefault(emptyList())
    }
}

sealed interface PhotoSaveResult {
    data class Success(val localPath: String) : PhotoSaveResult
    data class Error(val message: String) : PhotoSaveResult
}

object PhotoStorageHelper {
    private const val MAX_DIMENSION_PX = 1600

    fun getPhotoDir(context: Context): File {
        return File(context.filesDir, "hazard_photos").apply {
            if (!exists()) mkdirs()
        }
    }

    fun createCameraImageUri(context: Context): Uri {
        val tempFile = File(
            File(context.cacheDir, "camera_photos").apply { if (!exists()) mkdirs() },
            "camera_hazard_${System.currentTimeMillis()}.jpg"
        )
        return androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
    }

    suspend fun copyAndOptimizePickedPhoto(
        context: Context,
        uri: Uri
    ): PhotoSaveResult = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext PhotoSaveResult.Error("Could not read selected image.")

            if (bytes.isEmpty()) {
                return@withContext PhotoSaveResult.Error("Selected image file is empty.")
            }

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)

            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                return@withContext PhotoSaveResult.Error("Unsupported or corrupted image file.")
            }

            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > MAX_DIMENSION_PX) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
            }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return@withContext PhotoSaveResult.Error("Unable to decode the selected photo.")

            val targetFile = File(
                getPhotoDir(context),
                "hazard_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg"
            )
            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }
            bitmap.recycle()
            PhotoSaveResult.Success(targetFile.absolutePath)
        }.getOrElse { err ->
            PhotoSaveResult.Error(err.message ?: "Failed to attach photo.")
        }
    }

    fun deletePhotoFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    fun calculatePhotoStorageBytes(context: Context): Long {
        val dir = File(context.filesDir, "hazard_photos")
        if (!dir.exists()) return 0L
        return dir.listFiles()?.sumOf { if (it.isFile) it.length() else 0L } ?: 0L
    }

    fun clearAllPhotos(context: Context) {
        val dir = File(context.filesDir, "hazard_photos")
        if (!dir.exists()) return
        dir.listFiles()?.forEach { runCatching { it.delete() } }
    }
}

class HazardReportStore(private val context: Context) {

    private val reportsKey = stringPreferencesKey("hazard_reports_json")
    private val backendApiClient = BackendApiClient(context)

    val reportsFlow: Flow<List<HazardReport>> = context.hazardReportsDataStore.data.map { prefs ->
        HazardReportJsonCodec.decode(prefs[reportsKey])
            .sortedByDescending { it.createdAtMillis }
    }

    suspend fun saveReport(
        category: HazardCategory,
        description: String,
        latitude: Double?,
        longitude: Double?,
        locationName: String,
        photoPath: String?
    ): Result<HazardReport> {
        return runCatching {
            val report = HazardReport(
                reportId = "LOC-RPT-${UUID.randomUUID()}",
                hazardType = category,
                description = description.trim(),
                latitude = latitude,
                longitude = longitude,
                locationName = locationName.trim().ifEmpty { "Location not specified" },
                photoPath = photoPath,
                createdAtMillis = System.currentTimeMillis(),
                localStatus = HazardLocalStatus.PENDING_SYNC,
                syncStatusLabel = "Saved locally; submitting to backend"
            )

            context.hazardReportsDataStore.edit { prefs ->
                val current = HazardReportJsonCodec.decode(prefs[reportsKey])
                val updated = listOf(report) + current
                prefs[reportsKey] = HazardReportJsonCodec.encode(updated)
            }
            val submitted = runCatching {
                backendApiClient.submitHazard(
                    category = category,
                    description = description,
                    latitude = latitude,
                    longitude = longitude,
                    idempotencyKey = report.idempotencyKey
                )
            }
            val finalReport = if (submitted.isSuccess) {
                report.copy(
                    backendReportId = submitted.getOrThrow(),
                    localStatus = HazardLocalStatus.SUBMITTED,
                    syncStatusLabel = if (report.photoPath == null) {
                        "Submitted to backend; awaiting review. Not verified."
                    } else {
                        "Submitted without its photo; the photo remains on this device. Awaiting review; not verified."
                    }
                )
            } else {
                report.copy(
                    localStatus = HazardLocalStatus.FAILED,
                    syncStatusLabel = "Saved locally; backend submission failed. Retry available."
                )
            }
            context.hazardReportsDataStore.edit { prefs ->
                val current = HazardReportJsonCodec.decode(prefs[reportsKey])
                val updated = current.map {
                    if (it.reportId == report.reportId) finalReport else it
                }
                prefs[reportsKey] = HazardReportJsonCodec.encode(updated)
            }
            finalReport
        }
    }

    suspend fun retryFailedReport(reportId: String): Result<HazardReport> {
        val report = runCatching {
            reportsFlow.first().firstOrNull { it.reportId == reportId }
                ?: throw IllegalArgumentException("Hazard report not found.")
        }.getOrElse { return Result.failure(it) }
        if (report.localStatus != HazardLocalStatus.FAILED) {
            return Result.failure(IllegalStateException("Only failed hazard reports can be retried."))
        }
        return syncReport(reportId)
    }

    suspend fun syncReport(reportId: String): Result<HazardReport> = runCatching {
        val report = reportsFlow.first().firstOrNull { it.reportId == reportId }
            ?: throw IllegalArgumentException("Hazard report not found.")
        if (report.localStatus !in setOf(HazardLocalStatus.PENDING_SYNC, HazardLocalStatus.FAILED)) {
            throw IllegalStateException("Only pending or failed hazard reports can be synchronized.")
        }
        val pending = report.copy(
            localStatus = HazardLocalStatus.PENDING_SYNC,
            syncStatusLabel = "Submitting to backend..."
        )
        persistReport(pending)
        val backendId = backendApiClient.submitHazard(
            category = report.hazardType,
            description = report.description,
            latitude = report.latitude,
            longitude = report.longitude,
            idempotencyKey = report.idempotencyKey
        )
        pending.copy(
            backendReportId = backendId,
            localStatus = HazardLocalStatus.SUBMITTED,
            syncStatusLabel = if (report.photoPath == null) {
                "Submitted to backend; awaiting review. Not verified."
            } else {
                "Report submitted without its photo; the photo remains on this device. Awaiting review; not verified."
            }
        ).also { persistReport(it) }
    }.recoverCatching { error ->
        val current = reportsFlow.first().firstOrNull { it.reportId == reportId }
        if (current != null) {
            persistReport(current.copy(
                localStatus = HazardLocalStatus.FAILED,
                syncStatusLabel = "Sync failed: ${error.message ?: "backend unavailable"}"
            ))
        }
        throw error
    }

    suspend fun markReportSubmitted(reportId: String, backendReportId: String) {
        val current = reportsFlow.first().firstOrNull { it.reportId == reportId } ?: return
        persistReport(
            current.copy(
                backendReportId = backendReportId,
                localStatus = HazardLocalStatus.SUBMITTED,
                syncStatusLabel = if (current.photoPath == null) {
                    "Submitted to backend; awaiting review. Not verified."
                } else {
                    "Submitted without its photo; the photo remains on this device. Awaiting review; not verified."
                }
            )
        )
    }

    suspend fun markReportFailed(reportId: String, reason: String) {
        val current = reportsFlow.first().firstOrNull { it.reportId == reportId } ?: return
        persistReport(
            current.copy(
                localStatus = HazardLocalStatus.FAILED,
                syncStatusLabel = "Sync failed: $reason"
            )
        )
    }

    private suspend fun persistReport(report: HazardReport) {
        context.hazardReportsDataStore.edit { prefs ->
            val current = HazardReportJsonCodec.decode(prefs[reportsKey])
            prefs[reportsKey] = HazardReportJsonCodec.encode(
                current.map { if (it.reportId == report.reportId) report else it }
            )
        }
    }

    suspend fun markReportSubmitted(reportId: String, backendReportId: String) {
        context.hazardReportsDataStore.edit { prefs ->
            val current = HazardReportJsonCodec.decode(prefs[reportsKey])
            prefs[reportsKey] = HazardReportJsonCodec.encode(
                current.map { report ->
                    if (report.reportId == reportId) {
                        report.copy(
                            backendReportId = backendReportId,
                            localStatus = HazardLocalStatus.SUBMITTED,
                            syncStatusLabel = "Submitted to backend; awaiting review. Not verified."
                        )
                    } else report
                }
            )
        }
    }

    suspend fun markReportFailed(reportId: String, message: String) {
        context.hazardReportsDataStore.edit { prefs ->
            val current = HazardReportJsonCodec.decode(prefs[reportsKey])
            prefs[reportsKey] = HazardReportJsonCodec.encode(
                current.map { report ->
                    if (report.reportId == reportId) {
                        report.copy(
                            localStatus = HazardLocalStatus.FAILED,
                            syncStatusLabel = "Saved locally; sync failed: $message"
                        )
                    } else report
                }
            )
        }
    }

    suspend fun updateReportSyncStatus(reportId: String, newLabel: String) {
        context.hazardReportsDataStore.edit { prefs ->
            val current = HazardReportJsonCodec.decode(prefs[reportsKey])
            val updated = current.map { report ->
                if (report.reportId == reportId) {
                    report.copy(syncStatusLabel = newLabel)
                } else {
                    report
                }
            }
            prefs[reportsKey] = HazardReportJsonCodec.encode(updated)
        }
    }

    suspend fun deleteReport(reportId: String) {
        var removedPhotoPath: String? = null
        context.hazardReportsDataStore.edit { prefs ->
            val current = HazardReportJsonCodec.decode(prefs[reportsKey])
            removedPhotoPath = current.firstOrNull { it.reportId == reportId }?.photoPath
            val updated = current.filterNot { it.reportId == reportId }
            prefs[reportsKey] = HazardReportJsonCodec.encode(updated)
        }
        PhotoStorageHelper.deletePhotoFile(removedPhotoPath)
    }

    suspend fun clearAll() {
        context.hazardReportsDataStore.edit { prefs ->
            prefs.remove(reportsKey)
        }
        PhotoStorageHelper.clearAllPhotos(context)
    }
}
