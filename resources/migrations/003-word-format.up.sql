-- Same rule as chilli-sintagma.combo-format (one word): keep them in sync.
ALTER TABLE nouns ADD CONSTRAINT nouns_word_format CHECK (
  word ~ '^[[:alpha:]]+([''-][[:alpha:]]+)*$'
  AND word = lower(word)
  AND word IS NFC NORMALIZED);
--;;
ALTER TABLE adjective_forms ADD CONSTRAINT adjective_forms_word_format CHECK (
  word ~ '^[[:alpha:]]+([''-][[:alpha:]]+)*$'
  AND word = lower(word)
  AND word IS NFC NORMALIZED);
