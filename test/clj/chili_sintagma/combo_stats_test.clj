(ns chili-sintagma.combo-stats-test
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [next.jdbc :as jdbc]
            [next.jdbc.result-set :as rs]
            [next.jdbc.transaction :as tx]
            [chili-sintagma.combo-stats :as combo-stats]
            [chili-sintagma.limits :refer [limits]]
            [chili-sintagma.test-db :as test-db]))

(use-fixtures :once test-db/with-test-db)
(use-fixtures :each (fn [test] (binding [tx/*nested-tx* :ignore] (test))))

(defn- stats [ds]
  (jdbc/execute! ds ["SELECT first_word, second_word, round_type, times_played, total_ms, skips
                      FROM combo_stats ORDER BY first_word, second_word, round_type"]
                 {:builder-fn rs/as-unqualified-lower-maps}))

(def ^:private game
  [{:first-word "red" :second-word "dog" :round-type "verbal" :ms 1500 :skips 1}
   {:first-word "red" :second-word "dog" :round-type "charades" :ms 4000 :skips 0}])

(deftest add-stats!-test
  (testing "first game inserts one row per syntagma and round type"
    (jdbc/with-transaction [tx test-db/*ds* {:rollback-only true}]
      (combo-stats/add-stats! tx "en_us" game)
      (is (= [{:first_word "red" :second_word "dog" :round_type "charades"
               :times_played 1 :total_ms 4000 :skips 0}
              {:first_word "red" :second_word "dog" :round_type "verbal"
               :times_played 1 :total_ms 1500 :skips 1}]
             (stats tx)))))
  (testing "later games add to the totals"
    (jdbc/with-transaction [tx test-db/*ds* {:rollback-only true}]
      (combo-stats/add-stats! tx "en_us" game)
      (combo-stats/add-stats! tx "en_us" game)
      (is (= [[2 8000 0] [2 3000 2]]
             (map (juxt :times_played :total_ms :skips) (stats tx))))))
  (testing "word order matters: 'dog red' is another row"
    (jdbc/with-transaction [tx test-db/*ds* {:rollback-only true}]
      (combo-stats/add-stats! tx "en_us" (take 1 game))
      (combo-stats/add-stats! tx "en_us" [(assoc (first game) :first-word "dog" :second-word "red")])
      (is (= 2 (count (stats tx))))))
  (testing "one invalid row saves nothing" ;; use different words than rest of the tests
    (is (thrown? Exception
          (combo-stats/add-stats! test-db/*ds* "en_us"
                                  [{:first-word "blue" :second-word "cat" :round-type "verbal"
                                    :ms 1000 :skips 0}
                                   {:first-word "blue" :second-word "cat" :round-type "charades"
                                    :ms -1 :skips 0}])))
    (is (empty? (stats test-db/*ds*)))))

(def ^:private valid-body
  {:language "en_us"
   :stats [{:combo "red dog" :round "verbal" :ms 1500 :skips 1}
           {:combo "red dog" :round "charades" :ms 4000 :skips 0}
           {:combo "hot chilli" :round "verbal" :ms 900 :skips 0}
           {:combo "hot chilli" :round "charades" :ms 2000 :skips 2}]})

(defn- body-with-combos
  "A valid body with n distinct combos, one round each."
  [n]
  {:language "en_us"
   :stats (vec (for [i (range n)]
                 {:combo (str "red " (apply str (repeat (inc i) "o")))
                  :round "verbal" :ms 1000 :skips 0}))})

(defn- with-combo [body combo]
  (-> body
      (assoc-in [:stats 0 :combo] combo)
      (assoc-in [:stats 1 :combo] combo)))

(deftest check-request-test
  (testing "valid body gives the language and add-stats! rows"
    (let [{:keys [language rows]} (combo-stats/check-request valid-body)]
      (is (= "en_us" language))
      (is (= 4 (count rows)))
      (is (= {:first-word "red" :second-word "dog" :round-type "verbal" :ms 1500 :skips 1}
             (first rows)))))
  (testing "maximum number of combos is valid"
    (is (:rows (combo-stats/check-request
                (body-with-combos (get-in limits [:combo-amount :max]))))))
  (testing "custom words, hyphens and apostrophes are valid combos"
    (doseq [combo ["asdf qwer" "well-known dog" "l'eau froide"]]
      (is (:rows (combo-stats/check-request (with-combo valid-body combo))) combo)))
  (testing "shape failures are :invalid"
    (doseq [[reason bodies]
            {:malformed-language [[1 2]
                                  (assoc valid-body :language 42)]
             :missing-stats      [(assoc valid-body :stats [])
                                  (assoc valid-body :stats "red dog")]
             :malformed-row      [(assoc-in valid-body [:stats 0] "red dog")
                                  (assoc-in valid-body [:stats 0 :combo] 42)
                                  (assoc-in valid-body [:stats 0 :round] 1)
                                  (assoc-in valid-body [:stats 0 :ms] -1)
                                  (assoc-in valid-body [:stats 0 :ms] 1.5)
                                  (assoc-in valid-body [:stats 0 :skips] "1")]
             :duplicate-row      [(update valid-body :stats conj (first (:stats valid-body)))]
             :mismatched-rounds  [(update valid-body :stats pop)]}
            body bodies]
      (is (= {:error :invalid :reason reason} (combo-stats/check-request body)) (pr-str body))))
  (testing "caps are inclusive"
    (is (:rows (combo-stats/check-request
                (update-in valid-body [:stats 0] assoc
                           :ms combo-stats/max-ms-per-round
                           :skips combo-stats/max-skips-per-round)))))
  (testing "checks that depend on the deploy are :implausible, not :invalid"
    (doseq [[reason bodies]
            {:unknown-language [(assoc valid-body :language "xx")]
             :unknown-round    [{:language "en_us"
                                 :stats [{:combo "red dog" :round "dancing" :ms 1000 :skips 0}]}]
             :malformed-combo  [(with-combo valid-body "red hot dog")
                                (with-combo valid-body "Red dog")
                                (with-combo valid-body "red d0g")]
             :too-many-combos  [(body-with-combos (inc (get-in limits [:combo-amount :max])))]
             :too-much-time    [(assoc-in valid-body [:stats 0 :ms]
                                          (inc combo-stats/max-ms-per-round))]
             :too-many-skips   [(assoc-in valid-body [:stats 0 :skips]
                                          (inc combo-stats/max-skips-per-round))]}
            body bodies]
      (is (= {:error :implausible :reason reason} (combo-stats/check-request body)) (pr-str body)))))
