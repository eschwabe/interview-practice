# AGENTS.md

Guidance for coding agents working in this repository.

## Overview

Standalone answers to interview practice problems in C++11, Python 3 and Java. Files don't depend on each other, and there is no test framework.

## Commands

```sh
make check              # build and run the C++ programs in src/
make syntax             # compile or parse leetcode/, the Java files and the Python files
make src/anagrams       # build one program
```

CI runs `make check` and `make syntax`.

## Conventions

- A new C++ program in `src/` needs its own `main` and a line in `PROGS` in the `Makefile`; otherwise it is never built. Add the program to `.gitignore` too.
- Files in `leetcode/*.cpp` are bare `Solution` classes with no `main`, so they are only syntax-checked.
- Python files run their example when executed, and must work on Python 3.
- Include every standard header a C++ file uses. Older compilers let some through that current ones reject.
- `src/` programs build with `-Wall -Werror`.

## Pitfalls

- A passing check means a program built and exited with 0, not that its answer is right.
- `src/printlastlines` needs a file and a line count; the `Makefile` passes them.
- The Java files in `coursera/algorithms-part1/union-find/` need Princeton's algs4 library or are incomplete, and aren't checked.

Changes to `master` go through a pull request.
