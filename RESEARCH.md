# Research: trying the six steps before the session

Written 2026-12-18 and reworked 2026-12-19 as a Quarkus app. One run per step with `gpt-4.1-mini` (OpenAI). One run is an anecdote, not a measurement. Nothing here is the result of the session itself.

The first version of this branch was a plain Java command line program. It had no Quarkus, no `application.properties` and no GUI. This version is a Quarkus app with a web page, so you can see on screen what each pattern does.

## Run it

You need a JDK 21 or newer, Maven and `OPENAI_API_KEY` in your environment. Each step costs a few thousand tokens.

```powershell
mvn quarkus:dev
```

Open http://127.0.0.1:8080. The left side lists the six steps. Pick one, change the inputs, press **Ring the bell and run it**. Every step ends with a real quiz: five or more multiple-choice questions with four options each, a one-sentence explanation, and a button to reveal the answers. Under the quiz is the board with every agent call: a bar for when it ran, a score chip for the fact checker, and the input and output of each call.

Settings live in `src/main/resources/application.properties`. `QUIZ_MODEL` changes the model, `quarkus.http.port` the port.

| Step | Class | Pattern |
|---|---|---|
| 1 | `Step1Sequence` | `sequenceBuilder()`: theme, quiz of five questions, fact check |
| 2 | `Step2ParallelMapper` | `parallelMapperBuilder()`: one multiple-choice question per category, then a host welcome |
| 3 | `Step3Loop` | `loopBuilder()`: check and fix until the pass mark, at most N rounds |
| 4 | `Step4Supervisor` | `supervisorBuilder()`: a model picks the next agent |
| 5 | `Step5GoalOriented` | `GoalOrientedPlanner`: only the goal, the finished quiz, is named |
| 6 | `Step6DifficultyRamp` | our own `Planner`, `DifficultyRampPlanner` |

The agents are in `Agents.java`, the result types are `Quiz` and `McQuestion` (structured output). The page is two Qute templates (`templates/QuizResource/`) and one CSS file; htmx polls the run every 800 ms. Versions: Quarkus 4.0.2 with quarkus-langchain4j 2.0.0, the same pairing as Mario's pr-reviewer.

## What happened

- **Steps 1, 2 and 5 ran as expected.** Step 5 called `pick`, `writeQuestion`, `check`, `writeCheckedScript`. The fact checker is on that path only because `CheckedHostScript` takes the score as an input.
- **Step 2:** the four question writers overlap on the timeline, which is the point of the step.
- **Step 3:** this time the checker passed the first question, so the loop did not repeat. In the first CLI trial it ran out of rounds on a made-up question, scored 0.0 three times, and the host script was written anyway. Nothing fails when `maxIterations` is reached. A real system has to check the score after the loop. The checker also passed "3.47 seconds" as the Rubik's Cube record; I believe the record is lower now, but I did not check a source.
- **Step 4:** the supervisor picked `pick`, `writeRound`, `check`, `writeScriptForRound`. This run took 28 seconds, against 3 to 5 seconds for steps 1 and 5, because the supervisor model decides after every call. One run only, and the workloads differ, so this is not a fair comparison.
- **Step 6:** five writers and five checkers run in parallel. In one run question 5 (Gorf, a boss fight claim) scored 0.0, only that question was rewritten and scored again, and the other four were left alone. With the pass mark at 1.01 nothing passes, so the repair path always runs until the repair limit.

## Gotchas

- **Agent names come from the method name.** Two agents with a method called `write` collide in the monitor, and the supervisor chooses by name, so every method in `Agents.java` has a unique name.
- **The listener sees only the root agent** unless `inheritedBySubagents()` returns `true`. The page needs that to show the subagent calls.
- **Untyped agents (`agentBuilder()` with `inputKey` and `returnType`) misbehaved** in the Quarkus app. Score agents delivered a schema object instead of a number, and a text agent answered chattily instead of in the format asked for. I did not find the cause, and it ran fine in the plain Java version. The Quarkus version uses typed interfaces everywhere.
- **A parallel mapper hands each subagent one item** and only binds it when the subagent has a single parameter. Step 6 therefore puts the theme into each item ("Theme: ... Difficulty level ...").
- **The agentic module is marked experimental** in the docs, and its artifact is a beta.

- **The model matters.** With `gpt-4.1-mini` some generated questions mark a wrong option as correct (a Nirvana question marked Pearl Jam, with an explanation that contradicts the mark), and the fact checker does not always catch it. Good material for the session, but `QUIZ_MODEL=gpt-4.1` should give a better quiz.

## Not tried

- Peer-to-peer, blackboard, decision router and human in the loop.
- Other models than `gpt-4.1-mini`.
