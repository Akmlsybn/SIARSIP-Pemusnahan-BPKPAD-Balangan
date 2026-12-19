package com.bpkpad.siarsip

import com.bpkpad.siarsip.core.utils.PemusnahanInputRules
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PemusnahanDateValidationTest {

    private val today = LocalDate.of(2026, 12, 19)

    @Test
    fun `proposal date accepts today and past dates`() {
        assertNull(PemusnahanInputRules.validateProposalDate("19/12/2026", today = today))
        assertNull(PemusnahanInputRules.validateProposalDate("10/12/2026", today = today))
        assertNull(PemusnahanInputRules.validateProposalDate("01/01/2026", today = today))
    }

    @Test
    fun `proposal date rejects future date and invalid input`() {
        assertNotNull(PemusnahanInputRules.validateProposalDate("20/12/2026", today = today))
        assertNotNull(PemusnahanInputRules.validateProposalDate("01/01/2027", today = today))
        assertNotNull(PemusnahanInputRules.validateProposalDate("", today = today))
        assertNotNull(PemusnahanInputRules.validateProposalDate("bukan-tanggal", today = today))
    }

    @Test
    fun `berita acara date accepts dates from proposal date up to today`() {
        val proposalTanggal = "10/12/2026"
        assertNull(PemusnahanInputRules.validateBeritaAcaraDate("10 Desember 2026", proposalTanggal, today = today))
        assertNull(PemusnahanInputRules.validateBeritaAcaraDate("15 Desember 2026", proposalTanggal, today = today))
        assertNull(PemusnahanInputRules.validateBeritaAcaraDate("19 Desember 2026", proposalTanggal, today = today))
    }

    @Test
    fun `berita acara date rejects dates before proposal date or in the future`() {
        val proposalTanggal = "10/12/2026"
        assertNotNull(PemusnahanInputRules.validateBeritaAcaraDate("9 Desember 2026", proposalTanggal, today = today))
        assertNotNull(PemusnahanInputRules.validateBeritaAcaraDate("20 Desember 2026", proposalTanggal, today = today))
        assertNotNull(PemusnahanInputRules.validateBeritaAcaraDate("", proposalTanggal, today = today))
    }
}
