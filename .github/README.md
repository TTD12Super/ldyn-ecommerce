# GitHub setup

Official repository: <https://github.com/TTD12Super/ldyn-ecommerce>.

Task 000 provides the [PR template](pull_request_template.md) and a placeholder
`workflows/` directory. No application build or CI workflow exists at this stage.
Run `bash scripts/verify-repository.sh` locally and attach its result to the PR.
Do not describe absent CI or application tests as passing.

## Protect main

A repository administrator should configure `main` in **Settings → Branches →
Add classic branch protection rule**:

1. Require a pull request before merging and resolve review conversations.
2. Require passing status checks as applicable workflows are introduced. Select
   their actual check names after they have run; never invent a passing check.
3. Apply the rules to administrators by disallowing bypasses.
4. Leave force pushes and branch deletions disabled.
5. Optionally require an approving reviewer and branches to be up to date.

Check that the rule is active and covers `main`. Protection availability depends
on repository visibility and the account plan. If GitHub cannot enforce the
required policy, report the limitation; do not change repository visibility or
weaken existing protection to make a merge pass. See
[GitHub's branch protection instructions](https://docs.github.com/en/repositories/configuring-branches-and-merges-in-your-repository/managing-protected-branches/managing-a-branch-protection-rule).

This document is an administrator checklist, not evidence that remote protection
has been enabled. The merge gate must inspect the actual remote requirements.

## Empty-repository initialization

The supplied specification folder and official remote initially had no Git
history. An empty baseline commit establishes the first `main` history; the
`chore/repository-bootstrap` branch contains every project file. Create the remote
`main` reference at that empty baseline so the first PR has a common ancestor.
No feature files belong in this baseline. If a remote `main` already exists, use
its history instead and never replace it.

The ordinary `checkout main` / `pull --ff-only origin main` preflight becomes
available after this one-time initialization. All subsequent tasks follow
[the normal Git policy](../docs/25_GIT_BRANCH_PR_POLICY.md), with one branch and
one reviewed PR per task. Preserve branch protection and stop if checks, review
or permissions block a merge.

## Required quality-gate checks

After the first workflow run, configure `main` protection to require these exact
job checks on pull requests:

- `backend-clean-verify`
- `frontend-quality`
- `e2e-system`
- `dependency-and-secret-scan`
- `ai-boundary`

The workflow runs on pull requests and pushes to `main`. It creates no release or
deployment and never receives production credentials. Artifacts and test output
are therefore tied to the checked commit SHA by GitHub Actions.
