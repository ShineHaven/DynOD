package DynSOD;

import contexttree.*;
import dependencydiscover.dataframe.DataFrame;
import dependencydiscover.differenceSet.DifferenceSetCollection;
import dependencydiscover.predicate.Operator;
import dependencydiscover.predicate.SingleAttributePredicate;
import pli.PLI;
import util.Gateway;
import util.Timer;

import java.io.*;
import java.util.*;

public class DeleteSODD {
    private final long timeLimit;
    private static Queue<ContextNode> queue = new LinkedList<>();
    private long validTime;
    private long findTimeInsert = 0;
    private long findTimeDelete = 0;
    private long newvalidTime;
    private long ocdFinishTime;
    private long fdDynFinishTime;
    private long fdFinishTime;
    private long pliInitialTime;
    private long deleteTime;
    private long totalTime;
    private long buildTreeNTime=0;
    private int tupleNum;
    private int columnNum;
    public Set<CanonicalOD> result = new HashSet<>();

    private AttributeSet schema;

    private DataFrame data;
    public DataFrame deleteData;
    private DataFrame insertData;
    Gateway traversalGateway;

    public Map<AttributePair, Set<AttributeSet>> preOcdResults;
    public Map<Integer, Set<AttributeSet>> preFdResults;

    public IntPairSet viorowOdIndexPair;

    public IntPairSet newviorowOdIndexPair;
    private IntPairSet deleteIndexPair;
    Set<AttributePair> infectocds;
    private
    int odcount = 0, fdcount = 0, ocdcount = 0, odcan = 0, odOnSample = 0;


    int newodcount = 0,
            newfdcount = 0, newocdcount = 0;
    public Set<CanonicalOD> newresult = new HashSet<>();
    Timer timer = new Timer();
    public long sampleTime;

    public DeleteSODD(long timeLimit) {
        this.timeLimit = timeLimit;
    }

    private boolean timeUp() {
        return timer.getTimeUsed() >= timeLimit;
    }

    private AllOcdTree allOcdTree;
    private AllFdTree allFdTree;
    private Map<AttributePair,Map<AttributeSet,IntPair>> ocd2context2pairs;
    private int wrongNum;


    private void initializeArgs(DataFrame data, int tupleNum, int wrongNum) {
        traversalGateway = new Gateway.ComplexTimeGateway();
        this.data = data;
        this.tupleNum = tupleNum;
        this.validTime = 0;
        this.wrongNum = wrongNum;
        AttributeSet emptySet = new AttributeSet();
        schema = new AttributeSet();
        for (int i = 0; i < data.getColumnCount(); i++) {
            schema = schema.addAttribute(i);
        }
        this.columnNum = data.getColumnCount();
        allOcdTree = new AllOcdTree(columnNum, schema, data, 100);
        allFdTree = new AllFdTree(columnNum, schema, data);
        ocd2context2pairs = new HashMap<>();
        for (int i = 0; i < columnNum - 1; i++) {
            for (int j = i + 1; j < columnNum; j++) {
                AttributePair attributePair = new AttributePair(new SingleAttributePredicate(i, Operator.LESSEQUAL), j);
                ocd2context2pairs.put(attributePair,new HashMap<>());
                attributePair = new AttributePair(new SingleAttributePredicate(i, Operator.GREATEREQUAL), j);
                ocd2context2pairs.put(attributePair,new HashMap<>());
            }
        }
        newviorowOdIndexPair = new IntPairSet();

    }

    public int validateDynOcd() {
        int count = 0;
        allOcdTree.discoverFromIntPairSetDel(viorowOdIndexPair, deleteData, ocd2context2pairs);
        Iterator<OcdTree> iterator = allOcdTree.allOcdTree.values().iterator();
        while (iterator.hasNext()) {
            OcdTree tree = iterator.next();
            boolean first = true;
            while (!tree.isComplete) {
                ViorowsSet viorowsSet = new ViorowsSet();
                int newnonocd = 0;
                if(first){
                    long tmp = timer.getTimeUsed();
                    newnonocd = allOcdTree.addNonOcdDel(tree.ocd,ocd2context2pairs.get(tree.ocd),newviorowOdIndexPair);
                    buildTreeNTime += timer.getTimeUsed()-tmp;
                    first = false;
                }else
                    newnonocd = allOcdTree.addNonOcd(tree.ocd);
                count += validateDynOcdTree(tree, viorowsSet);
                viorowOdIndexPair.add(viorowsSet);
                newviorowOdIndexPair.add(viorowsSet);
                allOcdTree.discoverFromVioSet(viorowsSet);
            }
            allOcdTree.ncover.remove(tree.ocd);
            iterator.remove();
        }
        return count;
    }

    private int validateDynOcdTree(OcdTree tree, ViorowsSet viorowsSet) {
        int count = 0;
        Set<AttributeSet> ocdResults = preOcdResults.get(tree.ocd);
        Set<AttributeSet> leftFdResults = preFdResults.get(tree.ocd.left.attribute);
        Set<AttributeSet> rightFdResults = preFdResults.get(tree.ocd.right);
        Queue<ContextNode> queue = tree.q;
        if (queue.isEmpty()) {
            queue.offer(tree.root);
        }
        while (!queue.isEmpty()) {
            if (viorowsSet.getSize() >= wrongNum) {
                return count;
            }
            ContextNode node = queue.poll();

            for (ContextNode nextNode : node.nextNodes) {
                queue.offer(nextNode);
            }
            if (node.nextNodes.isEmpty() && node.isValid == 2) {
                validateDynOcdNode(tree, node, viorowsSet);
            }
        }
        tree.isComplete = true;
        return count;
    }

    private int validateDynOcdNode(OcdTree tree, ContextNode node, ViorowsSet viorowsSet) {
        AttributeSet context = node.context;
        int left = tree.ocd.left.attribute;
        int right = tree.ocd.right;
        FdTree leftFdTree = allFdTree.allFdTree.get(left);
        FdTree rightFdTree = allFdTree.allFdTree.get(right);

        Set<AttributeSet> ocdResults = preOcdResults.get(tree.ocd);
        Set<AttributeSet> leftFdResults = preFdResults.get(tree.ocd.left.attribute);
        Set<AttributeSet> rightFdResults = preFdResults.get(tree.ocd.right);

        long tempfind = timer.getTimeUsed();
        boolean leftFdFind = leftFdTree.findGeneration(context);
        boolean rightFdFind = rightFdTree.findGeneration(context);

        if (leftFdFind || rightFdFind) {
            findTimeDelete += timer.getTimeUsed() - tempfind;
//            fdFindTime += timer.getTimeUsed() - tempfind;
            node.isValid = 1;
            if (leftFdFind && !rightFdFind) {
                if (rightFdTree.findContext(context) == 3) {
                    rightFdTree.addFD(context, 2);
                }
            } else if (!leftFdFind) {
                if (leftFdTree.findContext(context) == 3) {
                    leftFdTree.addFD(context, 2);
                }
            }
            return 0;
        }
        boolean ocdFind = tree.findGeneration(context);
        if (ocdFind) {
            findTimeDelete += timer.getTimeUsed() - tempfind;
//            ocdFindTime += timer.getTimeUsed() - tempfind;
            node.isValid = 1;
            if (rightFdTree.findContext(context) == 3) {
                rightFdTree.addFD(context, 2);
            }
            if (leftFdTree.findContext(context) == 3) {
                leftFdTree.addFD(context, 2);
            }
            return 0;
        }
        findTimeDelete += timer.getTimeUsed() - tempfind;


        if (ocdResults.contains(node.context) || leftFdResults.contains(node.context) || rightFdResults.contains(node.context)) {
            node.isValid = 1;
            if (!leftFdResults.contains(node.context)) {
                if (leftFdTree.findContext(node.context) == 3) {
                    leftFdTree.addFD(node.context, 2);
                }
            } else {
                leftFdTree.addFD(node.context, 1);
            }
            if (!rightFdResults.contains(node.context)) {
                if (rightFdTree.findContext(node.context) == 3) {
                    rightFdTree.addFD(node.context, 2);
                }
            } else {
                rightFdTree.addFD(node.context, 1);
            }
            return 1;

        }


        //(3){context}:ocd
        CanonicalOD ocd = new CanonicalOD(context, tree.ocd.left, right);
        long temp = timer.getTimeUsed();
        ++odcan;
        Map<Integer, Set<Integer>> addvio = ocd.validOD(tupleNum);
        newvalidTime += timer.getTimeUsed() - temp;
        if (!addvio.isEmpty()) {
            int res = 0;
            if (addvio.containsKey(-1) && !addvio.containsKey(-2)) {
                if (rightFdTree.findContext(context) == 3) {
                    rightFdTree.addFD(context, 2);
                }
            } else if (!addvio.containsKey(-1)) {
                if (leftFdTree.findContext(context) == 3) {
                    leftFdTree.addFD(context, 2);
                }
            }

            if (addvio.containsKey(-1)) {//context->left valid
                CanonicalOD od = new CanonicalOD(context, left);
                AttributeSet.addMinimalContext(leftFdResults, context);
                leftFdTree.addFD(context, 1);
                ++res;
                node.isValid = 1;
                addvio.remove(-1);
            }
            if (addvio.containsKey(-2)) {//context->right valid
                CanonicalOD od = new CanonicalOD(context, right);
                AttributeSet.addMinimalContext(rightFdResults, context);
                rightFdTree.addFD(context, 1);
                ++res;
                node.isValid = 1;
                addvio.remove(-2);
            }
            if (addvio.isEmpty()) {//fd
                return res;
            }
        }
        if (addvio.isEmpty()) {//{context}:left~right valid
            AttributeSet.addMinimalContext(ocdResults, context);
            node.isValid = 1;
            for (int i = node.attribute + 1; i < columnNum; i++) {
                if (i == left) {
                    if (rightFdTree.findContext(context.addAttribute(i)) == 3) {
                        rightFdTree.addFD(context.addAttribute(i), 2);
                    }
                } else if (i == right) {
                    if (leftFdTree.findContext(context.addAttribute(i)) == 3) {
                        leftFdTree.addFD(context.addAttribute(i), 2);
                    }
                } else {
                    if (rightFdTree.findContext(context.addAttribute(i)) == 3) {
                        rightFdTree.addFD(context.addAttribute(i), 2);
                    }
                    if (leftFdTree.findContext(context.addAttribute(i)) == 3) {
                        leftFdTree.addFD(context.addAttribute(i), 2);
                    }
                }
            }
            return 1;
        }

        viorowsSet.add(addvio);

        //expand node
        for (int i = node.attribute + 1; i < columnNum; ++i) {
            if (i != left && i != right) {
                ContextNode newNode = new ContextNode(node.context.addAttribute(i));
                node.nextNodes.add(newNode);
                tree.q.offer(newNode);
            }
        }
        node.isValid = 0;
        return 0;

    }

    public int validateDynFd() {
        int count = 0;
        for (FdTree tree : allFdTree.allFdTree.values()) {
//            if ((allFdTree.infectedRhss & (1L << tree.right)) == 0)
//                continue;
            while (!tree.isComplete) {
                ViorowsSet viorowsSet = new ViorowsSet();
                count += validateDynFdTree(tree, viorowsSet);
                viorowOdIndexPair.add(viorowsSet);
                allFdTree.discoverFromVioSet(viorowsSet);
            }
        }
        return count;
    }

    private int validateDynFdTree(FdTree tree, ViorowsSet viorowsSet) {
        int count = 0;
        Queue<ContextNode> fdqueue = tree.q;
        while (!fdqueue.isEmpty()) {
            if (viorowsSet.getSize() >= wrongNum) {
                return count;
            }
            ContextNode node = fdqueue.poll();
            for (ContextNode nextNode : node.nextNodes) {
                fdqueue.offer(nextNode);
            }
            if (node.nextNodes.isEmpty() && node.isValid == 2) {
                count += validateDynFdNode(tree, node, viorowsSet);
                if(!node.nextNodes.isEmpty()){
                    for (ContextNode nextNode : node.nextNodes) {
                        fdqueue.offer(nextNode);
                    }
                }
            }

        }
        tree.isComplete = true;
        return count;
    }

    private int validateDynFdNode(FdTree tree, ContextNode node, ViorowsSet viorowsSet) {
        Set<AttributeSet> FdResults = preFdResults.get(tree.right);
        AttributeSet context = node.context;
        int right = tree.right;
        FdTree rightFdTree = allFdTree.allFdTree.get(right);
        if (rightFdTree.findGeneration(context)) {
            node.isValid = 1;
            return 0;
        }

        if (FdResults.contains(node.context)) {
            node.isValid = 1;
            return 1;

        }

        CanonicalOD od = new CanonicalOD(context, right);
        long temp = timer.getTimeUsed();
        ++odcan;
        Map<Integer, Set<Integer>> addvio = od.validOD(tupleNum);
        newvalidTime += timer.getTimeUsed() - temp;

        if (addvio.isEmpty()) {
            AttributeSet.addMinimalContext(FdResults, context);
            node.isValid = 1;
            return 1;
        }
        node.isValid = 0;
        for (int i = node.attribute + 1; i < columnNum; i++) {
            if (i == right) {
                continue;
            }
            AttributeSet newContext = node.context.addAttribute(i);
            if (!tree.findGeneration(newContext) && !allFdTree.allFdTree.get(i).findGeneration(context)) {
                node.nextNodes.add(new ContextNode(newContext));
            }
        }
        viorowsSet.add(addvio);
        return 0;

    }

    private boolean isOdSetContainsInvalidOD(Set<AttributeSet> odSet, AttributeSet context) {
        if(odSet.isEmpty()){
            return true;
        }
        for (AttributeSet attributeSet : odSet) {
            if (context.containsAttributeSet(attributeSet)) {
                return false;
            }
        }
        return true;
    }


    public void addResults(Set<CanonicalOD> result, Map<AttributePair, Set<AttributeSet>> preOcdResults, Map<Integer, Set<AttributeSet>> preFdResults) {
        for (CanonicalOD od : result) {
            if (od.left == null) {
                preFdResults.get(od.right).add(od.context);
            } else {
                preOcdResults.get(new AttributePair(od.left, od.right)).add(od.context);
            }
        }
    }

    public void collectResults() {
        for (Map.Entry<AttributePair, Set<AttributeSet>> entry : preOcdResults.entrySet()) {
            SingleAttributePredicate left = entry.getKey().left;
            int right = entry.getKey().right;
            Set<AttributeSet> minimalSet = AttributeSet.minimalContext(entry.getValue(), preFdResults.get(left.attribute), preFdResults.get(right));
            for (AttributeSet context : minimalSet) {
                CanonicalOD ocd = new CanonicalOD(context, left, right);
                ++newocdcount;
                newresult.add(ocd);
            }
        }
        for (Map.Entry<Integer, Set<AttributeSet>> entry : preFdResults.entrySet()) {
            int right = entry.getKey();
            for (AttributeSet context : entry.getValue()) {
                CanonicalOD fd = new CanonicalOD(context, right);
                ++newfdcount;
                newresult.add(fd);
            }
        }
//        for (Map.Entry<Integer, Set<AttributeSet>> entry : preFdResults.entrySet()) {
//            int right = entry.getKey();
//            Set<AttributeSet> minimalSet = AttributeSet.minimalContextdel(entry.getValue());
//            for (AttributeSet context : minimalSet) {
//                CanonicalOD fd = new CanonicalOD(context, right);
//                ++newfdcount;
//                newresult.add(fd);
//            }
//        }
    }

    public void deleteRows(DataFrame data,Set<Integer> indexs,int tupleNum,int wrongNum) {
        initializeArgs(data,tupleNum,wrongNum);
        deleteData = data.getSubDeleteDataFrame(indexs);
        System.out.println("afterDeleteDataRows:" + deleteData.getRowCount());
//        long temp = timer.getTimeUsed();
        deleteIndexPair = viorowOdIndexPair.updateAfterDataDeletion(indexs);
        deleteIndexPair.generateDifferentSet(data);
        computeInfectedTrees(deleteIndexPair.getDifferenceSetCollection());


//        long otherTime = timer.getTimeUsed() - temp;
//        System.out.println("otherTime:"+otherTime+"ms");
        long tmp1 = timer.getTimeUsed();
        PLI.mergeTime = 0;
        PLI.setData(deleteData);
        PLI.initialCache();
        pliInitialTime = PLI.mergeTime;
        PLI.mergeTime = 0;

        validateDynOcd();
        long tmp = timer.getTimeUsed();
        validateDynFd();
        fdDynFinishTime += timer.getTimeUsed() - tmp;
        deleteTime = timer.getTimeUsed() - tmp1;
        collectResults();
        addNotInfectPairs(infectocds,ocd2context2pairs,newviorowOdIndexPair);
        this.viorowOdIndexPair = newviorowOdIndexPair;
    }
    public void addNotInfectPairs(Set<AttributePair> infectocds,Map<AttributePair,Map<AttributeSet,IntPair>> ocd2context2pairs,IntPairSet pairSet){


        for (Map.Entry<AttributePair, Map<AttributeSet, IntPair>> outerEntry : ocd2context2pairs.entrySet()) {

            AttributePair currentOcd = outerEntry.getKey();

            if (!infectocds.contains(currentOcd)) {

                Map<AttributeSet, IntPair> context2pairs = outerEntry.getValue();

                for (IntPair intPair : context2pairs.values()) {

                    pairSet.add(intPair.first,intPair.second);
                }
            }
        }
    }
    public void computeInfectedTrees(DifferenceSetCollection differenceSetCollection) {
        Set<AttributePair> ocds = new HashSet<>();
        long infectedRhss = differenceSetCollection.computeInfectedOD(ocds);
        infectocds = ocds;
        this.allFdTree = new AllFdTree(deleteData.getColumnCount(), schema, deleteData, infectedRhss);
        this.allOcdTree = new AllOcdTree(schema, deleteData, ocds);
    }

    public void deleteSODD(DataFrame data,Set<Integer> deleteIndexs,int tuplenum,int wrongnum){
        System.out.println("---Delete---");
        Runtime r = Runtime.getRuntime();
        deleteRows(data,deleteIndexs,tuplenum, wrongnum);
        System.out.println();
        System.out.println("PLI mergeTime:" + PLI.mergeTime + "ms");
        newodcount = newfdcount + newocdcount;
        System.out.println("pliInitialTime:" + pliInitialTime + "ms, buildTreeNTime:" + buildTreeNTime + "ms, inversionTime:" + (allOcdTree.addNonNodeTime-buildTreeNTime) + "ms, discoverTime:" + (deleteTime - newvalidTime - allOcdTree.addNonNodeTime - pliInitialTime) + "ms, validTime:" + newvalidTime + "ms, deleteTime:" + deleteTime + "ms");
        System.out.println("new all od:" + newodcount + "; fd:" + newfdcount + "; ocd:" + newocdcount);
        System.out.println("ocdFinishTime:" + (deleteTime - fdDynFinishTime) + "ms, fdFinishTime:" + fdDynFinishTime + "ms");
        System.out.println("findTime:" + findTimeInsert + "ms");
        System.out.println("viorow pair sizes:" + viorowOdIndexPair.intPairSet.size());
        System.out.println();

    }
}
