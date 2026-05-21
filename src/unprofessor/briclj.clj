(ns unprofessor.briclj
  (:gen-class)
  (:require
   [clojure.java.io :as io]))

(defmacro todo!
  ([] `(throw (RuntimeException. "Not yet implemented")))
  ([msg] `(throw (RuntimeException. (str "Not yet implemented: " ~msg)))))

(defn -main [& args] (println 'todo))

(defn -deref-file-set-globs [file-set-table elem]
  (cond
    (keyword? elem) (if-let [entry (get file-set-table elem false)]
                      entry
                      (throw (ex-info "File set key not found." {:key elem})))
    (string? elem) [elem]
    :else (throw (ex-info "Unexpected file set element type." {:element elem}))))

(defn -add-file-set
  "Adds a file-set/node to the graph.
   file-set-table: keyword -> vector of globs (string)
   id: keyword identifying the file-set
   entries: collection of (glob (string) | file-set id (keyword))"
  [file-set-table id & entries]
  (let [globs (into [] (mapcat #(-deref-file-set-globs file-set-table %) entries))]
    (assoc file-set-table id globs)))

(defn -add-task
  "Adds a task/edge to the graph."
  [task-table id & {:keys [input output action] :as opts}]
  (assoc task-table id (todo!)))

(defn -find-glob-files
  "Finds all files specified by a glob string relative to a given working directory."
  [work-dir glob-str]
  (let [root-path (.toPath (io/file work-dir))
        matcher (.getPathMatcher (java.nio.file.FileSystems/getDefault)
                                 (str "glob:" glob-str))]
    (->> (file-seq (io/file work-dir))
         (filter #(.isFile %))
         (filter #(.matches matcher (.relativize root-path (.toPath %))))
         (mapv #(.getCanonicalPath %)))))

(defn -find-file-set-files
  "Finds files in a file-set relative to a given working directory."
  [work-dir file-set-globs]
  (into #{} (mapcat #(-find-glob-files work-dir %)) file-set-globs))
