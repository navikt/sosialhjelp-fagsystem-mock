import {
  Box,
  Button,
  Detail,
  HStack,
  Tag,
  VStack,
} from "@navikt/ds-react";
import { FiksSak } from "../../../redux/types";
import { formaterTidspunkt, SorteringsFelt } from "./soknadsListeUtils";
import styles from "./soknadsOversikt.module.css";

interface FiksSakRadProps {
  sak: FiksSak;
  sorteringsFelt: SorteringsFelt;
  erAktiv: boolean;
  onClick: () => void;
}

const FiksSakRad = ({
  sak,
  sorteringsFelt,
  erAktiv,
  onClick,
}: FiksSakRadProps) => {
  const kilde =
    sak.kilde === "FIKS_IO"
      ? "Mottatt"
      : sak.kilde === "OPPRETTET"
        ? "Opprettet"
        : "Ukjent";

  return (
    <Box
      as="li"
      width="100%"
      padding="space-4"
      borderRadius="4"
      borderWidth={erAktiv ? "0 0 0 4" : undefined}
      borderColor={erAktiv ? "accent" : undefined}
      background={erAktiv ? "accent-soft" : undefined}
    >
      <Button
        type="button"
        size="small"
        variant="tertiary-neutral"
        className={styles.soknad_button}
        style={{ width: "100%", justifyContent: "flex-start", whiteSpace: "normal" }}
        aria-current={erAktiv ? "true" : undefined}
        onClick={onClick}
      >
        <VStack gap="space-4" align="start" width="100%">
          <span style={{ overflowWrap: "anywhere" }}>{sak.fiksDigisosId}</span>
          <Detail>{sak.fnr ?? "Uten fnr"}</Detail>
          <HStack gap="space-8" align="center" wrap>
            <Tag size="xsmall" variant="neutral">
              {kilde}
            </Tag>
            <Detail>{formaterTidspunkt(sak[sorteringsFelt])}</Detail>
          </HStack>
        </VStack>
      </Button>
    </Box>
  );
};

export default FiksSakRad;
