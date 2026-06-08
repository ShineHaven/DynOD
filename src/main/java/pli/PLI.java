package pli;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import contexttree.AllOcdTree;
import dependencydiscover.dataframe.DataFrame;
import dependencydiscover.predicate.Operator;
import dependencydiscover.predicate.SingleAttributePredicate;
import DynSOD.AttributeSet;
import DynSOD.DataAndDataAndIndex;
import util.Timer;

public class PLI {

    private List<Integer> indexes;

    private List<Integer> begins;
    private static Set<Integer> includeIndexs = new HashSet<>();
    private static DataFrame data;
    final private static int singletonValueId = 0;

    public static long mergeTime = 0;
    public static long validateTime = 0;
    public static long cloneTime = 0;
    public static final int CACHE_SIZE = 10000;
    private int[] probingTableCache;

    public static final PLICache cache = new PLICache() {};

    public PLI() {
    }

    public PLI(DataFrame data) {
        indexes = new ArrayList<>();
        for (int i = 0; i < data.getTupleCount(); i++) {
            indexes.add(i);
        }
        begins = new ArrayList<>();
        if (data.getTupleCount() != 0) {
            begins.add(0);
        }
        begins.add(data.getTupleCount());
    }

    public PLI(PLI origin) {
        this.indexes = new ArrayList<>(origin.indexes);
        this.begins = new ArrayList<>(origin.begins);
        if (origin.probingTableCache != null) {
            this.probingTableCache = new int[origin.probingTableCache.length];
            System.arraycopy(origin.probingTableCache, 0, this.probingTableCache, 0, origin.probingTableCache.length);
        } else {
            this.probingTableCache = null;
        }
    }


    public static void initialDynPLI(Set<Integer> deleteRowIndexs){
        mergeTime = 0;
        PLINode root = cache.root;
        root.setNode(root.sp.filtIncludeClusterAndDeleteIndex(deleteRowIndexs));
        for(PLINode node : root.nextNodes){
            node.setNode(node.sp.filtIncludeClusterAndDeleteIndex(deleteRowIndexs));
            node.nextNodes = new ArrayList<>();
        }

    }
    public PLI filtIncludeClusterAndDeleteIndex(Set<Integer> deleteRowIndexs) {
        util.Timer timer = new util.Timer();
        List<Integer> newIndexes = new ArrayList<>();
        List<Integer> newBegins = new ArrayList<>();
        int fillPointer = 0;

        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++) {
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1);

            List<Integer> currentGroup = new ArrayList<>();
            for (int i = groupBegin; i < groupEnd; i++) {
                currentGroup.add(indexes.get(i));
            }

            boolean hasDeleteIndex = false;
            for (int idx : currentGroup) {
                if (deleteRowIndexs.contains(idx)) {
                    hasDeleteIndex = true;
                    break;
                }
            }

            if (hasDeleteIndex) {
                List<Integer> filteredGroup = new ArrayList<>();
                for (int idx : currentGroup) {
                    if (!deleteRowIndexs.contains(idx)) {
                        filteredGroup.add(idx);
                    }
                }

                if (filteredGroup.size() > 1) {
                    newBegins.add(fillPointer);
                    newIndexes.addAll(filteredGroup);
                    fillPointer += filteredGroup.size();
                }
            }
        }

        this.indexes = newIndexes;
        this.begins = newBegins;
        this.begins.add(indexes.size());

        mergeTime += timer.getTimeUsed();
        return this;
    }
    public PLI product(int attribute) {
        util.Timer timer = new util.Timer();
        List<Integer> newIndexes = new ArrayList<>();
        List<Integer> newBegins = new ArrayList<>();
        int fillPointer = 0;

        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++) {
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1);
            HashMap<Integer, List<Integer>> subGroups = new HashMap<>();

            for (int i = groupBegin; i < groupEnd; i++) {
                int index = indexes.get(i);
                int value = data.get(index, attribute);

                if (!subGroups.containsKey(value)) {
                    subGroups.put(value, new ArrayList<>());

                }
                subGroups.get(value).add(index);
            }

            for (List<Integer> newGroup : subGroups.values()) {
                if (newGroup.size() > 1) {
                    newBegins.add(fillPointer);
                    for (int i : newGroup) {
                        newIndexes.add(i);
                        fillPointer++;
                    }
                }
            }
        }
        this.indexes = newIndexes;

        this.begins = newBegins;
        begins.add(indexes.size());

        mergeTime += timer.getTimeUsed();
        return this;
    }
    public PLI productIncludeIndexs(int attribute) {
        util.Timer timer = new util.Timer();
        List<Integer> newIndexes = new ArrayList<>();
        List<Integer> newBegins = new ArrayList<>();
        int fillPointer = 0;

        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++) {
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1);
            HashMap<Integer, List<Integer>> subGroups = new HashMap<>();

            for (int i = groupBegin; i < groupEnd; i++) {
                int index = indexes.get(i);
                int value = data.get(index, attribute);

                if (!subGroups.containsKey(value)) {
                    subGroups.put(value, new ArrayList<>());

                }
                subGroups.get(value).add(index);
            }

            for (List<Integer> newGroup : subGroups.values()) {
                if (newGroup.size() > 1) {
//                    boolean isIncludeIndex = false;
//                    for(int value:newGroup){
//                        if(includeIndexs.contains(value)){
//                            isIncludeIndex = true;
//                            break;
//                        }
//                    }

                    //sorted
                    if(includeIndexs.contains(newGroup.get(newGroup.size()-1))){
                        newBegins.add(fillPointer);
                        for (int i : newGroup) {
                            newIndexes.add(i);
                            fillPointer++;
                        }
                    }
                }
            }
        }
        this.indexes = newIndexes;

        this.begins = newBegins;
        begins.add(indexes.size());

        mergeTime += timer.getTimeUsed();
        return this;
    }
    public PLI productIncludeIndexs(PLI sp) {
        util.Timer timer = new util.Timer();
        List<Integer> newIndexes = new ArrayList<>();
        List<Integer> newBegins = new ArrayList<>();
        int fillPointer = 0;
        int[] probingTable = sp.getProbingTable();
        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++) {
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1);
            HashMap<Integer, List<Integer>> subGroups = new HashMap<>();
            for (int i = groupBegin; i < groupEnd; i++) {
                int index = indexes.get(i);
                int value = probingTable[index];
                if (value == singletonValueId) continue;
                if (!subGroups.containsKey(value)) {
                    subGroups.put(value, new ArrayList<>());
                }
                subGroups.get(value).add(index);
            }
            for (List<Integer> newGroup : subGroups.values()) {
                if (newGroup.size() > 1) {
//                    boolean isIncludeIndex = false;
//                    for(int value:newGroup){
//                        if(includeIndexs.contains(value)){
//                            isIncludeIndex = true;
//                            break;
//                        }
//                    }

                    //sorted
                    if(includeIndexs.contains(newGroup.get(newGroup.size()-1))){
                        newBegins.add(fillPointer);
                        for (int i : newGroup) {
                            newIndexes.add(i);
                            fillPointer++;
                        }
                    }
                }
            }
        }

        this.indexes = newIndexes;

        this.begins = newBegins;
        begins.add(indexes.size());

        mergeTime += timer.getTimeUsed();
        return this;
    }
    public PLI product(PLI sp) {
        util.Timer timer = new util.Timer();
        List<Integer> newIndexes = new ArrayList<>();
        List<Integer> newBegins = new ArrayList<>();
        int fillPointer = 0;
        int[] probingTable = sp.getProbingTable();
        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++) {
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1);
            HashMap<Integer, List<Integer>> subGroups = new HashMap<>();
            for (int i = groupBegin; i < groupEnd; i++) {
                int index = indexes.get(i);
                int value = probingTable[index];
                if (value == singletonValueId) continue;
                if (!subGroups.containsKey(value)) {
                    subGroups.put(value, new ArrayList<>());
                }
                subGroups.get(value).add(index);
            }
            for (List<Integer> newGroup : subGroups.values()) {
                if (newGroup.size() > 1) {//单个元组的簇舍弃
                    newBegins.add(fillPointer);
                    for (int i : newGroup) {
                        newIndexes.add(i);
                        fillPointer++;
                    }
                }
            }
        }

        this.indexes = newIndexes;

        this.begins = newBegins;
        begins.add(indexes.size());

        mergeTime += timer.getTimeUsed();
        return this;
    }


    public Map<Integer,Set<Integer>> splitForSample(int right, int vioNum) {
        util.Timer timer = new util.Timer();
        HashMap<Integer, Integer> index2length = new HashMap<>();
        HashMap<Integer, Integer> index2vioindex = new HashMap<>();
        ArrayList<Integer> vioindex = new ArrayList<>();
        int minlength = 0;
        int minindex = 0;
        Set<Integer> viorows = new HashSet<>();
        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++) {
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1);

            int groupValue = data.get(indexes.get(groupBegin), right);
            for (int i = groupBegin + 1; i < groupEnd; i++) {
                int index = indexes.get(i);
                int value = data.get(index, right);
                if (value != groupValue) {
                    //temp为值相同的个数
                    int temp = trueContextLength(index, indexes.get(groupBegin), right);
                    if(vioindex.size() == 0){
                        vioindex.add(index);
                        index2vioindex.put(index, indexes.get(groupBegin));
                        index2length.put(index, temp);
                        minindex = index;
                        minlength = temp;
                    } else if (vioindex.size() < vioNum) {
                        vioindex.add(index);
                        index2vioindex.put(index, indexes.get(groupBegin));
                        index2length.put(index, temp);
                        if (temp < minlength) {
                            minindex = index;
                            minlength = temp;
                        }
                    } else if (temp > minlength) {
                        vioindex.remove(new Integer(minindex));
                        index2vioindex.remove(minindex);
                        index2length.remove(minindex);
                        vioindex.add(index);
                        index2vioindex.put(index, indexes.get(groupBegin));
                        index2length.put(index, temp);
                        minlength = temp;
                        minindex = index;
                        for (int k : vioindex) {
                            if (index2length.get(k) < minlength) {
                                minindex = k;
                                minlength = index2length.get(k);
                            }
                        }
                    }
                }
            }
        }
        Map<Integer,Set<Integer>> vioMap = new HashMap<>();
        for (int index : vioindex) {
            int indexKey = index2vioindex.get(index);
            if(!vioMap.containsKey(indexKey)){
                Set<Integer> indexValue = new HashSet<>();
                indexValue.add(index);
                vioMap.put(indexKey,indexValue);
            }else{
                vioMap.get(indexKey).add(index);
            }
        }

//        for (int index : vioindex) {
//            viorows.add(index);
//            viorows.add(index2vioindex.get(index));
//        }
        validateTime += timer.getTimeUsed();
        return vioMap;
    }
    public Map<Integer,Set<Integer>> splitForSampleRandom(int right, int vioNum) {
        util.Timer timer = new util.Timer();
        HashMap<Integer, Integer> index2length = new HashMap<>();
        HashMap<Integer, Integer> index2vioindex = new HashMap<>();
        ArrayList<Integer> vioindex = new ArrayList<>();
        int minlength = 0;
        int minindex = 0;
        Set<Integer> viorows = new HashSet<>();
        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++) {
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1);

            int groupValue = data.get(indexes.get(groupBegin), right);
            for (int i = groupBegin + 1; i < groupEnd; i++) {
                int index = indexes.get(i);
                int value = data.get(index, right);
                if (value != groupValue) {
                    //temp为值相同的个数
                    int temp = trueContextLength(index, indexes.get(groupBegin), right);
                    if (vioindex.size() < vioNum) {
                        vioindex.add(index);
                        index2vioindex.put(index, indexes.get(groupBegin));
                        index2length.put(index, temp);
                        if (temp < minlength) {
                            minindex = index;
                            minlength = temp;
                        }
                    }
                    if(vioindex.size() == vioNum){
//                        Map<Integer,Set<Integer>> vioMap = new HashMap<>();
//                        Set<Integer> s = new HashSet<>();
//                        s.add(2);
//                        vioMap.put(1,s);
//                        return vioMap;
                        break;
                    }
                }

            }
            if(vioindex.size() == vioNum){
                break;
            }
        }
        Map<Integer,Set<Integer>> vioMap = new HashMap<>();
        for (int index : vioindex) {
            int indexKey = index2vioindex.get(index);
            if(!vioMap.containsKey(indexKey)){
                Set<Integer> indexValue = new HashSet<>();
                indexValue.add(index);
                vioMap.put(indexKey,indexValue);
            }else{
                vioMap.get(indexKey).add(index);
            }
        }

//        for (int index : vioindex) {
//            viorows.add(index);
//            viorows.add(index2vioindex.get(index));
//        }
        validateTime += timer.getTimeUsed();
        return vioMap;
    }

    public Map<Integer, Set<Integer>> swapForSampleIncludeMaxMin(SingleAttributePredicate left, int right, int vioNum) {
        util.Timer timer = new util.Timer();
        Set<Integer> viorows = new HashSet<>();
        HashMap<Integer, Integer> index2length = new HashMap<>(); // 违反样本的上下文长度
        HashMap<Integer, Integer> index2vioindex = new HashMap<>(); // 违反对（当前索引->对应逆序索引）
        ArrayList<Integer> vioindex = new ArrayList<>(); // 违反样本索引列表
        int minlength = Integer.MIN_VALUE; // 最小上下文长度（用于替换样本）
        int minindex = -1;
        boolean leftFD = true; // 左功能依赖标记（所有元组left值相同）
        boolean rightFD = true; // 右功能依赖标记（所有元组right值相同）

        // 遍历每个分区
        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++) {
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1);

            // 存储：left值 -> (maxRight, maxIndex, minRight, minIndex)
            // 记录每个left值对应的最大right、最小right及其索引
            Map<Integer, LeftMinMax> left2MinMax = new HashMap<>();
            // 初始化rightFD基准值（分区第一个元组的right值）
            int rightValPre = data.get(indexes.get(groupBegin), right);

            // 遍历分区内元组，构建left->最大/最小right映射，更新leftFD和rightFD
            for (int i = groupBegin; i < groupEnd; ++i) {
                int index = indexes.get(i);
                int leftVal = filteredDataFrameGet(data, index, left); // 处理left属性（考虑运算符）
                int rightVal = data.get(index, right);

                // 更新rightFD：若当前right值与基准值不同，则不满足右功能依赖
                if (rightFD && rightVal != rightValPre) {
                    rightFD = false;
                }

                // 初始化或更新当前left值的最大/最小right信息
                if (!left2MinMax.containsKey(leftVal)) {
                    // 首次出现该left值：最大和最小均为当前值
                    if (leftFD && !left2MinMax.isEmpty()) {
                        leftFD = false; // 存在多个left值，不满足左功能依赖
                    }
                    left2MinMax.put(leftVal, new LeftMinMax(rightVal, index, rightVal, index));
                } else {
                    // 已存在该left值：更新最大/最小值
                    LeftMinMax curr = left2MinMax.get(leftVal);
                    // 更新最大值（仅保留更大的，相等时不更新索引）
                    if (rightVal > curr.maxRight) {
                        curr.maxRight = rightVal;
                        curr.maxIndex = index;
                    }
                    // 更新最小值（仅保留更小的，相等时不更新索引）
                    if (rightVal < curr.minRight) {
                        curr.minRight = rightVal;
                        curr.minIndex = index;
                    }
                }
            }

            // 筛选条件：至少2个不同left值，且不满足左/右功能依赖，且包含includeIndexs中的索引
            if (left2MinMax.size() < 2 || leftFD || rightFD) {
                continue;
            }

            // 检查当前分区是否有includeIndexs中的索引（无则跳过）
            boolean hasIncludeIndex = false;
            for (LeftMinMax minMax : left2MinMax.values()) {
                if (includeIndexs.contains(minMax.maxIndex) || includeIndexs.contains(minMax.minIndex)) {
                    hasIncludeIndex = true;
                    break;
                }
            }
            if (!hasIncludeIndex) {
                continue;
            }

            // 收集所有left值的信息，用于排序和逆序检查
            List<LeftMinMaxEntry> entries = new ArrayList<>();
            for (Map.Entry<Integer, LeftMinMax> entry : left2MinMax.entrySet()) {
                int leftVal = entry.getKey();
                LeftMinMax minMax = entry.getValue();
                entries.add(new LeftMinMaxEntry(leftVal, minMax.maxRight, minMax.maxIndex, minMax.minRight, minMax.minIndex));
            }

            // 按left值升序排序
            entries.sort(Comparator.comparingInt(e -> e.leftVal));

            // 检查逆序：前一个left的maxRight > 后一个left的minRight
            for (int i = 0; i < entries.size() - 1; i++) {
                LeftMinMaxEntry curr = entries.get(i); // 当前left条目
                LeftMinMaxEntry next = entries.get(i + 1); // 下一个left条目

                // 核心判断：前一个left的最大值 > 后一个left的最小值
                if (curr.maxRight > next.minRight) {
                    // 计算两个索引的上下文长度（排除left和right属性）
                    // 取当前max索引和下一个min索引作为违反对
                    int contextLength = trueContextLength(curr.maxIndex, next.minIndex, right, left.attribute);

                    // 管理违反样本列表（最多保留vioNum个，优先保留上下文长的）
                    if (vioindex.size() < vioNum) {
                        // 未达上限，直接添加
                        vioindex.add(curr.maxIndex);
                        index2vioindex.put(curr.maxIndex, next.minIndex);
                        index2length.put(curr.maxIndex, contextLength);
                        // 更新最小长度和对应索引
                        if (contextLength > minlength || minindex == -1) {
                            minlength = contextLength;
                            minindex = curr.maxIndex;
                        }
                    } else {
                        // 已达上限，替换上下文长度最小的样本
                        if (contextLength > minlength) {
                            // 移除最小的
                            vioindex.remove(Integer.valueOf(minindex));
                            index2vioindex.remove(minindex);
                            index2length.remove(minindex);
                            // 添加新的
                            vioindex.add(curr.maxIndex);
                            index2vioindex.put(curr.maxIndex, next.minIndex);
                            index2length.put(curr.maxIndex, contextLength);
                            // 重新计算最小长度
                            minlength = Integer.MIN_VALUE;
                            for (int idx : vioindex) {
                                int len = index2length.get(idx);
                                if (len < minlength) {
                                    minlength = len;
                                    minindex = idx;
                                }
                            }
                        }
                    }
                }
            }
        }

        // 整理违反样本映射
        Map<Integer, Set<Integer>> vioMap = new HashMap<>();
        for (int index : vioindex) {
            int pairedIndex = index2vioindex.get(index);
            vioMap.computeIfAbsent(index, k -> new HashSet<>()).add(pairedIndex);
            viorows.add(index);
            viorows.add(pairedIndex);
        }

        // 标记左/右功能依赖（与原有逻辑一致）
        if (leftFD) {
            vioMap.put(-1, new HashSet<>());
        }
        if (rightFD) {
            vioMap.put(-2, new HashSet<>());
        }

        validateTime += timer.getTimeUsed();
        return vioMap;
    }

    public Map<Integer, Set<Integer>> swapForSampleIncludeMaxMinNoIncremental(SingleAttributePredicate left, int right, int vioNum) {
        util.Timer timer = new util.Timer();
        Set<Integer> viorows = new HashSet<>();
        HashMap<Integer, Integer> index2length = new HashMap<>(); // 违反样本的上下文长度
        HashMap<Integer, Integer> index2vioindex = new HashMap<>(); // 违反对（当前索引->对应逆序索引）
        ArrayList<Integer> vioindex = new ArrayList<>(); // 违反样本索引列表
        int minlength = Integer.MIN_VALUE; // 最小上下文长度（用于替换样本）
        int minindex = -1;
        boolean leftFD = true; // 左功能依赖标记（所有元组left值相同）
        boolean rightFD = true; // 右功能依赖标记（所有元组right值相同）

        // 遍历每个分区
        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++) {
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1);

            // 存储：left值 -> (maxRight, maxIndex, minRight, minIndex)
            // 记录每个left值对应的最大right、最小right及其索引
            Map<Integer, LeftMinMax> left2MinMax = new HashMap<>();
            // 初始化rightFD基准值（分区第一个元组的right值）
            int rightValPre = data.get(indexes.get(groupBegin), right);

            // 遍历分区内元组，构建left->最大/最小right映射，更新leftFD和rightFD
            for (int i = groupBegin; i < groupEnd; ++i) {
                int index = indexes.get(i);
                int leftVal = filteredDataFrameGet(data, index, left); // 处理left属性（考虑运算符）
                int rightVal = data.get(index, right);

                // 更新rightFD：若当前right值与基准值不同，则不满足右功能依赖
                if (rightFD && rightVal != rightValPre) {
                    rightFD = false;
                }

                // 初始化或更新当前left值的最大/最小right信息
                if (!left2MinMax.containsKey(leftVal)) {
                    // 首次出现该left值：最大和最小均为当前值
                    if (leftFD && !left2MinMax.isEmpty()) {
                        leftFD = false; // 存在多个left值，不满足左功能依赖
                    }
                    left2MinMax.put(leftVal, new LeftMinMax(rightVal, index, rightVal, index));
                } else {
                    // 已存在该left值：更新最大/最小值
                    LeftMinMax curr = left2MinMax.get(leftVal);
                    // 更新最大值（仅保留更大的，相等时不更新索引）
                    if (rightVal > curr.maxRight) {
                        curr.maxRight = rightVal;
                        curr.maxIndex = index;
                    }
                    // 更新最小值（仅保留更小的，相等时不更新索引）
                    if (rightVal < curr.minRight) {
                        curr.minRight = rightVal;
                        curr.minIndex = index;
                    }
                }
            }

            // 筛选条件：至少2个不同left值，且不满足左/右功能依赖，且包含includeIndexs中的索引
            if (left2MinMax.size() < 2 || leftFD || rightFD) {
                continue;
            }

//            // 检查当前分区是否有includeIndexs中的索引（无则跳过）
//            boolean hasIncludeIndex = false;
//            for (LeftMinMax minMax : left2MinMax.values()) {
//                if (includeIndexs.contains(minMax.maxIndex) || includeIndexs.contains(minMax.minIndex)) {
//                    hasIncludeIndex = true;
//                    break;
//                }
//            }
//            if (!hasIncludeIndex) {
//                continue;
//            }

            // 收集所有left值的信息，用于排序和逆序检查
            List<LeftMinMaxEntry> entries = new ArrayList<>();
            for (Map.Entry<Integer, LeftMinMax> entry : left2MinMax.entrySet()) {
                int leftVal = entry.getKey();
                LeftMinMax minMax = entry.getValue();
                entries.add(new LeftMinMaxEntry(leftVal, minMax.maxRight, minMax.maxIndex, minMax.minRight, minMax.minIndex));
            }

            // 按left值升序排序
            entries.sort(Comparator.comparingInt(e -> e.leftVal));

            // 检查逆序：前一个left的maxRight > 后一个left的minRight
            for (int i = 0; i < entries.size() - 1; i++) {
                LeftMinMaxEntry curr = entries.get(i); // 当前left条目
                LeftMinMaxEntry next = entries.get(i + 1); // 下一个left条目

                // 核心判断：前一个left的最大值 > 后一个left的最小值
                if (curr.maxRight > next.minRight) {
                    // 计算两个索引的上下文长度（排除left和right属性）
                    // 取当前max索引和下一个min索引作为违反对
                    int contextLength = trueContextLength(curr.maxIndex, next.minIndex, right, left.attribute);

                    // 管理违反样本列表（最多保留vioNum个，优先保留上下文长的）
                    if (vioindex.size() < vioNum) {
                        // 未达上限，直接添加
                        vioindex.add(curr.maxIndex);
                        index2vioindex.put(curr.maxIndex, next.minIndex);
                        index2length.put(curr.maxIndex, contextLength);
                        // 更新最小长度和对应索引
                        if (contextLength > minlength || minindex == -1) {
                            minlength = contextLength;
                            minindex = curr.maxIndex;
                        }
                    } else {
                        // 已达上限，替换上下文长度最小的样本
                        if (contextLength > minlength) {
                            // 移除最小的
                            vioindex.remove(Integer.valueOf(minindex));
                            index2vioindex.remove(minindex);
                            index2length.remove(minindex);
                            // 添加新的
                            vioindex.add(curr.maxIndex);
                            index2vioindex.put(curr.maxIndex, next.minIndex);
                            index2length.put(curr.maxIndex, contextLength);
                            // 重新计算最小长度
                            minlength = Integer.MIN_VALUE;
                            for (int idx : vioindex) {
                                int len = index2length.get(idx);
                                if (len < minlength) {
                                    minlength = len;
                                    minindex = idx;
                                }
                            }
                        }
                    }
                }
            }
        }

        // 整理违反样本映射
        Map<Integer, Set<Integer>> vioMap = new HashMap<>();
        for (int index : vioindex) {
            int pairedIndex = index2vioindex.get(index);
            vioMap.computeIfAbsent(index, k -> new HashSet<>()).add(pairedIndex);
            viorows.add(index);
            viorows.add(pairedIndex);
        }

        // 标记左/右功能依赖（与原有逻辑一致）
        if (leftFD) {
            vioMap.put(-1, new HashSet<>());
        }
        if (rightFD) {
            vioMap.put(-2, new HashSet<>());
        }

        validateTime += timer.getTimeUsed();
        return vioMap;
    }

    // 辅助类：存储单个left值对应的最大/最小right值及索引
    private static class LeftMinMax {
        int maxRight;  // 该left值对应的最大right值
        int maxIndex;  // 最大right值对应的元组索引
        int minRight;  // 该left值对应的最小right值
        int minIndex;  // 最小right值对应的元组索引

        LeftMinMax(int maxRight, int maxIndex, int minRight, int minIndex) {
            this.maxRight = maxRight;
            this.maxIndex = maxIndex;
            this.minRight = minRight;
            this.minIndex = minIndex;
        }
    }

    // 辅助类：包装left值及对应的最大/最小信息（用于排序）
    private static class LeftMinMaxEntry {
        int leftVal;    // left属性值（已处理运算符）
        int maxRight;   // 该left值的最大right值
        int maxIndex;   // 最大right值的索引
        int minRight;   // 该left值的最小right值
        int minIndex;   // 最小right值的索引

        LeftMinMaxEntry(int leftVal, int maxRight, int maxIndex, int minRight, int minIndex) {
            this.leftVal = leftVal;
            this.maxRight = maxRight;
            this.maxIndex = maxIndex;
            this.minRight = minRight;
            this.minIndex = minIndex;
        }
    }


    public Map<Integer,Set<Integer>> swapForSampleNew(SingleAttributePredicate left, int right, int vioNum) {
        util.Timer timer = new util.Timer();
        Set<Integer> viorows = new HashSet<>();
        HashMap<Integer, Integer> index2length = new HashMap<>();
        HashMap<Integer, Integer> index2vioindex = new HashMap<>();
        ArrayList<Integer> vioindex = new ArrayList<>();
        int minlength = 0;
        int minindex = 0;
        boolean leftFD = true;
        boolean rightFD = true;
        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++) {
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1);

            List<DataAndDataAndIndex> values = new ArrayList<>();
            for (int i = groupBegin; i < groupEnd; i++) {
                int index = indexes.get(i);
                values.add(new DataAndDataAndIndex(filteredDataFrameGet(data, index, left), data.get(index, right),
                        index));
            }

            Collections.sort(values);
            int beforeMax = Integer.MIN_VALUE;
            int groupMax = Integer.MIN_VALUE;
            int beforeMaxIndex = -1;
            int groupMaxIndex = -1;
            int rightFdValue = values.get(0).dataRight;
            for (int i = 0; i < values.size(); i++) {
                int r = values.get(i).dataRight;
                if (rightFD && i != 0 && rightFdValue != r) {
                    rightFD = false;
                }
                if (i == 0 || values.get(i - 1).dataLeft != values.get(i).dataLeft) {//left不同
                    if (leftFD && i != 0) {
                        leftFD = false;
                    }
                    if (beforeMax < groupMax) {
                        beforeMax = groupMax;
                        beforeMaxIndex = groupMaxIndex;
                    }
                    groupMax = r;
                    groupMaxIndex = values.get(i).index;
                } else {//left相同看right
                    groupMax = Math.max(groupMax, r);
                    if (groupMax == r)
                        groupMaxIndex = values.get(i).index;
                }
                if (r < beforeMax) {
                    int temp = trueContextLength(values.get(i).index, beforeMaxIndex, right, left.attribute);
                    if(vioindex.size() == 0){
                        vioindex.add(values.get(i).index);
                        index2vioindex.put(values.get(i).index, beforeMaxIndex);
                        index2length.put(values.get(i).index, temp);
                        minindex = values.get(i).index;
                        minlength = temp;
                    } else if (vioindex.size() < vioNum) {
                        vioindex.add(values.get(i).index);
                        index2vioindex.put(values.get(i).index, beforeMaxIndex);
                        index2length.put(values.get(i).index, temp);
                        if (temp < minlength) {
                            minindex = values.get(i).index;
                            minlength = temp;
                        }
                    } else if (temp > minlength) {
                        vioindex.remove(Integer.valueOf(minindex));
                        index2vioindex.remove(minindex);
                        index2length.remove(minindex);
                        vioindex.add(values.get(i).index);
                        index2vioindex.put(values.get(i).index, beforeMaxIndex);
                        index2length.put(values.get(i).index, temp);
                        minlength = temp;
                        minindex = values.get(i).index;
                        for (int index : vioindex) {
                            if (index2length.get(index) < minlength) {
                                minindex = index;
                                minlength = index2length.get(index);
                            }
                        }
                    }
                }
            }
        }
//        for (int index : vioindex) {
//            viorows.add(index2vioindex.get(index));
//            viorows.add(index);
//        }
        Map<Integer,Set<Integer>> vioMap = new HashMap<>();
        for (int index : vioindex) {
            int indexKey = index2vioindex.get(index);
            if(!vioMap.containsKey(indexKey)){
                Set<Integer> indexValue = new HashSet<>();
                indexValue.add(index);
                vioMap.put(indexKey,indexValue);
            }else{
                vioMap.get(indexKey).add(index);
            }
        }
        if (leftFD) {
            vioMap.put(-1,new HashSet<>());
//            viorows.add(-1);
        }
        if (rightFD) {
            vioMap.put(-2,new HashSet<>());
        }
        validateTime += timer.getTimeUsed();
        return vioMap;
    }
    public Map<Integer,Set<Integer>> swapForSampleRandom(SingleAttributePredicate left, int right, int vioNum) {
        util.Timer timer = new util.Timer();
        Set<Integer> viorows = new HashSet<>();
        HashMap<Integer, Integer> index2length = new HashMap<>();
        HashMap<Integer, Integer> index2vioindex = new HashMap<>();
        ArrayList<Integer> vioindex = new ArrayList<>();
        int minlength = 0;
        int minindex = 0;
        boolean leftFD = true;
        boolean rightFD = true;
        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++) {
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1);

            List<DataAndDataAndIndex> values = new ArrayList<>();
            for (int i = groupBegin; i < groupEnd; i++) {
                int index = indexes.get(i);
                values.add(new DataAndDataAndIndex(filteredDataFrameGet(data, index, left), data.get(index, right),
                        index));
            }

            Collections.sort(values);
            int beforeMax = Integer.MIN_VALUE;
            int groupMax = Integer.MIN_VALUE;
            int beforeMaxIndex = -1;
            int groupMaxIndex = -1;
            int rightFdValue = values.get(0).dataRight;
            for (int i = 0; i < values.size(); i++) {
                int r = values.get(i).dataRight;
                if (rightFD && i != 0 && rightFdValue != r) {
                    rightFD = false;
                }
                if (i == 0 || values.get(i - 1).dataLeft != values.get(i).dataLeft) {//left不同
                    if (leftFD && i != 0) {
                        leftFD = false;
                    }
                    if (beforeMax < groupMax) {
                        beforeMax = groupMax;
                        beforeMaxIndex = groupMaxIndex;
                    }
                    groupMax = r;
                    groupMaxIndex = values.get(i).index;
                } else {//left相同看right
                    groupMax = Math.max(groupMax, r);
                    if (groupMax == r)
                        groupMaxIndex = values.get(i).index;
                }
                if (r < beforeMax) {
                    int temp = trueContextLength(values.get(i).index, beforeMaxIndex, right, left.attribute);
                    if (vioindex.size() < vioNum) {
                        vioindex.add(values.get(i).index);
                        index2vioindex.put(values.get(i).index, beforeMaxIndex);
                        index2length.put(values.get(i).index, temp);
                        if (temp < minlength) {
                            minindex = values.get(i).index;
                            minlength = temp;
                        }
                    }
                    if(vioindex.size()==vioNum){
//                        Map<Integer,Set<Integer>> vioMap = new HashMap<>();
//                        Set<Integer> s = new HashSet<>();
//                        s.add(2);
//                        vioMap.put(1,s);
//                        return vioMap;
                        break;
                    }
                }
            }
            if(vioindex.size()==vioNum){
                break;
            }
        }
        Map<Integer,Set<Integer>> vioMap = new HashMap<>();
        for (int index : vioindex) {
            int indexKey = index2vioindex.get(index);
            if(!vioMap.containsKey(indexKey)){
                Set<Integer> indexValue = new HashSet<>();
                indexValue.add(index);
                vioMap.put(indexKey,indexValue);
            }else{
                vioMap.get(indexKey).add(index);
            }
        }
        if (leftFD) {
            vioMap.put(-1,new HashSet<>());
        }
        if (rightFD) {
            vioMap.put(-2,new HashSet<>());
        }
        validateTime += timer.getTimeUsed();
        return vioMap;
    }



    @Override
    public String toString() {
        return "StrippedPartition{" +
                "indexes=" + indexes +
                ", begins=" + begins +
                '}';
    }

    public PLI deepClone() {
        util.Timer timer = new Timer();
        PLI result = new PLI(this.data);
        result.indexes = new ArrayList<>(indexes);
        result.begins = new ArrayList<>(begins);
        cloneTime += timer.getTimeUsed();
        return result;
    }

    public static PLI getPLI(AttributeSet attributeSet) {
        PLICache cachePtr = cache;
        if (cachePtr.containsKey(attributeSet)) {
            return cachePtr.get(attributeSet);
        }
        ArrayList<PLINode> pliList = cachePtr.getCombinationPLI(attributeSet);
        PLINode minClusterNode = null;
        int minCluster = Integer.MAX_VALUE;
        for (PLINode node : pliList) {
            if (node.getClusterNum() < minCluster) {
                minCluster = node.getClusterNum();
                minClusterNode = node;
            }
        }

        AttributeSet minContext = minClusterNode.context;
        PLI minsp = minClusterNode.sp;
        AttributeSet includedAttributes = null;
        if (minClusterNode != null) {
            includedAttributes = new AttributeSet(minClusterNode.context.getValue());
        }
        ArrayList<PLINode> nodesWithMostNewAttributes = new ArrayList<>();

        while (true) {
            PLINode nodeWithMostNewAttributes = null;
            int maxNewAttributes = 0;

            for (PLINode node : pliList) {
                AttributeSet tempAttributeSet = node.context.union(includedAttributes);
                int newAttributes = tempAttributeSet.getSize() - includedAttributes.getSize();
                if (newAttributes > maxNewAttributes) {
                    maxNewAttributes = newAttributes;
                    nodeWithMostNewAttributes = node;
                }
            }

            if (nodeWithMostNewAttributes == null || maxNewAttributes == 0) {
                break;
            }

            nodesWithMostNewAttributes.add(nodeWithMostNewAttributes);
            includedAttributes = includedAttributes.union(nodeWithMostNewAttributes.context);
        }

        nodesWithMostNewAttributes.sort(Comparator.comparingInt(PLINode::getClusterNum));
        for(PLINode node:nodesWithMostNewAttributes){
            minContext = node.context.union(minContext);
            minsp = minCluster>node.clusterNum?minsp.deepClone().product(node.sp):node.sp.deepClone().product(minsp);
            cachePtr.addPLI(minsp,minContext);
        }
        return minsp;

    }
    public static PLI getIncludePLI(AttributeSet attributeSet) {
        PLICache cachePtr = cache;
        if (cachePtr.containsKey(attributeSet)) {
            return cachePtr.get(attributeSet);
        }
        ArrayList<PLINode> pliList = cachePtr.getCombinationPLI(attributeSet);
        PLINode minClusterNode = null;
        int minCluster = Integer.MAX_VALUE;
        for (PLINode node : pliList) {
            if (node.getClusterNum() < minCluster) {
                minCluster = node.getClusterNum();
                minClusterNode = node;
            }
        }

        AttributeSet minContext = minClusterNode.context;
        PLI minsp = minClusterNode.sp;
        AttributeSet includedAttributes = null;
        if (minClusterNode != null) {
            includedAttributes = new AttributeSet(minClusterNode.context.getValue());
        }
        ArrayList<PLINode> nodesWithMostNewAttributes = new ArrayList<>();

        while (true) {
            PLINode nodeWithMostNewAttributes = null;
            int maxNewAttributes = 0;

            for (PLINode node : pliList) {
                AttributeSet tempAttributeSet = node.context.union(includedAttributes);
                int newAttributes = tempAttributeSet.getSize() - includedAttributes.getSize();
                if (newAttributes > maxNewAttributes) {
                    maxNewAttributes = newAttributes;
                    nodeWithMostNewAttributes = node;
                }
            }

            if (nodeWithMostNewAttributes == null || maxNewAttributes == 0) {
                break;
            }

            nodesWithMostNewAttributes.add(nodeWithMostNewAttributes);
            includedAttributes = includedAttributes.union(nodeWithMostNewAttributes.context);
        }

        nodesWithMostNewAttributes.sort(Comparator.comparingInt(PLINode::getClusterNum));
        for(PLINode node:nodesWithMostNewAttributes){
            minContext = node.context.union(minContext);
            minsp = minCluster>node.clusterNum?minsp.deepClone().productIncludeIndexs(node.sp):node.sp.deepClone().productIncludeIndexs(minsp);
            cachePtr.addPLI(minsp,minContext);
        }
        return minsp;

    }

    private int filteredDataFrameGet(DataFrame data, int tuple, SingleAttributePredicate column) {
        int result = data.get(tuple, column.attribute);

        if (column.operator == Operator.GREATEREQUAL) {
            result = -result;
        }
        return result;
    }

    public int trueContextLength(int index1, int index2, int right) {
        int l = 0;
        List<Integer> a = data.getTuple(index1);
        List<Integer> b = data.getTuple(index2);
        for (int i = 0; i < data.getColumnCount(); i++) {
            if (i != right)
                if (Objects.equals(a.get(i), b.get(i)))
                    l++;
        }
        return l;
    }

    public int trueContextLength(int index1, int index2, int right, int left) {
        int l = 0;
        List<Integer> a = data.getTuple(index1);
        List<Integer> b = data.getTuple(index2);
        for (int i = 0; i < data.getColumnCount(); i++) {
            if (i != right && i != left)
                if (Objects.equals(a.get(i), b.get(i)))
                    l++;
        }
        return l;
    }


    public static void setData(DataFrame data) {
        PLI.data = data;
    }

    public int[] getProbingTable() {
        return this.getProbingTable(false);
    }

    public int[] getProbingTable(boolean isCaching) {
        if (this.probingTableCache != null) return this.probingTableCache;

        int[] probingTable = new int[data.getTupleCount()];
        int nextClusterId = singletonValueId + 1;
        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++) {
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1);
            for (int i = groupBegin; i < groupEnd; i++) {
                probingTable[indexes.get(i)] = nextClusterId;
            }
            ++nextClusterId;
        }
        if (isCaching) this.probingTableCache = probingTable;
        return probingTable;
    }

    public int getClusterNum(){
        return begins.size()-1;
    }

    public static void initialCache(){
        PLINode root = cache.root;
        PLI rootPLI = new PLI(data);
        root.setNode(rootPLI);
        root.nextNodes = new ArrayList<>();
        for (int i = 0; i < data.getColumnCount(); i++) {
            AttributeSet context = new AttributeSet().addAttribute(i);
            PLI sp = rootPLI.deepClone().product(i);
            root.nextNodes.add(new PLINode(context,sp));
        }
    }

    public static void initialIncludePLICache(Set<Integer> includeIndex){
        includeIndexs = includeIndex;
        PLINode root = cache.root;
        PLI rootPLI = new PLI(data);
        root.setNode(rootPLI);
        root.nextNodes = new ArrayList<>();
        for (int i = 0; i < data.getColumnCount(); i++) {
            AttributeSet context = new AttributeSet().addAttribute(i);
            PLI sp = rootPLI.deepClone().productIncludeIndexs(i);
            root.nextNodes.add(new PLINode(context,sp));
        }
    }
    public boolean isUCC() {
        return this.indexes.isEmpty();
    }

    public int discover(AllOcdTree allOcdTree){//cluster random-2
        int count = 0;
        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++){
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1)-1;
            int newNonOcd = allOcdTree.discoverFromTwo(groupBegin,groupEnd);
            count+=newNonOcd;
            if(newNonOcd==0) return count;
        }
        return count;
    }

    public int discover(AllOcdTree allOcdTree, int k){//cluster random-k
//        System.out.println("---cluster random-"+k+"---");
        int count = 0;
        for (int beginPointer = 0; beginPointer < begins.size() - 1; beginPointer++){
            int groupBegin = begins.get(beginPointer);
            int groupEnd = begins.get(beginPointer + 1)-1;
            if(groupEnd>groupBegin+k-1){
                groupEnd = groupBegin +k-1;
            }
            for(int i = groupBegin;i<groupEnd;++i){
                for(int j = i+1;j<=groupEnd;++j){
//                    int newNonOcd = allOcdTree.discoverFromTwo(i,j);
                    int newNonOcd = allOcdTree.discoverFromTwo(indexes.get(i),indexes.get(j));
                    count+=newNonOcd;
                    if(newNonOcd==0) return count;
                }
            }
        }
        return count;
    }
}
