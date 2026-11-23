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
                listOfNotNull(
                    ba.saksi1.takeIf { it.isNotBlank() }?.let {
                        com.bpkpad.siarsip.feature.arsip.domain.model.Penandatangan(
                            id = "sig-1",
                            beritaAcaraId = ba.id,
                            nama = it,
                            jabatan = "Saksi",
                            role = "SAKSI_1",
                            urutan = 1
                        )
                    },
                    ba.penanggungJawab.takeIf { it.isNotBlank() }?.let {
                        com.bpkpad.siarsip.feature.arsip.domain.model.Penandatangan(
                            id = "sig-2",
                            beritaAcaraId = ba.id,
                            nama = it,
                            jabatan = "Saksi",
                            role = "SAKSI_2",
                            urutan = 2
                        )
                    },
                    ba.saksi2?.takeIf { it.isNotBlank() }?.let {
                        com.bpkpad.siarsip.feature.arsip.domain.model.Penandatangan(
                            id = "sig-3",
                            beritaAcaraId = ba.id,
                            nama = it,
                            jabatan = "Saksi",
                            role = "SAKSI_3",
                            urutan = 3
                        )
                    }
                )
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
