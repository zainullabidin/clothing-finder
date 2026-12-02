# Shared-PC Development Workflow

Status: Phase 01 operating procedure
Date: 26 November 2026

## 1. Environment

The four team contributors use one physical development PC, one IDE, one repository, one shared development environment and one PostgreSQL development database. This is a shared sequential environment, not four independent workstations.

## 2. Single-operator rule

- Only one member is the active implementation operator at a time.
- Only one Codex implementation task may modify the repository at a time.
- Contributors must not edit shared files concurrently.
- A second task may not start until the current operator records a handover.

Read-only review may occur only when it cannot race with or obscure the active operator's file state. The active operator remains responsible for recording the authoritative evidence.

## 3. Pre-task checkpoint

Before any slice or documentation task, record:

1. Active member and slice/task ID.
2. Date and intended scope.
3. Branch and current revision.
4. Complete `git status --short --branch` output.
5. Relevant pre-existing diffs and untracked files.
6. Shared PostgreSQL state expected by the task, without exposing credentials.
7. Approval/HITL gates already satisfied and gates still open.

Do not reset, clean, discard or overwrite pre-existing work.

## 4. Execution

- Follow the nine-step slice workflow in `plan.md`.
- Use test-driven development where practical.
- Keep changes within the selected slice and approved dependencies.
- Attribute created/modified files and executed commands to the active member.
- Do not run migrations, change shared database state or alter dependencies without the task's explicit approval.
- Stop at any unresolved HITL gate.

## 5. Post-task checkpoint

Before handover or review, record:

1. Complete changed-file list.
2. Complete diff review and `git diff --check` result.
3. Commands actually executed and actual results.
4. Tests not run and the reason.
5. Remaining uncommitted files and their owner/task.
6. Slice status and required human decision.
7. Recommended checkpoint/commit scope, without committing automatically.

## 6. Controlled handover

The outgoing operator records the next intended operator, unresolved issues, database assumptions, uncommitted state and exact stopping point. The incoming operator independently rechecks branch, revision, status and diff before continuing.

A handover is incomplete if change ownership is unclear, evidence is missing, a shared file is being edited concurrently, or the next task would overwrite existing work.

## 7. Git checkpoint convention

- Before work: capture branch, revision, status and relevant diff.
- After focused work: review the complete diff and run relevant checks.
- Human reviews the change before acceptance.
- If approved, create a focused commit naming the slice/task and affected requirement IDs.
- Record the commit in the evidence log and plan history.
- Never combine unrelated members' work merely because it exists on the same PC.

Git checkpoints provide traceability; they do not replace human Accept/Revise/Reject decisions.
