package com.bpkpad.siarsip.core.utils

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object PemusnahanInputRules {

    // Menyaring hanya tag HTML/Script berbahaya (< > " ' ;), TETAP Mengizinkan garis miring (/) dan backslash (\) untuk nomor surat resmi
    private val DANGEROUS_HTML_REGEX = Regex("[<>\"';]")
    private val NAME_WITH_TITLES_REGEX = Regex("^[a-zA-Z\\s.,'-]+$")
    private val INDONESIAN_LOCALE = Locale.forLanguageTag("id-ID")
    private val SUPPORTED_DATE_FORMATTERS = listOf(
        DateTimeFormatter.ofPattern("d MMMM yyyy", INDONESIAN_LOCALE),
        DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.US),
        DateTimeFormatter.ofPattern("d/M/yyyy", Locale.US),
        DateTimeFormatter.ISO_LOCAL_DATE
    )

    fun sanitize(input: String): String {
        return input.replace(DANGEROUS_HTML_REGEX, "").trim()
    }

    fun validatePerihal(perihal: String): String? {
        val clean = sanitize(perihal)
        if (clean.isBlank()) return "Perihal usulan musnah tidak boleh kosong"
        if (clean.length < 5) return "Perihal usulan minimal 5 karakter"
        if (clean.length > 250) return "Perihal usulan maksimal 250 karakter"
        return null
    }

    fun validateNomorBa(nomorBa: String): String? {
        val clean = sanitize(nomorBa)
        if (clean.isBlank()) return "Nomor Berita Acara tidak boleh kosong"
        if (clean.length < 5) return "Nomor Berita Acara minimal 5 karakter"
        if (clean.length > 100) return "Nomor Berita Acara maksimal 100 karakter"
        return null
    }

    fun validateNamaPejabat(nama: String, fieldLabel: String = "Nama"): String? {
        val clean = sanitize(nama)
        if (clean.isBlank()) return "$fieldLabel tidak boleh kosong"
        if (clean.length < 3) return "$fieldLabel minimal 3 karakter"
        if (!NAME_WITH_TITLES_REGEX.matches(clean)) {
            return "$fieldLabel hanya boleh berisi huruf, spasi, titik, koma, dan simbol gelar"
        }
        return null
    }

    fun validateKeterangan(keterangan: String): String? {
        val clean = sanitize(keterangan)
        if (clean.length > 500) return "Keterangan maksimal 500 karakter"
        return null
    }

    fun parseFlexibleDate(dateStr: String?): LocalDate? {
        val clean = dateStr?.trim().orEmpty()
        if (clean.isBlank()) return null
        for (formatter in SUPPORTED_DATE_FORMATTERS) {
            try {
                return LocalDate.parse(clean, formatter)
            } catch (_: Exception) {
                // Coba format berikutnya
            }
        }
        return null
    }

    fun validateProposalDate(tanggal: String, today: LocalDate = LocalDate.now()): String? {
        if (tanggal.isBlank()) return "Tanggal pengajuan usul tidak boleh kosong"
        val parsed = parseFlexibleDate(tanggal)
            ?: return "Format tanggal pengajuan usul tidak valid"
        if (parsed.isAfter(today)) {
            return "Tanggal pengajuan usul tidak boleh di masa depan"
        }
        return null
    }

    fun validateBeritaAcaraDate(
        tanggalEksekusi: String,
        proposalTanggal: String?,
        today: LocalDate = LocalDate.now()
    ): String? {
        if (tanggalEksekusi.isBlank()) return "Tanggal eksekusi tidak boleh kosong"
        val execDate = parseFlexibleDate(tanggalEksekusi)
            ?: return "Format tanggal eksekusi tidak valid"
        if (execDate.isAfter(today)) {
            return "Tanggal eksekusi Berita Acara tidak boleh di masa depan"
        }
        val propDate = parseFlexibleDate(proposalTanggal)
        if (propDate != null && execDate.isBefore(propDate)) {
            return "Tanggal eksekusi tidak boleh lebih awal dari tanggal pengajuan usul ($proposalTanggal)"
        }
        return null
    }
}
