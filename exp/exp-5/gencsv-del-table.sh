#!/bin/bash

datasets=(
    "Adult-32K-15"
    "ALP-20K-17"
    "ATH-280K-11"
    "DB-250K-30"
    "EQ-500K-12"
    "FDR-250K-15"
    "FEB-500K-15"
    "FLI-500K-17"
    "Fuel-22K-6"
    "WP-21K-7"
    "Letter-20K-17"
    "NCV-500K-9"
    "NUT-80K-15"
    "SAL-150K-9"
    "VEH-300K-16"
    "CLAIM-150K-11"
)

jar1="GenCsv.jar"
output_file_DySOD_10="results_gencsv.txt"
# > $output_file_DySOD_10

for dataset in "${datasets[@]}"; do
    csv_file="Data/int/100-40-0-100/${dataset}.csv"
    echo "Processing $csv_file with $jar1..."
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file 0.1 0)
    echo "Jar: $jar1, Dataset: $csv_file, Result: $result1" >> $output_file_DySOD_10
done
echo "Datasets processing completed. Results saved in $output_file_DySOD_10."

for dataset in "${datasets[@]}"; do
    csv_file="Data/int/100-40-0-100/${dataset}.csv"
    echo "Processing $csv_file with $jar1..."
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file 0.2 0)
    echo "Jar: $jar1, Dataset: $csv_file, Result: $result1" >> $output_file_DySOD_10
done
echo "Datasets processing completed. Results saved in $output_file_DySOD_10."

for dataset in "${datasets[@]}"; do
    csv_file="Data/int/100-40-0-100/${dataset}.csv"
    echo "Processing $csv_file with $jar1..."
    result1=$(java -Xms2g -Xmx80g -jar $jar1 $csv_file 0.3 0)
    echo "Jar: $jar1, Dataset: $csv_file, Result: $result1" >> $output_file_DySOD_10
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

