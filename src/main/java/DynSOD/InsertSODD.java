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

public class InsertSODD {
    private final long timeLimit;
    private static Queue<ContextNode> queue = new LinkedList<>();
    private long validTime;
    private long findTimeInsert = 0;
    private long findTimeDelete = 0;
    private long newvalidTime;
    private long dynocdbulidtreeTime=0;
    private long dynocdValidTime=0;
    private long dyncodValidTime=0;
    private long ocdFinishTime;
    private long fdDynFinishTime;
    private long fdFinishTime;
    private long pliInitialTime;
    private long totalTime;
    private long insertTime;
    private int tupleNum;
    private int columnNum;
    public Set<CanonicalOD> result = new HashSet<>();

    private AttributeSet schema;

    private DataFrame data;
    private DataFrame deleteData;
    public DataFrame insertData;
    Gateway traversalGateway;

    public Map<AttributePair, Set<AttributeSet>> preOcdResults;
    public Map<Integer, Set<AttributeSet>> preFdResults;

    public Map<AttributePair, Set<AttributeSet>> preOcdResultsCopy;
    public Map<Integer, Set<AttributeSet>> preFdResultsCopy;
    public IntPairSet viorowOdIndexPair;
    public IntPairSet newviorowOdIndexPair;
    private Map<AttributePair, Map<AttributeSet, IntPair>> ocd2context2pairs;
    private
    int odcount = 0, fdcount = 0, ocdcount = 0, odcan = 0, odOnSample = 0;


    int newodcount = 0,
            newfdcount = 0, newocdcount = 0;
    public Set<CanonicalOD> newresult = new HashSet<>();
    Timer timer = new Timer();
    public long sampleTime;

    public InsertSODD(long timeLimit) {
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
        if (columnNum >= 30) {
            ocd2context2pairs = new HashMap<>();
            for (int i = 0; i < columnNum - 1; i++) {
                for (int j = i + 1; j < columnNum; j++) {
                    AttributePair attributePair = new AttributePair(new SingleAttributePredicate(i, Operator.LESSEQUAL), j);
                    ocd2context2pairs.put(attributePair, new HashMap<>());
                    attributePair = new AttributePair(new SingleAttributePredicate(i, Operator.GREATEREQUAL), j);
                    ocd2context2pairs.put(attributePair, new HashMap<>());
                }
            }
            newviorowOdIndexPair = new IntPairSet();
        }
    }



    public int validateInsertDynOcd() {
        int count = 0;
        if (columnNum >= 30) {
            for (IntPair pair : viorowOdIndexPair.getIntPairSet()) {
                newviorowOdIndexPair.add(pair.first, pair.second);
            }
            allOcdTree.discoverFromIntPairSetDel(viorowOdIndexPair, insertData, ocd2context2pairs);
        }
        Iterator<OcdTree> iterator = allOcdTree.allOcdTree.values().iterator();
        while (iterator.hasNext()) {
            OcdTree tree = iterator.next();
            boolean firstInvert = true;
            while (!tree.isComplete) {
                ViorowsSet viorowsSet = new ViorowsSet();
                if(firstInvert){
                    firstInvert=false;
                    long tmp = timer.getTimeUsed();
                    boolean noResults = false;
                    if(columnNum>=30){
                        allOcdTree.addNonOcdDel(tree.ocd,ocd2context2pairs.get(tree.ocd),newviorowOdIndexPair);
                    }else{
                        noResults = allOcdTree.initialTreeWithResults(tree.ocd,preOcdResultsCopy,preFdResultsCopy) >= 1;
                    }
                    dynocdbulidtreeTime += timer.getTimeUsed()-tmp;
                    if(noResults){
                        break;
                    }
                }else
                    allOcdTree.addNonOcd(tree.ocd);


                count += validateInsertDynOcdTree(tree, viorowsSet);
                viorowOdIndexPair.add(viorowsSet);
                if(columnNum>=30){
                    newviorowOdIndexPair.add(viorowsSet);
                }
                allOcdTree.discoverFromVioSet(viorowsSet);
            }
            allOcdTree.ncover.remove(tree.ocd);
            iterator.remove();
        }
        return count;
    }

    private int validateInsertDynOcdTree(OcdTree tree, ViorowsSet viorowsSet) {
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
                validateInsertDynOcdNode(tree, node, viorowsSet);
            }
        }
        tree.isComplete = true;
        return count;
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

    private int validateInsertDynOcdNode(OcdTree tree, ContextNode node, ViorowsSet viorowsSet) {
        AttributeSet context = node.context;
        int left = tree.ocd.left.attribute;
        int right = tree.ocd.right;
        FdTree leftFdTree = allFdTree.allFdTree.get(left);
        FdTree rightFdTree = allFdTree.allFdTree.get(right);



        Set<AttributeSet> ocdResults = preOcdResults.get(tree.ocd);
        Set<AttributeSet> leftFdResults = preFdResults.get(tree.ocd.left.attribute);
        Set<AttributeSet> rightFdResults = preFdResults.get(tree.ocd.right);
        Set<AttributeSet> ocdResultsCopy = preOcdResultsCopy.get(tree.ocd);
        Set<AttributeSet> leftFdResultsCopy = preFdResultsCopy.get(tree.ocd.left.attribute);
        Set<AttributeSet> rightFdResultsCopy = preFdResultsCopy.get(tree.ocd.right);

        long tempfind = timer.getTimeUsed();
        boolean leftFdFind = leftFdTree.findGeneration(context);
        boolean rightFdFind = rightFdTree.findGeneration(context);

        if (leftFdFind || rightFdFind) {
            findTimeInsert += timer.getTimeUsed() - tempfind;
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
            findTimeInsert += timer.getTimeUsed() - tempfind;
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

        findTimeInsert += timer.getTimeUsed() - tempfind;

        boolean isLeftFdPreInvalid = isOdSetContainsInvalidOD(leftFdResultsCopy, context);
        boolean isRightFdPreInvalid = isOdSetContainsInvalidOD(rightFdResultsCopy, context);
        boolean isOcdPreInvalid = isOdSetContainsInvalidOD(ocdResultsCopy, context) && isLeftFdPreInvalid && isRightFdPreInvalid;
        if (isOcdPreInvalid) {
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

        //(3){context}:ocd
        CanonicalOD ocd = new CanonicalOD(context, tree.ocd.left, right);
        long temp = timer.getTimeUsed();
        ++odcan;
        Map<Integer, Set<Integer>> addvio = ocd.validInsertOD(tupleNum);
        newvalidTime += timer.getTimeUsed() - temp;
        dynocdValidTime += timer.getTimeUsed() - temp;
        if (addvio.containsKey(-1)) {
            if (isLeftFdPreInvalid) {
                addvio.remove(-1);
            }
        }
        if (addvio.containsKey(-2)) {
            if (isRightFdPreInvalid) {
                addvio.remove(-2);
            }
        }

        if (!addvio.isEmpty()) {//one and two fd valid or ocd invalid
            int res = 0;
            if (addvio.containsKey(-1) && !addvio.containsKey(-2)) {//left fd valid and right fd invalid
                if (rightFdTree.findContext(context) == 3) {
                    rightFdTree.addFD(context, 2);
                }
            } else if (!addvio.containsKey(-1) && addvio.containsKey(-2)) {//left fd invalid
                if (leftFdTree.findContext(context) == 3) {
                    leftFdTree.addFD(context, 2);
                }
            }

            if (addvio.containsKey(-1)) {//context->left valid
                CanonicalOD od = new CanonicalOD(context, left);
                leftFdResults.add(context);
//                AttributeSet.addInsertMinimalContext(leftFdResults, context);
                leftFdTree.addFD(context, 1);
                ++res;
                node.isValid = 1;
                addvio.remove(-1);
            }
            if (addvio.containsKey(-2)) {//context->right valid
                CanonicalOD od = new CanonicalOD(context, right);
                rightFdResults.add(context);
//                AttributeSet.addInsertMinimalContext(rightFdResults, context);
                rightFdTree.addFD(context, 1);
                ++res;
                node.isValid = 1;
                addvio.remove(-2);
            }
            if (addvio.isEmpty()) {//fd
                return res;
            }
        }
        if (!isOcdPreInvalid) {//old ods doesn't include wrong rows ->od is valid before
            if (addvio.isEmpty()) {//{context}:left~right valid  //od is valid before and valid now
                ocdResults.add(context);
//                AttributeSet.addInsertMinimalContext(ocdResults, context);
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


        }
        viorowsSet.add(addvio);//od is valid before but invalid now
        //od is invalid before || od is valid before but invalid now
        //expand node
        for (int i = node.attribute + 1; i < columnNum; ++i) {
            if (i != left && i != right) {
                ContextNode newNode = new ContextNode(node.context.addAttribute(i));
                node.nextNodes.add(newNode);
                tree.q.offer(newNode);
            }
        }
//        if(node.nextNodes.isEmpty()){
//            AttributeSet.deleteInvalidContext(leftFdResults,context);
//            AttributeSet.deleteInvalidContext(rightFdResults,context);
//        }
        node.isValid = 0;
        return 0;

    }

    public int validateInsertDynFd() {
        int count = 0;
        for (FdTree tree : allFdTree.allFdTree.values()) {
            while (!tree.isComplete) {
                ViorowsSet viorowsSet = new ViorowsSet();
                count += validateInsertDynFdTree(tree, viorowsSet);
                viorowOdIndexPair.add(viorowsSet);
                if(columnNum>=30){
                    newviorowOdIndexPair.add(viorowsSet);
                }
                allFdTree.discoverFromVioSet(viorowsSet);
            }
        }
        return count;
    }

    private int validateInsertDynFdTree(FdTree tree, ViorowsSet viorowsSet) {
        int count = 0;
        Queue<ContextNode> fdqueue = tree.q;
        fdqueue.offer(tree.root);
        while (!fdqueue.isEmpty()) {
            if (viorowsSet.getSize() >= wrongNum) {
                return count;
            }
            ContextNode node = fdqueue.poll();
            for (ContextNode nextNode : node.nextNodes) {
                fdqueue.offer(nextNode);
            }
            if (node.nextNodes.isEmpty() && node.isValid == 2) {
                count += validateInsertDynFdNode(tree, node, viorowsSet);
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

    private int validateInsertDynFdNode(FdTree tree, ContextNode node, ViorowsSet viorowsSet) {
        Set<AttributeSet> FdResults = preFdResults.get(tree.right);
        Set<AttributeSet> FdResultsCopy = preFdResultsCopy.get(tree.right);
        AttributeSet context = node.context;
        int right = tree.right;
        FdTree rightFdTree = allFdTree.allFdTree.get(right);
        if (rightFdTree.findGeneration(context)) {
            node.isValid = 1;
            return 0;
        }
        if (!isOdSetContainsInvalidOD(FdResultsCopy, node.context)) {//od is valid before
            CanonicalOD od = new CanonicalOD(context, right);
            long temp = timer.getTimeUsed();
            ++odcan;
            Map<Integer, Set<Integer>> addvio = od.validInsertOD(tupleNum);
            newvalidTime += timer.getTimeUsed() - temp;
            dyncodValidTime+=timer.getTimeUsed() - temp;
            if (addvio.isEmpty()) {//od is valid before and valid now
                FdResults.add(context);
//                AttributeSet.addInsertMinimalContext(FdResults, context);
                node.isValid = 1;
                return 1;
            }
            //od is valid before and invalid now
            viorowsSet.add(addvio);
        }

        //od is invalid before and now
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

        return 0;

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
    }

    public void insertRows(DataFrame data, DataFrame insertRows,int tupleNum,int wrongNum) {
        initializeArgs(data,tupleNum,wrongNum);
        insertData = data.getInsertDataFrame(insertRows);
        System.out.println("afterInsertDataRows:" + insertData.getRowCount());
        deepCopyResults();
        this.newocdcount = 0;
        this.newfdcount = 0;
        this.newresult = new HashSet<>();
        this.newvalidTime = 0;

        this.allFdTree = new AllFdTree(insertData.getColumnCount(), schema, insertData);
        this.allOcdTree = new AllOcdTree(columnNum, schema, insertData, 100);

        preOcdResults = new HashMap<>();
        preFdResults = new HashMap<>();
        for (int i = 0; i < columnNum; i++) {
            preFdResults.put(i, new HashSet<>());
            for (int j = i + 1; j < columnNum; j++) {
                AttributePair attributePair = new AttributePair(new SingleAttributePredicate(i, Operator.LESSEQUAL), j);
                preOcdResults.put(attributePair, new HashSet<AttributeSet>());
                attributePair = new AttributePair(new SingleAttributePredicate(i, Operator.GREATEREQUAL), j);
                preOcdResults.put(attributePair, new HashSet<AttributeSet>());
            }
        }

        long tmp1 = timer.getTimeUsed();
        PLI.mergeTime = 0;
        PLI.setData(insertData);
        PLI.initialIncludePLICache(insertData.getNewDataIndexs());
        pliInitialTime = PLI.mergeTime;
        PLI.mergeTime = 0;

        validateInsertDynOcd();
        long tmp = timer.getTimeUsed();
        validateInsertDynFd();
        fdDynFinishTime = timer.getTimeUsed() - tmp;
        if (columnNum >= 30) {
            this.viorowOdIndexPair = this.newviorowOdIndexPair;
        }
        insertTime = timer.getTimeUsed() - tmp1;
        collectResults();
    }


    private void deepCopyResults() {
        preOcdResultsCopy = new HashMap<>();
        if (preOcdResults != null) {
            for (Map.Entry<AttributePair, Set<AttributeSet>> entry : preOcdResults.entrySet()) {

                AttributePair originalPair = entry.getKey();
                SingleAttributePredicate copiedLeft = new SingleAttributePredicate(
                        originalPair.left.attribute,
                        originalPair.left.operator
                );
                AttributePair copiedPair = new AttributePair(copiedLeft, originalPair.right);

                Set<AttributeSet> originalSet = entry.getValue();
                Set<AttributeSet> copiedSet = new HashSet<>();
                for (AttributeSet attrSet : originalSet) {
                    copiedSet.add(new AttributeSet(attrSet.getValue()));
                }

                preOcdResultsCopy.put(copiedPair, copiedSet);
            }
        }

        preFdResultsCopy = new HashMap<>();
        if (preFdResults != null) {
            for (Map.Entry<Integer, Set<AttributeSet>> entry : preFdResults.entrySet()) {

                Integer key = entry.getKey();

                Set<AttributeSet> originalSet = entry.getValue();
                Set<AttributeSet> copiedSet = new HashSet<>();
                for (AttributeSet attrSet : originalSet) {
                    copiedSet.add(new AttributeSet(attrSet.getValue()));
                }

                preFdResultsCopy.put(key, copiedSet);
            }
        }
    }
    public void insertSODD(DataFrame data,DataFrame insertRows,int tuplenum,int wrongnum){
        System.out.println("---Insert---");
        insertRows(data, insertRows,tuplenum,wrongnum);
        long ocdFinishTime=insertTime - fdDynFinishTime;
        System.out.println();
        System.out.println("PLI mergeTime:" + PLI.mergeTime + "ms");
        newodcount = newfdcount + newocdcount;
        System.out.println("pliInitialTime:" + pliInitialTime + "ms, inversionInitialTime:" + allOcdTree.insertInvertInitialTime+ "ms, inversionTime:" + allOcdTree.addNonNodeTime
                + "ms, discoverTime:" + (insertTime - newvalidTime - allOcdTree.addNonNodeTime - pliInitialTime- allOcdTree.insertInvertInitialTime)
                + "ms, validTime:" + newvalidTime + "ms, insertTime:" + insertTime + "ms");
        System.out.println("new all od:" + newodcount + "; fd:" + newfdcount + "; ocd:" + newocdcount);
        System.out.println("ocdFinishTime:" + (insertTime - fdDynFinishTime) + "ms, fdFinishTime:" + fdDynFinishTime + "ms");
        System.out.println("dynocdBuildTreeTime:" + dynocdbulidtreeTime + "ms, dynocdSearchTime:" + (ocdFinishTime-pliInitialTime-dynocdValidTime) + "ms, dynocdValidTime:" + (dynocdValidTime) + "ms");
        System.out.println("dyncodSearchTime:" + (fdDynFinishTime-dyncodValidTime) + "ms, dynocdValidTime:" + (dyncodValidTime) + "ms");
        System.out.println("viorow pair sizes:" + viorowOdIndexPair.intPairSet.size());
        System.out.println();
    }
}
