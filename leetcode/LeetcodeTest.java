import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Random;

/**
 * Unit tests for the Java files in this directory. Run them with `make test`.
 * They use no test framework; a failed check throws, so the program exits with
 * an error.
 */
class LeetcodeTest {

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError(message);
    }
  }

  private static void checkEquals(Object expected, Object actual, String message) {
    check(expected.equals(actual), message + ": expected " + expected + ", got " + actual);
  }

  // a tree of 7 nodes where the children of node i are 2i+1 and 2i+2
  static void testLowestCommonAncestor() {
    int N = 7;
    LowestCommonAncestor.TreeNode[] nodes = new LowestCommonAncestor.TreeNode[N];
    for (int i = N - 1; i >= 0; --i) {
      nodes[i] = new LowestCommonAncestor.TreeNode(i);
      if (2 * i + 2 < N) {
        nodes[i].left = nodes[2 * i + 1];
        nodes[i].right = nodes[2 * i + 2];
      }
    }

    LowestCommonAncestor ancestor = new LowestCommonAncestor();
    for (int p = 0; p < N; ++p) {
      for (int q = 0; q < N; ++q) {
        // the larger index is never above the smaller one, so move it up until they meet
        int a = p;
        int b = q;
        while (a != b) {
          if (a > b) {
            a = (a - 1) / 2;
          } else {
            b = (b - 1) / 2;
          }
        }
        checkEquals(a, ancestor.lowestCommonAncestor(nodes[0], nodes[p], nodes[q]).val,
            "ancestor of " + p + " and " + q);
      }
    }
  }

  // compare with a standard queue
  static void testQueueUsingStack() {
    QueueUsingStack queue = new QueueUsingStack();
    ArrayDeque<Integer> expected = new ArrayDeque<Integer>();
    Random random = new Random(1);
    for (int i = 0; i < 1000; ++i) {
      if (expected.isEmpty() || random.nextBoolean()) {
        queue.push(i);
        expected.add(i);
      } else {
        queue.pop();
        expected.remove();
      }
      checkEquals(expected.isEmpty(), queue.empty(), "empty at step " + i);
      if (!expected.isEmpty()) {
        checkEquals(expected.peek(), queue.peek(), "peek at step " + i);
      }
    }
  }

  private static void checkRotate(String expected, int k) {
    int[] nums = {1, 2, 3, 4, 5};
    new RotateArray().rotate(nums, k);
    checkEquals(expected, Arrays.toString(nums), "rotate by " + k);
  }

  static void testRotateArray() {
    checkRotate("[1, 2, 3, 4, 5]", 0);
    checkRotate("[5, 1, 2, 3, 4]", 1);
    checkRotate("[3, 4, 5, 1, 2]", 3);
    checkRotate("[1, 2, 3, 4, 5]", 5);
    checkRotate("[4, 5, 1, 2, 3]", 7);
    checkRotate("[1, 2, 3, 4, 5]", -1); // only right rotation is supported
  }

  static void testUglyNumber() {
    UglyNumber ugly = new UglyNumber();
    for (int num = -100; num <= 2000; ++num) {
      int rest = num;
      for (int factor : new int[] {2, 3, 5}) {
        while (rest > 0 && rest % factor == 0) {
          rest /= factor;
        }
      }
      checkEquals(rest == 1, ugly.isUgly(num), "isUgly(" + num + ")");
    }
  }

  public static void main(String[] args) {
    testLowestCommonAncestor();
    testQueueUsingStack();
    testRotateArray();
    testUglyNumber();
    System.out.println("All 4 LeetCode tests passed");
  }
}
