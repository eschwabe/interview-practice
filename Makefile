# Build and run practice problems

PROGS=
PROGS+=src/allsubsets
PROGS+=src/anagrams
PROGS+=src/convert
PROGS+=src/libds_btree
PROGS+=src/libds_list
PROGS+=src/philosophers
PROGS+=src/printlastlines
PROGS+=src/producerconsumer
PROGS+=src/reversewords
PROGS+=src/stablesort
PROGS+=src/stringcombinations
PROGS+=src/stringpermutations
PROGS+=src/zeromatrix
PROGS+=src/removechars
PROGS+=src/parenthesization
PROGS+=src/random_median
PROGS+=src/towers

CXX=g++
CXXFLAGS=-Wall -Werror -std=c++11 -g -O0 -pthread

.PHONY: all clean check syntax test

all: $(PROGS)

$(PROGS): % : %.cpp
	@echo ">> BUILD: $@"; \
	$(CXX) $(CXXFLAGS) $< -o $@; \
	if [ $$? != 0 ]; then \
		echo "\033[0;31mFailure\033[0m"; \
		exit 1; \
	else \
		echo "\033[0;32mSuccess\033[0m"; \
	fi; \

check: $(PROGS)
	@FAILED=0; \
	for PROG in $(PROGS); do \
		echo ">> TEST: $${PROG}"; \
		ARGS=; \
		if [ $${PROG} = src/printlastlines ]; then ARGS="README.md 3"; fi; \
		$${PROG} $${ARGS}; \
		if [ $$? != 0 ]; then \
			echo "\033[0;31mFailure\033[0m"; \
			FAILED=1; \
		else \
			echo "\033[0;32mSuccess\033[0m"; \
		fi; \
	done; \
	exit $${FAILED}

# Compile or parse the files that `check` does not build.
# `test` covers the union-find classes. The other files in that folder are not built.
CPP_FILES=$(wildcard leetcode/*.cpp)
JAVA_FILES=$(filter-out $(wildcard coursera/*/union-find/*),$(wildcard leetcode/*.java coursera/*/*/*.java))

syntax:
	@set -e; \
	for FILE in $(CPP_FILES); do \
		echo ">> CHECK: $${FILE}"; \
		$(CXX) -std=c++11 -fsyntax-only $${FILE}; \
	done; \
	for FILE in $(JAVA_FILES); do \
		echo ">> CHECK: $${FILE}"; \
		mkdir -p build/$${FILE}; \
		javac -d build/$${FILE} $${FILE}; \
	done; \
	python3 -m compileall -q leetcode src

# Run the unit tests
UNION_FIND=coursera/algorithms-part1/union-find

test:
	@mkdir -p build/test
	javac -d build/test $(UNION_FIND)/WeightedQuickUnionUF.java $(UNION_FIND)/WeightedQuickUnionHeight.java $(UNION_FIND)/UnionFindTest.java
	java -cp build/test UnionFindTest

clean:
	@rm -r $(PROGS) src/*.dSYM >/dev/null 2>&1 || echo "\033[0;32mCleaned\033[0m"
