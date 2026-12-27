"""Unit tests for the Python files in leetcode/. Run them with `make test-python`."""

import functools
import importlib
import itertools
import os
import random
import re
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))


def load(name):
    # import_module also accepts names that aren't identifiers, such as reverse-k-list
    return importlib.import_module(name)


def solution(name):
    return load(name).Solution()


class EditDistanceTest(unittest.TestCase):
    def test_examples(self):
        distance = solution('edit_distance').minDistance
        self.assertEqual(3, distance('horse', 'ros'))
        self.assertEqual(5, distance('intention', 'execution'))

    def test_empty(self):
        distance = solution('edit_distance').minDistance
        self.assertEqual(0, distance('', ''))
        self.assertEqual(3, distance('abc', ''))
        self.assertEqual(3, distance('', 'abc'))

    def test_matches_recursive_definition(self):
        @functools.lru_cache(maxsize=None)
        def expected(a, b):
            if not a or not b:
                return len(a) + len(b)
            return min(expected(a[1:], b) + 1,
                       expected(a, b[1:]) + 1,
                       expected(a[1:], b[1:]) + (a[0] != b[0]))

        words = [''.join(w) for n in range(5) for w in itertools.product('ab', repeat=n)]
        for a, b in itertools.product(words, repeat=2):
            self.assertEqual(expected(a, b), solution('edit_distance').minDistance(a, b), (a, b))


class FourSumTest(unittest.TestCase):
    def check(self, nums, target):
        expected = {tuple(sorted(c)) for c in itertools.combinations(nums, 4) if sum(c) == target}
        actual = [tuple(sorted(r)) for r in solution('four_sum').fourSum(list(nums), target)]
        self.assertEqual(sorted(expected), sorted(actual), (nums, target))

    def test_edge_cases(self):
        self.check([], 0)
        self.check([0, 0, 0], 0)
        self.check([0, 0, 0, 0], 0)

    def test_matches_brute_force(self):
        rng = random.Random(1)
        for _ in range(200):
            nums = [rng.randint(-4, 4) for _ in range(rng.randint(4, 9))]
            self.check(nums, rng.randint(-6, 6))


class GroupAnagramsTest(unittest.TestCase):
    def check(self, words, expected):
        actual = solution('group_anagrams').groupAnagrams(words)
        self.assertEqual(sorted(expected), sorted(sorted(group) for group in actual))

    def test_groups(self):
        self.check(['eat', 'tea', 'tan', 'ate', 'nat', 'bat'],
                   [['ate', 'eat', 'tea'], ['nat', 'tan'], ['bat']])

    def test_same_letters_different_counts(self):
        self.check(['aab', 'abb', 'ab'], [['aab'], ['abb'], ['ab']])

    def test_empty(self):
        self.check([], [])
        self.check([''], [['']])


class HIndexTest(unittest.TestCase):
    def test_examples(self):
        self.assertEqual(3, solution('hindex').hIndex([3, 0, 6, 1, 5]))
        self.assertEqual(1, solution('hindex').hIndex([1, 3, 1]))

    def test_edge_cases(self):
        self.assertEqual(0, solution('hindex').hIndex([]))
        self.assertEqual(0, solution('hindex').hIndex([0, 0]))
        # one paper gives an h-index of at most 1, however often it is cited
        self.assertEqual(1, solution('hindex').hIndex([100]))

    def test_matches_definition(self):
        for n in range(6):
            for citations in itertools.product(range(7), repeat=n):
                expected = max(h for h in range(n + 1) if sum(c >= h for c in citations) >= h)
                self.assertEqual(expected, solution('hindex').hIndex(list(citations)), citations)


class MergeIntervalsTest(unittest.TestCase):
    def merge(self, pairs):
        module = load('merge_intervals')
        merged = module.Solution().merge([module.Interval(s, e) for s, e in pairs])
        return [(i.start, i.end) for i in merged]

    def test_examples(self):
        self.assertEqual([(1, 6), (8, 10), (15, 18)],
                         self.merge([(1, 3), (2, 6), (8, 10), (15, 18)]))
        self.assertEqual([(1, 5)], self.merge([(1, 4), (4, 5)]))

    def test_edge_cases(self):
        self.assertEqual([], self.merge([]))
        self.assertEqual([(0, 4)], self.merge([(1, 4), (0, 4)]))

    def test_interval_inside_another(self):
        self.assertEqual([(1, 10)], self.merge([(1, 10), (2, 3)]))

    def test_matches_brute_force(self):
        rng = random.Random(2)
        for _ in range(300):
            pairs = []
            for _ in range(rng.randint(0, 6)):
                start = rng.randint(0, 20)
                pairs.append((start, start + rng.randint(0, 6)))
            # points at half steps, so that (1, 2) and (3, 4) stay apart
            covered = {p for s, e in pairs for p in range(2 * s, 2 * e + 1)}
            expected = [(p // 2, next(q for q in itertools.count(p) if q + 1 not in covered) // 2)
                        for p in sorted(covered) if p - 1 not in covered]
            self.assertEqual(expected, self.merge(pairs), pairs)


class NextPermutationTest(unittest.TestCase):
    def test_matches_sorted_permutations(self):
        for start in ([], [1], [1, 2, 3, 4], [1, 1, 2, 3], [2, 2, 2], [1, 1, 2, 2]):
            ordered = sorted(set(itertools.permutations(start)))
            for i, nums in enumerate(ordered):
                actual = list(nums)
                solution('next_permutation').nextPermutation(actual)
                # the last permutation wraps around to the first
                self.assertEqual(list(ordered[(i + 1) % len(ordered)]), actual, nums)


class PermutationsTest(unittest.TestCase):
    def test_matches_itertools(self):
        for n in range(6):
            nums = list(range(n))
            actual = solution('permutations').permute(nums)
            self.assertEqual(sorted(itertools.permutations(nums)), sorted(map(tuple, actual)))
            self.assertEqual(list(range(n)), nums)


class RegexTest(unittest.TestCase):
    def test_examples(self):
        match = solution('regex').isMatch
        self.assertFalse(match('aa', 'a'))
        self.assertTrue(match('aa', 'a*'))
        self.assertTrue(match('ab', '.*'))
        self.assertTrue(match('aab', 'c*a*b'))
        self.assertFalse(match('mississippi', 'mis*is*p*.'))

    def test_matches_re_module(self):
        strings = [''.join(s) for n in range(5) for s in itertools.product('ab', repeat=n)]
        tokens = ['a', 'b', '.', 'a*', 'b*', '.*']
        for n in range(4):
            for pattern in map(''.join, itertools.product(tokens, repeat=n)):
                for s in strings:
                    self.assertEqual(re.fullmatch(pattern, s) is not None,
                                     solution('regex').isMatch(s, pattern), (s, pattern))


class RestoreIpsTest(unittest.TestCase):
    def check(self, s):
        expected = []
        for i, j, k in itertools.combinations(range(1, len(s)), 3):
            parts = [s[:i], s[i:j], s[j:k], s[k:]]
            if all(str(int(p)) == p and int(p) <= 255 for p in parts):
                expected.append('.'.join(parts))
        self.assertEqual(sorted(expected), sorted(solution('restore_ips').restoreIpAddresses(s)), s)

    def test_examples(self):
        self.assertEqual(['255.255.11.135', '255.255.111.35'],
                         sorted(solution('restore_ips').restoreIpAddresses('25525511135')))
        self.assertEqual(['0.0.0.0'], solution('restore_ips').restoreIpAddresses('0000'))

    def test_matches_brute_force(self):
        self.check('')
        rng = random.Random(3)
        for length in range(1, 15):
            for _ in range(50):
                self.check(''.join(rng.choice('01256') for _ in range(length)))


class ReverseKListTest(unittest.TestCase):
    def reverse(self, values, k):
        module = load('reverse-k-list')
        head = None
        for value in reversed(values):
            node = module.ListNode(value)
            node.next = head
            head = node
        node = module.Solution().reverseKGroup(head, k)
        result = []
        while node:
            result.append(node.val)
            # a bad link could make the list loop
            self.assertLessEqual(len(result), len(values), (values, k))
            node = node.next
        return result

    def test_matches_slices(self):
        for n in range(9):
            values = list(range(n))
            for k in range(1, 6):
                expected = []
                for i in range(0, n, k):
                    group = values[i:i + k]
                    expected += group[::-1] if len(group) == k else group
                self.assertEqual(expected, self.reverse(values, k), (n, k))


class SearchRangeTest(unittest.TestCase):
    def test_examples(self):
        search = solution('search_range').searchRange
        self.assertEqual([3, 4], search([5, 7, 7, 8, 8, 10], 8))
        self.assertEqual([-1, -1], search([5, 7, 7, 8, 8, 10], 6))
        self.assertEqual([-1, -1], search([], 0))

    def test_matches_index(self):
        for n in range(1, 7):
            for nums in itertools.combinations_with_replacement(range(4), n):
                for target in range(-1, 5):
                    expected = [-1, -1]
                    if target in nums:
                        first = nums.index(target)
                        expected = [first, first + nums.count(target) - 1]
                    self.assertEqual(expected, solution('search_range').searchRange(list(nums), target),
                                     (nums, target))


class UniquePathsTest(unittest.TestCase):
    def test_examples(self):
        self.assertEqual(28, solution('unique_paths').uniquePaths(3, 7))
        self.assertEqual(1, solution('unique_paths').uniquePaths(1, 1))

    def test_matches_recursive_definition(self):
        def expected(m, n):
            return 1 if m == 1 or n == 1 else expected(m - 1, n) + expected(m, n - 1)

        for m, n in itertools.product(range(1, 7), repeat=2):
            self.assertEqual(expected(m, n), solution('unique_paths').uniquePaths(m, n), (m, n))


if __name__ == '__main__':
    unittest.main(buffer=True)
