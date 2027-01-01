(ns chili-sintagma.fx-test
  (:require [cljs.test :refer [deftest is async use-fixtures testing]]
            [re-frame.core :as rf]
            [chili-sintagma.fx :as fx]
            [chili-sintagma.helpers :as h]))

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

;; ==== LOCAL STORAGE ====
(defn- with-storage
  "Runs `f` with `storage` as a replacement for js/localStorage"
  [storage f]
  (let [original (js/Object.getOwnPropertyDescriptor js/globalThis "localStorage")
        restore (rf/make-restore-fn)]
    (js/Object.defineProperty js/globalThis "localStorage"
                              #js {:value storage :configurable true})
    (try
      (f)
      (finally
        (if original
          (js/Object.defineProperty js/globalThis "localStorage" original)
          (js-delete js/globalThis "localStorage"))
        (restore)))))

(defn- fake-storage [items]
  #js {:getItem    #(get @items %)
       :setItem    #(swap! items assoc %1 %2)
       :removeItem #(swap! items dissoc %)})

(defn- stored-item [key]
  (let [result (atom nil)]
    (rf/reg-event-fx ::read
                     [(rf/inject-cofx ::fx/stored-item key)]
                     (fn [cofx _] (reset! result (:stored-item cofx)) {}))
    (rf/dispatch-sync [::read])
    @result))

(deftest storage-test
  (let [items (atom {"broken" "{:a"})
        value {:phase :turn :words ["a b" "don't čir"] :ends-at nil}]
    (with-storage (fake-storage items)
      (fn []
        (testing "stored value comes back unchanged"
          (run-fx! [::fx/store-item {:key "k" :value value}])
          (is (= value (stored-item "k"))))
        (testing "removed, missing and unreadable items are nil"
          (run-fx! [::fx/remove-item "k"])
          (is (nil? (stored-item "k")))
          (is (nil? (stored-item "broken"))))))))

(deftest blocked-storage-test
  (testing "storage that throws is ignored"
    (let [throw! (fn [& _] (throw (js/Error. "blocked")))]
      (with-storage #js {:getItem throw! :setItem throw! :removeItem throw!}
        (fn []
          (run-fx! [::fx/store-item {:key "k" :value 1}])
          (run-fx! [::fx/remove-item "k"])
          (is (nil? (stored-item "k"))))))))
