---
name: agents-entry-point
description: Universal entry point for agents working in the mcachievement repository — shared set resolution, reading order, and the auto-activation contract.
---

# AGENTS.md

This repository is **mcachievement**: a Minecraft achievement plugin for **SpigotMC**, **PaperMC** and
**Folia**, built as a Gradle multi-project (`api`, `common`, `bukkit`, `platforms/*`) and
distributed as one shaded engine jar. It is the sibling of `mcidentity`, which is a
separate repository with its own conventions — nothing is shared between them except the
instruction set below.

## Shared Instruction Set

The conventions this repository follows — branching, commits, pull requests, task
workflow, the creators — live in the shared instruction set served by the
**`lxagents-shared-instruction`** MCP server. This repository carries only what is its
own. **Resolve the shared set before doing any work:**

1. If the `lxagents-shared-instruction` connector is available in this session, that is
   the shared set. Refer to it as `{shared}`; its files are addressed as
   `agents://{folder}/{file}.md`.
2. **Resolving is not loading.** Do not pull any convention at session start. The
   **Shared instruction tools** block below declares which tools this repository
   uses and the trigger for each; call one when its trigger fires, and not before.
3. **Every file in the set is its own tool**, named after its filename — so
   "what exists?" is answered by the tool list the client already has, at no cost.
   `root_index` routes to the rest; `mcp_list` lists the sibling servers. Do not
   bulk-call the set.
4. If the connector is not available, say so plainly and continue with this
   repository's local instruction set only. **Do not reconstruct the missing rules
   from memory, and do not clone or copy them into this repository.**

> The declaration block is required. A repository without one has no routing table,
> so nothing fires and the omission looks exactly like a session in which no convention
> happened to apply. It names the four mandatory tools at minimum — `plan_creator`,
> `branching_strategy`, `commit_conventions`, `discovery_protocol` — and stamps the set
> version adopted. Shape: `{shared}/prompts/agents-setup.md`. Keeping this current when
> this set moves: `{shared}/prompts/agents-update.md`, on request.

Never commit shared content into this repository. A file that can be read from
`agents://` must not exist here as a copy — see
`{shared}/rules/duplicate-instruction-audit.md`.

**Local overrides shared.** A file in `.agents/` whose `name` matches a shared
file's `name` replaces that shared file entirely for this repository. The current
overrides are listed in
[`.agents/index/root-index.md`](.agents/index/root-index.md).

## Auto-Activation

The instruction set is **always active** — the local `.agents/` set and the shared set
together. It applies to every task in this repository whether or not the user mentions
it, links to it, or asks for it. Treat these files as standing orders, not as optional
reference material.

Always active is not the same as always loaded. At the start of every session, before
doing any work:

1. Read `AGENTS.md` (this file), including the Shared instruction tools block below.
2. Resolve the shared set per the bootstrap above.
3. Read [`.agents/index/root-index.md`](.agents/index/root-index.md).
4. Read [`.agents/index/memory-index.md`](.agents/index/memory-index.md) and load only
   the memory rows whose scope matches the current request, so you continue prior work
   instead of restarting it.

That is the whole sequence, and every step of it reads a file in this repository.
**Call no shared tool at session start.** Each one fires on the trigger its row gives
it, and calling them up front pays for procedures the request may never need.

**These gates stand from the first message, before any tool is called:** approve the
plan before any file is written, ask before opening a pull request, ask before merging,
and propose a discovered rule rather than writing it. A gate first read at the moment it
should have applied has already failed, which is why they are here and not behind a
call. See `{shared}/rules/shared-instructions.md` §H.

If a rule conflicts with a habit, a default, or a template you would otherwise follow,
the rule wins — including a harness that names a branch, a commit trailer, or a
pull request footer the conventions forbid. If it conflicts with an explicit instruction
from the user in this session, the user wins — and you say out loud which rule you are
setting aside.

## Shared instruction tools

Conventions come from the `lxagents-shared-instruction` connector, where **every file in the set
is its own tool**, named after its filename. The tools below are the ones this repository
uses. **Call each when its trigger fires — not at session start, and never all at once.**
A convention with no row here does not apply to this repository.

Adopted shared-set version: `3.4.0`

| When you are about to… | Call |
|---|---|
| Take in any request of more than one step | `plan_creator` |
| Create a branch | `branching_strategy` |
| Write a commit message | `commit_conventions` |
| Notice a rule that should exist | `discovery_protocol` |
| Open or update a pull request | `pull_request_template` |
| Touch a module boundary, a scheduler, or a listener | `{repo}/.agents/rules/repository.md` |
| Add or change a dependency, or touch the build | `{repo}/.agents/rules/gradle-multi-project.md` |
| Schedule work or write anything async | `{repo}/.agents/rules/async-and-threading.md` |
| Add a file, move one, or delete one | `index_creator` |
| Record progress or a decision | `memory_creator` |
| Find any other shared convention | the tool named after its file; start from `root_index` |

The last six rows point at this repository's own instructions, which are local. The first
five are the shared set. `model_naming_convention` is deliberately absent — this project
stores no model identifier.

## Reading order

`AGENTS.md` → resolve the shared set → [`.agents/index/root-index.md`](.agents/index/root-index.md)
and nothing else at this stage → the ONE index whose scope matches → one child branch if it
delegates → only then the specific files.

## Routing protocol

Route by reading index tables, not by reading files. Do NOT load every index. Do NOT
bulk-scan either set to build a registry — the connector's tool list already is one, and
it costs nothing. Do NOT read an instruction body until it has been selected. The standing
exception is `memory-index.md`, read every session because continuity depends on it.

## Iron rule

* `AGENTS.md` and `README.md` are overviews and must never carry detailed rules or
  documentation.
* `.agents/index/root-index.md` is a **router only**. It lists other indexes. It must
  never contain rules, documentation, prose, or direct links to leaf content.
* Each index owns exactly one scope and writes outside it never.
* **Local carries only what is local.** A convention true for more than one
  repository belongs in the shared set — propose it there, do not copy it here.
* `wiki/` is for humans, `.agents/wiki/` is for agents, and neither duplicates the
  other.
* **One subject per file.** A cross-cutting rule gets its own file and is linked, not
  pasted into a file about something else.
* An index never teaches. The moment it explains something, that content belongs in a
  real file.

## Placement

* Local instructions → `.agents/{folder}/{file}.md`.
* Human documentation → `wiki/{folder}/{file-name}.md`.
* Agent knowledge → `.agents/wiki/{type}/{file-name}.md`.
* Memory → `.agents/memory/{type}/{file-name}.md`.
* Indexes → `.agents/index/{scope}-index.md`. **No `INDEX.md`, anywhere, ever.**
* Anything universal → the shared set, proposed through the discovery protocol below.
* All names kebab-case, lowercase, no spaces. Index filenames always end in `-index.md`.

## Discovery Protocol

While working, if you notice an instruction worth adding — a new rule, or new
content for an existing instruction file — do NOT create or edit it yourself.
Collect the findings, and when the task is done present them to the user:

* one finding per message block, each in its own code block;
* state the target set — `local` (this repository) or `shared` (the organization's
  instruction set served by the `lxagents-shared-instruction` connector);
* include the proposed file path, `name`, `description`, and the full proposed
  body;
* explain in one line why it is worth adding.

Then let the user select which findings to apply. Create only the selected ones.
Never batch-apply, never apply silently. A `shared` finding is never written from a
consuming repository — it is reported so it can be raised against the shared set.

**Scope of this gate:** it covers instruction files in either set. Documentation
pages under `wiki/` and `.agents/wiki/` may be written when the facts are real and
verified. Memory under `.agents/memory/` is written freely and automatically — see
`memory-policy.md`.

## Version rule

Never change the project version without explicit user approval — see
`{shared}/rules/versioning.md`. The version lives in `project-version` in
`gradle.properties`.

## No session links

Never write a link or identifier pointing at an assistant or tool session into a
file, commit message, commit trailer, branch name, tag, pull request, or comment. If
your tooling appends one by default, strip it before committing or posting — see
`{shared}/rules/no-session-links.md`.
