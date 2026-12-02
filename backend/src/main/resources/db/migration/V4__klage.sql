CREATE TABLE klage
(
    klage_id               UUID PRIMARY KEY,
    digisos_id             UUID        NOT NULL REFERENCES sak (digisos_id),
    fiks_io_melding_id     UUID        NOT NULL,
    vedtak_referanse       TEXT,
    vedtak_filreferanse_id TEXT,
    innsendingstidspunkt   TEXT,
    klage_tekst            TEXT,
    klage_json             JSONB       NOT NULL,
    mottatt                TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX klage_digisos_id_idx ON klage (digisos_id);
