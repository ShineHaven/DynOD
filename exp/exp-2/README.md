# Exp-2 Scalability with INSERT operations

This directory contains scripts to evaluate the scalability of `DynOD+`.

## Subdirectories

### exp-insert-varing-r
Varies the initial ratio r (40%-90%) with update ratio delta r=20%.

|  File  |  Description  |
|  ----  | ----  |
| `dynsod-gen.sh` | Generates initial datasets with r=70%. |
| `gencsv.sh` | Generates insert datasets with varying r values. |
| `dynsod-run.sh` | Runs `DynSODD.jar` on datasets with varying r. |
| `exp-scalability-r.sh` | Executes the full pipeline for scalability testing. |

### exp-insert-varing-RR
Varies the col ratio R with fixed update ratio delta r=20% and initial data ratio r (80%).

|  File  |  Description  |
|  ----  | ----  |
| `dynsod-run.sh` | Runs `DynSODD.jar`, `HyOD.jar`, and `fastOD.jar` for comparison. |
| `exp-scalability-RR.sh` | Executes the full pipeline for scalability testing. |


