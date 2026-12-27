(defproject chili-sintagma
  ;; Version number lives in src/cljc/../version.cljc, shared with the frontend
  (let [forms (read-string (str "[" (slurp "src/cljc/chili_sintagma/version.cljc") "]"))]
    (some (fn [[op sym v]] (when (= [op sym] '[def version]) v)) forms))
  :description "Party game for smart people"
  :url "https://github.com/jasminzukic/chili-sintagma"
  :license {:name "AGPL-3.0-or-later"
            :url "https://www.gnu.org/licenses/agpl-3.0.en.html"}
  :dependencies [;; basic
                 [org.clojure/clojure "1.12.8"]
                 [environ "1.2.0"]
                 ;; database
                 [org.postgresql/postgresql "42.7.14"]
                 [com.github.seancorfield/next.jdbc "1.4.72"]
                 [com.zaxxer/HikariCP "7.1.0"]
                 [dev.weavejester/ragtime.next-jdbc "0.12.1"]
                 ;; http server
                 [ring/ring-core "1.15.6"]
                 [ring/ring-jetty-adapter "1.15.6"]
                 [metosin/reitit-ring "0.11.0"]
                 [metosin/muuntaja "0.6.12"]
                 ;; logging
                 [com.taoensso/telemere "1.4.0"]
                 [com.taoensso/telemere-slf4j "1.4.0"]]
  :plugins [[lein-environ "1.2.0"]]
  :source-paths ["src/clj" "src/cljc"]
  :test-paths ["test/clj"]
  :target-path "target/%s"
  :main chili-sintagma.core
  :repl-options {:init-ns chili-sintagma.core}
  :profiles {:dev [:profiles/dev]
             :test {:injections [(require 'taoensso.telemere)  ;; min :warn = no info logs
                                 (taoensso.telemere/set-min-level! :slf4j :warn)]}
             :uberjar {:aot          [chili-sintagma.core]
                       :jvm-opts     ["-Dclojure.compiler.direct-linking=true"]
                       :uberjar-name "chili-sintagma.jar"}})
