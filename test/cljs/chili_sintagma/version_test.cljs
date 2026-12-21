(ns chili-sintagma.version-test
  (:require [cljs.test :refer [deftest is]]
            [chili-sintagma.version :refer [version]]))

;; e.g. 0.0.1 or 0.1.3-RELEASE
(deftest version-test
  (is (re-matches #"\d+\.\d+\.\d+(-.+)?" version)))
