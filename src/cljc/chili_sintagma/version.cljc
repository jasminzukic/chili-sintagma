(ns chili-sintagma.version)

;; Read by project.clj and frontend
(def version "0.0.2")

;; Read by saved_game.cljs.
;; Increment when content of :game changes.
;; Games saved in an older format are deleted
(def game-format-version 1)
