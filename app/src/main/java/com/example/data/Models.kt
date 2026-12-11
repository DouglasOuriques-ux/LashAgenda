package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class ServiceCategory(val label: String) {
    APLICACAO("Aplicação"),
    MANUTENCAO("Manutenção"),
    LIFTING("Lash Lifting"),
    REMOCAO("Remoção"),
    COMBO("Combo");

    companion object {
        fun fromRaw(raw: String): ServiceCategory =
            entries.firstOrNull { it.name == raw } ?: APLICACAO
    }
}

enum class AppointmentStatus(val label: String) {
    PENDENTE("Pendente"),
    CONFIRMADO("Confirmado"),
    CONCLUIDO("Concluído"),
    FALTOU("Faltou"),
    CANCELADO("Cancelado");

    companion object {
        fun fromRaw(raw: String): AppointmentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDENTE
    }
}

enum class AppointmentSource(val label: String) {
    MANUAL("Manual"),
    LINK_ONLINE("Link Online");

    companion object {
        fun fromRaw(raw: String): AppointmentSource =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

enum class TransactionType(val label: String) {
    RECEITA("Receita"),
    DESPESA("Despesa");

    companion object {
        fun fromRaw(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: RECEITA
    }
}

@Keep
@IgnoreExtraProperties
data class StudioProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studioName: String = "Meu Estúdio Lash",
    val designerName: String = "Lash Designer",
    val bookingSlug: String = "meu-estudio-lash",
    val bio: String = "Especialista em extensão de cílios, visagismo do olhar e retenção duradoura.",
    val city: String = "",
    val whatsappNumber: String = "",
    val instagramHandle: String = "",
    val logoBase64: String = "",
    val monthlyGoalCents: Long = 600000L,
    val depositPercent: Long = 30L,
    val cancellationHours: Long = 24L,
    val autoConfirmOnline: Boolean = false,
    val googleCalendarSyncEnabled: Boolean = false,
    val workHoursSummary: String = "Seg–Sáb • 09h às 19h",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "studioName" to studioName.trim().take(80).ifBlank { "Meu Estúdio Lash" },
        "designerName" to designerName.trim().take(80).ifBlank { "Lash Designer" },
        "bookingSlug" to sanitizeSlug(bookingSlug),
        "bio" to bio.trim().take(300),
        "city" to city.trim().take(80),
        "whatsappNumber" to whatsappNumber.trim().take(25),
        "instagramHandle" to instagramHandle.trim().take(50),
        "logoBase64" to logoBase64.take(150000),
        "monthlyGoalCents" to monthlyGoalCents.coerceIn(0L, 100000000L),
        "depositPercent" to depositPercent.coerceIn(0L, 100L),
        "cancellationHours" to cancellationHours.coerceIn(0L, 168L),
        "autoConfirmOnline" to autoConfirmOnline,
        "googleCalendarSyncEnabled" to googleCalendarSyncEnabled,
        "workHoursSummary" to workHoursSummary.trim().take(100),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class LashService(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = ServiceCategory.APLICACAO.name,
    val description: String = "",
    val durationMinutes: Long = 120L,
    val priceCents: Long = 15000L,
    val maintenanceDays: Long = 21L,
    val depositRequired: Boolean = true,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ServiceCategory
        get() = ServiceCategory.fromRaw(category)

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to name.trim().take(80),
        "category" to ServiceCategory.fromRaw(category).name,
        "description" to description.trim().take(300),
        "durationMinutes" to durationMinutes.coerceIn(15L, 480L),
        "priceCents" to priceCents.coerceIn(0L, 10000000L),
        "maintenanceDays" to maintenanceDays.coerceIn(0L, 60L),
        "depositRequired" to depositRequired,
        "active" to active,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class LashClient(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val birthDate: String = "",
    val eyeShape: String = "",
    val mappingStyle: String = "",
    val curvature: String = "",
    val thickness: String = "",
    val sizesPattern: String = "",
    val adhesiveUsed: String = "",
    val allergyNotes: String = "",
    val anamnesisSigned: Boolean = false,
    val loyaltyStamps: Long = 0L,
    val lastVisitEpochMs: Long = 0L,
    val nextMaintenanceEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "fullName" to fullName.trim().take(100),
        "phone" to phone.trim().take(25),
        "birthDate" to birthDate.trim().take(16),
        "eyeShape" to eyeShape.trim().take(50),
        "mappingStyle" to mappingStyle.trim().take(50),
        "curvature" to curvature.trim().take(20),
        "thickness" to thickness.trim().take(20),
        "sizesPattern" to sizesPattern.trim().take(50),
        "adhesiveUsed" to adhesiveUsed.trim().take(60),
        "allergyNotes" to allergyNotes.trim().take(300),
        "anamnesisSigned" to anamnesisSigned,
        "loyaltyStamps" to loyaltyStamps.coerceIn(0L, 20L),
        "lastVisitEpochMs" to lastVisitEpochMs.coerceAtLeast(0L),
        "nextMaintenanceEpochMs" to nextMaintenanceEpochMs.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun mappingSummary(): String {
        val parts = listOfNotNull(
            mappingStyle.takeIf { it.isNotBlank() },
            curvature.takeIf { it.isNotBlank() }?.let { "Curv. $it" },
            thickness.takeIf { it.isNotBlank() },
            sizesPattern.takeIf { it.isNotBlank() }
        )
        return parts.joinToString(" • ")
    }
}

enum class MappingPreset(
    val label: String,
    val sizes: List<Int>,
    val spikesHint: String,
    val effectTip: String
) {
    GATINHO("Gatinho", listOf(8, 9, 10, 11, 12, 11), "", "Alonga o canto externo"),
    BONECA("Boneca", listOf(9, 10, 12, 12, 10, 9), "", "Abre o centro do olhar"),
    ESQUILO("Esquilo", listOf(8, 9, 10, 12, 11, 9), "", "Pico no arco da sobrancelha"),
    KIM_K("Kim K", listOf(8, 9, 10, 11, 10, 9), "Spikes +2mm nos setores 2, 4 e 5", "Textura wispy com picos"),
    FOX_EYES("Fox Eyes", listOf(7, 8, 9, 10, 12, 13), "Curvatura L/M no canto externo", "Efeito delineado alongado"),
    NATURAL("Natural", listOf(7, 8, 9, 10, 10, 9), "", "Acompanha o desenho natural");

    companion object {
        fun fromLabel(label: String): MappingPreset? =
            entries.firstOrNull { it.label.equals(label.trim(), ignoreCase = true) }
    }
}

fun parseSectorSizes(raw: String): List<Int> {
    val parsed = raw.split(Regex("[^0-9]+"))
        .mapNotNull { it.toIntOrNull() }
        .filter { it in 5..18 }
        .map { it.coerceIn(6, 16) }
    if (parsed.size >= 6) return parsed.take(6)
    if (parsed.isEmpty()) return listOf(8, 9, 10, 11, 12, 11)
    val padded = parsed.toMutableList()
    while (padded.size < 6) {
        padded.add(padded.last())
    }
    return padded
}

fun formatSectorSizes(sizes: List<Int>): String =
    sizes.take(6).map { it.coerceIn(6, 16) }.joinToString("-")

@Keep
@IgnoreExtraProperties
data class LashMappingRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val dateKey: String = todayDateKey(),
    val technique: String = "Volume Brasileiro",
    val mappingStyle: String = "Gatinho",
    val curvature: String = "CC",
    val thickness: String = "0.07",
    val sectorSizes: String = "8-9-10-11-12-11",
    val spikesPattern: String = "",
    val adhesiveUsed: String = "",
    val retentionRating: Long = 5L,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedSectors(): List<Int> = parseSectorSizes(sectorSizes)

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "clientId" to clientId.trim().take(128),
        "clientName" to clientName.trim().take(100),
        "dateKey" to dateKey.take(10),
        "technique" to technique.trim().take(80).ifBlank { "Volume Brasileiro" },
        "mappingStyle" to mappingStyle.trim().take(50).ifBlank { "Gatinho" },
        "curvature" to curvature.trim().take(20).ifBlank { "CC" },
        "thickness" to thickness.trim().take(20).ifBlank { "0.07" },
        "sectorSizes" to formatSectorSizes(parseSectorSizes(sectorSizes)),
        "spikesPattern" to spikesPattern.trim().take(100),
        "adhesiveUsed" to adhesiveUsed.trim().take(60),
        "retentionRating" to retentionRating.coerceIn(1L, 5L),
        "notes" to notes.trim().take(300),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class LashAppointment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientId: String = "",
    val clientName: String = "",
    val clientPhone: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val dateKey: String = todayDateKey(),
    val startTime: String = "09:00",
    val durationMinutes: Long = 120L,
    val priceCents: Long = 0L,
    val depositCents: Long = 0L,
    val depositPaid: Boolean = false,
    val status: String = AppointmentStatus.PENDENTE.name,
    val source: String = AppointmentSource.MANUAL.name,
    val mappingSnapshot: String = "",
    val notes: String = "",
    val reminderSent: Boolean = false,
    val googleCalendarEventId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: AppointmentStatus
        get() = AppointmentStatus.fromRaw(status)

    val sourceEnum: AppointmentSource
        get() = AppointmentSource.fromRaw(source)

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "clientId" to clientId.take(128),
        "clientName" to clientName.trim().take(100),
        "clientPhone" to clientPhone.trim().take(25),
        "serviceId" to serviceId.take(128),
        "serviceName" to serviceName.trim().take(80),
        "dateKey" to dateKey.take(10),
        "startTime" to startTime.take(5),
        "durationMinutes" to durationMinutes.coerceIn(15L, 480L),
        "priceCents" to priceCents.coerceIn(0L, 10000000L),
        "depositCents" to depositCents.coerceIn(0L, 10000000L),
        "depositPaid" to depositPaid,
        "status" to AppointmentStatus.fromRaw(status).name,
        "source" to AppointmentSource.fromRaw(source).name,
        "mappingSnapshot" to mappingSnapshot.trim().take(120),
        "notes" to notes.trim().take(300),
        "reminderSent" to reminderSent,
        "googleCalendarEventId" to googleCalendarEventId.trim().take(160),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val type: String = TransactionType.RECEITA.name,
    val category: String = "Atendimento",
    val paymentMethod: String = "PIX",
    val amountCents: Long = 0L,
    val dateKey: String = todayDateKey(),
    val appointmentId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: TransactionType
        get() = TransactionType.fromRaw(type)

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "title" to title.trim().take(100),
        "type" to TransactionType.fromRaw(type).name,
        "category" to category.trim().take(50).ifBlank { "Geral" },
        "paymentMethod" to paymentMethod.trim().take(40).ifBlank { "PIX" },
        "amountCents" to amountCents.coerceIn(1L, 100000000L),
        "dateKey" to dateKey.take(10),
        "appointmentId" to appointmentId.take(128),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class SupplyItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val brand: String = "",
    val category: String = "Fios",
    val quantity: Long = 1L,
    val minQuantity: Long = 1L,
    val unitLabel: String = "unid",
    val openedDateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val lowStock: Boolean
        get() = quantity <= minQuantity

    fun daysSinceOpened(): Long? {
        if (openedDateKey.length != 10) return null
        return try {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = fmt.parse(openedDateKey) ?: return null
            val diff = System.currentTimeMillis() - date.time
            TimeUnit.MILLISECONDS.toDays(diff).coerceAtLeast(0L)
        } catch (_: Exception) {
            null
        }
    }

    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to name.trim().take(80),
        "brand" to brand.trim().take(60),
        "category" to category.trim().take(40).ifBlank { "Fios" },
        "quantity" to quantity.coerceIn(0L, 10000L),
        "minQuantity" to minQuantity.coerceIn(0L, 1000L),
        "unitLabel" to unitLabel.trim().take(30).ifBlank { "unid" },
        "openedDateKey" to openedDateKey.trim().take(10),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

fun sanitizeSlug(raw: String): String {
    val cleaned = raw.lowercase(Locale.ROOT)
        .replace(Regex("[^a-z0-9\\-]"), "-")
        .replace(Regex("-+"), "-")
        .trim('-')
        .take(60)
    return if (cleaned.length >= 2) cleaned else "meu-estudio-lash"
}

fun formatBrl(cents: Long): String {
    val format = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-BR"))
    return format.format(cents / 100.0)
}

fun todayDateKey(): String {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(Date())
}

fun currentMonthPrefix(): String = todayDateKey().take(7)

fun dateKeyWithOffset(daysOffset: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, daysOffset)
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return fmt.format(cal.time)
}

fun formatDateHeaderPt(dateKey: String): Pair<String, String> {
    return try {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = fmt.parse(dateKey) ?: return "" to dateKey
        val pt = Locale.forLanguageTag("pt-BR")
        val dayName = SimpleDateFormat("EEE", pt).format(date).replace(".", "")
            .replaceFirstChar { it.uppercase(pt) }
        val dayNum = SimpleDateFormat("dd", pt).format(date)
        dayName to dayNum
    } catch (_: Exception) {
        "" to dateKey
    }
}

fun formatDateLongPt(dateKey: String): String {
    return try {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = fmt.parse(dateKey) ?: return dateKey
        val pt = Locale.forLanguageTag("pt-BR")
        SimpleDateFormat("dd 'de' MMMM", pt).format(date)
    } catch (_: Exception) {
        dateKey
    }
}

fun formatEpochDateBr(epochMs: Long): String {
    if (epochMs <= 0L) return "Não agendado"
    return SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("pt-BR")).format(Date(epochMs))
}

fun formatDurationPt(minutes: Long): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "${h}h${m.toString().padStart(2, '0')}"
        h > 0 -> "${h}h"
        else -> "${m}min"
    }
}

fun parsePriceInputToCents(input: String): Long {
    val digits = input.replace(Regex("[^0-9,.]"), "").replace(",", ".")
    val value = digits.toDoubleOrNull() ?: return 0L
    return (value * 100).toLong().coerceAtLeast(0L)
}

const val MAPPING_NAO_INFORMADO = "Não informado"

val MAPPING_DROPDOWN_OPTIONS: List<String> = listOf(
    MAPPING_NAO_INFORMADO,
    "Gatinho • Curv. C",
    "Gatinho • Curv. CC",
    "Gatinho • Curv. D",
    "Boneca • Curv. C",
    "Boneca • Curv. CC",
    "Esquilo • Curv. D",
    "Kim K (Spikes) • Curv. CC",
    "Fox Eyes • Curv. L",
    "Natural • Curv. C",
    "Manutenção (manter último)"
)

fun parseMappingSelection(selection: String): Pair<String, String> {
    val trimmed = selection.trim()
    if (trimmed.isBlank() ||
        trimmed.equals(MAPPING_NAO_INFORMADO, ignoreCase = true) ||
        trimmed.startsWith("Manutenção", ignoreCase = true)
    ) {
        return "" to ""
    }
    val parts = trimmed.split("•").map { it.trim() }.filter { it.isNotBlank() }
    val rawStyle = parts.firstOrNull().orEmpty()
        .replace("(Spikes)", "", ignoreCase = true)
        .trim()
    val rawCurvature = parts
        .firstOrNull { it.contains("Curv.", ignoreCase = true) }
        ?.replace("Curv.", "", ignoreCase = true)
        ?.trim()
        .orEmpty()
    return rawStyle to rawCurvature
}

data class ParsedMappingDetails(
    val style: String,
    val curvature: String,
    val thickness: String,
    val sectorSizes: String
)

fun parseCustomMappingDetails(raw: String): ParsedMappingDetails {
    val trimmed = raw.trim()
    val (parsedStyle, parsedCurvature) = parseMappingSelection(trimmed)
    val style = parsedStyle.take(50).ifBlank { trimmed.take(50).ifBlank { "Personalizado" } }
    val curvature = parsedCurvature.take(20).ifBlank {
        Regex("\\b(CC|C|D|L|M)\\b", RegexOption.IGNORE_CASE).find(trimmed)?.value?.uppercase() ?: "CC"
    }
    val thickness = Regex("\\b0\\.\\d{2}\\b").find(trimmed)?.value ?: "0.07"
    val numericTokens = Regex("(?<![0-9.])(1[0-6]|[6-9])(?![0-9.])")
        .findAll(trimmed)
        .map { it.value.toInt() }
        .toList()
    val sectors = when {
        numericTokens.size >= 6 -> formatSectorSizes(numericTokens.take(6))
        numericTokens.size == 2 && numericTokens[0] < numericTokens[1] -> {
            val start = numericTokens[0]
            val end = numericTokens[1]
            val span = (0..5).map { idx ->
                (start + ((end - start) * idx) / 5.0).toInt().coerceIn(6, 16)
            }
            formatSectorSizes(span)
        }
        else -> {
            val preset = MappingPreset.fromLabel(style)
            formatSectorSizes(preset?.sizes ?: listOf(8, 9, 10, 11, 12, 11))
        }
    }
    return ParsedMappingDetails(
        style = style,
        curvature = curvature,
        thickness = thickness,
        sectorSizes = sectors
    )
}

data class CalendarMonthDay(
    val dateKey: String,
    val dayNumber: Int
)

fun yearMonthFromDateKey(dateKey: String): Pair<Int, Int> {
    return try {
        val parts = dateKey.split("-")
        val year = parts[0].toInt()
        val month0 = (parts[1].toInt() - 1).coerceIn(0, 11)
        year to month0
    } catch (_: Exception) {
        val cal = Calendar.getInstance()
        cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }
}

fun shiftYearMonth(year: Int, month0: Int, deltaMonths: Int): Pair<Int, Int> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month0)
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, deltaMonths)
    }
    return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
}

fun formatMonthYearPt(year: Int, month0: Int): String {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month0)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val pt = Locale.forLanguageTag("pt-BR")
    val formatted = SimpleDateFormat("MMMM yyyy", pt).format(cal.time)
    return formatted.replaceFirstChar { it.uppercase(pt) }
}

fun buildCalendarMonthGrid(year: Int, month0: Int): List<CalendarMonthDay?> {
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month0)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val firstDayOfWeekOffset = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = mutableListOf<CalendarMonthDay?>()
    repeat(firstDayOfWeekOffset.coerceIn(0, 6)) {
        cells.add(null)
    }
    val monthStr = (month0 + 1).toString().padStart(2, '0')
    for (day in 1..daysInMonth) {
        val dayStr = day.toString().padStart(2, '0')
        cells.add(
            CalendarMonthDay(
                dateKey = "$year-$monthStr-$dayStr",
                dayNumber = day
            )
        )
    }
    while (cells.size % 7 != 0) {
        cells.add(null)
    }
    return cells
}

fun dateKeyFromEpochUtc(utcMillis: Long): String {
    val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = utcMillis
    }
    val y = cal.get(Calendar.YEAR)
    val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
    val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
    return "$y-$m-$d"
}

