# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this repository is

The repository of a live-coding session (JUG Oberpfalz, 21 December 2026, with Mario Fusco as guest): a pub quiz master built from a few LangChain4j agents that are rewired step by step. The README is written for the stream audience and describes the plan and the caveats.

The six planned steps, each a different answer to "who decides which agent runs next":

1. Sequence (`sequenceBuilder()`)
2. Parallel mapper (`parallelMapperBuilder()`)
3. Loop (`loopBuilder()`)
4. Supervisor (`supervisorBuilder()`)
5. Goal-oriented (`GoalOrientedPlanner`)
6. An own `Planner` (difficulty ramp that rewrites only the weakest question)

## Branches

- **`main`** is the branch of the stream. Code is added here live during the session. It is plain LangChain4j (`langchain4j-open-ai` 1.25.0, `langchain4j-agentic` 1.25.0-beta35) with Qute as a library (`qute-core`) on the JDK's `HttpServer`, no Quarkus. All six steps are implemented:
  - `Agents` holds every agent as a typed interface. `Step1Sequence` to `Step6DifficultyRamp` each wire them differently and extend `AbstractQuizStep`, which creates a `RunContext` per run (with one `AgentMonitor`) and turns the step's `Outcome` into a `QuizResult` with the monitor's `HtmlReportGenerator.generateReport(monitor)` report. `App` lists the steps.
  - `QuizServer` has the routes (`/steps/{id}` form and run, `/quiz/{id}` result, `/report/{id}`), `Templates` the Qute engine (HTML escaping on, because the model's text goes to the page). The forms are built from each step's `fields()`, so a new step needs no template.
  - `DifficultyRampPlanner` is the hand-written `Planner` of step 6.
  - Commands: `mvn compile exec:java` (needs `OPENAI_API_KEY`), `mvn test` (no model calls, stub `QuizStep`s).
  - A supervisor can only pass values that are in the shared scope to an agent, so `RoundWriter` takes the `request` and reads the question count from it. A separate `count` input fails with `MissingArgumentException`.
  - The score on the page is the last fact check. `noteCalls` adds a note when a rewrite came after it.
- **`research`** holds a complete trial run from before the session: a Quarkus app with all six steps. It is preparation, not the result of the stream. Do not merge it into `main` or copy it over wholesale unless asked; the point of `main` is that the code is written live.

Read a file of the trial run without switching branches with `git show research:<path>`, for example `git show research:RESEARCH.md`.

An untracked `design-system/` folder on `main` is a leftover from having had `research` checked out.

## Commands

These apply to the Quarkus app on the `research` branch (on `main`, see above). They need JDK 21 or newer, Maven and `OPENAI_API_KEY` in the environment.

```powershell
mvn quarkus:dev                                           # run, then open http://127.0.0.1:8080
mvn test                                                  # page smoke tests, no model is called
mvn test -Dtest=QuizResourceTest#unknownStepIsNotFound    # a single test
```

`QUIZ_MODEL` switches the model without a rebuild (default `gpt-4.1-mini`). Every run of a step calls the real model and costs a few thousand tokens. The tests use a dummy key and only check that the pages render.

## Architecture of the trial run (`research` branch)

Quarkus 4.0.2 with quarkus-langchain4j 2.0.0 (`quarkus-langchain4j-openai`, `quarkus-langchain4j-agentic`, plus `langchain4j-agentic-patterns` for `GoalOrientedPlanner`), Qute templates and htmx. All code is in the package `quiz`.

- `Agents.java` holds every agent as a nested typed interface with `@Agent` and `@UserMessage`. Each is one model call with one job. The agents hand data to each other through the agentic scope: an agent's `outputKey` is the `@V` name of the next agent's parameter.
- `QuizStep` is the interface for one way of wiring those agents. Each `StepNXxx` class is an `@ApplicationScoped` bean that builds its agent system inside `run(...)` with `AgenticServices` and returns a `Quiz`. A new step only needs to implement `QuizStep`; `RunService` injects all of them with `@All` and the page lists them by `info().number()`. `fields()` declares the form inputs of the step.
- `RunService` starts a run on a virtual thread and keeps the last 30 `RunState`s in memory. `QuizResource` renders the two Qute templates, and htmx polls the run every 800 ms.
- `RunContext` gives a step the `ChatModel` and an `AgentListener`. The listener records every leaf agent call into `RunState`, which is what the timeline on the page shows. `ctx.note(...)` adds a line that is not an agent call, such as a decision of the planner.
- `Quiz` and `McQuestion` are the structured-output records every step ends with.
- `DifficultyRampPlanner` is the hand-written `Planner` of step 6.

## Gotchas found in the trial run

Details are in `RESEARCH.md` on the `research` branch.

- Agent names come from the method name. The monitor and the supervisor both go by name, so every agent method needs a unique name.
- A listener sees only the root agent unless `inheritedBySubagents()` returns `true`.
- Untyped agents (`agentBuilder()` with `inputKey` and `returnType`) misbehaved inside Quarkus: score agents returned a schema object instead of a number. The cause was not found. Use typed interfaces.
- A parallel mapper hands each subagent one item and binds it only if the subagent has a single parameter. Step 6 therefore packs theme and level into one string.
- A mapper needs its own subagent instances, so an agent that is used both inside a mapper and on its own is built twice.
- Nothing fails when a loop reaches `maxIterations`. Check the score after the loop.
- The fact checker is a model too and passes wrong questions, especially with `gpt-4.1-mini`.
- The agentic module is experimental and its artifact is a beta, so check the current API instead of relying on memory.

## Design system

`design-system/pub-quiz-master/MASTER.md` on the `research` branch holds the UI rules for the page (colours, spacing, components). A file under `design-system/pub-quiz-master/pages/` overrides it for that page.
