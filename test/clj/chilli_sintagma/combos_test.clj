(ns chilli-sintagma.combos-test
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is testing use-fixtures]]
            [chilli-sintagma.combos :as combos]
            [chilli-sintagma.test-db :as test-db]))

(use-fixtures :once test-db/with-test-db)

(def ^:private allowed-en
  "Every en_us combo the seed allows: \"any\" adjectives with both nouns, the others with one."
  #{"red chilli" "red peppers" "hot chilli" "hot peppers" "tiny chilli" "many peppers"})

(defn- random-combos [language amount]
  (combos/random-combos test-db/*ds* language amount))

(defn- words [combo]
  (str/split combo #" "))

(deftest random-combos-test
  (testing "returns the requested amount"
    (is (= 2 (count (random-combos "en_us" 2)))))
  (testing "each adjective is used once, so at most one combo per adjective"
    (is (= #{"red" "hot" "tiny" "many"}
           (set (map (comp first words) (random-combos "en_us" combos/max-combo-amount))))))
  (testing "only number-matching combos in the requested language"
    (dotimes [_ 20]                       ; random, so repeat
      (is (every? allowed-en (random-combos "en_us" 4)))))
  (testing "other languages"
    (is (= ["picante chile"] (random-combos "es" 1)))))
