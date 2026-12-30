# raft-kv

[![build](https://github.com/nartgrapci-maker/raft-kv/actions/workflows/build.yml/badge.svg)](https://github.com/nartgrapci-maker/raft-kv/actions/workflows/build.yml)

A distributed key-value store built on the **Raft consensus algorithm**. The Raft core is written from scratch in plain Java, with just `java.net` sockets and threads; Spring Boot only provides the HTTP API on top of it.

A small cluster of nodes agrees on a leader, replicates every write to a majority before treating it as final, and keeps working when nodes crash. Leader election, log replication and an HTTP API all work; the next stage adds persistence.

## Status

| Stage | What it adds | Status |
|---|---|---|
| 1 | Nodes talk over TCP sockets; leader sends heartbeats | ✅ Done |
| 2 | Leader election with terms, votes and randomized timeouts | ✅ Done |
| 3 | Log replication (`AppendEntries`), commit index and a replicated key-value store, driven by terminal commands | ✅ Done |
| 3.5 | HTTP API for the key-value store (Spring Boot) and CI with GitHub Actions | ✅ Done |
| 4 | Persistence and crash recovery | Planned |
| 5 | Live dashboard and chaos mode: kill and restart nodes, watch the cluster recover | Planned |
| 6 | Consistency checker and benchmarks | Planned |
| 7 | Docker / docker-compose deployment and monitoring | Planned |

## How it works

Every node is one Spring Boot application. At startup, Spring calls `Node.start(id)`, which creates the node's `NodeState` and starts four threads; the node starts as a **follower**:

- **Server thread**: accepts incoming Raft connections on the node's port and hands each one to a thread pool (`MessageHandler`).
- **Election timer**: if a follower hears nothing from a leader for a random 1.5–3 s, it becomes a **candidate**. It increments its term, votes for itself and sends `REQUEST_VOTE` to every other node.
- **Heartbeat thread**: while a node is **leader**, it sends `AppendEntries` to every follower once per second. An empty one is a heartbeat; it resets the follower's election timer.
- **Command thread**: reads `SET` and `GET` commands typed into the node's terminal.

The same `NodeState` object is also handed to the HTTP controllers, so web requests (on Tomcat's own threads) see exactly the state the Raft threads work on. Every method in `NodeState` is `synchronized`, so the threads can't corrupt shared state.

### Leader election

- A node grants at most **one vote per term**, and never to a candidate with an older term.
- A node only votes for a candidate whose log is **at least as up to date** as its own: a higher last term wins, and with equal last terms the longer log wins. This guarantees that a new leader already has every committed entry.
- Seeing a **higher term** in any message makes a node step down to follower.
- A candidate that collects votes from a **majority** (more than half the cluster) becomes leader.
- Randomized timeouts make split votes unlikely, and a split vote simply triggers another election.

### Log replication

- A write (`SET <key> <value>` in the terminal, or `PUT` over HTTP) on the leader appends an entry (term + command) to its log. Index 0 holds a dummy entry, so real entries start at 1.
- For each follower, the leader tracks **`nextIndex`** (the next entry it thinks that follower needs) and **`matchIndex`** (the highest entry that follower has confirmed).
- Each `AppendEntries` carries `prevLogIndex` and `prevLogTerm`. A follower accepts the new entries only if its own entry at `prevLogIndex` has the same term; conflicting entries after that point are deleted and replaced.
- If a follower rejects, the leader decreases that follower's `nextIndex` by one and tries again on the next heartbeat. This way a follower that was offline catches up automatically.
- Once a **majority** has an entry from the leader's current term, the leader advances its **commit index**. Followers learn the commit index from every `AppendEntries`.
- Committed entries are applied, in log order, to each node's in-memory key-value store. Reads (`GET`) are served from it on any node.

### Messages

Raft messages between nodes use a compact binary format (`DataOutputStream`). Every message starts with its type string, so the receiver knows how to read the rest:

- `REQUEST_VOTE` / `VOTE`: term, sender ID, vote granted, and the candidate's last log index and term
- `APPEND_ENTRIES`: term, leader ID, `prevLogIndex`, `prevLogTerm`, the entries, and the leader's commit index
- `APPEND_REPLY`: term, sender ID, success, and the follower's match index

## HTTP API

Each node serves HTTP on port 9000 + its ID (node 1 on 9001, node 2 on 9002, node 3 on 9003).

| Method and path | What it does |
|---|---|
| `GET /status` | The node's ID, role, term, current leader and commit index, as JSON |
| `GET /kv/{key}` | The key's value. `404` if the key doesn't exist |
| `PUT /kv/{key}` | Writes the value in the request body through the Raft log. `409` with the leader's ID if this node isn't the leader, `400` if the key or value contains a space |

Examples with `curl` (on Windows PowerShell, type `curl.exe`):

```bash
curl http://localhost:9001/status
# {"id":1,"role":"LEADER","term":2,"leaderId":1,"commitIndex":0}

curl -X PUT http://localhost:9001/kv/X -H "Content-Type: text/plain" -d 5
# appended

curl http://localhost:9002/kv/X
# 5
```

Send `PUT` bodies as `Content-Type: text/plain`. Without that header, `curl -d` sends form data, the body never reaches the controller, and Spring answers `400`.

A `PUT` answers `appended` once the leader has the entry in its log, before it is committed on a majority.

## Project structure

| File | Responsibility |
|---|---|
| `pom.xml` | Maven build: Java 21, Spring Boot, the runnable jar |
| `src/main/resources/application.properties` | Sets the HTTP port from the node ID |
| `raft/RaftApplication.java` | Entry point; starts Spring Boot and creates the node as a Spring bean |
| `raft/Node.java` | `start(id)`: creates `NodeState` and starts the server, heartbeat, election-timer and command threads |
| `raft/NodeState.java` | Role, term, votes, log, commit index and key-value store; all Raft rules (thread-safe) |
| `raft/NodeStatus.java` | A consistent snapshot of a node's state, returned by `/status` |
| `raft/StatusController.java` | `GET /status` |
| `raft/KvController.java` | `GET` and `PUT /kv/{key}` |
| `raft/LogEntry.java` | One log entry: term and command |
| `raft/MessageSender.java` | Sends one message to a peer and handles the reply |
| `raft/MessageHandler.java` | Handles one incoming connection and writes the reply |
| `raft/messages/RaftMessage.java` | Interface shared by every outgoing message (`writeTo`, `getType`) |
| `raft/messages/VoteMessage.java` | `REQUEST_VOTE` and `VOTE` messages |
| `raft/messages/AppendEntriesMessage.java` | `APPEND_ENTRIES` message |
| `raft/messages/AppendReplyMessage.java` | `APPEND_REPLY` message |

All Java files are under `src/main/java/`.

## Running it

Requires **JDK 21** and **Maven**. The cluster is three nodes on `localhost`: Raft on ports 8000–8002, HTTP on 9001–9003.

Build the jar:

```bash
mvn package
```

Open three terminals and start one node in each, passing its ID:

```bash
java -jar target/raft-kv-0.1.0.jar --node.id=1
java -jar target/raft-kv-0.1.0.jar --node.id=2
java -jar target/raft-kv-0.1.0.jar --node.id=3
```

Within a few seconds one node wins an election and the others print that they are following it. Then try:

1. Open `http://localhost:9001/status` (and 9002, 9003) to see which node is leader.
2. Write through the leader: `SET X 5` in its terminal, or `PUT /kv/X` with `curl`. Every node prints that it applied it.
3. Read from any node: `GET X` in its terminal, or `http://localhost:9002/kv/X`. It returns `5`.
4. Stop a follower with `Ctrl+C`, write `Y`, then restart the follower. It catches up, and reading `Y` on it returns the new value.
5. Stop the leader and refresh `/status` on the other two: they elect a new leader in a higher term, and the committed values are still there.

## References

- Diego Ongaro and John Ousterhout, [*In Search of an Understandable Consensus Algorithm*](https://raft.github.io/raft.pdf) (the Raft paper)
- [raft.github.io](https://raft.github.io/)
