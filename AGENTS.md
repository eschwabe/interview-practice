# AGENTS.md

Guidance for coding agents working in this repository.

## Overview

Standalone answers to interview practice problems in C++11, Python 3 and Java. Files don't depend on each other, except in `coursera/algorithms-part1/union-find/`. There is no test framework.

## Commands

```sh
make check              # build and run the C++ programs in src/
make syntax             # compile or parse leetcode/, the Java files and the Python files
make test               # run the unit tests for the Java union-find classes
make src/anagrams       # build one program
```

CI runs `make check`, `make syntax` and `make test`.

## Conventions

- A new C++ program in `src/` needs its own `main` and a line in `PROGS` in the `Makefile`; otherwise it is never built. Add the program to `.gitignore` too.
- Files in `leetcode/*.cpp` are bare `Solution` classes with no `main`, so they are only syntax-checked.
- Python files run their example when executed, and must work on Python 3.
- Include every standard header a C++ file uses. Older compilers let some through that current ones reject.
- `UnionFindTest.java` is plain Java. A new test needs a call in its `main`; otherwise it never runs.
- `src/` programs build with `-Wall -Werror`.

## Pitfalls

- A passing check means a program built and exited with 0, not that its answer is right.
- `src/printlastlines` needs a file and a line count; the `Makefile` passes them.
- In `coursera/algorithms-part1/union-find/`, only the two `WeightedQuickUnion*` classes are built and tested. `SuccessorWithDelete.java` and `SocialNetworkConnectivity.java` aren't checked.
- Don't copy code from Princeton's algs4 library. It is under the GPL, and this repository is MIT.

Changes to `master` go through a pull request.
