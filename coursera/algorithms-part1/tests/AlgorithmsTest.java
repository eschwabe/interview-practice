import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.NoSuchElementException;
import java.util.Random;
import java.util.TreeSet;

/**
 * Unit tests for the Java files in coursera/algorithms-part1/, except those in
 * union-find/, which UnionFindTest covers. Run them with `make test`. They use
 * no test framework; a failed check throws, so the program exits with an error.
 */
class AlgorithmsTest {

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError(message);
    }
  }

  private static void checkEquals(Object expected, Object actual, String message) {
    check(expected.equals(actual), message + ": expected " + expected + ", got " + actual);
  }

  private static boolean bitonicContains(int[] array, int target) {
    int peak = BitonicArray.binarySearchPeak(array, 0, array.length - 1);
    return BitonicArray.find(array, peak, target);
  }

  // every peak position, including arrays that only rise or only fall
  static void testBitonicArray() {
    for (int N = 1; N <= 12; ++N) {
      for (int peak = 0; peak < N; ++peak) {
        // even numbers rise to the peak and odd numbers fall from it
        int[] array = new int[N];
        for (int i = 0; i < N; ++i) {
          array[i] = i <= peak ? 100 - 2 * (peak - i) : 101 - 2 * (i - peak);
        }
        String name = Arrays.toString(array);
        checkEquals(peak, BitonicArray.binarySearchPeak(array, 0, N - 1), "peak of " + name);
        for (int target = 70; target <= 105; ++target) {
          boolean expected = false;
          for (int value : array) {
            expected |= value == target;
          }
          checkEquals(expected, bitonicContains(array, target), target + " in " + name);
        }
      }
    }
  }

  // ThreeSum reads standard input and prints each match as index:value pairs
  private static TreeSet<String> threeSum(String input) {
    InputStream in = System.in;
    PrintStream out = System.out;
    ByteArrayOutputStream printed = new ByteArrayOutputStream();
    try {
      System.setIn(new ByteArrayInputStream(input.getBytes()));
      System.setOut(new PrintStream(printed, true));
      ThreeSum.main(new String[0]);
    } finally {
      System.setIn(in);
      System.setOut(out);
    }

    TreeSet<String> lines = new TreeSet<String>();
    for (String line : printed.toString().split("\\R")) {
      if (!line.isEmpty()) {
        check(lines.add(line), "printed twice: " + line);
      }
    }
    return lines;
  }

  // compare with checking every triple, on distinct integers
  static void testThreeSum() {
    checkEquals(0, threeSum("").size(), "no input");
    checkEquals(0, threeSum("-1 1").size(), "two integers");
    checkEquals("[0:-3, 1:1, 2:2]", threeSum("2 -3 1").toString(), "one match");

    Random random = new Random(1);
    for (int round = 0; round < 100; ++round) {
      ArrayList<Integer> data = new ArrayList<Integer>();
      for (int i = -20; i <= 20; ++i) {
        data.add(i);
      }
      Collections.shuffle(data, random);
      data.subList(random.nextInt(20), data.size()).clear();
      String input = data.toString().replaceAll("[\\[\\],]", "");

      Collections.sort(data);
      TreeSet<String> expected = new TreeSet<String>();
      for (int i = 0; i < data.size(); ++i) {
        for (int j = i + 1; j < data.size(); ++j) {
          for (int k = j + 1; k < data.size(); ++k) {
            if (data.get(i) + data.get(j) + data.get(k) == 0) {
              expected.add(i + ":" + data.get(i) + ", " + j + ":" + data.get(j)
                  + ", " + k + ":" + data.get(k));
            }
          }
        }
      }
      checkEquals(expected, threeSum(input), "matches in " + data);
    }
  }

  private static void checkPermutation(boolean expected, int[] a, int[] b) {
    String name = Arrays.toString(a) + " and " + Arrays.toString(b);
    checkEquals(expected, Permutation.isPermutation(a, b), name);
    checkEquals(expected, Permutation.isPermutation(b, a), name + ", swapped");
  }

  static void testPermutation() {
    checkPermutation(true, new int[] {}, new int[] {});
    checkPermutation(true, new int[] {3, 1, 2}, new int[] {1, 2, 3});
    checkPermutation(true, new int[] {2, 1, 2}, new int[] {2, 2, 1});
    checkPermutation(false, new int[] {1, 1, 2}, new int[] {1, 2, 2});
    checkPermutation(false, new int[] {1, 2}, new int[] {1, 2, 3});

    int[] unsorted = {3, 1, 2};
    Permutation.isPermutation(unsorted, unsorted);
    checkEquals("[3, 1, 2]", Arrays.toString(unsorted), "input is not reordered");
  }

  // a list of the given length whose last node links back to cycleStart, or to nothing if -1
  private static LinkedListCycle.Node[] list(int length, int cycleStart) {
    LinkedListCycle.Node[] nodes = new LinkedListCycle.Node[length];
    for (int i = 0; i < length; ++i) {
      nodes[i] = new LinkedListCycle.Node(i);
      if (i > 0) {
        nodes[i - 1].next = nodes[i];
      }
    }
    if (cycleStart >= 0) {
      nodes[length - 1].next = nodes[cycleStart];
    }
    return nodes;
  }

  static void testLinkedListCycle() {
    check(LinkedListCycle.cycleFirstNode(null) == null, "empty list");
    for (int length = 1; length <= 12; ++length) {
      check(LinkedListCycle.cycleFirstNode(list(length, -1)[0]) == null, "no cycle in " + length);
      for (int start = 0; start < length; ++start) {
        LinkedListCycle.Node[] nodes = list(length, start);
        check(LinkedListCycle.cycleFirstNode(nodes[0]) == nodes[start],
            "cycle at " + start + " of " + length);
      }
    }
  }

  // compare with a standard queue
  static void testStackQueue() {
    StackQueue<Integer> queue = new StackQueue<Integer>();
    ArrayDeque<Integer> expected = new ArrayDeque<Integer>();
    Random random = new Random(1);
    for (int i = 0; i < 2000; ++i) {
      if (expected.isEmpty() || random.nextBoolean()) {
        queue.enqueue(i);
        expected.add(i);
      } else {
        checkEquals(expected.remove(), queue.dequeue(), "dequeue at step " + i);
      }
      checkEquals(expected.size(), queue.size(), "size at step " + i);
      checkEquals(expected.isEmpty(), queue.isEmpty(), "isEmpty at step " + i);
    }
  }

  static void testStackQueueRejects() {
    StackQueue<Integer> queue = new StackQueue<Integer>();
    try {
      queue.dequeue();
      throw new AssertionError("dequeue on an empty queue: expected an exception");
    } catch (NoSuchElementException e) {
      // expected
    }
    try {
      queue.enqueue(null);
      throw new AssertionError("enqueue(null): expected an exception");
    } catch (NullPointerException e) {
      // expected
    }
  }

  static void testStackWithMaxRepeated() {
    StackWithMax<Integer> stack = new StackWithMax<Integer>();
    stack.push(5);
    stack.push(5);
    stack.pop();
    checkEquals(5, stack.max(), "max after popping one of two copies");
  }

  // compare with searching a list; the small range gives many repeated values
  static void testStackWithMaxRandom() {
    StackWithMax<Integer> stack = new StackWithMax<Integer>();
    ArrayList<Integer> expected = new ArrayList<Integer>();
    Random random = new Random(1);
    for (int i = 0; i < 2000; ++i) {
      if (expected.isEmpty() || random.nextBoolean()) {
        int value = random.nextInt(10);
        stack.push(value);
        expected.add(value);
      } else {
        checkEquals(expected.remove(expected.size() - 1), stack.pop(), "pop at step " + i);
      }
      checkEquals(expected.size(), stack.size(), "size at step " + i);
      if (!expected.isEmpty()) {
        checkEquals(Collections.max(expected), stack.max(), "max at step " + i);
      }
    }
  }

  public static void main(String[] args) {
    testBitonicArray();
    testThreeSum();
    testPermutation();
    testLinkedListCycle();
    testStackQueue();
    testStackQueueRejects();
    testStackWithMaxRepeated();
    testStackWithMaxRandom();
    System.out.println("All 8 algorithms tests passed");
  }
}
