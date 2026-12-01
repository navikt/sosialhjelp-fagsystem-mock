import React, { useCallback, useEffect, useState } from "react";
import { useSelector } from "react-redux";
import { BodyLong, Box, Detail, Heading, VStack } from "@navikt/ds-react";
import { RootState } from "../../../store";
import { proxyUrl } from "../../../redux/reducer";
import globals from "../../../app/globals.module.css";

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

/** Klager mottatt fra Fiks IO for søknaden. Hentes på nytt når vinduet får fokus. */
const KlagerView = ({ fiksDigisosId }: { fiksDigisosId: string }) => {
  const target = useSelector((state: RootState) => state.model.proxyInfo?.target);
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
              Klage på vedtak {klage.vedtakReferanse ?? "uten referanse"}
            </Heading>
            <Detail>
              Sendt {formaterTidspunkt(klage.innsendingstidspunkt)}, mottatt{" "}
              {formaterTidspunkt(klage.mottatt)}
            </Detail>
            <BodyLong style={{ whiteSpace: "pre-wrap" }}>
              {klage.klageTekst ?? "Ingen begrunnelse"}
            </BodyLong>
          </div>
        ))}
      </VStack>
    </Box>
  );
};

export default KlagerView;
