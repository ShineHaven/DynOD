# Exp-1 Algorithm comparison

This directory contains scripts to run `DynOD+` algorithm for set-based order dependency discovery on datasets with varying data generation.

## Scripts Overview

|  File  |  Description  |
|  ----  | ----  |
| `dynsod-gen.sh` | Runs `DynSODD.jar` on all integer datasets with parameters (0.7, 0, 0.4, 1) for initial data generation. |
| `gencsv.sh` | Runs `GenCsv.jar` to generate update datasets with varying insert ratios (0.1, 0.2, 0.3). |
| `dynsod-run.sh` | Runs `DynSODD.jar` on generated datasets with dynamic updates to discover SODs incrementally. |
| `exp-bigtable.sh` | Sequentially executes `dynsod-gen.sh`, `gencsv.sh`, and `dynsod-run.sh`. |
