package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

fun openWhatsAppMessage(
    context: Context,
    rawPhone: String,
    message: String,
    onFallbackCopy: (() -> Unit)? = null
) {
    val digitsOnly = rawPhone.filter { it.isDigit() }
    val normalized = when {
        digitsOnly.isBlank() -> ""
        digitsOnly.startsWith("55") && digitsOnly.length >= 12 -> digitsOnly
        digitsOnly.length in 10..11 -> "55$digitsOnly"
        else -> digitsOnly
    }

    if (normalized.isBlank()) {
        copyToClipboard(context, "Mensagem LashAgenda", message)
        Toast.makeText(context, "Telefone não cadastrado. Mensagem copiada!", Toast.LENGTH_SHORT).show()
        onFallbackCopy?.invoke()
        return
    }

    val uri = Uri.parse("https://wa.me/$normalized?text=${Uri.encode(message)}")
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        copyToClipboard(context, "Mensagem WhatsApp", message)
        Toast.makeText(context, "WhatsApp indisponível; mensagem copiada!", Toast.LENGTH_SHORT).show()
        onFallbackCopy?.invoke()
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun shareBookingLink(context: Context, studioName: String, bookingSlug: String) {
    val url = "https://lashagenda.app/s/$bookingSlug"
    val text = "Agende seu horário de extensão de cílios no $studioName 24h por dia: $url"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Agendamento Online - $studioName")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Compartilhar link de agendamento"))
    } catch (_: Exception) {
        copyToClipboard(context, "Link de Agendamento", url)
        Toast.makeText(context, "Link copiado: $url", Toast.LENGTH_SHORT).show()
    }
}
