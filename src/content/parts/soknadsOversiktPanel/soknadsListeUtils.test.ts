import { describe, expect, it } from "vitest";
import { FiksSak } from "../../../redux/types";
import {
  formaterTidspunkt,
  hentUnikeFnr,
  paginerSaker,
  sorterFiksSaker,
} from "./soknadsListeUtils";

const lagSak = (
  id: string,
  fnr: string | null,
  opprettet: string,
  oppdatert: string,
  kilde: FiksSak["kilde"] = "FIKS_IO",
): FiksSak => ({ fiksDigisosId: id, fnr, opprettet, oppdatert, kilde });

describe("sorterFiksSaker", () => {
  const saker = [
    lagSak("eldre-opprettet", "1", "2024-01-01T00:00:00", "2024-03-01T00:00:00"),
    lagSak("nyere-opprettet", "2", "2024-02-01T00:00:00", "2024-02-01T00:00:00"),
    lagSak("ugyldig", "3", "ugyldig", ""),
  ];

  it("sorterer synkende på opprettet", () => {
    expect(sorterFiksSaker(saker, "opprettet").map((sak) => sak.fiksDigisosId)).toEqual([
      "nyere-opprettet",
      "eldre-opprettet",
      "ugyldig",
    ]);
  });

  it("sorterer synkende på oppdatert uten å feile på ugyldige datoer", () => {
    expect(sorterFiksSaker(saker, "oppdatert").map((sak) => sak.fiksDigisosId)).toEqual([
      "eldre-opprettet",
      "nyere-opprettet",
      "ugyldig",
    ]);
  });
});

describe("hentUnikeFnr", () => {
  const saker = [
    lagSak("a1", " 111 ", "2024-01-01", "2024-03-01"),
    lagSak("a2", "111", "2024-02-01", "2024-02-02"),
    lagSak("b1", "222", "2024-03-01", "2024-01-01"),
    lagSak("c1", "333", "2024-03-01", "2024-01-01"),
    lagSak("uten-fnr", null, "2024-01-01", "2024-04-01"),
    lagSak("tom-fnr", "", "2024-01-02", "2024-01-02"),
    lagSak("blank-fnr", "   ", "2024-01-02", "2024-01-02"),
  ];

  it("teller trimmede fnr og sorterer på antall og deretter fnr", () => {
    expect(hentUnikeFnr(saker)).toEqual([
      { fnr: "111", antall: 2 },
      { fnr: "222", antall: 1 },
      { fnr: "333", antall: 1 },
    ]);
  });
});

describe("paginerSaker", () => {
  it("gir én tom side når listen er tom", () => {
    expect(paginerSaker([], 1, 10)).toEqual({
      elementer: [],
      antallSider: 1,
      gyldigSide: 1,
    });
  });

  it("returnerer elementene på side 1 og 2", () => {
    const saker = Array.from({ length: 12 }, (_, index) => index + 1);

    expect(paginerSaker(saker, 1, 10)).toEqual({
      elementer: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10],
      antallSider: 2,
      gyldigSide: 1,
    });
    expect(paginerSaker(saker, 2, 10)).toEqual({
      elementer: [11, 12],
      antallSider: 2,
      gyldigSide: 2,
    });
  });

  it("klemmer siden til gyldig område", () => {
    const saker = ["a", "b", "c"];

    expect(paginerSaker(saker, 0, 2)).toMatchObject({
      elementer: ["a", "b"],
      gyldigSide: 1,
    });
    expect(paginerSaker(saker, 5, 2)).toMatchObject({
      elementer: ["c"],
      antallSider: 2,
      gyldigSide: 2,
    });
  });
});

describe("formateringsfunksjoner", () => {
  it("formaterer gyldige datoer og håndterer ugyldige datoer", () => {
    expect(formaterTidspunkt("2024-01-02T03:04:00")).toBe("02.01.2024 03:04");
    expect(formaterTidspunkt("ikke en dato")).toBe("Ukjent dato");
    expect(formaterTidspunkt("")).toBe("Ukjent dato");
  });

});
