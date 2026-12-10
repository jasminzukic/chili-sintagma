CREATE TABLE combo_stats (
  language     text    NOT NULL REFERENCES languages (code),
  first_word   text    NOT NULL,          -- in text order: 'red' in 'red dog'
  second_word  text    NOT NULL,
  round_type   text    NOT NULL,          -- round :id from rounds.cljc (e.g. 'verbal')
  times_played integer NOT NULL DEFAULT 0 CHECK (times_played >= 0),  -- rounds played with it
  total_ms     bigint  NOT NULL DEFAULT 0 CHECK (total_ms >= 0),
  skips        integer NOT NULL DEFAULT 0 CHECK (skips >= 0),
  PRIMARY KEY (language, first_word, second_word, round_type)
);
