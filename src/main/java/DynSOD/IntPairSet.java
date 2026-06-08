package DynSOD;

import contexttree.ViorowsSet;
import dependencydiscover.dataframe.DataFrame;
import dependencydiscover.differenceSet.DifferenceSetCollection;

import javax.xml.crypto.Data;
import java.util.*;

public class IntPairSet {
    Set<IntPair> intPairSet;
    Map<Integer, Integer> valueToCount;

    DifferenceSetCollection differenceSetCollection;

    public IntPairSet() {
        this.intPairSet = new HashSet<>();
        this.valueToCount = new HashMap<>();
    }

    public Set<IntPair> getIntPairSet() {
        return intPairSet;
    }

    public void add(int a, int b) {
        IntPair newPair = new IntPair(a, b);
        if (intPairSet.add(newPair)) {
            updateCount(a, 1);
            updateCount(b, 1);
        }
    }
    public void add(ViorowsSet viorowsSet) {
        for (List<Integer> list : viorowsSet.getSet()) {
            add(list.get(0), list.get(1));
        }
    }
    public boolean remove(int a, int b) {
        IntPair pair = new IntPair(a, b);
        if (intPairSet.remove(pair)) {
            updateCount(a, -1);
            updateCount(b, -1);
            return true;
        }
        return false;
    }
    private void updateCount(int value, int delta) {
        int currentCount = valueToCount.getOrDefault(value, 0);
        int newCount = currentCount + delta;

        if (newCount > 0) {
            valueToCount.put(value, newCount);
        } else {
            valueToCount.remove(value);
        }
    }
    public int getCount(int value) {
        return valueToCount.getOrDefault(value, 0);
    }

    public DifferenceSetCollection getDifferenceSetCollection() {
        return differenceSetCollection;
    }

    public boolean containsValue(int value) {
        return valueToCount.containsKey(value);
    }
    public boolean containsPairs(IntPair pairs) {
        return intPairSet.contains(pairs);
    }
    public IntPairSet delete(Set<Integer> rows) {
        IntPairSet deletedPairs = new IntPairSet();
        Iterator<IntPair> iterator = intPairSet.iterator();
        while (iterator.hasNext()) {
            IntPair pair = iterator.next();
            if (rows.contains(pair.first) || rows.contains(pair.second)) {
                deletedPairs.add(pair.first, pair.second);
                iterator.remove();
                updateCount(pair.first, -1);
                updateCount(pair.second, -1);
            }
        }
        return deletedPairs;
    }

    public void generateDifferentSet(DataFrame data){
        differenceSetCollection = new DifferenceSetCollection();
        differenceSetCollection.generateDifferenceSet(data,intPairSet);
    }

    public IntPairSet updateAfterDataDeletion(Set<Integer> deletedIndexes) {
        if (deletedIndexes == null || deletedIndexes.isEmpty()) {
            return new IntPairSet();
        }

        List<Integer> sortedDeleted = new ArrayList<>(deletedIndexes);
        Collections.sort(sortedDeleted);

        Set<IntPair> newPairs = new HashSet<>();
        IntPairSet deletedPairs = new IntPairSet();
        Iterator<IntPair> iterator = intPairSet.iterator();
        while (iterator.hasNext()) {
            IntPair pair = iterator.next();
            int originalFirst = pair.first;
            int originalSecond = pair.second;

            if (deletedIndexes.contains(originalFirst) || deletedIndexes.contains(originalSecond)) {
                deletedPairs.add(originalFirst,originalSecond);
                iterator.remove();
                updateCount(originalFirst, -1);
                updateCount(originalSecond, -1);
                continue;
            }

            int newFirst = getNewIndex(originalFirst, sortedDeleted);
            int newSecond = getNewIndex(originalSecond, sortedDeleted);

            iterator.remove();
            updateCount(originalFirst, -1);
            updateCount(originalSecond, -1);

            newPairs.add(new IntPair(newFirst, newSecond));
        }

        for (IntPair newPair : newPairs) {
            intPairSet.add(newPair);
            updateCount(newPair.first, 1);
            updateCount(newPair.second, 1);
        }
        return deletedPairs;
    }
    private int getNewIndex(int originalIndex, List<Integer> sortedDeleted) {
        int deletedCount = 0;
        for (int delIndex : sortedDeleted) {
            if (delIndex < originalIndex) {
                deletedCount++;
            } else if (delIndex == originalIndex) {
                return -1;
            } else {
                break;
            }
        }
        return originalIndex - deletedCount;
    }
}
