// Helpers for the C++ unit tests, which use no test framework.
//
// A test includes this file, then the solution's .cpp file with its `main`
// renamed, and calls the solution from its own `main`:
//
//   #include "check.h"
//   #define main example_main
//   #include "../anagrams.cpp"
//   #undef main
//
// A failed check prints both values and exits with an error. Anything written
// to cout is captured, and TakeOutput returns it.

#ifndef CHECK_H
#define CHECK_H

#include <cstddef>
#include <cstdlib>
#include <iostream>
#include <random>
#include <sstream>
#include <string>
#include <vector>

#define CHECK_EQUAL(expected, actual, input) \
    CheckEqual((expected), (actual), Describe(input), __FILE__, __LINE__)

template <class T>
struct Text {
    static void Write(std::ostream& stream, const T& value) { stream << value; }
};

template <>
struct Text<std::string> {
    static void Write(std::ostream& stream, const std::string& value) { stream << '"' << value << '"'; }
};

template <class T>
struct Text<std::vector<T>> {
    static void Write(std::ostream& stream, const std::vector<T>& values) {
        stream << '{';
        for(std::size_t i = 0; i < values.size(); ++i) {
            if(i > 0) {
                stream << ", ";
            }
            Text<T>::Write(stream, values[i]);
        }
        stream << '}';
    }
};

template <class T>
std::string Describe(const T& value) {
    std::ostringstream stream;
    Text<T>::Write(stream, value);
    return stream.str();
}

inline std::string Describe(const char* value) {
    return Describe(std::string(value));
}

template <class T>
void CheckEqual(const T& expected, const T& actual, const std::string& input, const char* file, int line) {
    if(!(expected == actual)) {
        std::cerr << file << ":" << line << ": for " << input << ", expected " << Describe(expected)
                  << ", got " << Describe(actual) << std::endl;
        std::exit(1);
    }
}

// Captures cout for the whole run
class OutputCapture {
public:
    OutputCapture() : original_(std::cout.rdbuf(stream_.rdbuf())) {}
    ~OutputCapture() { std::cout.rdbuf(original_); }
    std::string Take() {
        std::string text = stream_.str();
        stream_.str("");
        return text;
    }
private:
    std::ostringstream stream_;
    std::streambuf* original_;
};

static OutputCapture output_capture;

// Returns what was written to cout since the last call
inline std::string TakeOutput() {
    return output_capture.Take();
}

inline std::vector<std::string> SplitLines(const std::string& text) {
    std::vector<std::string> lines;
    std::istringstream stream(text);
    std::string line;
    while(std::getline(stream, line)) {
        lines.push_back(line);
    }
    return lines;
}

// Random tests use the same numbers on every run
inline int RandomInt(int low, int high) {
    static std::mt19937 generator(1);
    return low + static_cast<int>(generator() % static_cast<unsigned>(high - low + 1));
}

inline std::vector<int> RandomInts(int count, int low, int high) {
    std::vector<int> values;
    for(int i = 0; i < count; ++i) {
        values.push_back(RandomInt(low, high));
    }
    return values;
}

// Returns every string of up to max_length characters from alphabet
inline std::vector<std::string> AllStrings(const std::string& alphabet, std::size_t max_length) {
    std::vector<std::string> strings(1);
    for(std::size_t i = 0; i < strings.size(); ++i) {
        const std::string prefix = strings[i];
        if(prefix.size() < max_length) {
            for(char c : alphabet) {
                strings.push_back(prefix + c);
            }
        }
    }
    return strings;
}

#endif
