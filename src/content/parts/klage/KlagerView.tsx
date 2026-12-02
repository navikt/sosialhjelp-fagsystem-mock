import React, { useCallback, useEffect, useState } from "react";
import { useSelector } from "react-redux";
import { BodyLong, Box, Detail, Heading, VStack } from "@navikt/ds-react";
import { RootState } from "../../../store";
import { proxyUrl } from "../../../redux/reducer";
import globals from "../../../app/globals.module.css";
import { FsSoknad } from "../../../redux/types";
import {
  HendelseType,
  SaksStatus,
  Utfall,
  VedtakFattet,
} from "../../../types/hendelseTypes";

interface Klage {
  klageId: string;
  vedtakReferanse: string | null;
  vedtakFilreferanseId: string | null;
  innsendingstidspunkt: string | null;
  mottatt: string;
  klageTekst: string | null;
}

const formaterTidspunkt = (tidspunkt: string | null) =>
  tidspunkt ? new Date(tidspunkt).toLocaleString("nb-NO") : "ukjent";

const utfallTekst: Record<Utfall, string> = {
  [Utfall.INNVILGET]: "Innvilget",
  [Utfall.DELVIS_INNVILGET]: "Delvis innvilget",
  [Utfall.AVSLATT]: "Avslått",
  [Utfall.AVVIST]: "Avvist",
};

const beskrivVedtak = (soknad: FsSoknad, klage: Klage): string => {
  const hendelser = soknad.fiksDigisosSokerJson.sak.soker.hendelser;
  const vedtak = [...hendelser]
    .reverse()
    .find(
      (h): h is VedtakFattet =>
        h.type === HendelseType.VedtakFattet &&
        h.vedtaksfil.referanse.id === klage.vedtakFilreferanseId,
    );
  if (!vedtak)
    return `ukjent vedtak (ref. ${klage.vedtakReferanse ?? "mangler"})`;
  const tittel = hendelser
    .filter(
      (h): h is SaksStatus =>
        h.type === HendelseType.SaksStatus &&
        h.referanse === vedtak.saksreferanse,
    )
    .reduce<string | null>((siste, h) => h.tittel ?? siste, null);
  const utfall = vedtak.utfall ? utfallTekst[vedtak.utfall] : "Uten utfall";
  return `${utfall}, ${tittel ?? "sak uten tittel"} (fattet ${formaterTidspunkt(vedtak.hendelsestidspunkt)})`;
};

/** Klager mottatt fra Fiks IO for søknaden. Hentes på nytt når vinduet får fokus. */
const KlagerView = ({ soknad }: { soknad: FsSoknad }) => {
  const fiksDigisosId = soknad.fiksDigisosId;
  const target = useSelector(
    (state: RootState) => state.model.proxyInfo?.target,
  );
  const [klager, setKlager] = useState<Klage[]>([]);

  const get = useCallback(() => {
    fetch(proxyUrl(`digisosapi/${encodeURIComponent(fiksDigisosId)}/klager`))
      .then((res) => (res.ok ? res.json() : []))
      .then(setKlager)
      .catch(() => setKlager([]));
  }, [fiksDigisosId]);

  useEffect(() => {
    if (target !== "fiks") return;
    get();
    window.addEventListener("focus", get);
    return () => window.removeEventListener("focus", get);
  }, [get, target]);

  if (target !== "fiks" || klager.length === 0) return null;

  return (
    <Box className={globals.panel}>
      <Heading level="2" size="medium" spacing>
        Klager
      </Heading>
      <VStack gap="space-16">
        {klager.map((klage) => (
          <div key={klage.klageId}>
            <Heading level="3" size="small">
              Klage på vedtak: {beskrivVedtak(soknad, klage)}
            </Heading>
            <Detail>
              Sendt {formaterTidspunkt(klage.innsendingstidspunkt)}, mottatt{" "}
              {formaterTidspunkt(klage.mottatt)}
            </Detail>
            <BodyLong
              style={{
                whiteSpace: "pre-wrap",
                maxHeight: "15rem",
                overflowY: "auto",
              }}
              tabIndex={0}
            >
              {klage.klageTekst?.replace(/\n{3,}/g, "\n\n") ??
                "Ingen begrunnelse"}
            </BodyLong>
          </div>
        ))}
      </VStack>
    </Box>
  );
};

export default KlagerView;
