package util;
import java.io.*;
import java.util.*;

public class CsvToIntMapper {

    public static void main(String[] args) {
        String inputPath = "Data/CLAIM-150K-11.csv";
        String outputPath = "Data/int/CLAIM-150K-11.csv";

        // 用于存储字符串到整数的映射，保持插入顺序
        Map<String, Integer> stringToIntMap = new LinkedHashMap<>();
        int nextId = 0;

        List<String[]> rows = new ArrayList<>();

        // 读取 CSV 文件
        try (BufferedReader reader = new BufferedReader(new FileReader(inputPath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // 简单按逗号分割（不处理带引号的复杂 CSV）
                String[] fields = line.split(",", -1); // -1 保留尾部空字段
                rows.add(fields);

                // 收集所有唯一字符串并建立映射
                for (String field : fields) {
                    String trimmed = field.trim();
                    if (!stringToIntMap.containsKey(trimmed)) {
                        stringToIntMap.put(trimmed, nextId++);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("读取文件时出错: " + e.getMessage());
            return;
        }

        // 将原始数据转换为整数
        List<int[]> intRows = new ArrayList<>();
        for (String[] row : rows) {
            int[] intRow = new int[row.length];
            for (int i = 0; i < row.length; i++) {
                String key = row[i].trim();
                intRow[i] = stringToIntMap.get(key);
            }
            intRows.add(intRow);
        }

        // 写入输出文件
        try (PrintWriter writer = new PrintWriter(new FileWriter(outputPath))) {
            for (int[] intRow : intRows) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < intRow.length; i++) {
                    if (i > 0) sb.append(",");
                    sb.append(intRow[i]);
                }
                writer.println(sb.toString());
            }
        } catch (IOException e) {
            System.err.println("写入文件时出错: " + e.getMessage());
            return;
        }

        System.out.println("映射完成！输出文件: " + outputPath);
        System.out.println("映射关系:");
        for (Map.Entry<String, Integer> entry : stringToIntMap.entrySet()) {
            System.out.println(entry.getKey() + " -> " + entry.getValue());
        }
    }
}