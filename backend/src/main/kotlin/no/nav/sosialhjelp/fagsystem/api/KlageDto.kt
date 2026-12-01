package no.nav.sosialhjelp.fagsystem.api

import no.nav.sosialhjelp.fagsystem.db.Klage

data class KlageDto(
    val klageId: String,
    val vedtakReferanse: String?,
    val vedtakFilreferanseId: String?,
    val innsendingstidspunkt: String?,
    val mottatt: String,
    val klageTekst: String?,
) {
    companion object {
        fun fra(klage: Klage) =
            KlageDto(
                klageId = klage.klageId.toString(),
                vedtakReferanse = klage.vedtakReferanse,
                vedtakFilreferanseId = klage.vedtakFilreferanseId,
                innsendingstidspunkt = klage.innsendingstidspunkt,
                mottatt = klage.mottatt.toInstant().toString(),
                klageTekst = klage.klageTekst,
            )
    }
}
