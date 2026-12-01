package no.nav.sosialhjelp.fagsystem.fiks

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipInputStream

internal data class FiksIoInnhold(
    val digisosId: UUID?,
    val eksternRef: String?,
    val sokerFnr: String?,
    val vedlegg: List<EttersendtVedlegg>?,
    val klage: JsonNode? = null,
)

internal const val MAKS_JSON_BYTES = 1_048_576

/**
 * Henter feltene over fra JSON-filene i meldingen: metadatafilen gir digisosId og eksternRef,
 * soknad.json gir fnr og vedlegg.json gir vedleggene.
 */
internal fun lesFiksIoInnhold(zip: ZipInputStream, objectMapper: ObjectMapper): FiksIoInnhold {
    val jsonFiler = lesJsonFiler(zip, objectMapper)
    val metadata = jsonFiler.firstOrNull { it.hasNonNull("digisosId") && !it.has("klageId") }
    return FiksIoInnhold(
        digisosId = metadata?.let { UUID.fromString(it.path("digisosId").asText()) },
        eksternRef = metadata?.path("eksternRef")?.asText(null),
        sokerFnr = jsonFiler.firstNotNullOfOrNull(::lesSokerFnr),
        vedlegg = jsonFiler.firstOrNull { it.path("vedlegg").isArray }?.let(EttersendtVedlegg::fraVedleggJson),
        klage = jsonFiler.firstOrNull { it.has("klageId") && it.has("vedtakReferanse") },
    )
}

/**
 * Leser JSON-filene i meldingen (maks MAKS_JSON_BYTES hver). Andre filer leses ut uten å se på innholdet.
 * Strømmen må leses helt ut, ellers feiler skrivetråden i fiks-io-klienten med "Pipe closed".
 */
private fun lesJsonFiler(zip: ZipInputStream, objectMapper: ObjectMapper): List<JsonNode> {
    val jsonFiler = mutableListOf<JsonNode>()
    zip.use {
        while (true) {
            val entry = zip.nextEntry ?: break
            val bytes = if (entry.name.endsWith(".json")) zip.readNBytes(MAKS_JSON_BYTES + 1) else null
            zip.transferTo(OutputStream.nullOutputStream())
            if (bytes == null || bytes.size > MAKS_JSON_BYTES) continue
            runCatching { objectMapper.readTree(bytes) }.getOrNull()?.let(jsonFiler::add)
        }
    }
    return jsonFiler
}

/**
 * Beskriver formen på en ukjent melding uten verdier: JSON-filnavn med nøkler to nivåer ned,
 * og antall andre filer per filendelse. Andre filnavn logges ikke, siden de kan inneholde personopplysninger.
 */
internal fun beskrivZipStruktur(zip: ZipInputStream, objectMapper: ObjectMapper): String {
    val jsonFiler = mutableListOf<String>()
    val andreFiler = mutableMapOf<String, Int>()
    zip.use {
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.name.endsWith(".json")) {
                val bytes = zip.readNBytes(MAKS_JSON_BYTES + 1)
                val nokler =
                    bytes.takeIf { it.size <= MAKS_JSON_BYTES }
                        ?.let { runCatching { objectMapper.readTree(it) }.getOrNull() }
                        ?.let(::nokler)
                jsonFiler += "${entry.name.substringAfterLast('/')}=${nokler ?: "<ikke lesbar>"}"
            } else {
                val endelse = entry.name.substringAfterLast('.', "").lowercase().take(10)
                andreFiler.merge(endelse, 1, Int::plus)
            }
            zip.transferTo(OutputStream.nullOutputStream())
        }
    }
    return "jsonFiler=$jsonFiler andreFiler=$andreFiler"
}

private fun nokler(node: JsonNode): List<String> =
    node.properties().flatMap { (navn, verdi) ->
        if (verdi.isObject) listOf(navn) + verdi.properties().map { "$navn.${it.key}" } else listOf(navn)
    }

internal fun lesSokerFnr(node: JsonNode): String? =
    node.path("data")
        .path("personalia")
        .path("personIdentifikator")
        .path("verdi")
        .asText(null)
        ?.takeIf { it.matches(Regex("^[0-9]{11}$")) }
