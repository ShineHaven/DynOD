package util;
import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

public class CsvLongToIntConverter {

    /**
     * 将CSV文件中的long类型数值列转换为int类型，同时保持相对顺序。
     *
     * @param inputCsvPath  输入的CSV文件路径。
     * @param outputCsvPath 输出的CSV文件路径。
     * @throws IOException 如果发生I/O错误。
     */
    public void convert(String inputCsvPath, String outputCsvPath) throws IOException {
        // 1. 第一次读取：扫描文件，为每一列建立 Long -> Integer 的映射关系
        System.out.println("开始第一次扫描，建立映射关系...");
        Map<Integer, Map<Long, Integer>> columnMappings = buildColumnMappings(inputCsvPath);
        System.out.println("映射关系建立完成。");

        // 2. 第二次读取：转换数据并写入新文件
        System.out.println("开始第二次扫描，转换并写入数据...");
        try (BufferedReader reader = new BufferedReader(new FileReader(inputCsvPath));
             BufferedWriter writer = new BufferedWriter(new FileWriter(outputCsvPath))) {

            // 写入表头
            String headerLine = reader.readLine();
            if (headerLine != null) {
                writer.write(headerLine);
                writer.newLine();
            }

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue; // 跳过空行
                }
                String[] parts = line.split(",");
                StringBuilder newLine = new StringBuilder();

                for (int i = 0; i < parts.length; i++) {
                    if (i > 0) {
                        newLine.append(",");
                    }
                    try {
                        long originalValue = Long.parseLong(parts[i].trim());
                        // 从映射中获取对应的int排名
                        int mappedIntValue = columnMappings.get(i).get(originalValue);
                        newLine.append(mappedIntValue);
                    } catch (NumberFormatException e) {
                        // 如果某个值不是数字，直接保留原值（适用于混合类型的列）
                        newLine.append(parts[i]);
                    }
                }
                writer.write(newLine.toString());
                writer.newLine();
            }
        }
        System.out.println("转换完成！新文件已保存至: " + outputCsvPath);
    }

    /**
     * 扫描CSV文件，为每一列构建一个从Long值到其排名(Int)的映射。
     *
     * @param csvPath CSV文件路径。
     * @return 一个Map，key是列索引，value是该列的Long到Int的映射。
     * @throws IOException 如果发生I/O错误。
     */
    private Map<Integer, Map<Long, Integer>> buildColumnMappings(String csvPath) throws IOException {
        Map<Integer, Set<Long>> columnValues = new HashMap<>();

        try (BufferedReader reader = new BufferedReader(new FileReader(csvPath))) {
            // 跳过表头
            reader.readLine();

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",");
                for (int i = 0; i < parts.length; i++) {
                    // 确保每个列索引都有一个对应的Set
                    columnValues.putIfAbsent(i, new HashSet<>());
                    try {
                        long value = Long.parseLong(parts[i].trim());
                        columnValues.get(i).add(value);
                    } catch (NumberFormatException e) {
                        // 如果某个值不是数字，则忽略它，因为我们无法为其创建排名
                        // 在转换时，这个值会被原样保留
                    }
                }
            }
        }

        // 为每一列的唯一值进行排序，并创建 Long -> Int 排名的映射
        Map<Integer, Map<Long, Integer>> columnMappings = new HashMap<>();
        for (Map.Entry<Integer, Set<Long>> entry : columnValues.entrySet()) {
            int columnIndex = entry.getKey();
            Set<Long> values = entry.getValue();

            // 1. 将Set转换为List并排序
            List<Long> sortedValues = new ArrayList<>(values);
            Collections.sort(sortedValues);

            // 2. 创建映射。排名从0开始（或1，取决于你的需求）
            Map<Long, Integer> valueToRankMap = new HashMap<>();
            for (int rank = 0; rank < sortedValues.size(); rank++) {
                valueToRankMap.put(sortedValues.get(rank), rank);
            }

            columnMappings.put(columnIndex, valueToRankMap);
        }

        return columnMappings;
    }

    public static void main(String[] args) {
        // 检查命令行参数
        if (args.length != 2) {
            System.err.println("用法: java CsvLongToIntConverter <输入CSV文件路径> <输出CSV文件路径>");
            System.err.println("示例: java CsvLongToIntConverter data/long_data.csv data/int_data.csv");
            System.exit(1);
        }

        String inputFile = args[0];
        String outputFile = args[1];

        CsvLongToIntConverter converter = new CsvLongToIntConverter();
        try {
            converter.convert(inputFile, outputFile);
        } catch (IOException e) {
            System.err.println("处理文件时发生错误: " + e.getMessage());
            e.printStackTrace();
        }
    }
}