CREATE TABLE languages (
  code text PRIMARY KEY,                -- 'en_us', 'es'
  name text NOT NULL                    -- 'English (US)', 'Español'
);
--;;
CREATE TABLE language_features (
  language text  NOT NULL REFERENCES languages (code),
  feature  text  NOT NULL,              -- 'gender', 'number', 'countable'
  value    jsonb NOT NULL,              -- "f", "pl", true
  PRIMARY KEY (language, feature, value)
);
--;;
CREATE TABLE nouns (
  id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  language   text   NOT NULL REFERENCES languages (code),
  word       text   NOT NULL,
  features   jsonb  NOT NULL DEFAULT '{}',
  categories text[] NOT NULL DEFAULT '{basic}',
  UNIQUE (language, word, features)
);
--;;
CREATE INDEX nouns_features_idx ON nouns USING gin (features jsonb_path_ops);
--;;
CREATE TABLE adjectives (
  id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  language   text   NOT NULL REFERENCES languages (code),
  lemma      text   NOT NULL,             -- 'rojo', 'red'
  categories text[] NOT NULL DEFAULT '{basic}',
  UNIQUE (language, lemma)
);
--;;
CREATE TABLE adjective_forms (
  id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  adjective_id bigint NOT NULL REFERENCES adjectives (id) ON DELETE CASCADE,
  word         text   NOT NULL,           -- 'roja'
  requires     jsonb  NOT NULL DEFAULT '{}',  -- {"gender": "f", "number": "sg"}
  position     text   NOT NULL CHECK (position IN ('before', 'after')),
  UNIQUE (adjective_id, word, requires)
);
--;;
CREATE INDEX adjective_forms_adjective_id_idx ON adjective_forms (adjective_id);
