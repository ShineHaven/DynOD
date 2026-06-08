# Exp-5 Scalability with large tables

This directory contains scripts to evaluate `DynOD-` on all datasets with delete operations.

## Scripts Overview

|  File  |  Description  |
|  ----  | ----  |
| `dynsod-gen-del-table.sh` | Generates datasets with delete ratios (40%). |
| `gencsv-del-table.sh` | Generates datasets with delete ratios (10%, 20%, 30%). |
| `dynsod-run-del-table.sh` | Runs `DynSODD.jar` on datasets with 100% initial data and varying delete ratios (10%, 20%, 30%, 40%). |
| `exp-bigtable.sh` | Executes the full pipeline for big table testing. |
