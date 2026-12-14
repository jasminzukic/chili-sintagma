(ns chilli-sintagma.fx-test
  (:require [cljs.test :refer [deftest is async use-fixtures]]
            [re-frame.core :as rf]
            [chilli-sintagma.fx :as fx]
            [chilli-sintagma.helpers :as h]))

(use-fixtures :once h/quiet-warnings)

(def ^:private ticks (atom 0))

(defn- run-fx!
  "Runs one effect through a throwaway event."
  [effect]
  (rf/reg-event-fx ::run (fn [_ _] {:fx [effect]}))
  (rf/dispatch-sync [::run]))

(defn- running-ids []
  (set (keys @@#'fx/intervals)))

(deftest intervals-by-id-test
  (let [restore (rf/make-restore-fn)]
    (run-fx! [::fx/start-interval {:id :a :event [::noop] :ms 1000}])
    (run-fx! [::fx/start-interval {:id :b :event [::noop] :ms 1000}])
    (run-fx! [::fx/start-interval {:id :a :event [::noop] :ms 1000}])
    (is (= #{:a :b} (running-ids)) "starting a running id replaces it")
    (run-fx! [::fx/stop-interval :a])
    (is (= #{:b} (running-ids)) "stopping one id leaves the others")
    (run-fx! [::fx/stop-interval :b])
    (restore)))

(deftest interval-dispatches-until-stopped-test
  (async done
    (let [restore (rf/make-restore-fn)]
      (reset! ticks 0)
      (rf/reg-event-db ::tick (fn [db _] (swap! ticks inc) db))
      (run-fx! [::fx/start-interval {:id :test :event [::tick] :ms 10}])
      (js/setTimeout
       (fn []
         (run-fx! [::fx/stop-interval :test])
         (let [ticks-at-stop @ticks]
           (is (<= 2 ticks-at-stop) "dispatches its event repeatedly")
           (js/setTimeout
            (fn []
              (is (= ticks-at-stop @ticks) "no more ticks after stop")
              (restore)
              (done))
            50)))
       60))))
