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

public class InitialSODD {
    private final long timeLimit;
    private static Queue<ContextNode> queue = new LinkedList<>();
    private long validTime;
    private long ocdFinishTime;
    private long discoverTime;
    private long fdFinishTime;
    private long totalTime;
    private int tupleNum;
    private int columnNum;
    public Set<CanonicalOD> result = new HashSet<>();

    private AttributeSet schema;
    Gateway traversalGateway;
    private DataFrame data;
    public Map<AttributePair, Set<AttributeSet>> OcdResults;
    public Map<Integer, Set<AttributeSet>> FdResults;
    public IntPairSet viorowOdIndexPair;
    private int odcount = 0, fdcount = 0, ocdcount = 0, odcan = 0, odOnSample = 0;


    int newfdcount = 0, newocdcount = 0;
    private Set<CanonicalOD> newresult = new HashSet<>();
    Timer timer = new Timer();

    public InitialSODD(long timeLimit) {
        this.timeLimit = timeLimit;
    }

    private boolean timeUp() {
        return timer.getTimeUsed() >= timeLimit;
    }

    private AllOcdTree allOcdTree;
    private AllFdTree allFdTree;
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

        this.viorowOdIndexPair = new IntPairSet();

        OcdResults = new HashMap<>();
        FdResults = new HashMap<>();
        for (int i = 0; i < columnNum; i++) {
            FdResults.put(i, new HashSet<>());
            for (int j = i + 1; j < columnNum; j++) {
                AttributePair attributePair = new AttributePair(new SingleAttributePredicate(i, Operator.LESSEQUAL), j);
                OcdResults.put(attributePair, new HashSet<AttributeSet>());
                attributePair = new AttributePair(new SingleAttributePredicate(i, Operator.GREATEREQUAL), j);
                OcdResults.put(attributePair, new HashSet<AttributeSet>());
            }
        }

    }

    public Set<CanonicalOD> discover() {
        //ocd
        long tmp = timer.getTimeUsed();
        validateOcd();
        this.ocdFinishTime = timer.getTimeUsed() - tmp;

        //output information
        System.out.println("ocdValidTime:" + validTime + "ms, ocdTotalTime:" + ocdFinishTime + "ms");
        System.out.println("OCD finish find fd:" + fdcount + ", ocd:" + ocdcount);

        //fd
        tmp = timer.getTimeUsed();
        validateFd();
        this.fdFinishTime = timer.getTimeUsed() - tmp;
        totalTime = timer.getTimeUsed();
        odcount = fdcount + ocdcount;
        return result;
    }

    public int validateOcd() {
        int count = 0;
        Iterator<OcdTree> iterator = allOcdTree.allOcdTree.values().iterator();
        while (iterator.hasNext()) {
            OcdTree tree = iterator.next();
            while (!tree.isComplete) {
                ViorowsSet viorowsSet = new ViorowsSet();
                allOcdTree.addNonOcd(tree.ocd);
                count += validateOcdTree(tree, viorowsSet);
                viorowOdIndexPair.add(viorowsSet);
                allOcdTree.discoverFromVioSet(viorowsSet);
            }
            allOcdTree.ncover.remove(tree.ocd);
            iterator.remove();
        }
        return count;
    }

    private int validateOcdTree(OcdTree tree, ViorowsSet viorowsSet) {
        int count = 0;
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
                validateOcdNode(tree, node, viorowsSet);
            }
        }
        tree.isComplete = true;
        return count;
    }

    private int validateOcdNode(OcdTree tree, ContextNode node, ViorowsSet viorowsSet) {
        AttributeSet context = node.context;
        int left = tree.ocd.left.attribute;
        int right = tree.ocd.right;
        FdTree leftFdTree = allFdTree.allFdTree.get(left);
        FdTree rightFdTree = allFdTree.allFdTree.get(right);

//        long tempfind = timer.getTimeUsed();
        boolean leftFdFind = leftFdTree.findGeneration(context);
        boolean rightFdFind = rightFdTree.findGeneration(context);

        if (leftFdFind || rightFdFind) {
//            findTime += timer.getTimeUsed() - tempfind;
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
//            findTime += timer.getTimeUsed() - tempfind;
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

//        findTime += timer.getTimeUsed() - tempfind;


        //(3){context}:ocd
        CanonicalOD ocd = new CanonicalOD(context, tree.ocd.left, right);
        long temp = timer.getTimeUsed();
        ++odcan;
        Map<Integer, Set<Integer>> addvio = ocd.validOD(tupleNum);
        validTime += timer.getTimeUsed() - temp;
        if (!addvio.isEmpty()) {//ocd错误或者fd正确
            int res = 0;
            if (addvio.containsKey(-1) && !addvio.containsKey(-2)) {//给右树加候选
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
                result.add(od);
                leftFdTree.addFD(context, 1);
                ++fdcount;
                ++res;
                node.isValid = 1;
                addvio.remove(-1);
            }
            if (addvio.containsKey(-2)) {//context->right valid
                CanonicalOD od = new CanonicalOD(context, right);
                result.add(od);
                rightFdTree.addFD(context, 1);
                ++fdcount;
                ++res;
                node.isValid = 1;
                addvio.remove(-2);
            }
            if (addvio.isEmpty()) {//fd正确
                return res;
            }
        }
        if (addvio.isEmpty()) {//{context}:left~right valid
            result.add(ocd);
            ++ocdcount;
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

    public int validateFd() {
        int count = 0;
        for (FdTree tree : allFdTree.allFdTree.values()) {
            while (!tree.isComplete) {
                ViorowsSet viorowsSet = new ViorowsSet();
                count += validateFdTree(tree, viorowsSet);
                viorowOdIndexPair.add(viorowsSet);
                allFdTree.discoverFromVioSet(viorowsSet);
            }
        }
        return count;
    }

    private int validateFdTree(FdTree tree, ViorowsSet viorowsSet) {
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
                count += validateFdNode(tree, node, viorowsSet);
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

    private int validateFdNode(FdTree tree, ContextNode node, ViorowsSet viorowsSet) {
        AttributeSet context = node.context;
        int right = tree.right;
        FdTree rightFdTree = allFdTree.allFdTree.get(right);
        if (rightFdTree.findGeneration(context)) {
            node.isValid = 1;
            return 0;
        }
        CanonicalOD od = new CanonicalOD(context, right);
        long temp = timer.getTimeUsed();
        ++odcan;
        Map<Integer, Set<Integer>> addvio = od.validOD(tupleNum);
        validTime += timer.getTimeUsed() - temp;

        if (addvio.isEmpty()) {
            result.add(od);
            ++fdcount;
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
    public void conduct(DataFrame data,int tuplenum,int wrongnum) {
        initializeArgs(data,tuplenum, wrongnum);
        PLI.setData(data);
        PLI.initialCache();
        discover();
        System.out.println("PLI mergeTime:" + PLI.mergeTime + "ms");
        addResults(result, OcdResults, FdResults);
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
    public void initialSODD(DataFrame data,int tuplenum,int wrongnum){
        System.out.println("---Init---");
        System.out.println("DataRows:" + data.getRowCount());
        Runtime r = Runtime.getRuntime();
        conduct(data,tuplenum, wrongnum);
        System.out.println(" discoverTime:" + (totalTime - validTime)
                + "ms, validTime:" + validTime + "ms, totalTime:" + totalTime + "ms");
        long startM = r.freeMemory();
        long endM = r.totalMemory();
        System.out.println("MemoryCost: " + String.valueOf((endM - startM) / 1024 / 1024) + "MB");
        int allOd = fdcount + ocdcount;
        System.out.println("all od:" + allOd + "; fd:" + fdcount + "; ocd:" + ocdcount + "; odcan:" + odcan);
        System.out.println("ocdFinishTime:" + ocdFinishTime + "ms, fdFinishTime:" + fdFinishTime + "ms");
        System.out.println();
    }
}
