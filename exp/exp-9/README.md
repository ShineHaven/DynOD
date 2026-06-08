# Exp-8 FD discovery experiment

This directory contains scripts to compare with FD methods on datasets with 80% initial data, 10%(20%) deletes, and 10%(20%) inserts.

## Scripts Overview

|  File  |  Description  |
|  ----  | ----  |
| `dynsod-gen.sh` | Generates initial datasets. |
| `gencsv.sh` | Generates datasets with 10% delete and 10% insert ratios. |
| `dynsod-run.sh` | Runs `DynSODD.jar`. |
| `exp-fd.sh` | Executes the full pipeline. |
