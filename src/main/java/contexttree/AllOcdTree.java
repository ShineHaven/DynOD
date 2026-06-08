package contexttree;

import DynSOD.AttributePair;
import DynSOD.AttributeSet;
import DynSOD.IntPair;
import DynSOD.IntPairSet;
import dependencydiscover.dataframe.DataFrame;
import dependencydiscover.predicate.Operator;
import dependencydiscover.predicate.SingleAttributePredicate;
import util.Timer;

import java.util.*;

public class AllOcdTree {
    public Map<AttributePair, OcdTree> allOcdTree;
    public OcdSet ncover;
    public int columnNum;
    public AttributeSet schema;
    private DataFrame data;
    public Timer timer;
//    public long validTime;
//    public long addNonOcdTime;
    public long addNonNodeTime;
    public long insertInvertInitialTime = 0;
    public int addNonNodeTimes;
//    public long completeTime;
//    public long inversionNothingTime;
    public int totalTimes;

    public AllOcdTree(int columnNum, AttributeSet schema, DataFrame data, int addNonNodeTimes) {
        this.columnNum = columnNum;
        this.schema = schema;
        this.data = data;
//        this.addNonOcdTime = 0;
        this.addNonNodeTime = 0;
        this.addNonNodeTimes = addNonNodeTimes;
//        this.completeTime = 0;
//        this.inversionNothingTime = 0;
        this.totalTimes = 100;

        this.timer = new Timer();
        this.ncover = new OcdSet(schema);
//        validTime = 0;
        allOcdTree = new HashMap<>();
        AttributeSet newContext;
        for (int i = 0; i < columnNum - 1; i++) {
            for (int j = i + 1; j < columnNum; j++) {
                newContext = schema.deleteAttribute(i).deleteAttribute(j);
                AttributePair attributePair = new AttributePair(new SingleAttributePredicate(i, Operator.LESSEQUAL), j);
                allOcdTree.put(attributePair, new OcdTree(newContext, attributePair, columnNum));
                attributePair = new AttributePair(new SingleAttributePredicate(i, Operator.GREATEREQUAL), j);
                allOcdTree.put(attributePair, new OcdTree(newContext, attributePair, columnNum));
            }
        }
    }
    public AllOcdTree(AttributeSet schema, DataFrame data, Set<AttributePair> ocds) {
        this.columnNum = data.getColumnCount();
        this.schema = schema;
        this.data = data;

        this.timer = new Timer();
        this.ncover = new OcdSet(schema);
//        validTime = 0;
        allOcdTree = new HashMap<>();
        AttributeSet newContext;
        for(AttributePair ocd : ocds){
            int i = ocd.left.attribute;
            int j = ocd.right;
            newContext = schema.deleteAttribute(i).deleteAttribute(j);
            allOcdTree.put(ocd,new OcdTree(newContext,ocd,columnNum));
        }
    }
    //1:no results 0:normal
    public int initialTreeWithResults(AttributePair ocd,
                                      Map<AttributePair, Set<AttributeSet>> preOcdResults,
                                      Map<Integer, Set<AttributeSet>> preFdResults) {
        long tmp = timer.getTimeUsed();

        // 1. 获取ocd的context集合（必须全部保留，确保非null）
        Set<AttributeSet> ocdContexts = preOcdResults.getOrDefault(ocd, new HashSet<>());

        // 2. 获取所有fd的context集合（左fd和右fd，去重）
        Set<AttributeSet> leftFdContexts = preFdResults.getOrDefault(ocd.left.attribute, new HashSet<>());
        Set<AttributeSet> rightFdContexts = preFdResults.getOrDefault(ocd.right, new HashSet<>());
        Set<AttributeSet> allFdContexts = new HashSet<>();
        allFdContexts.addAll(leftFdContexts);
        allFdContexts.addAll(rightFdContexts);

        // 已保留的context集合（ocd + 通过检查的fd），用于过滤后续context
        Set<AttributeSet> allRetainedContexts = new HashSet<>(ocdContexts);

        // 4. 处理fd的context：按size从小到大排序（确保小的先被处理，优先保留）
        List<AttributeSet> sortedFdContexts = new ArrayList<>(allFdContexts);
        sortedFdContexts.sort(Comparator.comparingInt(AttributeSet::getSize)); // 升序排序

        // 5. 遍历排序后的fd context，检查是否包含更小的已保留context（包括ocd和其他fd）
        for (AttributeSet fdContext : sortedFdContexts) {
            boolean shouldAdd = true;
            // 检查当前fdContext是否包含任何已保留的更小context（包括ocd和已加入的fd）
            for (AttributeSet retained : allRetainedContexts) {
                // 若fdContext包含retained，且retained的size更小，则排除当前fdContext
                if (fdContext.containsAttributeSet(retained) && retained.getSize() < fdContext.getSize()) {
                    shouldAdd = false;
                    break;
                }
            }
            // 若通过检查，加入最终集合，并更新已保留集合（供后续fd检查）
            if (shouldAdd) {
                allRetainedContexts.add(fdContext);
            }
        }

        // 6. 初始化树
        int res = allOcdTree.get(ocd).initializeTree(allRetainedContexts);
        insertInvertInitialTime += timer.getTimeUsed() - tmp;
        return res;
    }

    public void removeTree(AttributePair ocd) {
        allOcdTree.remove(ocd);
        ncover.remove(ocd);
    }

    public boolean isComplete() {
//        long tmp = timer.getTimeUsed();
        for (OcdTree tree : allOcdTree.values()) {
            if (!tree.isComplete) {
                return false;
            }
        }
//        completeTime += timer.getTimeUsed() - tmp;
        return true;
    }

    private boolean isComplete2(ContextNode root) {
        if (root.nextNodes.isEmpty()) {//找到叶子结点
            if (root.isValid == 2) {
                return false;
            } else {
                return true;
            }
        } else {//不是叶子结点，遍历下一个结点
            for (ContextNode nextNode : root.nextNodes) {
                if (!isComplete2(nextNode)) {
                    return false;
                }
            }
            return true;
        }
    }
    public int addNonOcd(AttributePair ocd) {
//        System.out.println("inversion");
        long tmp = timer.getTimeUsed();
        int count = 0;
        OcdTree ocdTree = this.allOcdTree.get(ocd);
        ContextSet originContextSet = ncover.getContextSet(ocd);
        List<HashSet<AttributeSet>> nonOcdContext = originContextSet.getOcdLevels();
        // 使用 ListIterator 从列表末尾开始向前遍历
        int level = columnNum - 2;

        for (ListIterator<HashSet<AttributeSet>> iterator = nonOcdContext.listIterator(nonOcdContext.size()); iterator.hasPrevious(); ) {
            HashSet<AttributeSet> contextSet = iterator.previous();
            if(contextSet.isEmpty()){
                --level;
                continue;
            }
            if(level<=ocdTree.completeLevel) {
//                System.out.println("跳层"+level);
                break;
            }
            for (AttributeSet context : contextSet) {
//                long inversionNothingTmp = timer.getTimeUsed();1

                int thisCount = 0;
                int flag = ocdTree.findContext(context);
                if(flag == 2||flag == 3){
                    thisCount = ocdTree.addNonNode(context);
                }

//                int thisCount = ocdTree.addNonNode(context);
                count += thisCount;
            }

            --level;
        }
        ncover.clean(ocd);
        addNonNodeTime += timer.getTimeUsed() - tmp;
        return count;
    }
    public int addNonOcdDel(AttributePair ocd,Map<AttributeSet,IntPair> context2pairs,IntPairSet newviorowOdIndexPair) {
//        System.out.println("inversion");
        long tmp = timer.getTimeUsed();
        int count = 0;
        OcdTree ocdTree = this.allOcdTree.get(ocd);
        ContextSet originContextSet = ncover.getContextSet(ocd);
        List<HashSet<AttributeSet>> nonOcdContext = originContextSet.getOcdLevels();
        // 使用 ListIterator 从列表末尾开始向前遍历
        int level = columnNum - 2;

        for (ListIterator<HashSet<AttributeSet>> iterator = nonOcdContext.listIterator(nonOcdContext.size()); iterator.hasPrevious(); ) {
            HashSet<AttributeSet> contextSet = iterator.previous();
            if(contextSet.isEmpty()){
                --level;
                continue;
            }
            if(level<=ocdTree.completeLevel) {
//                System.out.println("跳层"+level);
                break;
            }
            for (AttributeSet context : contextSet) {
//                long inversionNothingTmp = timer.getTimeUsed();1

                int thisCount = 0;
                int flag = ocdTree.findContext(context);
                if(flag == 2||flag == 3){
                    thisCount = ocdTree.addNonNode(context);
                    if(thisCount!=0&&context2pairs.containsKey(context)){
                        IntPair pair = context2pairs.get(context);
                        newviorowOdIndexPair.add(pair.first,pair.second);
                    }
                }


//                int thisCount = ocdTree.addNonNode(context);
                count += thisCount;
            }

            --level;
        }
        ncover.clean(ocd);
        addNonNodeTime += timer.getTimeUsed() - tmp;
        return count;
    }
//    public int addNonOcdInversion(AttributePair ocd) {
//        long tmp = timer.getTimeUsed();
//        int count = 0;
//        OcdTree ocdTree = this.allOcdTree.get(ocd);
//        ContextSet originContextSet = ncover.getContextSet(ocd);
////        if (!originContextSet.isChange) {
////            System.out.println("notchange");
////            return 0;
////        }
//        List<HashSet<AttributeSet>> nonOcdContext = originContextSet.getOcdLevels();
//        // 使用 ListIterator 从列表末尾开始向前遍历
//        int level = columnNum - 2;
//        for (java.util.ListIterator<HashSet<AttributeSet>> iterator = nonOcdContext.listIterator(nonOcdContext.size()); iterator.hasPrevious(); ) {
//            HashSet<AttributeSet> contextSet = iterator.previous();
//            if(contextSet.isEmpty()){
//                --level;
//                continue;
//            }
//            if(level<=ocdTree.completeLevel) {
//                System.out.print("跳层"+level);
//                break;
//            }
//
//            double threshold = ncover.getThreshold(level);
//            int levelAllTimes = 0;
//            int thisLevelNothingTimes = 0;
//            for (AttributeSet context : contextSet) {
//                long inversionNothingTmp = timer.getTimeUsed();
//                int thisCount = ocdTree.addNonNode(context);
//
//                count += thisCount;
//                ++levelAllTimes;
//                if (thisCount == 0) {
//                    ++thisLevelNothingTimes;
//                    inversionNothingTime += timer.getTimeUsed() - inversionNothingTmp;
//                }
//                if ((double) thisLevelNothingTimes / levelAllTimes > threshold) {
//                    System.out.println("inversion失败率："+thisLevelNothingTimes+"/"+levelAllTimes+",   level"+level+"——threshold:"+threshold);
//                    break;
//                }
//            }
//
//            --level;
//        }
//        ncover.clean(ocd);
//        addNonNodeTime += timer.getTimeUsed() - tmp;
////        if (nonthingTimes >= 2) {
////            System.out.println("nothingInversionTime:" + nonthingTimes);
////        }
//        return count;
//    }

    public int discoverFromTwo(int index1, int index2) {
        return discoverFromTwo(index1, index2, data);
    }

    public int discoverFromData(DataFrame data) {
        int count = 0;
        int row = data.getRowCount();
        for (int i = 0; i < row; i++) {
            for (int j = i + 1; j < row; j++) {
                count += discoverFromTwo(i, j, data);
            }
        }
        return count;
    }

    public int discoverWindowFromData(DataFrame data, int window, int bu) {
        int count = 0;
        for (int i = 0; i < data.getRowCount() - 1; i += bu) {
            int j = i + window - 1;
            count += discoverFromTwo(i, j, data);
        }
        return count;
    }

    public int discoverFromIntPairSet(IntPairSet intPairSet, DataFrame data) {
        int count = 0;
        for (IntPair pair : intPairSet.getIntPairSet()) {
            count += discoverFromTwo(pair.first,pair.second,data);
        }
        return count;
    }
    public int discoverFromIntPairSetDel(IntPairSet intPairSet, DataFrame data,Map<AttributePair,Map<AttributeSet,IntPair>> ocd2context2pairs) {
        int count = 0;
        for (IntPair pair : intPairSet.getIntPairSet()) {
            count += discoverFromTwoDel(pair.first,pair.second,data,ocd2context2pairs);
        }
        return count;
    }
    public int discoverFromVioSet(ViorowsSet viorowsSet) {
        int count = 0;
        for (List<Integer> viorows : viorowsSet.getSet()) {
            count += discoverFromListFirst(viorows);
        }
        return count;
    }

    public int discoverFromListFirst(List<Integer> viorows) {
        int count = 0;
        int first = viorows.get(0);
        for (int i = 1; i < viorows.size(); i++) {
            count += discoverFromTwo(first, viorows.get(i));
        }
        return count;
    }

    public int discoverFromTwo(int index1, int index2, DataFrame data) {
        int count = 0;
        AttributeSet equal = new AttributeSet();
        List<Integer> less = new ArrayList<>();
        List<Integer> great = new ArrayList<>();
        int col = data.getColumnCount();
        AttributePair ocd;
        SingleAttributePredicate left;
        List<Integer> tuple1 = data.getTuple(index1);
        List<Integer> tuple2 = data.getTuple(index2);
        for (int k = 0; k < col; k++) {
            int num1 = tuple1.get(k);
            int num2 = tuple2.get(k);
            if (num1 < num2) {
                less.add(k);
            } else if (num1 == num2) {
                equal = equal.addAttribute(k);
            } else {
                great.add(k);
            }
        }
        for (int x = 0; x < less.size(); x++) {
            int first = less.get(x);
            //less和less触发greater
            for (int y = x + 1; y < less.size(); y++) {
                int num1 = first;
                int num2 = less.get(y);
                if (num1 > num2) {
                    int tmp = num1;
                    num1 = num2;
                    num2 = tmp;
                }
                left = new SingleAttributePredicate(num1, Operator.GREATEREQUAL);
                ocd = new AttributePair(left, num2);
//                long tmp = timer.getTimeUsed();
//                count += allOcdTree.get(ocd).addNonNode(equal);
                if (ncover.add(equal, ocd)) ++count;
//                addNonOcdTime += timer.getTimeUsed() - tmp;

            }
            //less和greater触发less
            for (int y = 0; y < great.size(); y++) {
                int num1 = first;
                int num2 = great.get(y);
                if (num1 > num2) {
                    int tmp = num1;
                    num1 = num2;
                    num2 = tmp;
                }

                left = new SingleAttributePredicate(num1, Operator.LESSEQUAL);
                ocd = new AttributePair(left, num2);
//                long tmp = timer.getTimeUsed();
//                count += allOcdTree.get(ocd).addNonNode(equal);
                if (ncover.add(equal, ocd)) ++count;

//                addNonOcdTime += timer.getTimeUsed() - tmp;

            }
        }
        for (int x = 0; x < great.size(); x++) {
            int num1 = great.get(x);
            //great和great触发greater
            for (int y = x + 1; y < great.size(); y++) {
                int num2 = great.get(y);
                if (num1 > num2) {
                    int tmp = num1;
                    num1 = num2;
                    num2 = tmp;
                }
                left = new SingleAttributePredicate(num1, Operator.GREATEREQUAL);
                ocd = new AttributePair(left, num2);
//                long tmp = timer.getTimeUsed();
//                count += allOcdTree.get(ocd).addNonNode(equal);
                if (ncover.add(equal, ocd)) ++count;
//                addNonOcdTime += timer.getTimeUsed() - tmp;

            }
        }
        return count;
    }
    public int discoverFromTwoDel(int index1, int index2, DataFrame data,Map<AttributePair,Map<AttributeSet,IntPair>> ocd2context2pairs) {
        int count = 0;
        AttributeSet equal = new AttributeSet();
        List<Integer> less = new ArrayList<>();
        List<Integer> great = new ArrayList<>();
        int col = data.getColumnCount();
        AttributePair ocd;
        SingleAttributePredicate left;
        List<Integer> tuple1 = data.getTuple(index1);
        List<Integer> tuple2 = data.getTuple(index2);
        for (int k = 0; k < col; k++) {
            int num1 = tuple1.get(k);
            int num2 = tuple2.get(k);
            if (num1 < num2) {
                less.add(k);
            } else if (num1 == num2) {
                equal = equal.addAttribute(k);
            } else {
                great.add(k);
            }
        }
        for (int x = 0; x < less.size(); x++) {
            int first = less.get(x);
            //less和less触发greater
            for (int y = x + 1; y < less.size(); y++) {
                int num1 = first;
                int num2 = less.get(y);
                if (num1 > num2) {
                    int tmp = num1;
                    num1 = num2;
                    num2 = tmp;
                }
                left = new SingleAttributePredicate(num1, Operator.GREATEREQUAL);
                ocd = new AttributePair(left, num2);
//                long tmp = timer.getTimeUsed();
//                count += allOcdTree.get(ocd).addNonNode(equal);
                if (ncover.add(equal, ocd)){
                    Map<AttributeSet,IntPair> context2pairs = ocd2context2pairs.get(ocd);
                    if(!context2pairs.containsKey(equal)){
                        context2pairs.put(equal,new IntPair(index1,index2));
                    }
                    ++count;
                }
//                addNonOcdTime += timer.getTimeUsed() - tmp;

            }
            //less和greater触发less
            for (int y = 0; y < great.size(); y++) {
                int num1 = first;
                int num2 = great.get(y);
                if (num1 > num2) {
                    int tmp = num1;
                    num1 = num2;
                    num2 = tmp;
                }

                left = new SingleAttributePredicate(num1, Operator.LESSEQUAL);
                ocd = new AttributePair(left, num2);
//                long tmp = timer.getTimeUsed();
//                count += allOcdTree.get(ocd).addNonNode(equal);
                if (ncover.add(equal, ocd)){
                    Map<AttributeSet,IntPair> context2pairs = ocd2context2pairs.get(ocd);
                    if(!context2pairs.containsKey(equal)){
                        context2pairs.put(equal,new IntPair(index1,index2));
                    }
                    ++count;
                }

//                addNonOcdTime += timer.getTimeUsed() - tmp;

            }
        }
        for (int x = 0; x < great.size(); x++) {
            int num1 = great.get(x);
            //great和great触发greater
            for (int y = x + 1; y < great.size(); y++) {
                int num2 = great.get(y);
                if (num1 > num2) {
                    int tmp = num1;
                    num1 = num2;
                    num2 = tmp;
                }
                left = new SingleAttributePredicate(num1, Operator.GREATEREQUAL);
                ocd = new AttributePair(left, num2);
//                long tmp = timer.getTimeUsed();
//                count += allOcdTree.get(ocd).addNonNode(equal);
                if (ncover.add(equal, ocd)){
                    Map<AttributeSet,IntPair> context2pairs = ocd2context2pairs.get(ocd);
                    if(!context2pairs.containsKey(equal)){
                        context2pairs.put(equal,new IntPair(index1,index2));
                    }
                    ++count;
                }
//                addNonOcdTime += timer.getTimeUsed() - tmp;

            }
        }
        return count;
    }
}
