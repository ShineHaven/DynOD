# DynOD: Dynamic Set-based Order Dependency Discovery

## Introduction

DynOD implements dynamic discovery for set-based order dependencies (SODs) on relational data, efficiently maintaining minimal valid SODs under tuple insertions and deletions.

## Requirements

* Java 8 or later
* Maven 3.1.0 or later

## Build

Compile and package the project using Maven:
```shell
mvn clean package
```
After compilation, `DynOD.jar` will be generated in the target directory.

## Usage

This project provides two running modes for different usage scenarios.

### Mode 1: Single dataset with ratio parameters
Automatically split original data to generate insert and delete subsets.
```shell
java -jar DynOD.jar <original_file> <row_ratio> <delete_ratio> <insert_ratio> <col_ratio>
```
- `original_file`: Path of the original dataset file
- `row_ratio`: Proportion of rows used as base dataset
- `delete_ratio`: Proportion of rows to be deleted
- `insert_ratio`: Proportion of rows to be inserted
- `col_ratio`: Proportion of columns to be used

#### Example
```shell
java -jar DynOD.jar Data/int/Adult-32K-15.csv 0.8 0.2 0.1 0.5
```
### Mode 2: Separate initial, delete and insert files
Specify independent files for initial data, deleted tuples and inserted tuples.
```shell
java -jar DynOD.jar <init_file> <delete_file> <insert_file> <col_ratio>
```
- `init_file`: Path of the initial dataset file
- `delete_file`: Path of the dataset containing tuples to delete
- `insert_file`: Path of the dataset containing tuples to insert
- `col_ratio`: Proportion of columns to be used
#### Example
```shell
java -jar DynOD.jar Data/int/50-10-10-100/Adult-32K-15-init.csv Data/int/50-10-10-100/Adult-32K-15-delete.csv Data/int/50-10-10-100/Adult-32K-15-insert.csv 1
```

## Comparative Experiments

DynOD is compared with other SOD discovery methods, including [FastOD](https://git.io/fastodbid) and [HyOD](https://github.com/jgszxlyh/HyOD/).

We also conduct comparisons with dynamic FD discovery algorithms [DHSFD](https://github.com/RangerShaw/DHSFD) and FD discovery algorithm [HyFD](https://github.com/HPI-Information-Systems/metanome-algorithms/tree/master/HyFD).

