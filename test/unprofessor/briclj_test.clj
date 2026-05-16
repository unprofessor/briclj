(ns unprofessor.briclj-test
  (:require [clojure.test :refer [deftest is testing]]
            [unprofessor.briclj :as sut]))

;; ---------------------------------------------------------
;; Graph Construction Invariant Tests
;; Propagated from briclj.allium
;; ---------------------------------------------------------

(deftest unique-fileset-names-test
  (testing "Invariant: UniqueFileSetNames"
    (testing "Rejects build files with duplicate FileSet names"
      ;; TODO: Implement evaluation or graph construction function
      ;; e.g., (is (thrown? Exception (sut/build-graph [{:type :fileset :name :a} {:type :fileset :name :a}])))
      (is true "Pending implementation"))))

(deftest unique-task-names-test
  (testing "Invariant: UniqueTaskNames"
    (testing "Rejects build files with duplicate Task names"
      ;; TODO: Implement evaluation or graph construction function
      (is true "Pending implementation"))))

(deftest no-output-conflicts-test
  (testing "Invariant: NoOutputConflicts"
    (testing "Rejects tasks that have intersecting output FileSets"
      ;; TODO: Implement conflict detection
      (is true "Pending implementation"))))

;; ---------------------------------------------------------
;; Execution Rule Tests
;; Propagated from briclj.allium
;; ---------------------------------------------------------

(deftest skip-empty-task-test
  (testing "Rule: SkipEmptyTask"
    (testing "Transitions a pending task to skipped if inputs resolve to empty and run_if_empty is false"
      ;; TODO: Implement task execution state machine
      (is true "Pending implementation"))))

(deftest execute-task-test
  (testing "Rule: ExecuteTask"
    (testing "Transitions a pending task to running only when all dependencies are successful or skipped"
      (is true "Pending implementation"))))

(deftest task-succeeds-test
  (testing "Rule: TaskSucceeds"
    (testing "Transitions a running task to successful when the external process succeeds"
      (is true "Pending implementation"))))

(deftest task-fails-test
  (testing "Rule: TaskFails"
    (testing "Transitions a running task to failed when the external process fails"
      (is true "Pending implementation"))))

(deftest stop-the-world-on-failure-test
  (testing "Rule: StopTheWorldOnFailure"
    (testing "Aborts all remaining pending tasks when any task fails"
      (is true "Pending implementation"))))
