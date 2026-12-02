package no.nav.sosialhjelp.fagsystem

import com.fasterxml.jackson.databind.ObjectMapper
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import no.nav.sosialhjelp.fagsystem.db.Database
import no.nav.sosialhjelp.fagsystem.db.KlageRepository
import no.nav.sosialhjelp.fagsystem.db.SakRepository
import no.nav.sosialhjelp.fagsystem.fiks.KlageInnhold
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.BeforeAll
import org.testcontainers.DockerClientFactory
import org.testcontainers.postgresql.PostgreSQLContainer
import java.util.UUID
import kotlin.test.Test

class KlageRepositoryTest {
    companion object {
        private var postgres: PostgreSQLContainer? = null
        private lateinit var sakRepository: SakRepository
        private lateinit var repository: KlageRepository

        @JvmStatic
        @BeforeAll
        fun setup() {
            assumeTrue(runCatching { DockerClientFactory.instance().isDockerAvailable }.getOrDefault(false), "Docker mangler")
            postgres = PostgreSQLContainer("postgres:17-alpine").also { it.start() }
            val ds = Database.dataSource(DatabaseConfig(postgres!!.jdbcUrl, postgres!!.username, postgres!!.password))
            Database.migrate(ds)
            sakRepository = SakRepository(ds)
            repository = KlageRepository(ds)
        }

        @JvmStatic
        @AfterAll
        fun teardown() {
            postgres?.stop()
        }
    }

    @Test
    fun `lagrer klage idempotent og henter for sak`() {
        val digisosId = UUID.randomUUID()
        sakRepository.lagreOpprettet(digisosId, UUID.randomUUID())
        val klage =
            KlageInnhold(
                klageId = UUID.randomUUID(),
                digisosId = digisosId,
                vedtakReferanse = "vedtak-1",
                vedtakFilreferanseId = "fil-1",
                innsendingstidspunkt = "2026-12-01T11:08:00Z",
                klageTekst = "Uenig",
                klageJson = ObjectMapper().createObjectNode(),
            )

        repository.lagre(klage, UUID.randomUUID(), """{"klageId":"x"}""") shouldBe true
        repository.lagre(klage, UUID.randomUUID(), """{"klageId":"x"}""") shouldBe false

        val lagret = repository.hentForSak(digisosId)
        lagret shouldHaveSize 1
        lagret[0].klageId shouldBe klage.klageId
        lagret[0].vedtakReferanse shouldBe "vedtak-1"
        lagret[0].klageTekst shouldBe "Uenig"
    }
}
