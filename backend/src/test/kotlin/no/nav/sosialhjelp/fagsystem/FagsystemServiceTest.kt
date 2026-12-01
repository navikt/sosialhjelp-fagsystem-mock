package no.nav.sosialhjelp.fagsystem

import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import no.nav.sosialhjelp.fagsystem.db.Kilde
import no.nav.sosialhjelp.fagsystem.db.EttersendelseRepository
import no.nav.sosialhjelp.fagsystem.db.KlageRepository
import no.nav.sosialhjelp.fagsystem.db.Sak
import no.nav.sosialhjelp.fagsystem.db.SakRepository
import no.nav.sosialhjelp.fagsystem.fiks.EttersendtVedlegg
import no.nav.sosialhjelp.fagsystem.fiks.FiksDigisosClient
import no.nav.sosialhjelp.fagsystem.fiks.KlageInnhold
import java.time.OffsetDateTime
import java.util.UUID
import kotlin.test.Test

class FagsystemServiceTest {
    private val orgId = UUID.randomUUID()
    private val id = UUID.randomUUID()
    private val meldingId = UUID.randomUUID()
    private val repository = mockk<SakRepository>(relaxed = true)
    private val ettersendelser = mockk<EttersendelseRepository>(relaxed = true)
    private val klager = mockk<KlageRepository>(relaxed = true)
    private val fiks = mockk<FiksDigisosClient>(relaxed = true)
    private val service = FagsystemService(repository, ettersendelser, klager, fiks, orgId, objectMapper)

    private val sak =
        Sak(id, orgId, Kilde.FIKS_IO, "ref", OffsetDateTime.now(), OffsetDateTime.now())

    @Test
    fun `registrerer klage med hele klage json`() {
        every { repository.hent(id) } returns mockk()
        val json = slot<String>()
        every { klager.lagre(any(), meldingId, capture(json)) } returns true

        service.registrerKlage(klage(), meldingId) shouldBe true

        json.captured shouldBe """{"klageId":"k"}"""
    }

    @Test
    fun `klage for ukjent sak kaster og lagres ikke`() {
        every { repository.hent(id) } returns null

        runCatching { service.registrerKlage(klage(), meldingId) }.exceptionOrNull()?.javaClass shouldBe
            IllegalStateException::class.java
        verify(exactly = 0) { klager.lagre(any(), any(), any()) }
    }

    private fun klage() =
        KlageInnhold(
            klageId = UUID.randomUUID(),
            digisosId = id,
            vedtakReferanse = "vedtak-1",
            vedtakFilreferanseId = "fil-1",
            innsendingstidspunkt = null,
            klageTekst = "Uenig",
            klageJson = objectMapper.readTree("""{"klageId":"k"}"""),
        )

    @Test
    fun `opprettet sak lagrer soker fnr`() =
        runTest {
            val fnr = "12345678910"
            coEvery { fiks.opprettNySak(fnr) } returns id

            service.oppdaterDigisosSak(
                fiksDigisosId = null,
                fnr = fnr,
                body = """{"type":"$DIGISOS_SOKER_TYPE","sak":{"soker":{}}}""",
            )

            verify { repository.lagreOpprettet(id, orgId, fnr) }
        }

    @Test
    fun `oppretter initiell innsynsfil hos Fiks og lagrer den`() =
        runTest {
            every { repository.hent(id) } returns sak
            every { repository.hentDigisosSoker(id) } returns null
            val json = slot<String>()
            coEvery { fiks.oppdaterSak(id, capture(json)) } returns Unit

            service.opprettInitiellInnsynsfil(id)

            val soker = objectMapper.readTree(json.captured)
            soker.path("type").asText() shouldBe DIGISOS_SOKER_TYPE
            soker.path("sak").path("soker").path("hendelser").path(0).path("status").asText() shouldBe "MOTTATT"
            soker.path("sak").path("soker").path("avsender").path("systemnavn").asText() shouldBe "sosialhjelp-fagsystem-mock"
            coVerifyOrder {
                fiks.oppdaterSak(id, json.captured)
                repository.oppdaterDigisosSoker(id, json.captured)
            }
        }

    @Test
    fun `eksisterende innsynsfil gjør ingenting`() =
        runTest {
            every { repository.hent(id) } returns sak
            every { repository.hentDigisosSoker(id) } returns """{"type":"behold"}"""

            service.opprettInitiellInnsynsfil(id)

            coVerify(exactly = 0) { fiks.oppdaterSak(any(), any()) }
            verify(exactly = 0) { repository.oppdaterDigisosSoker(any(), any()) }
        }

    @Test
    fun `ukjent sak gjør ingenting`() =
        runTest {
            every { repository.hent(id) } returns null

            service.opprettInitiellInnsynsfil(id)

            coVerify(exactly = 0) { fiks.oppdaterSak(any(), any()) }
            verify(exactly = 0) { repository.oppdaterDigisosSoker(any(), any()) }
        }

    @Test
    fun `registrerer ettersendelse og oppdaterer innsynsfilen`() =
        runTest {
            every { repository.hent(id) } returns sak
            every { repository.hentDigisosSoker(id) } returns
                """{"type":"no.nav.digisos.digisos.soker.v1","sak":{"soker":{"hendelser":[{"type":"dokumentasjonkrav","hendelsestidspunkt":"2026-01-01T10:00:00Z","dokumentasjonkravreferanse":"krav-1","tittel":"T","status":"RELEVANT"}]}}}"""
            val json = slot<String>()
            coEvery { fiks.oppdaterSak(id, capture(json)) } returns Unit
            val vedlegg = listOf(EttersendtVedlegg("T", null, "LastetOpp", "dokumentasjonkrav", "krav-1", 1))

            service.registrerEttersendelse(id, meldingId, "ref", vedlegg)

            val hendelser = objectMapper.readTree(json.captured).path("sak").path("soker").path("hendelser")
            hendelser.size() shouldBe 2
            hendelser.path(1).path("status").asText() shouldBe "OPPFYLT"
            coVerify {
                fiks.oppdaterSak(id, json.captured)
                repository.oppdaterDigisosSoker(id, json.captured)
            }
            verify { ettersendelser.lagre(id, meldingId, "ref", vedlegg) }
        }
}
