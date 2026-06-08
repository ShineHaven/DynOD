package DynSOD;

import contexttree.ViorowsSet;

import java.util.List;
import java.util.Objects;

public class IntPair {
    public int first;
    public int second;

    public IntPair(int a, int b) {
        if (a <= b) {
            this.first = a;
            this.second = b;
        } else {
            this.first = b;
            this.second = a;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        IntPair intPair = (IntPair) o;
        return first == intPair.first && second == intPair.second;
    }
    public boolean contains(int num) {
        return first == num || second == num;
    }

    @Override
    public int hashCode() {
        return Objects.hash(first, second);
    }

    @Override
    public String toString() {
        return "(" + first + ", " + second + ")";
    }

    public static void main(String[] args) {
        IntPair pair1 = new IntPair(1, 2);
        IntPair pair2 = new IntPair(1, 2);

        System.out.println("pair1 equals pair2: " + pair1.equals(pair2));
        System.out.println("pair1 hashCode: " + pair1.hashCode());
        System.out.println("pair2 hashCode: " + pair2.hashCode());

        java.util.HashSet<IntPair> set = new java.util.HashSet<>();
        set.add(pair1);
        set.add(pair2);
        System.out.println(pair1.equals(pair2));

        System.out.println("HashSet size: " + set.size());
    }
}
