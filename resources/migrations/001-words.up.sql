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
  UNIQUE (language, word, features),
  -- Same rule as chilli-sintagma.combo-format (one word): keep them in sync.
  CONSTRAINT nouns_word_format CHECK (
    word ~ '^[[:alpha:]]+([''-][[:alpha:]]+)*$'
    AND word = lower(word)
    AND word IS NFC NORMALIZED)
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
  UNIQUE (adjective_id, word, requires),
  -- Same rule as chilli-sintagma.combo-format (one word): keep them in sync.
  CONSTRAINT adjective_forms_word_format CHECK (
    word ~ '^[[:alpha:]]+([''-][[:alpha:]]+)*$'
    AND word = lower(word)
    AND word IS NFC NORMALIZED)
);
--;;
CREATE INDEX adjective_forms_adjective_id_idx ON adjective_forms (adjective_id);
--;;
CREATE FUNCTION check_features() RETURNS trigger AS $$
DECLARE
  lang  text;
  feats jsonb;
  bad   text;
BEGIN
  IF TG_TABLE_NAME = 'nouns' THEN
    lang  := NEW.language;
    feats := NEW.features;
  ELSE
    SELECT language INTO lang FROM adjectives WHERE id = NEW.adjective_id;
    feats := NEW.requires;
  END IF;
  IF jsonb_typeof(feats) <> 'object' THEN
    RAISE EXCEPTION 'Features must be a JSON object, got %', feats;
  END IF;
  SELECT string_agg(format('%s: %s', f.key, f.value), ', ') INTO bad
  FROM jsonb_each(feats) AS f
  WHERE NOT EXISTS (SELECT 1 FROM language_features lf
                    WHERE lf.language = lang
                      AND lf.feature  = f.key
                      AND lf.value    = f.value);
  IF bad IS NOT NULL THEN
    RAISE EXCEPTION 'Features not allowed in language %: %', lang, bad;
  END IF;
  RETURN NEW;
END
$$ LANGUAGE plpgsql
-- pg_dump scripts empty search_path, and restoring them fires this trigger
SET search_path = public;
--;;
CREATE TRIGGER nouns_check_features
  BEFORE INSERT OR UPDATE OF language, features ON nouns
  FOR EACH ROW EXECUTE FUNCTION check_features();
--;;
CREATE TRIGGER adjective_forms_check_features
  BEFORE INSERT OR UPDATE OF adjective_id, requires ON adjective_forms
  FOR EACH ROW EXECUTE FUNCTION check_features();
