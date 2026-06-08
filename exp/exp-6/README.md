# Exp-6 Scalability with DELETE operations

This directory contains scripts to evaluate the scalability of `DynOD-`.

## Subdirectories

### exp-delete-varing-r
Varies the initial data ratio r (60%-100%) with fixed delete ratio r=20%.

|  File  |  Description  |
|  ----  | ----  |
| `dynsod-gen-del-r.sh` | Generates initial datasets with varying r (60%-100%). |
| `dynsod-run-del-r.sh` | Runs `DynSODD.jar` on datasets with varying r. |
| `exp-scalability-del-r.sh` | Executes the full pipeline for scalability testing. |

### exp-delete-varing-RR
Varies the col ratio R with fixed update ratio delta r=20% and initial data ratio r (100%).

|  File  |  Description  |
|  ----  | ----  |
| `dynsod-run-del-RR.sh` | Runs `DynSODD.jar`, `HyODmem.jar`, and `fastODmem.jar` for comparison with varying R. |
| `exp-scalability-RR.sh` | Executes the full pipeline for scalability testing. |

