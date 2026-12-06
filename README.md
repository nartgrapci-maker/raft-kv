# raft-kv

A distributed key-value store built on the **Raft consensus algorithm**, written from scratch in plain Java: no frameworks, just `java.net` sockets and threads.

The goal is a small cluster of nodes that agree on a leader, replicate writes, and keep working when nodes crash. Leader election works. Log replication is in progress on the [`stage-3`](https://github.com/nartgrapci-maker/raft-kv/tree/stage-3) branch.

## Status

| Stage | What it adds | Status |
|---|---|---|
| 1 | Nodes talk over TCP sockets; leader sends heartbeats | ✅ Done |
| 2 | Leader election with terms, votes and randomized timeouts | ✅ Done |
| 3 | Log replication (`AppendEntries`) and commit index, driven by terminal commands | 🚧 In progress |
| 3.5 | HTTP API for the key-value store (Spring Boot) and CI with GitHub Actions | Planned |
| 4 | Persistence and crash recovery | Planned |
| 5 | Live dashboard and chaos mode: kill and restart nodes, watch the cluster recover | Planned |
| 6 | Consistency checker and benchmarks | Planned |
| 7 | Docker / docker-compose deployment and monitoring | Planned |

**Stage 3 so far:** log entries (`LogEntry`), the `AppendEntries` and `AppendReply` message formats, and a leader that accepts `SET <key> <value>` commands from its terminal and appends them to its log. Next up: sending entries to followers, matching logs, and advancing the commit index.

## How leader election works here

Every node starts as a **follower** and runs three threads:

- **Server thread**: accepts incoming connections on the node's port and hands each one to a thread pool (`MessageHandler`).
- **Election timer**: if a follower hears nothing from a leader for a random 1.5–3 s, it becomes a **candidate**. It increments its term, votes for itself and sends `REQUEST_VOTE` to every other node.
- **Heartbeat thread**: while a node is **leader**, it sends a `HEARTBEAT` to every follower once per second, which resets their election timers.

The core Raft rules live in `NodeState`, and every method is `synchronized` so the three threads can't corrupt shared state:

- A node grants at most **one vote per term**, and never to a candidate with an older term.
- Seeing a **higher term** in any message makes a node step down to follower.
- A candidate that collects votes from a **majority** (more than half the cluster) becomes leader.
- Randomized timeouts make split votes unlikely, and a split vote simply triggers another election.

Messages are sent as a compact binary format (`DataOutputStream`): type, term, sender ID and a vote-granted flag.

## Project structure

| File | Responsibility |
|---|---|
| `Node.java` | Entry point; starts the server, heartbeat and election-timer threads |
| `NodeState.java` | Role, current term, vote and election logic (thread-safe) |
| `Message.java` | Message model and binary (de)serialization |
| `MessageSender.java` | Sends one message to a peer and handles a vote reply |
| `MessageHandler.java` | Handles one incoming connection |

## Running it

Requires a JDK (8 or newer). The cluster is three nodes on `localhost`, ports 8000–8002.

```bash
javac *.java
```

Open three terminals and start one node in each. Each node reads its ID (1, 2 or 3) from standard input:

```bash
java Node
1
```

Within a few seconds one node wins an election and the others print that they are following it. Stop the leader with `Ctrl+C` and watch the remaining two elect a new one.

## References

- Diego Ongaro and John Ousterhout, [*In Search of an Understandable Consensus Algorithm*](https://raft.github.io/raft.pdf) (the Raft paper)
- [raft.github.io](https://raft.github.io/)
