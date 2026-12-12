package com.bpkpad.siarsip

import com.bpkpad.siarsip.feature.arsip.domain.model.Arsip
import com.bpkpad.siarsip.feature.arsip.domain.model.AuditLog
import com.bpkpad.siarsip.feature.arsip.domain.model.BeritaAcara
import com.bpkpad.siarsip.feature.arsip.domain.model.BerkasUsulMusnah
import com.bpkpad.siarsip.feature.arsip.domain.model.Penandatangan
import com.bpkpad.siarsip.feature.arsip.domain.repository.ArsipRepository
import com.bpkpad.siarsip.feature.arsip.domain.usecase.RemoveArchiveFromProposalUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoveArchiveFromProposalUseCaseTest {

    @Test
    fun `removes archive in proposal even when getAllArchives does not contain it`() = runBlocking {
        val targetArchive = Arsip(
            id = "zz-archive-outside-limit-200",
            kode = "900.1.3.1",
            fullKode = "001/SP2D/2016",
            deskripsi = "SP2D Uji",
            tahun = "2016",
            tingkat = "Asli",
            volume = "1 Berkas",
            retensiAktif = "2 Tahun",
            retensiInaktif = "8 Tahun",
            keterangan = "Musnah",
            sumber = "Keuangan",
            status = "PROPOSED",
            proposalId = "prop-1",
            nasibAkhir = "MUSNAH"
        )
        val proposal = BerkasUsulMusnah(
            id = "prop-1",
            nomorBerkas = "BUM-2026-001",
            tanggal = "12/12/2026",
            unitPengolah = "BPKPAD Balangan",
            sumberModul = "Keuangan",
            perihal = "Usul Musnah",
            status = "PROPOSED",
            createdAt = 1000L,
            archives = listOf(targetArchive)
        )

        val fakeRepo = FakeArsipRepository(proposal = proposal)
        val useCase = RemoveArchiveFromProposalUseCase(fakeRepo)

        val result = useCase(proposalId = "prop-1", archiveId = targetArchive.id, actorId = "admin")

        assertTrue(result.isSuccess)
        assertEquals(targetArchive.id, fakeRepo.removedArchiveId)
        assertEquals("AVAILABLE", fakeRepo.recordedAuditLog?.newStatus)
    }

    @Test
    fun `falls back to getArchivesByIds when archive not in proposal list`() = runBlocking {
        val targetArchive = Arsip(
            id = "zz-archive-by-id",
            kode = "900.1.3.1",
            fullKode = "002/SP2D/2016",
            deskripsi = "SP2D Uji 2",
            tahun = "2016",
            tingkat = "Asli",
            volume = "1 Berkas",
            retensiAktif = "2 Tahun",
            retensiInaktif = "8 Tahun",
            keterangan = "Musnah",
            sumber = "Keuangan",
            status = "PROPOSED",
            proposalId = "prop-1",
            nasibAkhir = "MUSNAH"
        )
        val proposal = BerkasUsulMusnah(
            id = "prop-1",
            nomorBerkas = "BUM-2026-001",
            tanggal = "12/12/2026",
            unitPengolah = "BPKPAD Balangan",
            sumberModul = "Keuangan",
            perihal = "Usul Musnah",
            status = "PROPOSED",
            createdAt = 1000L,
            archives = emptyList()
        )
        val fakeRepo = FakeArsipRepository(proposal = proposal, byIdsResult = listOf(targetArchive))
        val useCase = RemoveArchiveFromProposalUseCase(fakeRepo)

        val result = useCase(proposalId = "prop-1", archiveId = targetArchive.id, actorId = "admin")

        assertTrue(result.isSuccess)
        assertEquals(targetArchive.id, fakeRepo.removedArchiveId)
    }

    @Test
    fun `returns failure when archive does not exist in proposal or by ids`() = runBlocking {
        val proposal = BerkasUsulMusnah(
            id = "prop-1",
            nomorBerkas = "BUM-2026-001",
            tanggal = "12/12/2026",
            unitPengolah = "BPKPAD Balangan",
            sumberModul = "Keuangan",
            perihal = "Usul Musnah",
            status = "PROPOSED",
            createdAt = 1000L,
            archives = emptyList()
        )
        val fakeRepo = FakeArsipRepository(proposal = proposal)
        val useCase = RemoveArchiveFromProposalUseCase(fakeRepo)

        val result = useCase(proposalId = "prop-1", archiveId = "missing-id", actorId = "admin")

        assertTrue(result.isFailure)
        assertEquals("Arsip tidak ditemukan", result.exceptionOrNull()?.message)
    }

    private class FakeArsipRepository(
        private val proposal: BerkasUsulMusnah?,
        private val byIdsResult: List<Arsip> = emptyList()
    ) : ArsipRepository {
        var removedArchiveId: String? = null
        var recordedAuditLog: AuditLog? = null

        override fun getAllArchives(): Flow<List<Arsip>> = flowOf(emptyList())
        override fun getAvailableArchives(): Flow<List<Arsip>> = flowOf(emptyList())
        override fun getArchivesFiltered(
            sumber: String?, status: String?, tahun: String?, query: String?,
            limit: Int, offset: Int, onlyEligibleForDisposal: Boolean
        ): Flow<List<Arsip>> = flowOf(emptyList())
        override fun countArchivesFiltered(
            sumber: String?, status: String?, tahun: String?, query: String?,
            onlyEligibleForDisposal: Boolean
        ): Flow<Int> = flowOf(0)
        override suspend fun getArchivesByIds(ids: List<String>): List<Arsip> = byIdsResult.filter { it.id in ids }
        override fun getArchivesByProposal(proposalId: String): Flow<List<Arsip>> = flowOf(emptyList())
        override fun getAllProposals(): Flow<List<BerkasUsulMusnah>> = flowOf(emptyList())
        override fun getProposalById(id: String): Flow<BerkasUsulMusnah?> = flowOf(proposal?.takeIf { it.id == id })
        override fun getProposalByNomor(nomor: String): Flow<BerkasUsulMusnah?> = flowOf(null)
        override fun getAllBeritaAcara(): Flow<List<BeritaAcara>> = flowOf(emptyList())
        override fun getBeritaAcaraById(id: String): Flow<BeritaAcara?> = flowOf(null)
        override fun getPenandatanganForBeritaAcara(beritaAcaraId: String): Flow<List<Penandatangan>> = flowOf(emptyList())
        override fun getAllAuditLogs(): Flow<List<AuditLog>> = flowOf(emptyList())
        override suspend fun insertProposal(proposal: BerkasUsulMusnah, archiveIds: List<String>, auditLogs: List<AuditLog>) {}
        override suspend fun updateProposalStatus(
            proposalId: String, status: String, auditLogs: List<AuditLog>,
            suratPertimbanganNomor: String?, suratPertimbanganPerihal: String?,
            jenisPersetujuanAkhir: String?, nomorPersetujuanAkhir: String?, perihalPersetujuanAkhir: String?
        ) {}
        override suspend fun insertBeritaAcara(beritaAcara: BeritaAcara, archiveIds: List<String>, signatories: List<Penandatangan>) {}
        override suspend fun insertAuditLog(log: AuditLog) {}
        override suspend fun deleteProposal(proposalId: String, auditLogs: List<AuditLog>) {}
        override suspend fun removeArchiveFromProposal(archiveId: String, auditLog: AuditLog) {
            removedArchiveId = archiveId
            recordedAuditLog = auditLog
        }
    }
}
