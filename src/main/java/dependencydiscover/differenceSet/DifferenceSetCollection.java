package dependencydiscover.differenceSet;

import DynSOD.AttributePair;
import DynSOD.AttributeSet;
import DynSOD.IntPair;
import dependencydiscover.dataframe.DataFrame;
import util.Utils;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class DifferenceSetCollection {
    private ArrayList<DifferenceSet> differenceSets = new ArrayList<>();

    public DifferenceSetCollection() {
    }

    //Generate minimal Difference Set without greater and attribute in vlue
    public List<Long> minimalizeDifferentSet(long value) {
        List<Long> values = new ArrayList<>();
        long mask = ~(value);
        for (DifferenceSet differenceSet : differenceSets)
            values.add(differenceSet.value & mask);
        return Utils.findMinLongSets(values);
    }

    //Generate minimal Difference Set without greater and attribute
    public List<Long> minimalizeDifferentSet(int attribute) {
        return minimalizeDifferentSet(1L << attribute);
    }

    //Generate Difference Set include 1(great)~2
    public DifferenceSetCollection filtDifferenceSet(long value, long greater) {
        DifferenceSetCollection result = new DifferenceSetCollection();
        for (DifferenceSet differenceSet : differenceSets) {
            if ((differenceSet.value & value) == value) {
                long greMask = differenceSet.greater & value;
                if (greMask == greater || (greMask ^ greater) == value) {
                    result.add(differenceSet);
                }
            }
        }
        return result;
    }

    //Generate Difference Set List which list[i] containing i
    public ArrayList<DifferenceSetCollection> filtDifferenceSet(int cols) {
        ArrayList<DifferenceSetCollection> result = new ArrayList<>(cols);
        for (int i = 0; i < cols; i++) {
            result.add(new DifferenceSetCollection());
        }
        for (DifferenceSet differenceSet : differenceSets) {
            long value = differenceSet.value;
            int pos = 0;
            while (value > 0) {
                if ((value & 1) != 0) result.get(pos).add(differenceSet);
                pos++;
                value >>>= 1;
            }
        }
        return result;
    }

    public void add(DifferenceSet ds) {
        differenceSets.add(ds);
    }

    public void generateDifferenceSet(DataFrame data) {
        generateDifferenceSet(data.getData(), data.getRowCount(), data.getColumnCount());
    }

    public void generateDifferenceSet(List<List<Integer>> data, int rows, int cols) {
        //sorted
        List<HashSet<DifferenceSet>> buckets = new ArrayList<>(cols + 1);
        for (int i = 0; i <= cols; i++)
            buckets.add(new HashSet<>());

        for (int i = 0; i < rows - 1; ++i) {
            for (int j = i + 1; j < rows; ++j) {
                DifferenceSet differenceSet = computeDifferenceSet(data.get(i), data.get(j));
                buckets.get(differenceSet.bitCount()).add(differenceSet);
            }
        }

        for (HashSet<DifferenceSet> bucket : buckets)
            differenceSets.addAll(bucket);
    }
    public void generateDifferenceSet(DataFrame data, Set<IntPair> intPairSet) {
        int cols = data.getColumnCount();
        //sorted
        List<HashSet<DifferenceSet>> buckets = new ArrayList<>(cols + 1);
        for (int i = 0; i <= cols; i++)
            buckets.add(new HashSet<>());

        for(IntPair pair:intPairSet){
            DifferenceSet differenceSet = computeDifferenceSet(data.getRow(pair.first), data.getRow(pair.second));
            buckets.get(differenceSet.bitCount()).add(differenceSet);
        }
        for (HashSet<DifferenceSet> bucket : buckets)
            differenceSets.addAll(bucket);
    }

    public DifferenceSet computeDifferenceSet(List<Integer> l1, List<Integer> l2) {
        long value = 0;
        long greater = 0;

        for (int i = 0; i < l1.size(); i++) {
            int a = l1.get(i);
            int b = l2.get(i);
            if (a != b) {
                value |= (1L << i);
                if (a > b) {
                    greater |= (1L << i);
                }
            }
        }
        return new DifferenceSet(value, greater);
    }
    public long computeInfectedOD(Set<AttributePair> ocd){
        long fdRhs = 0;
        for(DifferenceSet differenceSet:differenceSets){
            fdRhs |= differenceSet.value;
            ocd.addAll(differenceSet.computeOCD());
        }
        return fdRhs;
    }
}
