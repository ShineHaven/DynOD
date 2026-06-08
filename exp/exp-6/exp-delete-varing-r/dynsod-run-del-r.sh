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
output_file_DySOD_10="results-DynSOD-scalability-del-r.txt"
DATA_DIR="Data/int/60-20-0-100/scale"
# > $output_file_DySOD_10

for dataset in "${datasets[@]}"; do
    csv_file1="${DATA_DIR}/${dataset}-init.csv"
    csv_file2="${DATA_DIR}/${dataset}-delete.csv"
    csv_file3="${DATA_DIR}/${dataset}-insert.csv"
    echo "Processing $csv_file1 with $jar1...60-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file1 $csv_file2 $csv_file3 1)
    echo "Jar: $jar1, Dataset: $csv_file1, Result: $result1" >> $output_file_DySOD_10
done
echo "Datasets processing completed. Results saved in $output_file_DySOD_10."


# output_file_DySOD_10="results_DynSOD_70-0-20-100.txt"
DATA_DIR="Data/int/70-20-0-100/scale"
for dataset in "${datasets[@]}"; do
    csv_file1="${DATA_DIR}/${dataset}-init.csv"
    csv_file2="${DATA_DIR}/${dataset}-delete.csv"
    csv_file3="${DATA_DIR}/${dataset}-insert.csv"
    echo "Processing $csv_file1 with $jar1...70-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file1 $csv_file2 $csv_file3 1)
    echo "Jar: $jar1, Dataset: $csv_file1, Result: $result1" >> $output_file_DySOD_10
done
echo "Datasets processing completed. Results saved in $output_file_DySOD_10."


# output_file_DySOD_10="results_DynSOD_70-0-30-100.txt"
DATA_DIR="Data/int/80-20-0-100/scale"
for dataset in "${datasets[@]}"; do
    csv_file1="${DATA_DIR}/${dataset}-init.csv"
    csv_file2="${DATA_DIR}/${dataset}-delete.csv"
    csv_file3="${DATA_DIR}/${dataset}-insert.csv"
    echo "Processing $csv_file1 with $jar1...80-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file1 $csv_file2 $csv_file3 1)
    echo "Jar: $jar1, Dataset: $csv_file1, Result: $result1" >> $output_file_DySOD_10
done
echo "Datasets processing completed. Results saved in $output_file_DySOD_10."


# output_file_DySOD_10="results_DynSOD_70-0-40-100.txt"
DATA_DIR="Data/int/90-20-0-100/scale"
for dataset in "${datasets[@]}"; do
    csv_file1="${DATA_DIR}/${dataset}-init.csv"
    csv_file2="${DATA_DIR}/${dataset}-delete.csv"
    csv_file3="${DATA_DIR}/${dataset}-insert.csv"
    echo "Processing $csv_file1 with $jar1...90-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file1 $csv_file2 $csv_file3 1)
    echo "Jar: $jar1, Dataset: $csv_file1, Result: $result1" >> $output_file_DySOD_10
done
echo "Datasets processing completed. Results saved in $output_file_DySOD_10."

# output_file_DySOD_10="results_DynSOD_90-0-40-100.txt"
DATA_DIR="Data/int/100-20-0-100/scale"
for dataset in "${datasets[@]}"; do
    csv_file1="${DATA_DIR}/${dataset}-init.csv"
    csv_file2="${DATA_DIR}/${dataset}-delete.csv"
    csv_file3="${DATA_DIR}/${dataset}-insert.csv"
    echo "Processing $csv_file1 with $jar1...100-20-0-100"
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file1 $csv_file2 $csv_file3 1)
    echo "Jar: $jar1, Dataset: $csv_file1, Result: $result1" >> $output_file_DySOD_10
done
echo "Datasets processing completed. Results saved in $output_file_DySOD_10."

# output_file_DySOD_20="results_DynSOD_10.txt"
# > $output_file_DySOD_20

# for dataset in "${datasets[@]}"; do
#     csv_file="Data/int/${dataset}.csv"
#     echo "Processing $csv_file with $jar1..."
#     result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file 0.1 0.1)
#     echo "Jar: $jar1, Dataset: $csv_file, Result: $result1" >> $output_file_DySOD_20
# done
# echo "Datasets processing completed. Results saved in $output_file_DySOD_20."

# output_file_DySOD_30="results_DynSOD_15.txt"
# # > $output_file_DySOD_30

# for dataset in "${datasets[@]}"; do
#     csv_file="Data/int/${dataset}.csv"
#     echo "Processing $csv_file with $jar1..."
#     result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file 0.15 0.15)
#     echo "Jar: $jar1, Dataset: $csv_file, Result: $result1" >> $output_file_DySOD_30
# done
# echo "Datasets processing completed. Results saved in $output_file_DySOD_30."

