/**
 * Coursera - Algorithms Part I
 * Week 1 - Interview Questions - Union Find
 *
 * Question 1: Social network connectivity
 *
 * Given a social network containing N members and a log file containing M
 * timestamps at which times pairs of members formed friendships, design an
 * algorithm to determine the earliest time at which all members are connected
 * (i.e., every member is a friend of a friend of a friend ... of a friend).
 * Assume that the log file is sorted by timestamp and that friendship is an
 * equivalence relation. The running time of your algorithm should be MlogN or
 * better and use extra space proportional to N.
 */

/**
 * Solution:
 *
 * Use a union-find data structure with each site representing a social network
 * member. Add unions between sites in time order of friendships being formed.
 * After each union is added, check the number of connected components
 * within the union-find data structure. If only one, all members are connected.
 *
 * Must keep track of number of unique components. Decreases when a union occurs
 * between different components.
 */

/**
 * Determine when all members of a social network are connected.
 */
class SocialNetworkConnectivity {

  private WeightedQuickUnionUF uf;
  private int numComponents;

  public SocialNetworkConnectivity(int N) {
    uf = new WeightedQuickUnionUF(N);
    numComponents = N;
  }

  public void addFriendship(int p1, int p2) {
    if (!uf.connected(p1, p2)) {
      --numComponents;
    }
    uf.union(p1,p2);
  }

  public boolean fullyConnected() {
    return this.numComponents == 1;
  }

  public static void main(String[] args) {
    // friendships in time order: timestamp, member, member
    int[][] log = { {1, 0, 1}, {3, 2, 3}, {4, 1, 0}, {7, 1, 3}, {9, 4, 2}, {12, 0, 4} };

    SocialNetworkConnectivity network = new SocialNetworkConnectivity(5);
    for (int[] entry : log) {
      network.addFriendship(entry[1], entry[2]);
      if (network.fullyConnected()) {
        System.out.println("All members connected at: " + entry[0]);
        break;
      }
    }
  }

}
