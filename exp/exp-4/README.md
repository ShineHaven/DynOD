# Exp-4 Runtime Breakdown

This directory contains scripts to test `DynOD+` algorithm's runtime breakdown (80% initial data, 20% insert ratio).

## Scripts Overview

|  File  |  Description  |
|  ----  | ----  |
| `dynsod-gen.sh` | Generates initial datasets with parameter (0.8, 0, 0.2, 1) and runs `DynSODD.jar` on datasets with 80-0-20-100 configuration. |
| `dynsod-run-break.sh` | Runs `DynSODD.jar` on datasets with 80-0-20-100 configuration. |
