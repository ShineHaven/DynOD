# Exp-3 Validation experiment

This directory contains scripts to compare `DynOD+` against a variant with incremental validation disabled.

## Scripts Overview

|  File  |  Description  |
|  ----  | ----  |
| `dynsod-gen.sh` | Generates initial datasets with parameter (0.8, 0, 0.2, 1) and runs `DynSODD.jar` for validation. |
| `dynsod-run.sh` | Runs `DynSODD-noinsertvalid.jar` for validation. |
| `exp-valid.sh` | Executes the full validation pipeline. |
