package contexttree;

import DynSOD.AttributeSet;
import util.Timer;

import java.util.HashSet;
import java.util.Set;

public class ContextTree {
    public ContextNode root;
    public AttributeSet schema;
    public int columnNum;
    public Timer timer;
    public static long expandTime = 0;
    public static long testTime = 0;
    public boolean isComplete;
    public byte completeLevel;

    public ContextTree(AttributeSet schema, int columnNum) {
        this.root = new ContextNode();
        this.schema = schema;
        this.columnNum = columnNum;
        this.timer = new Timer();
        this.isComplete = false;
        this.completeLevel = -1;
    }
    //1 no results
    public int initializeTree(Set<AttributeSet> minContexts) {
        if (minContexts == null || minContexts.isEmpty() ) {
            return 1;
        }
        if(minContexts.contains(new AttributeSet(0))){
            return 0;
        }
        initializeNode(root, minContexts);
        return 0;
    }

    private void initializeNode(ContextNode node, Set<AttributeSet> contexts) {
        Set<AttributeSet> newContexts = new HashSet<>();
        for (AttributeSet context : contexts) {
            int firstAttr = context.getFirstAttribute();
            if (node.attribute == firstAttr) {
                if (context.getSize() == 1) {
                    return;
                } else {
                    newContexts.add(context.deleteAttribute(firstAttr));
                }
            } else if (node.attribute < firstAttr) {
                newContexts.add(new AttributeSet(context.getValue()));
            }
        }
        node.setIsValid(0);
        if(contexts.isEmpty()){
            return;
        }
        expandNode(node);
        for(ContextNode nextNode:node.nextNodes){
            initializeNode(nextNode,newContexts);
        }
    }


    public int findContext(AttributeSet context) {//找到准确的context，0为non，1为valid，2为待验证，3为不存在
        return findContext2(root, context);
    }

    private int findContext2(ContextNode root, AttributeSet context) {
        if (context.isEmpty()) {
            return root.isValid;
        }
        if (root.nextNodes.isEmpty()) {
            return 3;
        }
        int contextAttribute = context.getFirstAttribute();
        for (ContextNode contextNode : root.nextNodes) {
            if (contextNode.attribute == contextAttribute) {
                return findContext2(contextNode, context.deleteAttribute(contextAttribute));
            }
        }
        return 3;
    }

    public int addNonNode(AttributeSet context) {
        return addNonNodeNew(root, context);
    }

    private int addNonNodeNew(ContextNode root, AttributeSet context) {
        int count = 0;
        if (root.nextNodes.isEmpty()) {
            expandNode(root);
            ++count;
            root.isValid = 0;
        }
        if (context.isEmpty()) {
            return count;
        }
        int firstAttribute = context.getFirstAttribute();
        for (ContextNode nextNode : root.nextNodes) {

            if (nextNode.attribute == firstAttribute) {
                context = context.deleteAttribute(firstAttribute);

                count += addNonNodeNew(nextNode, context);
                if (context.isEmpty()) {
                    return count;
                } else {
                    firstAttribute = context.getFirstAttribute();
                }
            }
        }
        return count;
    }

    protected void expandNode(ContextNode node) {
        long tmp = timer.getTimeUsed();
        for (int i = node.attribute + 1; i < columnNum; i++) {
            if (schema.containAttribute(i)) {
                node.nextNodes.add(new ContextNode(node.context.addAttribute(i)));
            }
        }
        expandTime += timer.getTimeUsed() - tmp;
    }

}
