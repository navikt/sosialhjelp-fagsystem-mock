package no.nav.sosialhjelp.fagsystem.fiks

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ObjectNode
import java.util.UUID

internal const val MAKS_KLAGETEKST = 2000

data class KlageInnhold(
    val klageId: UUID,
    val digisosId: UUID,
    val vedtakReferanse: String?,
    val vedtakFilreferanseId: String?,
    val innsendingstidspunkt: String?,
    val klageTekst: String?,
    val klageJson: JsonNode,
)

internal fun lesKlage(node: JsonNode): KlageInnhold =
    KlageInnhold(
        klageId = UUID.fromString(node.path("klageId").asText(null) ?: throw IllegalArgumentException("Mangler klageId")),
        digisosId = UUID.fromString(node.path("digisosId").asText(null) ?: throw IllegalArgumentException("Mangler digisosId")),
        vedtakReferanse = node.path("vedtakReferanse").path("referanse").asText(null),
        vedtakFilreferanseId = node.path("vedtakReferanse").path("filreferanseId").asText(null),
        innsendingstidspunkt = node.path("innsendingstidspunkt").asText(null),
        klageTekst = node.path("begrunnelse").path("klageTekst").asText(null)?.take(MAKS_KLAGETEKST),
        klageJson = node.deepCopy<JsonNode>().also { (it as? ObjectNode)?.remove(listOf("personIdentifikator", "navn")) },
    )
