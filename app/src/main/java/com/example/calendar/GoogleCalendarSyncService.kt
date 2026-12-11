package com.example.calendar

import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.util.Log
import com.example.data.LashAppointment
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

sealed interface CalendarAuthStatus {
    data class Authorized(val accessToken: String) : CalendarAuthStatus
    data class NeedsConsent(val intentSender: IntentSender) : CalendarAuthStatus
    data class Error(val message: String) : CalendarAuthStatus
}

data class CalendarEventWindow(
    val startDateTimeIso: String,
    val endDateTimeIso: String,
    val timeZoneId: String
)

fun buildCalendarEventWindow(
    dateKey: String,
    startTime: String,
    durationMinutes: Long,
    timeZone: TimeZone = TimeZone.getDefault()
): CalendarEventWindow {
    val safeDuration = durationMinutes.coerceIn(15L, 480L).toInt()
    val parser = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
        this.timeZone = timeZone
    }
    val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:00", Locale.US).apply {
        this.timeZone = timeZone
    }
    val parsed = try {
        parser.parse("${dateKey.take(10)} ${startTime.take(5)}")
    } catch (_: Exception) {
        null
    }
    val cal = Calendar.getInstance(timeZone).apply {
        if (parsed != null) time = parsed
    }
    val startIso = formatter.format(cal.time)
    cal.add(Calendar.MINUTE, safeDuration)
    val endIso = formatter.format(cal.time)
    return CalendarEventWindow(
        startDateTimeIso = startIso,
        endDateTimeIso = endIso,
        timeZoneId = timeZone.id
    )
}

object GoogleCalendarSyncService {
    private const val TAG = "GoogleCalendarSync"
    private const val CALENDAR_EVENTS_SCOPE = "https://www.googleapis.com/auth/calendar.events"
    private const val BASE_EVENTS_URL = "https://www.googleapis.com/calendar/v3/calendars/primary/events"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    suspend fun authorizeCalendarAccess(context: Context): CalendarAuthStatus {
        return try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(CALENDAR_EVENTS_SCOPE)))
                .build()
            val result = Identity.getAuthorizationClient(context)
                .authorize(request)
                .await()
            when {
                result.hasResolution() -> {
                    val sender = result.pendingIntent?.intentSender
                    if (sender != null) {
                        CalendarAuthStatus.NeedsConsent(sender)
                    } else {
                        CalendarAuthStatus.Error("Não foi possível abrir a autorização do Google Agenda.")
                    }
                }
                !result.accessToken.isNullOrBlank() -> {
                    CalendarAuthStatus.Authorized(result.accessToken!!)
                }
                else -> {
                    CalendarAuthStatus.Error("Token de acesso do Google Agenda indisponível.")
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Calendar authorization failed: ${e.message}", e)
            CalendarAuthStatus.Error(e.localizedMessage ?: "Falha ao autorizar o Google Agenda.")
        }
    }

    fun extractTokenFromIntent(context: Context, data: Intent?): String? {
        if (data == null) return null
        return try {
            Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
                .accessToken
        } catch (e: Exception) {
            Log.w(TAG, "Failed extracting calendar token from consent result: ${e.message}", e)
            null
        }
    }

    suspend fun upsertAppointmentEvent(
        accessToken: String,
        appointment: LashAppointment,
        studioName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val window = buildCalendarEventWindow(
                dateKey = appointment.dateKey,
                startTime = appointment.startTime,
                durationMinutes = appointment.durationMinutes
            )
            val descriptionText = buildString {
                append("Procedimento: ${appointment.serviceName}")
                if (appointment.clientPhone.isNotBlank()) {
                    append("\nWhatsApp: ${appointment.clientPhone}")
                }
                if (appointment.mappingSnapshot.isNotBlank()) {
                    append("\nMapping: ${appointment.mappingSnapshot}")
                }
                if (appointment.depositCents > 0L) {
                    val depositStatus = if (appointment.depositPaid) "Pago" else "Pendente"
                    append("\nSinal: $depositStatus")
                }
                if (appointment.notes.isNotBlank()) {
                    append("\nObs.: ${appointment.notes}")
                }
                append("\n\nEspelhado via $studioName (LashAgenda)")
            }

            val payload = JSONObject().apply {
                put("summary", "${appointment.clientName} • ${appointment.serviceName}")
                put("description", descriptionText)
                put("start", JSONObject().apply {
                    put("dateTime", window.startDateTimeIso)
                    put("timeZone", window.timeZoneId)
                })
                put("end", JSONObject().apply {
                    put("dateTime", window.endDateTimeIso)
                    put("timeZone", window.timeZoneId)
                })
            }.toString()

            val existingId = appointment.googleCalendarEventId.trim()
            if (existingId.isNotBlank()) {
                val patchReq = Request.Builder()
                    .url("$BASE_EVENTS_URL/$existingId")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .patch(payload.toRequestBody(JSON_MEDIA_TYPE))
                    .build()
                httpClient.newCall(patchReq).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (resp.isSuccessful) {
                        val eventId = runCatching { JSONObject(bodyStr).optString("id") }.getOrNull()
                            ?.takeIf { it.isNotBlank() } ?: existingId
                        return@withContext Result.success(eventId)
                    }
                    if (resp.code != 404 && resp.code != 410) {
                        return@withContext Result.failure(
                            IllegalStateException(parseGoogleApiError(resp.code, bodyStr))
                        )
                    }
                }
            }

            val postReq = Request.Builder()
                .url(BASE_EVENTS_URL)
                .addHeader("Authorization", "Bearer $accessToken")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()
            httpClient.newCall(postReq).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(parseGoogleApiError(resp.code, bodyStr))
                    )
                }
                val createdId = JSONObject(bodyStr).optString("id")
                if (createdId.isBlank()) {
                    return@withContext Result.failure(
                        IllegalStateException("Google Agenda não retornou o ID do evento.")
                    )
                }
                Result.success(createdId)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error upserting Google Calendar event", e)
            Result.failure(e)
        }
    }

    suspend fun deleteAppointmentEvent(
        accessToken: String,
        eventId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanId = eventId.trim()
        if (cleanId.isBlank()) return@withContext Result.success(Unit)
        try {
            val deleteReq = Request.Builder()
                .url("$BASE_EVENTS_URL/$cleanId")
                .addHeader("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            httpClient.newCall(deleteReq).execute().use { resp ->
                if (resp.isSuccessful || resp.code == 404 || resp.code == 410) {
                    Result.success(Unit)
                } else {
                    val bodyStr = resp.body?.string().orEmpty()
                    Result.failure(IllegalStateException(parseGoogleApiError(resp.code, bodyStr)))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting Google Calendar event", e)
            Result.failure(e)
        }
    }

    private fun parseGoogleApiError(code: Int, rawBody: String): String {
        val apiMessage = runCatching {
            JSONObject(rawBody).optJSONObject("error")?.optString("message")
        }.getOrNull().orEmpty()
        return when (code) {
            401 -> "Autorização do Google Agenda expirou. Toque para reconectar."
            403 -> if (apiMessage.contains("not been used", ignoreCase = true) ||
                apiMessage.contains("disabled", ignoreCase = true)
            ) {
                "Ative a Google Calendar API no seu projeto Google Cloud."
            } else {
                "Permissão do Google Agenda recusada ($code)."
            }
            else -> apiMessage.ifBlank { "Erro ao sincronizar com Google Agenda ($code)." }
        }
    }
}
