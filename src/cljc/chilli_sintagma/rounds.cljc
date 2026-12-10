(ns chilli-sintagma.rounds)

(def rounds
  [{:id :verbal
    :name "Verbal Explanation"
    :short-name "Verbal"
    :rule "Explain by talking. You cannot say either word shown on screen."}
   {:id :charades
    :name "Silent Charades"
    :short-name "Charades"
    :rule "No sounds. Body language and gestures only."}
   {:id :one-word
    :name "One Word"
    :short-name "One word"
    :rule "Say only one word related to the syntagma. You cannot say either word shown on screen."}])
