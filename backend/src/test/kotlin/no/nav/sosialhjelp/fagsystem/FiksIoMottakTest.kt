package no.nav.sosialhjelp.fagsystem

import io.mockk.*
import no.ks.fiks.io.client.SvarSender
import no.ks.fiks.io.client.model.MeldingId
import no.ks.fiks.io.client.model.MottattMelding
import no.nav.sosialhjelp.fagsystem.auth.TexasClient
import no.nav.sosialhjelp.fagsystem.db.SakRepository
import no.nav.sosialhjelp.fagsystem.fiks.*
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.*
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.test.Test

class FiksIoMottakTest {
    @Test
    fun `behandler ettersendelse og bekrefter mottak`() {
        val digisosId = UUID.randomUUID()
        val service = mockk<FagsystemService>(relaxed = true)
        val mottak = nyttMottak(service)
        val melding = melding(digisosId)
        val svar = mockk<SvarSender>(relaxed = true)

        mottak.handle(melding, svar)

        coVerify {
            service.registrerEttersendelse(
                digisosId,
                any(),
                "ref",
                match { it.size == 1 && it[0].hendelseReferanse == "krav-1" },
            )
        }
        verify {
            svar.svar(MELDINGSTYPE_ETTERSENDELSE_MOTTATT)
            svar.ack()
        }
        verify(exactly = 0) { svar.rejectWithRequeue() }
    }

    @Test
    fun `prøv på nytt når registrering feiler`() {
        val digisosId = UUID.randomUUID()
        val service = mockk<FagsystemService>(relaxed = true)
        coEvery { service.registrerEttersendelse(any(), any(), any(), any()) } throws RuntimeException("x")
        val mottak = nyttMottak(service)
        val melding = melding(digisosId)
        val svar = mockk<SvarSender>(relaxed = true)

        mottak.handle(melding, svar)

        coVerify(exactly = 1) { service.registrerEttersendelse(any(), any(), any(), any()) }
        verify { svar.rejectWithRequeue() }
        verify(exactly = 0) {
            svar.svar(MELDINGSTYPE_ETTERSENDELSE_MOTTATT)
            svar.ack()
        }
    }

    @Test
    fun `registrerer klage og bekrefter mottak`() {
        val digisosId = UUID.randomUUID()
        val service = mockk<FagsystemService>()
        every { service.registrerKlage(any(), any()) } returns true
        val svar = mockk<SvarSender>(relaxed = true)

        nyttMottak(service).handle(klagemelding(digisosId, digisosId), svar)

        verify {
            service.registrerKlage(
                match {
                    it.digisosId == digisosId && it.klageTekst == "Uenig" && it.vedtakReferanse == "vedtak-1" &&
                            !it.klageJson.has("personIdentifikator") && !it.klageJson.has("navn") && it.klageJson.has("begrunnelse")
                },
                any(),
            )
            svar.svar(MELDINGSTYPE_KLAGE_MOTTATT)
            svar.ack()
        }
    }

    @Test
    fun `kvitterer ut klage med ulik digisosId uten å registrere`() {
        val service = mockk<FagsystemService>(relaxed = true)
        val svar = mockk<SvarSender>(relaxed = true)

        nyttMottak(service).handle(klagemelding(UUID.randomUUID(), UUID.randomUUID()), svar)

        verify(exactly = 0) { service.registrerKlage(any(), any()) }
        verify { svar.ack() }
    }

    @Test
    fun `prøver klage på nytt når registrering feiler`() {
        val digisosId = UUID.randomUUID()
        val service = mockk<FagsystemService>()
        every { service.registrerKlage(any(), any()) } throws IllegalStateException("Fant ikke sak")
        val svar = mockk<SvarSender>(relaxed = true)

        nyttMottak(service).handle(klagemelding(digisosId, digisosId), svar)

        verify { svar.rejectWithRequeue() }
        verify(exactly = 0) { svar.ack() }
    }

    @Test
    fun `klageettersendelse mottatt`() {
        val service = mockk<FagsystemService>(relaxed = true)
        val melding = klageettersendelseMelding()
        val svar = mockk<SvarSender>(relaxed = true)

        nyttMottak(service).handle(melding, svar)

        verifySequence {
            svar.svar(MELDINGSTYPE_KLAGEETTERSENDELSE_MOTTATT)
            svar.ack()
        }
        verify(exactly = 0) { svar.rejectWithRequeue() }
    }

    @Test
    fun `prøver klageettersendelse på nytt ved feil`() {
        val service = mockk<FagsystemService>(relaxed = true)
        val melding = klageettersendelseMelding()
        val svar = mockk<SvarSender>(relaxed = true)
        every { svar.svar(MELDINGSTYPE_KLAGEETTERSENDELSE_MOTTATT) } throws IllegalStateException("Svar feilet")

        nyttMottak(service).handle(melding, svar)

        verifySequence {
            svar.svar(MELDINGSTYPE_KLAGEETTERSENDELSE_MOTTATT)
            svar.rejectWithRequeue()
        }
        verify(exactly = 0) { svar.ack() }
    }

    private fun nyttMottak(
        service: FagsystemService,
    ) =
        FiksIoMottak(
            ioConfig = mockk<FiksIoConfig>(relaxed = true),
            fiksConfig = mockk<FiksConfig>(relaxed = true),
            texas = mockk<TexasClient>(relaxed = true),
            repository = mockk<SakRepository>(relaxed = true),
            objectMapper = objectMapper,
            service = service,
        )

    private fun klageettersendelseMelding(): MottattMelding {
        val melding = mockk<MottattMelding>()
        every { melding.meldingType } returns MELDINGSTYPE_KLAGEETTERSENDELSE
        every { melding.meldingId } returns MeldingId(UUID.randomUUID())
        return melding
    }

    private fun klagemelding(metadataDigisosId: UUID, klageDigisosId: UUID): MottattMelding {
        val buffer = ByteArrayOutputStream()
        ZipOutputStream(buffer).use { zip ->
            zip.putNextEntry(ZipEntry("forsendelseMetadata.json"))
            zip.write("""{"digisosId":"$metadataDigisosId","eksternRef":"ref"}""".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("klage.json"))
            zip.write(
                """
                {"klageId":"${UUID.randomUUID()}","digisosId":"$klageDigisosId",
                 "vedtakReferanse":{"filreferanseId":"fil-1","referanse":"vedtak-1"},
                 "personIdentifikator":{"kilde":"system","verdi":"01010112345"},
                 "navn":{"kilde":"system","fornavn":"Ola","etternavn":"Nordmann"},
                 "innsendingstidspunkt":"2026-12-01T11:08:00Z",
                 "begrunnelse":{"kilde":"bruker","klageTekst":"Uenig"}}
                """.trimIndent().toByteArray(),
            )
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("vedlegg.json"))
            zip.write("""{"vedlegg":[]}""".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("klage.pdf"))
            zip.write(byteArrayOf(1, 2, 3))
            zip.closeEntry()
        }
        val melding = mockk<MottattMelding>()
        every { melding.meldingType } returns MELDINGSTYPE_KLAGE
        every { melding.meldingId } returns MeldingId(UUID.randomUUID())
        every { melding.dekryptertZipStream } returns ZipInputStream(ByteArrayInputStream(buffer.toByteArray()))
        return melding
    }

    private fun melding(digisosId: UUID): MottattMelding {
        val melding = mockk<MottattMelding>()
        every { melding.meldingType } returns MELDINGSTYPE_ETTERSENDELSE
        every { melding.meldingId } returns MeldingId(UUID.randomUUID())
        every { melding.dekryptertZipStream } returns ZipInputStream(ByteArrayInputStream(zipBytes(digisosId)))
        return melding
    }

    private fun zipBytes(digisosId: UUID): ByteArray {
        val buffer = ByteArrayOutputStream()
        ZipOutputStream(buffer).use { zip ->
            zip.putNextEntry(ZipEntry("melding.json"))
            zip.write("""{"digisosId":"$digisosId","eksternRef":"ref"}""".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("vedlegg.json"))
            zip.write(
                """{"vedlegg":[{"type":"T","status":"LastetOpp","hendelseType":"dokumentasjonkrav","hendelseReferanse":"krav-1","filer":[{"filnavn":"a.pdf"}]}]}""".toByteArray(),
            )
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("a.pdf"))
            zip.write(byteArrayOf(1, 2, 3))
            zip.closeEntry()
        }
        return buffer.toByteArray()
    }
}
