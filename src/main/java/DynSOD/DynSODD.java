package DynSOD;

import contexttree.*;
import dependencydiscover.dataframe.DataFrame;
import util.Gateway;
import util.Timer;

import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.io.File;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.util.stream.Collectors;

public class DynSODD {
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
    private long totalTime;
    private int tupleNum;
    private int columnNum;
    private Set<CanonicalOD> result = new HashSet<>();
    private Set<CanonicalOD> initresult = new HashSet<>();
    private Set<CanonicalOD> finalresult = new HashSet<>();
    private AttributeSet schema;

    private DataFrame data;
    private DataFrame deleteData;
    private DataFrame insertData;
    Gateway traversalGateway;

    private Map<AttributePair, Set<AttributeSet>> preOcdResults;
    private Map<Integer, Set<AttributeSet>> preFdResults;

    private Map<AttributePair, Set<AttributeSet>> preOcdResultsCopy;
    private Map<Integer, Set<AttributeSet>> preFdResultsCopy;
    private IntPairSet viorowOdIndexPair;
    private IntPairSet deleteIndexPair;
    private
    int odcount = 0, fdcount = 0, ocdcount = 0, odcan = 0, odOnSample = 0;



    int newodcount = 0,
            newfdcount = 0, newocdcount = 0;
    private Set<CanonicalOD> newresult = new HashSet<>();
    Timer timer = new Timer();
    public long sampleTime;

    public DynSODD(long timeLimit) {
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
    }

    public void initialSODDConduct(DataFrame data,int tuplenum,int wrongnum){
        this.data = data;
        InitialSODD initialSODD = new InitialSODD(30000000);
        initialSODD.initialSODD(data,tuplenum,wrongnum);
        this.result = initialSODD.result;
        this.initresult = initialSODD.result;
        this.preFdResults = initialSODD.FdResults;
        this.preOcdResults = initialSODD.OcdResults;
        this.viorowOdIndexPair = initialSODD.viorowOdIndexPair;
    }

    public void deleteSODDConduct(DataFrame data,Set<Integer> deleteIndexs,int tuplenum,int wrongnum){
        DeleteSODD deleteSODD= new DeleteSODD(30000000);
        deleteSODD.result = this.result;
        deleteSODD.preFdResults = this.preFdResults;
        deleteSODD.preOcdResults = this.preOcdResults;
        deleteSODD.viorowOdIndexPair = this.viorowOdIndexPair;
        deleteSODD.deleteSODD(data,deleteIndexs,tuplenum,wrongnum);
        this.data = deleteSODD.deleteData;
        this.result = deleteSODD.newresult;
        this.preFdResults = deleteSODD.preFdResults;
        this.preOcdResults = deleteSODD.preOcdResults;
        this.viorowOdIndexPair = deleteSODD.viorowOdIndexPair;
    }

    public void insertSODDConduct(DataFrame data,DataFrame insertRows,int tuplenum,int wrongnum){
        InsertSODD insertSODD= new InsertSODD(30000000);
        insertSODD.result = this.result;
        insertSODD.preFdResults = this.preFdResults;
        insertSODD.preOcdResults = this.preOcdResults;
        insertSODD.viorowOdIndexPair = this.viorowOdIndexPair;
        insertSODD.insertSODD(data,insertRows,tuplenum,wrongnum);
        this.data = insertSODD.insertData;
        this.result = insertSODD.newresult;
        this.preFdResults = insertSODD.preFdResults;
        this.preOcdResults = insertSODD.preOcdResults;
        this.viorowOdIndexPair = insertSODD.viorowOdIndexPair;
    }
    public void insertSODDNoIncrementalConduct(DataFrame data,DataFrame insertRows,int tuplenum,int wrongnum){
        InsertSODDnoIncrementalValid insertSODD= new InsertSODDnoIncrementalValid(30000000);
        insertSODD.result = this.result;
        insertSODD.preFdResults = this.preFdResults;
        insertSODD.preOcdResults = this.preOcdResults;
        insertSODD.viorowOdIndexPair = this.viorowOdIndexPair;
        insertSODD.insertSODD(data,insertRows,tuplenum,wrongnum);
        this.data = insertSODD.insertData;
        this.result = insertSODD.newresult;
        this.preFdResults = insertSODD.preFdResults;
        this.preOcdResults = insertSODD.preOcdResults;
        this.viorowOdIndexPair = insertSODD.viorowOdIndexPair;
    }



//    public static void saveDataFrameWithArgs(DataFrame data, String[] args) {
//        if (args.length < 2) {
//            throw new IllegalArgumentException("IllegalArgument");
//        }
//        String sourceFilePath = args[0];
//        String deletionRateStr = args[1];
//
//        double deletionRate;
//        try {
//            deletionRate = Double.parseDouble(deletionRateStr);
//        } catch (NumberFormatException e) {
//            throw new IllegalArgumentException("IllegalArgument", e);
//        }
//        int directoryNumber = (int) (deletionRate * 100);
//        String subDirectory = "delete-" + directoryNumber;
//
//        File sourceFile = new File(sourceFilePath);
//        String fileName = sourceFile.getName();
//
//        String outputPath = Paths.get("Data/int", subDirectory, fileName).toString();
//
//        data.toCsv(outputPath);
//
//        System.out.println("save in: " + outputPath);
//    }
public static void saveDataFrameWithArgs(DataFrame data, String[] args) {
    if (args.length < 3) {
        throw new IllegalArgumentException("wrong");
    }

    String sourceFilePath = args[0];

    double rate1 = parseRate(args[1]);
    double rate2 = parseRate(args[2]);
    double rate3;


    int num1 = (int) (rate1 * 100);
    int num2 = (int) (rate2 * 100);
    int num3;
    if (args.length >= 4) {
        rate3 = parseRate(args[3]);
        num3 = (int) (rate3 * 100);
    } else {
        num3 = 100 - num2;
    }
    int num4 = 100;
    if(args.length >= 5){
        double rate4 = parseRate(args[4]);
        num4 = (int) (rate4 * 100);
    }


    String subDirectory;
    subDirectory = String.format("delete-%d-%d-%d-%d", num1, num2, num3, num4);

    File sourceFile = new File(sourceFilePath);
    String fileName = sourceFile.getName();
    Path outputPath = Paths.get("Data/int", subDirectory, fileName);

    try {
        Files.createDirectories(outputPath.getParent());

        data.toCsv(outputPath.toString());
        System.out.println("save：" + outputPath);

    } catch (Exception e) {
        throw new RuntimeException("dont save：" + e.getMessage(), e);
    }
}

    private static double parseRate(String rateStr) {
        try {
            return Double.parseDouble(rateStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("wrong：" + rateStr, e);
        }
    }
    private void computeResults(Set<CanonicalOD> initresult, Set<CanonicalOD> finalresult) {

        Set<CanonicalOD> safeInit = (initresult == null) ? new HashSet<>() : new HashSet<>(initresult);
        Set<CanonicalOD> safeFinal = (finalresult == null) ? new HashSet<>() : new HashSet<>(finalresult);

        Set<CanonicalOD> onlyInFinal = new HashSet<>(safeFinal);
        onlyInFinal.removeAll(safeInit);
        int countOnlyInFinal = onlyInFinal.size();

        Set<CanonicalOD> onlyInInit = new HashSet<>(safeInit);
        onlyInInit.removeAll(safeFinal);
        int countOnlyInInit = onlyInInit.size();

        // 输出结果
        System.out.println("insert SODs:" + countOnlyInFinal);
        System.out.println("delete SODs:" + countOnlyInInit);
        System.out.println("total insert/delete SODs:" + (countOnlyInFinal+countOnlyInInit));
    }

    static class MemoryMonitor implements Runnable {
        private volatile boolean running = true;
        private long peakMemory = 0;
        private final Runtime runtime = Runtime.getRuntime();

        @Override
        public void run() {
            while (running) {
                long usedMemory = runtime.totalMemory() - runtime.freeMemory();
                peakMemory = Math.max(peakMemory, usedMemory);

                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }

        public void stopMonitoring() {
            running = false;
        }

        public long getPeakMemory() {
            return peakMemory;
        }
    }

    //CONTIGUOUS
//    public static void main(String[] args) throws IOException {
//        System.out.println("Contiguous Incremental!");
//        MemoryMonitor monitor = new MemoryMonitor();
//        Thread monitorThread = new Thread(monitor);
//        monitorThread.setDaemon(true);
//        monitorThread.start();
//        try {
//
//            // ===================== =====================
//            int loopTimes = 1;
//            if(args.length>=5){
//                loopTimes = Integer.parseInt(args[4]);
//            }
//            // =====================================================================
//
//            double deleteRatio = Double.parseDouble(args[2]);   // 0.05
//            double insertRatio = Double.parseDouble(args[3]);  // 0.05
//            double originRatio = Double.parseDouble(args[1]);  // 0.5
//
//            DataFrame fullOriginData = DataFrame.fromCsv(args[0]);
//            int totalRows = fullOriginData.getRowCount();
//            System.out.println("all original data rows：" + totalRows);
//
//            DataFrame initData = fullOriginData.getSubPreservedDataFrame(getIndexSet(totalRows, 0, originRatio));
//
//            int tuplenum = 1;
//            int wrongnum = 1;
//
//            System.out.println("---Init---");
//            DynSODD f = new DynSODD(30000000);
//            f.initialSODDConduct(initData, tuplenum, wrongnum);
//
//            for (int i = 1; i <= loopTimes; i++) {
//                System.out.println("\n===== the " + i + " times delete and insert =====");
//                int currentRows = f.data.getRowCount();
//
//                System.out.println("---INSERT---");
//                int insertStart = (int) (totalRows * (originRatio + insertRatio * (i - 1)));
//                int insertEnd = (int) (totalRows * (originRatio + insertRatio * i));
//                if(i == loopTimes) ++insertEnd;
//                DataFrame insertRows = fullOriginData.getSubPreservedDataFrame(getIndexSet(insertStart, insertEnd));
//                System.out.println("insert rows：" + insertStart + " ~ " + (insertEnd-1));
//                f.insertSODDConduct(f.data, insertRows, tuplenum, wrongnum);
//            }
//
//            for (int i = 1; i <= loopTimes; i++) {
//                System.out.println("\n===== the " + i + " times delete and insert =====");
//                int currentRows = f.data.getRowCount();
//                System.out.println("---DELETE---");
////                int delStart = (int) (totalRows * deleteRatio * (i - 1));
//                int delStart = 0;
////                int delEnd = (int) (totalRows * deleteRatio * i);
//                int delEnd = (int) (totalRows * deleteRatio);
//                Set<Integer> delIndex = getIndexSet(delStart, delEnd);
//                System.out.println("delete rows：" + delStart + " ~ " + (delEnd-1));
//                f.deleteSODDConduct(f.data, delIndex, tuplenum, wrongnum);
//            }
//
//
//
//
//            f.computeResults(f.initresult, f.result);
////            saveDataFrameWithArgs(f.data, args);
//
//        } finally {
//            monitor.stopMonitoring();
//            try {
//                monitorThread.join();
//            } catch (InterruptedException e) {
//                e.printStackTrace();
//            }
//            System.out.println("\nMemoryCost: " + monitor.getPeakMemory() / 1024 / 1024 + "MB");
//        }
//        System.exit(0);
//    }

    private static Set<Integer> getIndexSet(int start, int end) {
        Set<Integer> set = new HashSet<>();
        for (int i = start; i < end; i++) {
            set.add(i);
        }
        return set;
    }

    private static Set<Integer> getIndexSet(int totalRows, double ratioStart, double ratioEnd) {
        int start = (int) (totalRows * ratioStart);
        int end = (int) (totalRows * ratioEnd);
        return getIndexSet(start, end);
    }

    //scale: csvPath deleteRatio insertRatio originRatio colRatio
//    public static void main(String[] args) throws IOException {
//        MemoryMonitor monitor = new MemoryMonitor();
//        Thread monitorThread = new Thread(monitor);
//        monitorThread.setDaemon(true);
//        monitorThread.start();
//        System.out.println("scale test");
//        try {
//            String csvPath = args[0];
//            double deleteRatio = Double.parseDouble(args[1]);
//            double insertRatio = Double.parseDouble(args[2]);
//
//            DataFrame originData;
//            double originRatio = 1.0; // 默认加载全部
//            double colRatio = 1.0;
//            if (args.length >= 4) {
//                originRatio = Double.parseDouble(args[3]);
//                if (args.length >= 5) {
//                    colRatio = Double.parseDouble(args[4]);
//                }
//            }
//
//            DataFrame fullOriginData = DataFrame.fromCsv(csvPath,2000000000,1,colRatio);
//            int totalRowCount = fullOriginData.getRowCount();
//            System.out.println("all original rows：" + totalRowCount);
//
//
//            int loadRowCount = (int) (totalRowCount * originRatio);
//            originData = fullOriginData.getSubPreservedDataFrame(getIndexSet(0, loadRowCount));
//
//            int deleteRowCount = (int) (totalRowCount * deleteRatio);
//            Set<Integer> deleteIndex = new HashSet<>();
//            for (int i = 0; i < deleteRowCount; i++) {
//                deleteIndex.add(i);
//            }
//            System.out.println("delete rows：" + deleteRowCount + "，ratio：" + deleteRatio);
//
//            int insertStart = (int) (totalRowCount * (1 - insertRatio));
//            int insertEnd = totalRowCount;
//            int insertRowCount = insertEnd - insertStart;
//            Set<Integer> insertIndex = new HashSet<>();
//            int startindex = Math.min(originData.getTupleCount(),insertStart);
//            for (int i = 0; i < insertRowCount; i++) {
//                insertIndex.add(startindex + i);
//            }
//            System.out.println("insert rows：" + insertRowCount + "，ratio：" + insertRatio);
//
//            DataFrame data = originData.getSubDeleteDataFrame(insertIndex);
//            DataFrame insertRows = fullOriginData.getSubPreservedDataFrame(insertIndex);
//
//            int tuplenum = 1;
//            int wrongnum = 1;
//1
//            System.out.println("---Init---");
//            DynSODD f = new DynSODD(30000000);
//            f.initialSODDConduct(data, tuplenum, wrongnum);
//
//            System.out.println("---DELETE---");
//            f.deleteSODDConduct(f.data, deleteIndex, tuplenum, wrongnum);
//
//            System.out.println("---Insert---");
//            f.insertSODDConduct(f.data, insertRows, tuplenum, wrongnum);
//
//            f.computeResults(f.initresult, f.result);
//            saveDataFrameWithArgs(f.data, args);
//        } finally {
//            monitor.stopMonitoring();
//            try {
//                monitorThread.join();
//            } catch (InterruptedException e) {
//                e.printStackTrace();
//            }
//            System.out.println("MemoryCost: " + monitor.getPeakMemory() / 1024 / 1024 + "MB");
//        }
//        System.exit(0);
//    }

    //total time
//    public static void main(String[] args) throws IOException {
//        MemoryMonitor monitor = new MemoryMonitor();
//        Thread monitorThread = new Thread(monitor);
//        monitorThread.setDaemon(true);
//        monitorThread.start();
//        System.out.println("all");
//        try {
//            double deleteRatio = Double.parseDouble(args[1]);
//            double insertRatio = Double.parseDouble(args[2]);
//            DataFrame originData = DataFrame.fromCsv(args[0]);
////            DataFrame originData;
////            if(args.length>=4){
////                double originRatio = Double.parseDouble(args[3]);
////                double colRatio = args.length>=5?Double.parseDouble(args[4]):1;
////                originData = DataFrame.fromCsv(args[0],2000000000,originRatio,colRatio);
////            }else{
////                originData = DataFrame.fromCsv(args[0]);
////            }
//            int deleteRowNum = (int) (originData.getRowCount() * deleteRatio);
//            Set<Integer> insertIndex = new HashSet<>();
//            int insertStartIndex = (int) (originData.getRowCount() * (1 - insertRatio));
//            for (int i = insertStartIndex; i < originData.getRowCount(); i++) {
//                insertIndex.add(i);
//            }
//            DataFrame data = originData.getSubDeleteDataFrame(insertIndex);
//            DataFrame insertRows = originData.getSubPreservedDataFrame(insertIndex);
//            int tuplenum = 1;
//            int wrongnum = 1;
//
//            System.out.println("---Init---");
//            Runtime r = Runtime.getRuntime();
//            DynSODD f = new DynSODD(30000000);
//            f.initialSODDConduct(data,tuplenum,wrongnum);
//
//
//            System.out.println("---DELETE---");
//            Set<Integer> deleteIndex = new HashSet<>();
//            for (int i = 0; i < deleteRowNum; i++) {
//                deleteIndex.add(i);
//            }
//            f.deleteSODDConduct(f.data,deleteIndex,tuplenum,wrongnum);
//
//            System.out.println("---Insert---");
//
//            f.insertSODDConduct(f.data,insertRows,tuplenum,wrongnum);
////            f.insertSODDNoIncrementalConduct(f.data,insertRows,tuplenum,wrongnum);
//            f.computeResults(f.initresult,f.result);
//            saveDataFrameWithArgs(f.data,args);
//        } finally {
//            monitor.stopMonitoring();
//            try {
//                monitorThread.join();
//            } catch (InterruptedException e) {
//                e.printStackTrace();
//            }
//
//            System.out.println("MemoryCost: " + monitor.getPeakMemory() / 1024 / 1024 + "MB");
//        }
//        System.exit(0);
//    }


    public static void main(String[] args) throws Exception {
        MemoryMonitor monitor = new MemoryMonitor();
        Thread monitorThread = new Thread(monitor);
        monitorThread.setDaemon(true);
        monitorThread.start();
        System.out.println("new");

        try {
            if (args.length == 5) {
                String csvPath = args[0];
                double initialRatio = Double.parseDouble(args[1]);
                double deleteRatio = Double.parseDouble(args[2]);
                double insertRatio = Double.parseDouble(args[3]);
                double colRatio = Double.parseDouble(args[4]);

                GeneratedDataset dataset = generateAndSaveDataset(
                        csvPath, initialRatio, deleteRatio, insertRatio, colRatio);

                GeneratedDataset resultDataset = runAlgorithm(dataset.initialData, dataset.deleteIndices, dataset.insertData);

                saveFinalResult(resultDataset.finalData, csvPath, initialRatio, deleteRatio, insertRatio, colRatio);
            }

            else if (args.length == 4) {
                double colRatio = Double.parseDouble(args[3]);
                DataFrame initialData = DataFrame.fromCsv(args[0], 2000000000, 1.0, colRatio);
                Set<Integer> deleteIndices = loadDeleteIndexFile(args[1]);
                DataFrame insertData = DataFrame.fromCsv(args[2], 2000000000, 1.0, colRatio);
                GeneratedDataset resultDataset = runAlgorithm(initialData, deleteIndices, insertData);
                saveFinalResult(resultDataset.finalData, args[0]);
                //Data/int/50-10-10-100/Adult-32K-15-init.csv Data/int/50-10-10-100/Adult-32K-15-delete.csv Data/int/50-10-10-100/Adult-32K-15-insert.csv 1
            }

            else {
                System.err.println("use：data.csv initialRatio deleteRatio insertRatio colRatio");
                System.err.println("i.e：Data/int/Adult-32K-15.csv 0.8 0.2 0.1 0.5");
                System.err.println("i.e：Data/int/50-10-10-100/Adult-32K-15-init.csv Data/int/50-10-10-100/Adult-32K-15-delete.csv Data/int/50-10-10-100/Adult-32K-15-insert.csv 1");
                System.exit(1);
            }

        } finally {
            monitor.stopMonitoring();
            try {
                monitorThread.join();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
            System.out.println("MemoryCost: " + monitor.getPeakMemory() / 1024 / 1024 + "MB");
        }
        System.exit(0);
    }

    private static GeneratedDataset runAlgorithm(DataFrame originData, Set<Integer> deleteIndex, DataFrame insertRows) {
        int tuplenum = 1;
        int wrongnum = 1;

        System.out.println("---Init---");
        DynSODD f = new DynSODD(30000000);
        f.initialSODDConduct(originData, tuplenum, wrongnum);

        System.out.println("---DELETE---");
        f.deleteSODDConduct(f.data, deleteIndex, tuplenum, wrongnum);

        System.out.println("---Insert---");
        f.insertSODDConduct(f.data, insertRows, tuplenum, wrongnum);

//        System.out.println("---noIncrementalInsert---");
//        f.insertSODDNoIncrementalConduct(f.data, insertRows, tuplenum, wrongnum);

        f.computeResults(f.initresult, f.result);

        GeneratedDataset res = new GeneratedDataset(originData, deleteIndex, insertRows);
        res.finalData = f.data;
        return res;
    }

    private static String extractDatasetName(String filePath) {
        File file = new File(filePath);
        String fileName = file.getName();
        int dotIndex = fileName.lastIndexOf(".");
        return dotIndex == -1 ? fileName : fileName.substring(0, dotIndex);
    }

    private static GeneratedDataset generateAndSaveDataset(
            String csvFilePath, double initialRatio, double deleteRatio, double insertRatio, double colRatio) throws Exception {

        File originalFile = new File(csvFilePath);
        String parentDir = originalFile.getParent() == null ? "." : originalFile.getParent();
        String datasetName = extractDatasetName(csvFilePath);

        String folderName = String.format("%d-%d-%d-%d",
                (int) (initialRatio * 100),
                (int) (deleteRatio * 100),
                (int) (insertRatio * 100),
                (int) (colRatio * 100));
        File outDir = new File(parentDir, folderName);
        outDir.mkdirs();
        System.out.println("📂 output directory：" + outDir.getAbsolutePath());

        List<String> allLines = Files.readAllLines(Paths.get(csvFilePath));
        String header = allLines.get(0);
        List<String> dataLines = allLines.subList(1, allLines.size());
        int totalSize = dataLines.size();

        List<Integer> allIndices = new ArrayList<>();
        for (int i = 0; i < totalSize; i++) allIndices.add(i);
        Collections.shuffle(allIndices);

        int initialSize = Math.max(1, (int) (totalSize * initialRatio));
        Set<Integer> initialIdxSet = new HashSet<>(allIndices.subList(0, initialSize));
        List<String> initialLines = initialIdxSet.stream().sorted().map(dataLines::get).collect(Collectors.toList());
        String initFile = new File(outDir, datasetName + "-init.csv").getPath();
        writeCsv(initFile, header, initialLines);

        int deleteCount = Math.min(initialSize, (int) (initialSize * deleteRatio));
        Set<Integer> deleteIndices = new HashSet<>();
        Random rand = new Random();
        while (deleteIndices.size() < deleteCount) deleteIndices.add(rand.nextInt(initialSize));
        String deleteFile = new File(outDir, datasetName + "-delete.csv").getPath();
        writeSingleColumnCsv(deleteFile, "deleteIndex", new ArrayList<>(deleteIndices));

        Set<Integer> nonInitial = new HashSet<>(allIndices);
        nonInitial.removeAll(initialIdxSet);
        int insertSize = Math.min(nonInitial.size(), (int) (initialSize * insertRatio));
        List<Integer> insertIdxList = new ArrayList<>(nonInitial);
        Collections.shuffle(insertIdxList);
        List<String> insertLines = insertIdxList.subList(0, insertSize).stream().sorted().map(dataLines::get).collect(Collectors.toList());
        String insertFile = new File(outDir, datasetName + "-insert.csv").getPath();
        writeCsv(insertFile, header, insertLines);

        DataFrame initialData = loadFromLines(header, initialLines, colRatio);
        DataFrame insertData = loadFromLines(header, insertLines, colRatio);

        System.out.println("✅ file complete：" + datasetName + "-init / -delete / -insert");
        return new GeneratedDataset(initialData, deleteIndices, insertData);
    }

    private static void saveFinalResult(DataFrame finalData, String csvFilePath,
                                        double initialRatio, double deleteRatio, double insertRatio, double colRatio) throws IOException {
        String parentDir = new File(csvFilePath).getParent();
        String datasetName = extractDatasetName(csvFilePath);

        String ratioFolder = String.format("%d-%d-%d-%d",
                (int) (initialRatio * 100),
                (int) (deleteRatio * 100),
                (int) (insertRatio * 100),
                (int) (colRatio * 100));

        File finalDir = new File(new File(parentDir, ratioFolder), "final");
        finalDir.mkdirs();

        String finalFileName = datasetName + "-init-final.csv";
        String finalFilePath = new File(finalDir, finalFileName).getPath();

        saveDataFrameToPath(finalData, finalFilePath);
        System.out.println("✅ final csv：" + finalFilePath);
    }
    private static void saveFinalResult(DataFrame finalData, String csvFilePath) throws IOException {
        String parentDir = new File(csvFilePath).getParent();
        String datasetName = extractDatasetName(csvFilePath);

        File finalDir = new File(new File(parentDir), "final");
        finalDir.mkdirs();

        String finalFileName = datasetName + "-final.csv";
        String finalFilePath = new File(finalDir, finalFileName).getPath();

        saveDataFrameToPath(finalData, finalFilePath);
        System.out.println("✅ final csv：" + finalFilePath);
    }

    private static void writeCsv(String file, String header, List<String> lines) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(Paths.get(file))) {
            w.write(header); w.newLine();
            for (String l : lines) { w.write(l); w.newLine(); }
        }
    }

    private static void writeSingleColumnCsv(String file, String header, List<Integer> list) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(Paths.get(file))) {
            w.write(header); w.newLine();
            for (int v : list) { w.write(String.valueOf(v)); w.newLine(); }
        }
    }

    private static DataFrame loadFromLines(String header, List<String> lines, double colRatio) throws IOException {
        File temp = File.createTempFile("tmp", ".csv");
        try (BufferedWriter w = Files.newBufferedWriter(temp.toPath())) {
            w.write(header); w.newLine();
            for (String l : lines) { w.write(l); w.newLine(); }
        }
        DataFrame df = DataFrame.fromCsv(temp.getAbsolutePath(), 2000000000, 1.0, colRatio);
        temp.deleteOnExit();
        return df;
    }

    private static Set<Integer> loadDeleteIndexFile(String path) throws IOException {
        Set<Integer> set = new HashSet<>();
        for (String line : Files.readAllLines(Paths.get(path))) {
            try { set.add(Integer.parseInt(line.trim())); } catch (Exception ignored) {}
        }
        return set;
    }

    // ==============================
    private static void saveDataFrameToPath(DataFrame data, String filePath) {

        data.toCsv(filePath);
    }

    private static class GeneratedDataset {
        DataFrame initialData;
        Set<Integer> deleteIndices;
        DataFrame insertData;
        DataFrame finalData;

        GeneratedDataset(DataFrame initialData, Set<Integer> deleteIndices, DataFrame insertData) {
            this.initialData = initialData;
            this.deleteIndices = deleteIndices;
            this.insertData = insertData;
        }
    }

}
