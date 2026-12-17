import React, { useState } from "react";
import { RootState } from "../../../store";
import { useDispatch, shallowEqual, useSelector } from "react-redux";
import { FsSoknad } from "../../../redux/types";
import {
  hentFiksSaker,
  hentFsSoknadFraFiksEllerOpprettNy,
} from "../../../redux/actions";
import {
  FIKSDIGISOSID_URL_PARAM,
  SET_AKTIV_SOKNAD,
} from "../../../redux/reducer";
import {
  Button,
  Checkbox,
  Heading,
  Box,
  TextField,
} from "@navikt/ds-react";
import globals from "../../../app/globals.module.css";
import styles from "./soknadsOversikt.module.css";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import FiksSakListe from "./FiksSakListe";

const SoknadsOversiktPanel = () => {
  const { model, soknader, aktivSoknad } = useSelector(
    (state: RootState) => ({
      soknader: state.model.soknader,
      aktivSoknad: state.model.aktivSoknad,
      model: state.model,
    }),
    shallowEqual,
  );
  const dispatch = useDispatch();
  const [fiksDigisosId, setFiksDigisosId] = useState("");
  const [papirSoknad, setPapirSoknad] = useState(false);
  const searchParams = useSearchParams();
  const router = useRouter();
  const pathname = usePathname();
  const erFiksModus = model.proxyInfo?.target === "fiks";
  const onSoknadClick = (fiksDigisosId: string) => {
    const urlParams = new URLSearchParams(Array.from(searchParams.entries()));
    urlParams.set(FIKSDIGISOSID_URL_PARAM, fiksDigisosId.trim());

    const search = urlParams.toString();
    const query = search ? `?${search}` : "";

    router.push(`${pathname}${query}`);
    dispatch(SET_AKTIV_SOKNAD(fiksDigisosId.trim()));
  };

  const onHentSoknadClick = () => {
    if (
      fiksDigisosId.length !== 0 &&
      !model.soknader.find((soknad) => soknad.fiksDigisosId === fiksDigisosId)
    ) {
      hentFsSoknadFraFiksEllerOpprettNy(
        fiksDigisosId,
        dispatch,
        model.fnr,
      );
      if (
        erFiksModus &&
        !model.fiksSaker.some((sak) => sak.fiksDigisosId === fiksDigisosId)
      ) {
        hentFiksSaker(dispatch);
      }
    } else if (
      fiksDigisosId.length !== 0 &&
      model.soknader.find((soknad) => soknad.fiksDigisosId === fiksDigisosId)
    ) {
      dispatch(SET_AKTIV_SOKNAD(fiksDigisosId));
    } else {
      hentFsSoknadFraFiksEllerOpprettNy(
        "001",
        dispatch,
        model.fnr,
        papirSoknad,
      );
    }
    setFiksDigisosId("");
  };

  return (
    <Box className={`${globals.panel} ${styles.soknad_oversikt}`}>
      <Heading level="3" size="medium">
        Søknadvelger
      </Heading>
      {!erFiksModus && (
        <ul className={styles.soknadliste}>
          {soknader.map((soknad: FsSoknad, index: number) => {
            return (
              <li
                id={"soknad_" + index}
                key={"SoknadItem: " + soknad.fiksDigisosId}
                className={
                  soknad.fiksDigisosId === aktivSoknad ? styles.valgtSoknad : ""
                }
              >
                <Button
                  size="small"
                  variant="tertiary-neutral"
                  className={styles.soknad_button}
                  onClick={() => onSoknadClick(soknad.fiksDigisosId)}
                >
                  <>{soknad.fiksDigisosId}</>
                </Button>
              </li>
            );
          })}
        </ul>
      )}
      {erFiksModus && (
        <>
          <Heading level="4" size="small">
            Saker i Fiks
          </Heading>
          <FiksSakListe
            saker={model.fiksSaker}
            aktivSoknad={aktivSoknad}
            onSakClick={(sakId) => {
              if (!soknader.some((soknad) => soknad.fiksDigisosId === sakId)) {
                hentFsSoknadFraFiksEllerOpprettNy(sakId, dispatch, model.fnr);
              }
              onSoknadClick(sakId);
            }}
          />
        </>
      )}
      <TextField
        id="ny_soknad_input"
        label="FiksDigisosId"
        value={fiksDigisosId}
        onChange={(evt) => setFiksDigisosId(evt.target.value.trim())}
        autoComplete="off"
      />
      <Checkbox
        onChange={() => setPapirSoknad((prev) => !prev)}
        value={papirSoknad}
      >
        Opprett som papirsøknad
      </Checkbox>
      <Button
        variant="secondary-neutral"
        onClick={onHentSoknadClick}
        size="small"
      >
        Hent / Opprett
      </Button>
    </Box>
  );
};

export default SoknadsOversiktPanel;
