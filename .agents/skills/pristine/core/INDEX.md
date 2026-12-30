# PRISTINE Core Engine — Orchestration, Decisions, Workflows & Quality Control

**Purpose:** Central nervous system for AI Agents using PRISTINE—governing how tasks are sized, which methods are chosen, how work executes end-to-end, how outputs are self-evaluated, and how validated lessons are learned safely.

---

## Module Router

| Module | Difficulty | Modality | Load When... |
|---|---|---|---|
| [orchestration.md](orchestration.md) | Fundamental | `[MUST]` | Classifying Operating Mode (`Bootstrap`/`Extend`/`Refine`/`Redesign`/`Audit`) & Surface Mode (`Persuade`/`Operate`/`Read`/`Experience`). |
| [decision-framework.md](decision-framework.md) | Fundamental -> Advanced | `[MUST]` | Choosing Complexity Tier (`S/M/L/XL`), styling strategy, state architecture, table/chart pattern, or motion level. |
| [end-to-end-workflows.md](end-to-end-workflows.md) | Fundamental -> Expert | `[MUST]` (`Tier M/L/XL`) | Executing the 8-stage practical workflow from user prompt to verified delivery, with worked scenarios. |
| [product-to-interface-synthesis.md](product-to-interface-synthesis.md) | Intermediate -> Expert | `[MUST]` (ambiguous/product-facing work) | Turning requirements into evidence-bounded task flows, state spaces, decisions, and acceptance checks. |
| [reasoning-workflow.md](reasoning-workflow.md) | Intermediate -> Expert | `[SHOULD]` (`Tier L/XL`) | Running the 10-phase UI/UX studio gate sequence on substantial greenfield or redesign builds. |
| [quality-control-and-evaluation.md](quality-control-and-evaluation.md) | Intermediate -> Expert | `[MUST]` | Evaluating output across all 8 Quality Control dimensions before finishing a turn. |
| [continuous-learning-protocol.md](continuous-learning-protocol.md) | Advanced | `[OPTIONAL]` | Recording validated lessons from user corrections or empirical QA into `knowledge-base/learned-patterns/`. |
| [self-optimization.md](self-optimization.md) | Advanced -> Expert | `[OPTIONAL]` | Running versioned benchmark cycles (`snapshot -> benchmark -> compare -> accept/rollback`). |

## Executable Companions
- Context Router: [../scripts/skill_router.py](../scripts/skill_router.py)
- 8-Dimension Quality Gate: [../scripts/quality_gate.py](../scripts/quality_gate.py)
- Safe Learning CLI: [../scripts/knowledge_learner.py](../scripts/knowledge_learner.py)
