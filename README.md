# Automatio AI Agent for Eclipse

Give an AI agent a task without leaving the Eclipse IDE. It works on its own at [automatio.ai](https://automatio.ai), and the result opens in an editor.

![The task list and a result (sample data)](docs/result.png)

## Install

In Eclipse, open **Help, Install New Software**, press **Add**, and enter this address:

```
https://automatio-co.github.io/automatio-eclipse/
```

Tick **Automatio AI Agent** and follow the steps. It needs Eclipse 2024-03 or newer, with Java 17 or newer.

## What you can do

Open the view with **Window, Show View, Other, Automatio**, or press Ctrl+3 and type the name of a command.

| Command | What it does |
| --- | --- |
| **Run Automatio Task** | Opens the view. Type what you want in plain words and press **Run Task**. The agent does not see your files. |
| **Run Automatio Task with Selection** | Starts a task about the selected text. Also in the context menu of a text editor. |
| **Read Web Page with Automatio** | Opens the main text of a public page as Markdown. |
| **Search the Web with Automatio** | Opens the results as Markdown, with links. |

An example: select an error message, choose **Run Automatio Task with Selection**, and type `Find out what causes this and how others solved it, with links`.

The view keeps the last 50 tasks with their state. Double-click one to open its result. A task goes on when you close Eclipse.

## Set up

1. Sign up at [automatio.ai](https://automatio.ai). It is free to start: 1,000 credits, no card.
2. Open [Integrations, API Keys](https://automatio.ai/integrations?tab=api-keys) and generate a key. Tick **Agent runs** for tasks, and **Data tools** for search and pages. **Max credits per job** limits what one task can spend.
3. Press the key button in the view and paste the key.

A task costs what it uses. Paid plans start at $18 a month: [prices](https://automatio.ai/pricing).

## Limits

- The result is written by an AI and can be wrong or incomplete. Check it before you rely on it.
- A running task cannot be stopped from Eclipse. Stop it in your chats at [automatio.ai](https://automatio.ai).
- A task holds up to 25,000 characters, the selection included.

## Your data

- The plug-in talks to one service, `https://automatio.ai`: your API key with the task, search or address you gave. **Run Automatio Task with Selection** also sends the selected text and the name of its file. While a task runs, the plug-in asks how it is doing.
- Tasks and results stay in your Automatio account until you delete them: [privacy policy](https://automatio.ai/privacy), [terms](https://automatio.ai/terms-of-service).
- The key is in the secure storage of Eclipse. The list of tasks, in your workspace, holds the first words you typed, never the selection or the result.
- The plug-in has no telemetry.

## Help

Write to [support@automatio.ai](mailto:support@automatio.ai) or open an issue here. The API is described at [automatio.ai/api-docs](https://automatio.ai/api-docs).

Build it yourself with Maven and Java 21: `mvn verify` makes the update site in `site/target/repository`. On every push, GitHub Actions also installs it in the newest Eclipse IDE and works through it there (`e2e/run.sh`). MIT license.
