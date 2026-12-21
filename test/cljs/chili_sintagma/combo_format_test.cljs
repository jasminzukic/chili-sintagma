(ns chili-sintagma.combo-format-test
  (:require [cljs.test :refer [deftest is testing]]
            [chili-sintagma.combo-format :as combo-format]))

(deftest words-test
  (is (= ["red" "dog"] (combo-format/words "red dog")))
  (testing "a hyphen or an apostrophe stays inside its word"
    (is (= ["dog-friendly" "world"] (combo-format/words "dog-friendly world")))
    (is (= ["l'eau" "froide"] (combo-format/words "l'eau froide")))))

(deftest normalize-test
  (is (= "red dog" (combo-format/normalize "  Red \t DOG ")))
  (is (= "l'eau froide" (combo-format/normalize "L’eau froide")))
  (testing "decomposed accents are composed (NFC)"
    (is (= "caf\u00e9 noir" (combo-format/normalize "cafe\u0301 noir")))))

(deftest valid-test
  (testing "valid"
    (doseq [s ["red dog"
               "well-known dog"
               "l'eau froide"
               "caf\u00e9 noir"]]
      (is (combo-format/valid? s) s)))
  (testing "invalid"
    (doseq [s [nil
               2137
               ""
               "dog"
               "very red dog"
               "red  dog"
               " red dog"
               "Red dog"
               "red d0g"
               "red -dog"
               "red dog-"
               "well--known dog"
               "red-'dog dog"
               "l’eau froide"
               "cafe\u0301 noir"]]
      (is (not (combo-format/valid? s)) (pr-str s)))))
