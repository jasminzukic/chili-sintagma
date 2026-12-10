(ns chilli-sintagma.combo-stats-test
  (:require [clojure.test :refer [deftest is testing use-fixtures]]
            [next.jdbc :as jdbc]
            [next.jdbc.result-set :as rs]
            [next.jdbc.transaction :as tx]
            [chilli-sintagma.combo-stats :as combo-stats]
            [chilli-sintagma.test-db :as test-db]))

(use-fixtures :once test-db/with-test-db)
(use-fixtures :each (fn [test] (binding [tx/*nested-tx* :ignore] (test))))

(defn- stats [ds]
  (jdbc/execute! ds ["SELECT first_word, second_word, round_type, times_played, total_ms, skips
                      FROM combo_stats ORDER BY first_word, second_word, round_type"]
                 {:builder-fn rs/as-unqualified-lower-maps}))

(def ^:private game
  [{:first-word "red" :second-word "dog" :round-type :verbal :ms 1500 :skips 1}
   {:first-word "red" :second-word "dog" :round-type :charades :ms 4000 :skips 0}])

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
                                  [{:first-word "blue" :second-word "cat" :round-type :verbal
                                    :ms 1000 :skips 0}
                                   {:first-word "blue" :second-word "cat" :round-type :charades
                                    :ms -1 :skips 0}])))
    (is (empty? (stats test-db/*ds*)))))
