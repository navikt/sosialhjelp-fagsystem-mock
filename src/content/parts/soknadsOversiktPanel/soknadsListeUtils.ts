import dayjs from "dayjs";
import { FiksSak } from "../../../redux/types";

export type SorteringsFelt = "opprettet" | "oppdatert";

export const sorterFiksSaker = (
  saker: FiksSak[],
  sorteringsFelt: SorteringsFelt,
): FiksSak[] =>
  [...saker].sort(
    (a, b) =>
      (Date.parse(b[sorteringsFelt]) || 0) -
      (Date.parse(a[sorteringsFelt]) || 0),
  );

export const hentUnikeFnr = (
  saker: FiksSak[],
): { fnr: string; antall: number }[] => {
  const antallPerFnr = new Map<string, number>();

  for (const sak of saker) {
    const fnr = sak.fnr?.trim();
    if (fnr) antallPerFnr.set(fnr, (antallPerFnr.get(fnr) ?? 0) + 1);
  }

  return [...antallPerFnr.entries()]
    .map(([fnr, antall]) => ({ fnr, antall }))
    .sort((a, b) => b.antall - a.antall || a.fnr.localeCompare(b.fnr));
};

export const paginerSaker = <T,>(
  saker: T[],
  side: number,
  sideStorrelse: number,
): { elementer: T[]; antallSider: number; gyldigSide: number } => {
  const antallSider = Math.max(1, Math.ceil(saker.length / sideStorrelse));
  const gyldigSide = Math.min(Math.max(side, 1), antallSider);
  const start = (gyldigSide - 1) * sideStorrelse;

  return {
    elementer: saker.slice(start, start + sideStorrelse),
    antallSider,
    gyldigSide,
  };
};

export const formaterTidspunkt = (iso: string): string => {
  const tidspunkt = dayjs(iso);
  return tidspunkt.isValid() ? tidspunkt.format("DD.MM.YYYY HH:mm") : "Ukjent dato";
};

