(ns chili-sintagma.combo-format
  (:require [clojure.string :as str]))

(defn words [combo]
  (str/split combo #" "))

;; two words; a hyphen or an apostrophe may join letters inside a word
(def ^:private combo-re
  #"(?u)\p{L}+(?:['-]\p{L}+)* \p{L}+(?:['-]\p{L}+)*")

(defn- lower-case [s]
  #?(:clj  (.toLowerCase ^String s java.util.Locale/ROOT) ; ROOT: no Turkish dotless i
     :cljs (str/lower-case s)))

(defn- nfc [s]
  #?(:clj  (java.text.Normalizer/normalize s java.text.Normalizer$Form/NFC)
     :cljs (.normalize s "NFC")))

(defn normalize
  [s]
  (-> s
      str/trim
      (str/replace #"\s+" " ")
      (str/replace "’" "'")
      lower-case
      nfc))

(defn valid?
  "True when `s` is a syntagma as stored: already `normalize`d, and two
  words of letters separated by one space, where a hyphen or an apostrophe
  may join letters inside a word (\"well-known dog\", \"l'eau froide\")."
  [s]
  (boolean (and (string? s)
                (= s (normalize s))
                (re-matches combo-re s))))
