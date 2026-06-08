#!/bin/bash

datasets=(
    # "Adult-32K-15"
    # "ALP-20K-17"
    # "ATH-280K-11"
    # "DB-250K-30"
    "EQ-500K-12"
    "FDR-250K-15"
    # "FEB-500K-15"
    # "FLI-500K-17"
    # "Fuel-22K-6"
    # "WP-21K-7"
    # "Letter-20K-17"
    # "NCV-500K-9"
    # "NUT-80K-15"
    # "SAL-150K-9"
    # "VEH-300K-16"
    # "CLAIM-150K-11"
)

jar1="DynSODD.jar"
jar2="HyODmem.jar"
jar3="fastODmem.jar"
output_file_DySOD_10="results-DynSOD-scalability-del-RR.txt"
output_file_HyOD_10="results-HyOD-scalability-del-RR.txt"
output_file_FastOD_10="results-FastOD-scalability-del-RR.txt"
DATA_DIR="Data/int/100-20-0-100"
# > $output_file_DySOD_10

for dataset in "${datasets[@]}"; do
    csv_file1="${DATA_DIR}/${dataset}-init.csv"
    csv_file2="${DATA_DIR}/${dataset}-delete.csv"
    csv_file3="${DATA_DIR}/${dataset}-insert.csv"
    csv_file4="${DATA_DIR}/final/${dataset}-init-final.csv"
    echo "Processing $csv_file1 with $jar1...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file1 $csv_file2 $csv_file3 0.2)
    echo "Jar: $jar1, Dataset: $csv_file1, Result: $result1" >> $output_file_DySOD_10

    echo "Processing $csv_file4 with $jar2...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar2 $csv_file4 100 10)
    echo "Jar: $jar2, Dataset: $csv_file4, Result: $result1" >> $output_file_HyOD_10

    echo "Processing $csv_file4 with $jar3...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar3 $csv_file4 , true)
    echo "Jar: $jar3, Dataset: $csv_file4, Result: $result1" >> $output_file_FastOD_10

    echo "Processing $csv_file1 with $jar1...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file1 $csv_file2 $csv_file3 0.3)
    echo "Jar: $jar1, Dataset: $csv_file1, Result: $result1" >> $output_file_DySOD_10

    echo "Processing $csv_file4 with $jar2...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar2 $csv_file4 100 10)
    echo "Jar: $jar2, Dataset: $csv_file4, Result: $result1" >> $output_file_HyOD_10

    echo "Processing $csv_file4 with $jar3...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar3 $csv_file4 , true)
    echo "Jar: $jar3, Dataset: $csv_file4, Result: $result1" >> $output_file_FastOD_10

    echo "Processing $csv_file1 with $jar1...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file1 $csv_file2 $csv_file3 0.4)
    echo "Jar: $jar1, Dataset: $csv_file1, Result: $result1" >> $output_file_DySOD_10

    echo "Processing $csv_file4 with $jar2...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar2 $csv_file4 100 10)
    echo "Jar: $jar2, Dataset: $csv_file4, Result: $result1" >> $output_file_HyOD_10

    echo "Processing $csv_file4 with $jar3...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar3 $csv_file4 , true)
    echo "Jar: $jar3, Dataset: $csv_file4, Result: $result1" >> $output_file_FastOD_10

    echo "Processing $csv_file1 with $jar1...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file1 $csv_file2 $csv_file3 0.5)
    echo "Jar: $jar1, Dataset: $csv_file1, Result: $result1" >> $output_file_DySOD_10

    echo "Processing $csv_file4 with $jar2...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar2 $csv_file4 100 10)
    echo "Jar: $jar2, Dataset: $csv_file4, Result: $result1" >> $output_file_HyOD_10

    echo "Processing $csv_file4 with $jar3...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar3 $csv_file4 , true)
    echo "Jar: $jar3, Dataset: $csv_file4, Result: $result1" >> $output_file_FastOD_10

    echo "Processing $csv_file1 with $jar1...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file1 $csv_file2 $csv_file3 0.6)
    echo "Jar: $jar1, Dataset: $csv_file1, Result: $result1" >> $output_file_DySOD_10

    echo "Processing $csv_file4 with $jar2...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar2 $csv_file4 100 10)
    echo "Jar: $jar2, Dataset: $csv_file4, Result: $result1" >> $output_file_HyOD_10

    echo "Processing $csv_file4 with $jar3...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar3 $csv_file4 , true)
    echo "Jar: $jar3, Dataset: $csv_file4, Result: $result1" >> $output_file_FastOD_10

    echo "Processing $csv_file1 with $jar1...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file1 $csv_file2 $csv_file3 0.8)
    echo "Jar: $jar1, Dataset: $csv_file1, Result: $result1" >> $output_file_DySOD_10

    echo "Processing $csv_file4 with $jar2...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar2 $csv_file4 100 10)
    echo "Jar: $jar2, Dataset: $csv_file4, Result: $result1" >> $output_file_HyOD_10

    echo "Processing $csv_file4 with $jar3...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar3 $csv_file4 , true)
    echo "Jar: $jar3, Dataset: $csv_file4, Result: $result1" >> $output_file_FastOD_10

    echo "Processing $csv_file1 with $jar1...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file1 $csv_file2 $csv_file3 1)
    echo "Jar: $jar1, Dataset: $csv_file1, Result: $result1" >> $output_file_DySOD_10

    echo "Processing $csv_file4 with $jar2...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar2 $csv_file4 100 10)
    echo "Jar: $jar2, Dataset: $csv_file4, Result: $result1" >> $output_file_HyOD_10

    echo "Processing $csv_file4 with $jar3...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar3 $csv_file4 , true)
    echo "Jar: $jar3, Dataset: $csv_file4, Result: $result1" >> $output_file_FastOD_10
done
echo "Datasets processing completed. Results saved in $output_file_DySOD_10."
