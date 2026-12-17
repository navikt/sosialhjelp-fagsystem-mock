import { useState } from "react";
import {
  Detail,
  Pagination,
  ToggleGroup,
  UNSAFE_Combobox,
  VStack,
} from "@navikt/ds-react";
import { FiksSak } from "../../../redux/types";
import FiksSakRad from "./FiksSakRad";
import {
  hentUnikeFnr,
  paginerSaker,
  sorterFiksSaker,
  SorteringsFelt,
} from "./soknadsListeUtils";
import styles from "./soknadsOversikt.module.css";

const SIDE_STORRELSE = 10;

interface FiksSakListeProps {
  saker: FiksSak[];
  aktivSoknad: string;
  onSakClick: (fiksDigisosId: string) => void;
}

const FiksSakListe = ({
  saker,
  aktivSoknad,
  onSakClick,
}: FiksSakListeProps) => {
  const [sorteringsFelt, setSorteringsFelt] =
    useState<SorteringsFelt>("opprettet");
  const [valgtFnr, setValgtFnr] = useState<string | null>(null);
  const [side, setSide] = useState(1);
  const filtrerteSaker = sorterFiksSaker(
    valgtFnr
      ? saker.filter((sak) => sak.fnr?.trim() === valgtFnr)
      : saker,
    sorteringsFelt,
  );
  const paginerteSaker = paginerSaker(filtrerteSaker, side, SIDE_STORRELSE);
  const fnrOptions = hentUnikeFnr(saker).map((valg) => ({
    label: `${valg.fnr} (${valg.antall})`,
    value: valg.fnr,
  }));
  const statusTekst =
    valgtFnr !== null
      ? `Viser ${filtrerteSaker.length} av ${saker.length} saker`
      : `Viser ${saker.length} saker`;
  const sorteringTekst = sorteringsFelt === "opprettet" ? "nyest" : "sist oppdatert";

  return (
    <>
      <VStack gap="space-8" width="100%">
        <ToggleGroup
          size="small"
          label="Sorter etter"
          value={sorteringsFelt}
          onChange={(value) => {
            setSorteringsFelt(value as SorteringsFelt);
            setSide(1);
          }}
        >
          <ToggleGroup.Item value="opprettet" label="Nyest" />
          <ToggleGroup.Item value="oppdatert" label="Sist oppdatert" />
        </ToggleGroup>
        <UNSAFE_Combobox
          label="Filtrer på fødselsnummer"
          size="small"
          options={fnrOptions}
          isMultiSelect={false}
          selectedOptions={valgtFnr ? [valgtFnr] : []}
          onToggleSelected={(fnr, isSelected) => {
            setValgtFnr(isSelected ? fnr : null);
            setSide(1);
          }}
        />
      </VStack>

      <Detail textColor="subtle">
        {`${statusTekst}, sortert etter ${sorteringTekst}`}
      </Detail>

      {paginerteSaker.elementer.length === 0 ? (
        <Detail textColor="subtle">Ingen saker.</Detail>
      ) : (
        <VStack as="ul" gap="space-8" className={styles.soknadliste}>
          {paginerteSaker.elementer.map((sak) => (
            <FiksSakRad
              key={sak.fiksDigisosId}
              sak={sak}
              sorteringsFelt={sorteringsFelt}
              erAktiv={sak.fiksDigisosId === aktivSoknad}
              onClick={() => onSakClick(sak.fiksDigisosId)}
            />
          ))}
        </VStack>
      )}

      {paginerteSaker.antallSider > 1 && (
        <Pagination
          size="small"
          page={paginerteSaker.gyldigSide}
          count={paginerteSaker.antallSider}
          onPageChange={setSide}
          siblingCount={0}
          boundaryCount={1}
          srHeading={{ tag: "h5", text: "Sider i søknadslisten" }}
        />
      )}
    </>
  );
};

export default FiksSakListe;
