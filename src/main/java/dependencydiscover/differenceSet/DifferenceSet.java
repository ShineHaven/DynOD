package dependencydiscover.differenceSet;

import DynSOD.AttributePair;
import DynSOD.AttributeSet;
import dependencydiscover.predicate.Operator;
import dependencydiscover.predicate.SingleAttributePredicate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DifferenceSet {
    public long value;
    public long greater;

    public DifferenceSet(long value, long greater) {
        this.value = value;
        this.greater = greater;
    }

    public int bitCount() {
        return Long.bitCount(value);
    }

    public boolean contain(int attribute) {
        return (value & (1L << attribute)) != 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DifferenceSet that = (DifferenceSet) o;
        return value == that.value && (greater == that.greater || ((greater ^ that.greater) == value));
    }

    @Override
    public int hashCode() {
        return Long.hashCode(value) + Long.hashCode(greater & ~value);
    }

    public Set<AttributePair> computeOCD(){
        Set<AttributePair> ocds = new HashSet<>();

        List<Integer> attributes = new ArrayList<>();
        int index = 0;
        long valueTmp = value;
        while(valueTmp > 0){
            if((valueTmp & 1L) != 0L){
                attributes.add(index);
            }
            valueTmp >>>= 1;
            ++index;
        }

        int size = attributes.size();
        for (int i = 0; i < size; i++) {
            int attrA = attributes.get(i);
            for (int j = i + 1; j < size; j++) {
                int attrB = attributes.get(j);

                boolean aGreaterBit = (greater & (1L << attrA)) != 0;
                boolean bGreaterBit = (greater & (1L << attrB)) != 0;

                if (aGreaterBit != bGreaterBit) {
                    ocds.add(new AttributePair(new SingleAttributePredicate(attrA, Operator.LESSEQUAL),attrB));
                } else {
                    ocds.add(new AttributePair(new SingleAttributePredicate(attrA, Operator.GREATEREQUAL),attrB));
                }
            }
        }
        return ocds;
    }


    public static void main(String[] args) {
        long v1 = 0b01111111;
        long v2 = 0b01111111;
        long v3 = 0b01010010;
        long g1 = 0b00000100;
        long g2 = 0b00000100;
        long g3 = 0b01100000;
        DifferenceSet s1 = new DifferenceSet(v1, g1);
        DifferenceSet s2 = new DifferenceSet(v2, g2);
        DifferenceSet s3 = new DifferenceSet(v3, g3);
        System.out.println(s1.equals(s2));
        System.out.println(!s3.equals(s1));
        HashSet<DifferenceSet> res = new HashSet<>();
        res.add(s1);
        System.out.println(res.size() == 1);
        res.add(s2);
        System.out.println(res.size() == 1);
        res.add(s3);
        System.out.println(res.size() == 2);
        System.out.println(s1.contain(1));
    }
}
