# Briclj — Specification

## Overview

Briclj is a task runner built on Babashka. The underlying model is a directed acyclic graph where **files are nodes and tasks are edges**. Edges are formed implicitly by matching task input FileSets against task output FileSets — analogous to RDF triples, with files as subjects/objects and tasks as predicates.

Primary inspirations: GNU Make (implicit topology, source-file conventions), Gradle (task identity, FileSet concept, output-ownership rules).

---

## Build File

The build file is named `bri.clj` and contains ordinary Clojure/Babashka forms evaluated top-to-bottom. Briclj searches upward from the current directory for the first `bri.clj` it finds. All relative paths are resolved against the directory containing `bri.clj`. The `--file/-f` CLI flag overrides discovery.

---

## Core Concepts

### FileSet

A FileSet is a named, registered union of path expressions. It is the fundamental unit of graph structure — FileSets are the nodes.

Path expressions within a FileSet are strings and may be:

- Concrete file path: `"src/foo.c"`
- Directory: `"build/"`
- Glob: `"src/**/*.c"`

FileSets are defined with `deffileset`, which takes a keyword name followed by one or more path expressions or references to previously defined FileSets:

```clojure
(deffileset :sources "src/**/*.c")
(deffileset :headers "src/**/*.h")
(deffileset :objects "build/*.o")
(deffileset :all-inputs :sources :headers)
(deffileset :mixed     :sources "extra/file.c")
```

Rules:

- Anonymous FileSets are not valid. `deffileset` is the only way to construct a FileSet.
- Duplicate names are a hard error at load time.
- A FileSet may only reference FileSets defined earlier in `bri.clj`. Forward references are a hard error.
- Keywords within `deffileset` are FileSet references; strings are path expressions. The type distinction is unambiguous.

The key operation on FileSets is **intersection**: does FileSet A share any members with FileSet B? This drives both edge resolution and conflict detection. See Deferred Items for PoC risk.

### Task

A task is a named edge in the file graph. It connects an input FileSet (tail) to an output FileSet (head) via an action.

| Field | Type | Required | Description |
|---|---|---|---|
| `:name` | keyword | yes | Unique edge label. Used for CLI targeting, logging, and error messages. |
| `:action` | string or vector | yes | Shell command. See Actions. |
| `:inputs` | keyword | no | Registered FileSet name. |
| `:outputs` | keyword | no | Registered FileSet name. |
| `:meta` | map | no | Arbitrary EDN metadata. Use namespaced keys to avoid future collisions with Briclj's own reserved namespace. |

```clojure
(deffileset :sources "src/**/*.c")
(deffileset :objects "build/*.o")

(deftask :compile
  :inputs  :sources
  :outputs :objects
  :action  ["cc" "-o" :objects :sources])
```

Tasks are registered via `deftask`. Duplicate names are a hard error at load time. `deffileset` forms must precede any `deftask` that references them.

### Action

An action is either:

- **Argv vector** (preferred): `["cc" "-o" :objects :sources]` — passed directly to the OS. No shell involved; safe with paths containing spaces.
- **Shell string**: `"cc -o build/foo.o src/foo.c"` — passed to `/bin/sh -c`. Convenient for simple commands; the user accepts responsibility for quoting.

Within an argv vector, **keywords are FileSet references** that expand in-place to their resolved file paths at execution time; **strings are literal argv elements**. For example, if `:sources` resolves to `["src/a.c" "src/b.c"]` and `:objects` to `["build/a.o"]`:

```clojure
["cc" "-o" :objects :sources]
;; expands to: ["cc" "-o" "build/a.o" "src/a.c" "src/b.c"]
```

Shell strings do not support FileSet interpolation. This is a deliberate constraint that favours argv vectors.

---

## Graph Construction

Graph construction occurs at startup, before any task executes. All checks must pass before execution begins.

### Edge Resolution

An edge exists from task A to task B when A's input FileSet intersects B's output FileSet. B must complete before A begins.

### Output Conflict Detection

No two tasks may have intersecting output FileSets. This is checked at startup across all registered tasks. A conflict is a hard error.

Task input FileSets may freely intersect.

### DAG Enforcement

After edge resolution, Briclj checks for cycles. A cycle is a hard error.

### Source Files

An input FileSet that intersects no task's output FileSet represents source files: inputs expected to exist on disk before execution begins. This is not an error at graph construction time. Whether a missing source file is an error is determined by the action at execution time.

If a resolved input FileSet is empty at execution time, the task is skipped by default. A per-task `:run-if-empty true` flag overrides this.

### Ambiguous Dependencies

If a task's input FileSet intersects the output FileSets of more than one other task, all matching tasks become dependencies. This is not an error.

---

## Graph Traversal

### Target Resolution

Execution begins from one or more targets supplied via the CLI. A target may be a task name or a FileSet name. If multiple targets are specified, their reachable subgraphs are merged and executed together.

Traversal is DFS from each target, walking incoming edges. A task is included in the execution set if it is reachable from any requested target.

### Ordering

Execution order is a topological sort of the execution subgraph. For nodes with no ordering constraint, insertion order (as defined in `bri.clj`) is the tiebreaker. Traversal order is fully deterministic for a given build file.

### Default Target

`(set-default! :name)` binds a default target (task name or FileSet name). If Briclj is invoked with no target arguments and no default is bound, it does nothing and informs the user how to set a default.

---

## Execution

Execution is serial. Tasks run one at a time in traversal order.

### Working Directory

Each task inherits the `bri.clj` directory as its working directory unless `:work-dir` is specified. Relative `:work-dir` values are resolved against the `bri.clj` directory.

### Environment

`*env*` is a Clojure map initialised once at startup from `System/getenv`. It is a static snapshot and is not rebound between tasks.

Tasks inherit `*env*` as their environment by default. A per-task `:env` key accepts a map used as the task's environment verbatim. To augment rather than replace, derive from `*env*` explicitly:

```clojure
(deftask :compile
  :env    (assoc *env* "CC" "clang")
  :inputs :sources
  ...)
```

On key collision, last `assoc` wins.

### Output and Logging

Both stdout and stderr from a task's action are streamed in real time, each line prefixed to distinguish task output from Briclj's own messages. stdout and stderr are labelled separately.

On task failure, stderr is always reproduced in full regardless of future verbosity settings.

Tee-to-file and buffered stderr reproduction on failure are deferred; streaming is the stable foundation they build on.

### Error Handling

A non-zero exit code is a task failure. Briclj halts immediately; no further tasks execute. Partial execution and per-task retry are deferred.

---

## CLI

```
briclj [options] [target...]
```

| Flag | Description |
|---|---|
| `-f, --file PATH` | Use PATH as the build file instead of discovering `bri.clj`. |

Targets may be task names or FileSet names. Additional flags to be defined as features are added.

---

## Deferred Items

- **FileSet intersection algorithm.** Core PoC risk. If glob-vs-glob intersection proves intractable, the fallback is explicit task references (Gradle model).
- **Up-to-date checking.** Filesystem mtime vs. Briclj-managed timestamps vs. content hashing — decision deferred.
- **Caching.** Depends on up-to-date checking design.
- **Parallel execution.** Serial-only to start. Future parallelism requires intersection checks at the execution layer to sequence tasks with overlapping FileSets.
- **Build file grammar.** Clojure forms for now. A dedicated DSL or data format may follow.
- **Output buffering and tee-to-file.** Streaming is the starting point.
- **Partial execution and retry.** Stop-the-world on failure for now.
