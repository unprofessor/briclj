# Implement S-Expression to CNF Glob Compilation

## Objective
Enable `briclj` to parse arbitrary Boolean S-expressions for file globbing (e.g., `(:and "*.clj" (:or "*.cljs" (:not "test/**")))`) and compile them into a Conjunctive Normal Form (CNF) represented as a vector of vectors (e.g., `[["*.clj"] ["*.cljs" "!test/**"]]`).

This provides a rigorous mathematical foundation for FileSet intersection (node resolution) and file filtering.

## Tasks

- [ ] **Define the S-expression DSL schema**
  - Supported operators: `:and`, `:or`, `:not`
  - Leaves are literal glob strings.
  
- [ ] **Phase 1: Convert to Negation Normal Form (NNF)**
  - Implement recursive tree walk to push `:not` operators down to the leaves using De Morgan's Laws.
  - Eliminate double negations (`(:not (:not A))` -> `A`).
  
- [ ] **Phase 2: Distribute OR over AND (CNF Conversion)**
  - Implement the distributive law recursively: `(:or A (:and B C))` -> `(:and (:or A B) (:or A C))`.
  - Result must be a tree where the root is `:and` (or a single `:or`), intermediate nodes are `:or`, and leaves are literals or negated literals.

- [ ] **Phase 3: Flatten to Vector of Vectors**
  - Walk the normalized tree and extract the nested structure into `[[...]]`.
  - Format negated literals appropriately (e.g., `(:not "target/**")` becomes `"!target/**"`).

- [ ] **Integrate with `briclj.clj`**
  - Wire the compilation step into `deffileset` construction.
  - Implement `PathMatcher` predicate generation from the resulting CNF vector.

- [ ] **Write Unit Tests**
  - Verify logic equivalence.
  - Add safeguards/warnings for potential exponential blowup on pathological input (e.g., highly nested alternating AND/ORs).
