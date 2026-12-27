/*
  Coursera - Algorithms Part II

  Week 1 - Interview Questions

  Question 3: Successor with delete.

  Given a set of N integers S={0,1,...,N−1} and a sequence of requests of the
  following form:
  - Remove x from S
  - Find the successor of x: the smallest y in S such that y≥x.

  Design a data type so that all operations (except construction) should take
  logarithmic time or better.
*/

/*
  Solution:
  Use union find data structure to mark successor of each integer. When an
  integer is removed, it is connected to the next integer in the list (which
  may already be connected to integers farther up the list). The successor is
  then the largest integer in the connected component.

  Weighted quick union keeps the trees balanced, so union and find both take
  logarithmic time. Weighting means the root of a tree is not always its
  largest integer, so the largest is tracked separately for each root. See
  findMax() in WeightedQuickUnionUF.java (in this directory).
*/

class SuccessorWithDelete {

  private WeightedQuickUnionUF uf;

  public SuccessorWithDelete(int N) {
    uf = new WeightedQuickUnionUF(N);
  }

  public void remove(int x) {
    uf.union(x, x+1);
  }

  public int successor(int x) {
    return uf.findMax(x);
  }

  public static void main(String[] args) {
    int N = 50;
    SuccessorWithDelete swd = new SuccessorWithDelete(50);
    System.out.println(swd.successor(10));
    swd.remove(11);
    swd.remove(13);
    swd.remove(12);
    swd.remove(10);
    swd.remove(9);
    swd.remove(15);
    System.out.println(swd.successor(8));
    System.out.println(swd.successor(9));
    System.out.println(swd.successor(10));
  }
}
