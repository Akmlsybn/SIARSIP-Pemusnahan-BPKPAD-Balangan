package com.bpkpad.siarsip.feature.arsip.domain.usecase

import com.bpkpad.siarsip.feature.arsip.domain.model.BeritaAcaraItem
import com.bpkpad.siarsip.feature.arsip.domain.repository.ArsipRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

class GetBeritaAcaraByIdUseCase @Inject constructor(
    private val repository: ArsipRepository
) {
    operator fun invoke(id: String): Flow<BeritaAcaraItem?> {
        return combine(
            repository.getBeritaAcaraById(id),
            repository.getAllProposals()
        ) { ba, proposals ->
            if (ba == null) return@combine null

            val proposalId = ba.archives.firstOrNull()?.proposalId
            val proposal = proposals.firstOrNull { it.id == proposalId }
                ?: proposals.firstOrNull { it.status == "DISPOSED" }
                ?: proposals.firstOrNull()

            val instant = Instant.ofEpochMilli(ba.createdAt)
            val localDate = instant.atZone(ZoneId.systemDefault()).toLocalDate()

            val formatterFull = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("id", "ID"))
            val tanggal = localDate.format(formatterFull)

            val day = localDate.dayOfMonth.toString().padStart(2, '0')
            val monthShort = localDate.format(DateTimeFormatter.ofPattern("MMM", Locale("id", "ID"))).uppercase()
            val year = localDate.year.toString()
            val tanggalShort = "$day\n$monthShort\n$year"

            val safeSignatories = if (ba.signatories.isNotEmpty()) {
                ba.signatories
            } else {
                val list = mutableListOf<com.bpkpad.siarsip.feature.arsip.domain.model.Penandatangan>()
                fun resolveJabatan(name: String, fallback: String): String {
                    val l = name.lowercase()
                    return when {
                        l.contains("kamrani") -> "a.n Kepala Badan Pengelolaan Keuangan, Pendapatan dan Aset Daerah Kab. Balangan, Sekretaris"
                        l.contains("yulia") -> "Sekretaris BPKPAD Balangan"
                        l.contains("eva") || l.contains("meliani") -> "Inspektorat Kabupaten Balangan"
                        l.contains("aulia") -> "Bagian Hukum Setda Balangan"
                        l.contains("norol") || l.contains("gianto") -> "Kepala Sub Bagian Umum dan Kepegawaian Badan Pengelolaan Keuangan, Pendapatan dan Aset Daerah Kabupaten Balangan"
                        else -> fallback
                    }
                }

                val pjNama = ba.penanggungJawab.trim()
                if (pjNama.isNotBlank()) {
                    val isPejabat = pjNama.lowercase().contains("kamrani") || pjNama.lowercase().contains("yulia")
                    list.add(
                        com.bpkpad.siarsip.feature.arsip.domain.model.Penandatangan(
                            id = "sig-pj",
                            beritaAcaraId = ba.id,
                            nama = pjNama,
                            jabatan = resolveJabatan(pjNama, if (isPejabat) "a.n Kepala BPKPAD Balangan, Sekretaris" else "Inspektorat Kabupaten Balangan"),
                            role = if (isPejabat) "PENANGGUNG_JAWAB" else "SAKSI_1",
                            urutan = if (isPejabat) 0 else 1
                        )
                    )
                }

                val s1Nama = ba.saksi1.trim()
                if (s1Nama.isNotBlank()) {
                    val urutan = list.size + 1
                    list.add(
                        com.bpkpad.siarsip.feature.arsip.domain.model.Penandatangan(
                            id = "sig-1",
                            beritaAcaraId = ba.id,
                            nama = s1Nama,
                            jabatan = resolveJabatan(s1Nama, "Bagian Hukum Setda Balangan"),
                            role = "SAKSI_$urutan",
                            urutan = urutan
                        )
                    )
                }

                val s2Nama = ba.saksi2?.trim() ?: ""
                if (s2Nama.isNotBlank()) {
                    val urutan = list.size + 1
                    list.add(
                        com.bpkpad.siarsip.feature.arsip.domain.model.Penandatangan(
                            id = "sig-2",
                            beritaAcaraId = ba.id,
                            nama = s2Nama,
                            jabatan = resolveJabatan(s2Nama, "Kepala Sub Bagian Umum dan Kepegawaian Badan Pengelolaan Keuangan, Pendapatan dan Aset Daerah Kabupaten Balangan"),
                            role = "SAKSI_$urutan",
                            urutan = urutan
                        )
                    )
                }
                list
            }

            BeritaAcaraItem(
                id = ba.id,
                nomor = ba.nomorBa,
                berkasNomor = proposal?.nomorBerkas ?: "-",
                perihal = proposal?.perihal ?: "Pemusnahan Arsip",
                tanggal = tanggal,
                tanggalShort = tanggalShort,
                lokasi = ba.keterangan?.takeIf { it.isNotBlank() } ?: "Kantor BPKPAD Balangan",
                metode = ba.metode,
                jumlahArsip = if (ba.archives.isNotEmpty()) ba.archives.size else (proposal?.archives?.size ?: 0),
                sumber = proposal?.sumberModul ?: "-",
                tahun = year,
                penandatangan = safeSignatories,
                suratPertimbanganNomor = proposal?.suratPertimbanganNomor,
                suratPertimbanganPerihal = proposal?.suratPertimbanganPerihal,
                jenisPersetujuanAkhir = proposal?.jenisPersetujuanAkhir,
                nomorPersetujuanAkhir = proposal?.nomorPersetujuanAkhir,
                perihalPersetujuanAkhir = proposal?.perihalPersetujuanAkhir,
                fotoDokumentasiUri = ba.fotoDokumentasiUri
            )
        }
    }
}
