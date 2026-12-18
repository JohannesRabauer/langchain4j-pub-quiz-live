# Research: trying the six steps before the session

Written 2026-12-18, three days before the stream. One run per step with `gpt-4.1-mini` (OpenAI), LangChain4j 1.25.0 and `langchain4j-agentic` / `langchain4j-agentic-patterns` 1.25.0-beta35. One run is an anecdote, not a measurement. Nothing here is the result of the session itself.

## Run it

You need a JDK 21 or newer, Maven and `OPENAI_API_KEY` in your environment. `QUIZ_MODEL` changes the model. Each step costs a few thousand tokens.

```powershell
mvn -q compile exec:java "-Dexec.args=1"
```

Replace `1` with `1` to `6`. Step 4 takes the request as a second argument: `"-Dexec.args=4 'a 5-question film round'"`. Every run prints the call tree the `AgentMonitor` recorded and writes an HTML report to `target/reports/`.

| Step | Class | Pattern |
|---|---|---|
| 1 | `Step1Sequence` | `sequenceBuilder()`: theme, question, fact check, host script |
| 2 | `Step2ParallelMapper` | `parallelMapperBuilder()`: one question per category |
| 3 | `Step3Loop` | `loopBuilder()`: check and fix until the score is 0.9, at most 3 rounds |
| 4 | `Step4Supervisor` | `supervisorBuilder()`: a model picks the next agent |
| 5 | `Step5GoalOriented` | `GoalOrientedPlanner`: only the goal `script` is named |
| 6 | `Step6DifficultyRamp` | our own `Planner`, `DifficultyRampPlanner` |

The agents themselves are all in `Agents.java`.

## What happened

- **Steps 1, 2 and 5 ran as expected.** In step 5 the planner called `pick`, `writeQuestion`, `check`, `writeCheckedScript`. The fact-checker is on that path only because `CheckedHostScript` takes the score as an input. With a host script that needs only the question, the graph would have no reason to call it (from the docs, not tried).
- **Step 3: the loop ran out of rounds and went on anyway.** The theme "tricky trivia about world records" led the writer to invent a book, "Record Breakers Riddles". The checker scored it 0.0 in all three rounds, the fixer rewrote it three times, and after the third round the host script was still written from the 0.0 question. Nothing fails when `maxIterations` is reached. A real system has to check the score after the loop.
- **Step 4: the supervisor chose a sensible order.** For "a 5-question music round" it called `pick`, `writeRound`, `check`, `writeScriptForRound`. The monitor showed 5,521 tokens and 24 seconds for the supervisor invocation. Its own model calls count separately from the subagents, which used about 1,200 tokens together. One run only, and the workloads of steps 1 and 4 differ, so this is not a fair comparison with the fixed sequence.
- **Step 6: the planner works, and the checker is weak.** Five writers and five checkers run in parallel. With `-Dquiz.pass=1.01` every score fails and only question 1 is rewritten and rechecked, three times, while the other four stay untouched. On ties the planner takes the first question. In the normal run all five questions scored 1.0, although question 5 says the Cinematronics game Space Wars came out in 1979. I believe it was 1977, but I did not check a source. That is the caveat from the README live: the fact-checker is a language model and passes wrong questions.

## Gotchas

- **Agent names come from the method name.** Two agents with a method called `write` both show up as `write` in the monitor. The supervisor chooses by name, so every method in `Agents.java` has a unique name.
- **Parallel mapper instances are named `write_0`, `write_1`, ...** in the monitor.
- **Windows console encoding.** `Main` switches stdout to UTF-8, otherwise apostrophes print as `?`.
- **The agentic module is marked experimental** in the docs, and the version is a beta (`1.25.0-beta35`).

## Not tried

- Peer-to-peer, blackboard, decision router and human in the loop.
- Other models than `gpt-4.1-mini`.
- A supervisor with two agents that share a method name.
