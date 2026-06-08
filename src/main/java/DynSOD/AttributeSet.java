
package DynSOD;

import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public class AttributeSet implements Iterable<Integer> {
    private final long value;
//    public static long getSizeTime;
//    private static util.Timer timer = new util.Timer();

    public long getValue() {
        return value;
    }

    public AttributeSet() {
        this(0);
    }

    public AttributeSet(long value) {
        this.value = value;
    }

    public AttributeSet(Collection<Integer> attributes) {
        long sum = 0;
        for (int attribute : attributes) {
            sum += (1L << attribute);
        }
        value = sum;
    }

    public boolean containsAttributeSet(AttributeSet other) {
        return (other.value & ~this.value) == 0;
    }
    @Override
    public Iterator<Integer> iterator() {
        return new AttributeSetIterator();
    }

    public boolean containAttribute(int attribute) {
        return (value & 1L << attribute) != 0;
    }

    public AttributeSet addAttribute(int attribute) {
        if (containAttribute(attribute)) {
            return this;
        } else {
            return new AttributeSet(value | 1L << attribute);
        }
    }

    public AttributeSet deleteAttribute(int attribute) {
        if (containAttribute(attribute)) {
            return new AttributeSet(value ^ 1L << attribute);
        } else {
            return this;
        }
    }

    public class AttributeSetIterator implements Iterator<Integer> {
        private int pointer;

        public AttributeSetIterator() {
            pointer = -1;
            findNext();
        }

        private void findNext() {
            pointer++;
            while (pointer < 64 && !containAttribute(pointer)) {
                pointer++;
            }
        }

        @Override
        public boolean hasNext() {
            return pointer < 64;
        }

        @Override
        public Integer next() {
            int result = pointer;
            findNext();
            return result;
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append('{');
        boolean first = true;
        for (long attribute : this) {
            if (first)
                first = false;
            else
                sb.append(',');
            sb.append(attribute + 1);
        }
        sb.append('}');
        return sb.toString();
    }

    public AttributeSet union(AttributeSet as2) {
        return new AttributeSet(value | as2.value);
    }

    public AttributeSet intersect(AttributeSet as2) {
        return new AttributeSet(value & as2.value);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        AttributeSet that = (AttributeSet) o;
        return value == that.value;
    }

    public int getAttributeCount() {
        return Long.bitCount(value);
    }

    @Override
    public int hashCode() {
        return (int) (value ^ (value >>> 32));
    }

    public int getFirstAttribute() {
        for (int i = 0; i < 64; i++) {
            if (containAttribute(i))
                return i;
        }
        throw new RuntimeException("找不到属性");
    }

    public int getLastAttribute() {
        for (int i = 63; i >= 0; i--) {
            if (containAttribute(i))
                return i;
        }
        throw new RuntimeException("找不到属性");
    }

    public AttributeSet difference(AttributeSet as2) {
        return new AttributeSet(value & (~0 ^ as2.value));
    }

    public boolean isEmpty() {
        return value == 0;
    }

    public String toOrderedList() {
        StringBuilder sb = new StringBuilder();
        for (long attribute : this) {
            sb.append(attribute + 1);
        }
        return sb.toString();
    }

    public int getSize() {
        int count = 0, ptr = 1;
        for (int i = 0; i < 64; i++) {
            if ((value & ptr) != 0)
                count++;
            ptr = ptr << 1;
        }
        return count;
    }
    public static AttributeSet fromString(String str) {
        str = str.trim();
        if (str.startsWith("{") && str.endsWith("}")) {
            str = str.substring(1, str.length() - 1);
        }

        if (str.isEmpty()) {
            return new AttributeSet();
        }

        String[] parts = str.split(",");
        long value = 0;

        for (String part : parts) {
            try {
                int attribute = Integer.parseInt(part.trim()) - 1;
                if (attribute < 0 || attribute >= 64) {
                    throw new IllegalArgumentException("attribute over: " + attribute);
                }
                value |= (1L << attribute);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("invalid format: " + part, e);
            }
        }

        return new AttributeSet(value);
    }
    public static void addMinimalContext(Set<AttributeSet> contextSet,AttributeSet newContext){
        Iterator<AttributeSet> iterator = contextSet.iterator();
        while (iterator.hasNext()) {
            AttributeSet context = iterator.next();
            if (context.containsAttributeSet(newContext)) {
                iterator.remove();
            }
        }
        contextSet.add(newContext);
    }
    public static void addInsertMinimalContext(Set<AttributeSet> contextSet,AttributeSet newContext){
//        if(newContext.value==133){
//            System.out.println("stop");
//        }
        Iterator<AttributeSet> iterator = contextSet.iterator();
        while (iterator.hasNext()) {
            AttributeSet context = iterator.next();
            if (newContext.containsAttributeSet(context)) {
                iterator.remove();
            }
        }
        contextSet.add(newContext);
    }
    public static void deleteInvalidContext(Set<AttributeSet> contextSet,AttributeSet invalidContext){
        Iterator<AttributeSet> iterator = contextSet.iterator();
        while (iterator.hasNext()) {
            AttributeSet context = iterator.next();
            if (invalidContext.containsAttributeSet(context)) {
                iterator.remove();
            }
        }
    }
    public static Set<AttributeSet> minimalContext(Set<AttributeSet> contextSet,Set<AttributeSet> leftFD,Set<AttributeSet> rightFD){
        Set<AttributeSet> res = new HashSet<>();
        for(AttributeSet context : contextSet){
            addMinimalContext(res,context);
        }
        for(AttributeSet fd :leftFD){
            Iterator<AttributeSet> iterator = res.iterator();
            while (iterator.hasNext()) {
                AttributeSet context = iterator.next();
                if (context.containsAttributeSet(fd)) {
                    iterator.remove();
                }
            }
        }
        for(AttributeSet fd :rightFD){
            Iterator<AttributeSet> iterator = res.iterator();
            while (iterator.hasNext()) {
                AttributeSet context = iterator.next();
                if (context.containsAttributeSet(fd)) {
                    iterator.remove();
                }
            }
        }

        return res;
    }
    public static void addMinimalContextdel(Set<AttributeSet> contextSet,AttributeSet newContext){
        Iterator<AttributeSet> iterator = contextSet.iterator();
        boolean ishave=false;
        while (iterator.hasNext()) {
            AttributeSet context = iterator.next();
            if (context.containsAttributeSet(newContext)) {
                iterator.remove();
            }
            if(newContext.containsAttributeSet(context))
                ishave=true;
        }
        if(!ishave) contextSet.add(newContext);
    }
    public static Set<AttributeSet> minimalContextdel(Set<AttributeSet> contextSet){
        Set<AttributeSet> res = new HashSet<>();
        for(AttributeSet context : contextSet){
            addMinimalContextdel(res,context);
        }

        return res;
    }


    public static void main(String[] args) {
        AttributeSet test = new AttributeSet(2);
        AttributeSet test1 = new AttributeSet(2);
        String s1 = "{1,2,5,6}";
        System.out.println(test.equals(test1));
        System.out.println(fromString(s1));
        test.deleteAttribute(2);
        test1.deleteAttribute(2);
        System.out.println(test.equals(test1));
    }
}
