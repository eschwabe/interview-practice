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

.PHONY: all clean check syntax test test-cpp test-java test-python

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

# Compile or parse the C++ and Python files that `check` does not build
CPP_FILES=$(wildcard leetcode/*.cpp)

syntax:
	@set -e; \
	for FILE in $(CPP_FILES); do \
		echo ">> CHECK: $${FILE}"; \
		$(CXX) -std=c++11 -fsyntax-only $${FILE}; \
	done; \
	python3 -m compileall -q leetcode src

# Run all the unit tests
test: test-cpp test-java test-python

# Build each C++ test with checks for memory errors and undefined behavior
CPP_TESTS=$(patsubst %.cpp,build/%,$(wildcard leetcode/tests/*_test.cpp src/tests/*_test.cpp))
CPP_TEST_FLAGS=-std=c++11 -g -Isrc/tests -fsanitize=address,undefined -fno-sanitize-recover=all

$(CPP_TESTS): build/% : %.cpp
	@mkdir -p $(@D)
	$(CXX) $(CPP_TEST_FLAGS) -MMD -MP -MF $@.d -MT $@ $< -o $@

# Rebuild a test when its solution or a header changes
-include $(CPP_TESTS:=.d)

test-cpp: $(CPP_TESTS)
	@FAILED=0; \
	for TEST in $(CPP_TESTS); do \
		$${TEST} || { echo "FAILED: $${TEST}"; FAILED=1; }; \
	done; \
	if [ $${FAILED} = 0 ]; then echo "All $(words $(CPP_TESTS)) C++ tests passed"; fi; \
	exit $${FAILED}

# Build every Java file and run the Java tests
JAVA_FILES=$(wildcard leetcode/*.java leetcode/tests/*.java coursera/*/*.java coursera/*/*/*.java)

test-java:
	@mkdir -p build/test
	javac -encoding UTF-8 -d build/test $(JAVA_FILES)
	java -cp build/test UnionFindTest
	java -cp build/test AlgorithmsTest
	java -cp build/test LeetcodeTest

# Run the Python tests, and show a solution's output only if its test fails
test-python:
	python3 -m unittest discover -b -s leetcode/tests
	python3 -m unittest discover -b -s src/tests

clean:
	@rm -rf build
	@rm -r $(PROGS) src/*.dSYM >/dev/null 2>&1 || echo "\033[0;32mCleaned\033[0m"
