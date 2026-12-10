(ns chilli-sintagma.rounds-test
  (:require [cljs.test :refer [deftest is]]
            [chilli-sintagma.rounds :as rounds]))

(deftest round-ids-test
  (is (apply distinct? (map :id rounds/rounds))))
