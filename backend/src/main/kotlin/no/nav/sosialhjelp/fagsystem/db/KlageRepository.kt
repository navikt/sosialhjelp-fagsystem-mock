package no.nav.sosialhjelp.fagsystem.db

import kotliquery.Row
import kotliquery.queryOf
import kotliquery.sessionOf
import no.nav.sosialhjelp.fagsystem.fiks.KlageInnhold
import java.time.OffsetDateTime
import java.util.UUID
import javax.sql.DataSource

data class Klage(
    val klageId: UUID,
    val digisosId: UUID,
    val vedtakReferanse: String?,
    val vedtakFilreferanseId: String?,
    val innsendingstidspunkt: String?,
    val klageTekst: String?,
    val mottatt: OffsetDateTime,
)

class KlageRepository(private val dataSource: DataSource) {
    fun lagre(klage: KlageInnhold, meldingId: UUID, klageJson: String): Boolean =
        sessionOf(dataSource).use { session ->
            session.run(
                queryOf(
                    """
                    INSERT INTO klage (
                        klage_id, digisos_id, fiks_io_melding_id, vedtak_referanse,
                        vedtak_filreferanse_id, innsendingstidspunkt, klage_tekst, klage_json
                    ) VALUES (
                        :klageId, :digisosId, :meldingId, :vedtakReferanse,
                        :vedtakFilreferanseId, :innsendingstidspunkt, :klageTekst, CAST(:klageJson AS jsonb)
                    )
                    ON CONFLICT (klage_id) DO NOTHING
                    """.trimIndent(),
                    mapOf(
                        "klageId" to klage.klageId,
                        "digisosId" to klage.digisosId,
                        "meldingId" to meldingId,
                        "vedtakReferanse" to klage.vedtakReferanse,
                        "vedtakFilreferanseId" to klage.vedtakFilreferanseId,
                        "innsendingstidspunkt" to klage.innsendingstidspunkt,
                        "klageTekst" to klage.klageTekst,
                        "klageJson" to klageJson,
                    ),
                ).asUpdate,
            ) == 1
        }

    fun hentForSak(digisosId: UUID): List<Klage> =
        sessionOf(dataSource).use { session ->
            session.run(
                queryOf(
                    """
                    SELECT klage_id, digisos_id, vedtak_referanse, vedtak_filreferanse_id,
                           innsendingstidspunkt, klage_tekst, mottatt
                    FROM klage
                    WHERE digisos_id = :digisosId
                    ORDER BY mottatt
                    """.trimIndent(),
                    mapOf("digisosId" to digisosId),
                ).map(::toKlage).asList,
            )
        }

    private fun toKlage(row: Row) =
        Klage(
            klageId = row.uuid("klage_id"),
            digisosId = row.uuid("digisos_id"),
            vedtakReferanse = row.stringOrNull("vedtak_referanse"),
            vedtakFilreferanseId = row.stringOrNull("vedtak_filreferanse_id"),
            innsendingstidspunkt = row.stringOrNull("innsendingstidspunkt"),
            klageTekst = row.stringOrNull("klage_tekst"),
            mottatt = row.offsetDateTime("mottatt"),
        )
}
