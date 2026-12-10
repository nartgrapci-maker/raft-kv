# raft-kv

A distributed key-value store built on the **Raft consensus algorithm**, written from scratch in plain Java: no frameworks, just `java.net` sockets and threads.

A small cluster of nodes agrees on a leader, replicates every write to a majority before treating it as final, and keeps working when nodes crash. Leader election and log replication both work; the next stage adds an HTTP API.

## Status

| Stage | What it adds | Status |
|---|---|---|
| 1 | Nodes talk over TCP sockets; leader sends heartbeats | ✅ Done |
| 2 | Leader election with terms, votes and randomized timeouts | ✅ Done |
| 3 | Log replication (`AppendEntries`), commit index and a replicated key-value store, driven by terminal commands | ✅ Done |
| 3.5 | HTTP API for the key-value store (Spring Boot) and CI with GitHub Actions | Planned |
| 4 | Persistence and crash recovery | Planned |
| 5 | Live dashboard and chaos mode: kill and restart nodes, watch the cluster recover | Planned |
| 6 | Consistency checker and benchmarks | Planned |
| 7 | Docker / docker-compose deployment and monitoring | Planned |

## How it works

Every node starts as a **follower** and runs four threads, all sharing one `NodeState` object:

- **Server thread**: accepts incoming connections on the node's port and hands each one to a thread pool (`MessageHandler`).
- **Election timer**: if a follower hears nothing from a leader for a random 1.5–3 s, it becomes a **candidate**. It increments its term, votes for itself and sends `REQUEST_VOTE` to every other node.
- **Heartbeat thread**: while a node is **leader**, it sends `AppendEntries` to every follower once per second. An empty one is a heartbeat; it resets the follower's election timer.
- **Command thread**: reads `SET` and `GET` commands typed into the node's terminal.

Every method in `NodeState` is `synchronized`, so the threads can't corrupt shared state.

### Leader election

- A node grants at most **one vote per term**, and never to a candidate with an older term.
- A node only votes for a candidate whose log is **at least as up to date** as its own: a higher last term wins, and with equal last terms the longer log wins. This guarantees that a new leader already has every committed entry.
- Seeing a **higher term** in any message makes a node step down to follower.
- A candidate that collects votes from a **majority** (more than half the cluster) becomes leader.
- Randomized timeouts make split votes unlikely, and a split vote simply triggers another election.

### Log replication

- `SET <key> <value>` on the leader appends an entry (term + command) to its log. Index 0 holds a dummy entry, so real entries start at 1.
- For each follower, the leader tracks **`nextIndex`** (the next entry it thinks that follower needs) and **`matchIndex`** (the highest entry that follower has confirmed).
- Each `AppendEntries` carries `prevLogIndex` and `prevLogTerm`. A follower accepts the new entries only if its own entry at `prevLogIndex` has the same term; conflicting entries after that point are deleted and replaced.
- If a follower rejects, the leader decreases that follower's `nextIndex` by one and tries again on the next heartbeat. This way a follower that was offline catches up automatically.
- Once a **majority** has an entry from the leader's current term, the leader advances its **commit index**. Followers learn the commit index from every `AppendEntries`.
- Committed entries are applied, in log order, to each node's in-memory key-value store. `GET <key>` reads from it on any node.

### Messages

Messages use a compact binary format (`DataOutputStream`). Every message starts with its type string, so the receiver knows how to read the rest:

- `REQUEST_VOTE` / `VOTE`: term, sender ID, vote granted, and the candidate's last log index and term
- `APPEND_ENTRIES`: term, leader ID, `prevLogIndex`, `prevLogTerm`, the entries, and the leader's commit index
- `APPEND_REPLY`: term, sender ID, success, and the follower's match index

## Project structure

| File | Responsibility |
|---|---|
| `Node.java` | Entry point; starts the server, heartbeat, election-timer and command threads |
| `NodeState.java` | Role, term, votes, log, commit index and key-value store; all Raft rules (thread-safe) |
| `RaftMessage.java` | Interface shared by every outgoing message (`writeTo`, `getType`) |
| `VoteMessage.java` | `REQUEST_VOTE` and `VOTE` messages |
| `AppendEntriesMessage.java` | `APPEND_ENTRIES` message |
| `AppendReplyMessage.java` | `APPEND_REPLY` message |
| `LogEntry.java` | One log entry: term and command |
| `MessageSender.java` | Sends one message to a peer and handles the reply |
| `MessageHandler.java` | Handles one incoming connection and writes the reply |

## Running it

Requires **JDK 16 or newer** (`LogEntry` is a record). The cluster is three nodes on `localhost`, ports 8000–8002.

```bash
javac -d out *.java
```

Open three terminals and start one node in each. Each node reads its ID (1, 2 or 3) from standard input:

```bash
java -cp out Node
1
```

Within a few seconds one node wins an election and the others print that they are following it. Then try:

1. On the leader, type `SET X 5`. Every node prints that it applied it.
2. On any node, type `GET X`. It prints `5`.
3. Stop a follower with `Ctrl+C`, run `SET Y 6` on the leader, then restart the follower. It catches up, and `GET Y` on it prints `6`.
4. Stop the leader and watch the remaining two elect a new one. The committed values are still there.

## References

- Diego Ongaro and John Ousterhout, [*In Search of an Understandable Consensus Algorithm*](https://raft.github.io/raft.pdf) (the Raft paper)
- [raft.github.io](https://raft.github.io/)
