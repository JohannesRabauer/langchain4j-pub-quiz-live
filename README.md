# Pub quiz master with LangChain4j agents, built live

This repository belongs to a live-coding session of the [JUG Oberpfalz](https://www.meetup.com/jug-oberpfalz/) Online Live Coding Sessions. Everything in here is written live on stream, in front of an audience, so expect work in progress, dead ends and mistakes.

**Session:** Building a Pub Quiz Master with LangChain4j Agentic and Mario Fusco
**When:** Monday 21 December 2026, 8pm CET
**Watch:** https://youtube.com/live/28WGI3fcXAs
**Event page:** https://www.meetup.com/jug-oberpfalz/events/317864125/

## Who

- Johannes Rabauer hosts and types.
- Mario Fusco ([LangChain4j](https://docs.langchain4j.dev/)) is the guest. He guides, corrects and steers.

## What this is about

An agent here is one call to a language model with one job: write a quiz question, check a fact, write the host's script. On their own they are simple. The interesting part is who decides which agent runs next. In your code, as a fixed order, or a model that looks at the request and picks?

[LangChain4j's agentic module](https://docs.langchain4j.dev/tutorials/agents) supports both. We build a pub quiz master from the same few agents and rewire them step by step:

1. **Sequence:** theme, question writer, fact-checker, host script.
2. **Parallel mapper:** one question per category, written at the same time.
3. **Loop:** rewrite a question until the fact-checker accepts it.
4. **Supervisor:** a model decides what a free-text request like "a 5-question music round" needs.
5. **Goal-oriented:** ask for the host script and let a planner find the path.
6. **Our own `Planner`:** a difficulty ramp from easy to hard that re-calls only the weakest question.

Mario also answers one question himself as a contestant (human in the loop). Before the coding there is a talk of about 30 minutes that compares these patterns with the ones from the LangGraph4j and Jakarta Agentic AI sessions.

## Things to watch

- The fact-checker is a language model too, so it can pass a wrong question. If you spot one in the chat, tell us.
- The agentic module is marked experimental and its API may change.
- Peer-to-peer and blackboard patterns are part of the talk only, not of the build.

## Status

Nothing is finished yet. We work through the steps as far as the evening takes us and make no promise that all six get done. The recording will be on YouTube afterwards.

The branch [`research`](../../tree/research) holds a trial run of the steps from before the session. It is a preparation, not the result of the stream.

## Run it yourself

You need a JDK 21 or newer, Maven and an OpenAI API key in `OPENAI_API_KEY`. The code and the commands for the trial run are on the [`research`](../../tree/research) branch, see `RESEARCH.md` there.

The code in this branch is plain LangChain4j with Qute as a library, no Quarkus. It has all six steps:

```powershell
mvn compile exec:java
```

Open http://127.0.0.1:8080. The six steps are in the bar at the top. Pick one, change the inputs, ring the bell. A run takes 5 to 90 seconds, the supervisor is the slowest. The page shows the questions with their answers, what was decided on the way, and the HTML report of the `AgentMonitor`. `mvn test` needs no key and calls no model. `QUIZ_MODEL` changes the model, `PORT` the port.
