# Graph Report - RAFT SYSTEM  (2026-12-03)

## Corpus Check
- Corpus is ~1,072 words - fits in a single context window. You may not need a graph.

## Summary
- 58 nodes · 104 edges · 10 communities (2 shown, 8 thin omitted)
- Extraction: 84% EXTRACTED · 16% INFERRED · 0% AMBIGUOUS · INFERRED: 17 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Networking & File Imports
- Raft State Transitions
- Node Bootstrap & Tasks
- Message Sending
- Raft Roles

## God Nodes (most connected - your core abstractions)
1. `NodeState` - 24 edges
2. `Message` - 11 edges
3. `MessageHandler` - 5 edges
4. `Node` - 5 edges
5. `Role` - 5 edges
6. `SendTask` - 5 edges
7. `ServerTask` - 4 edges
8. `HeartBeatTask` - 4 edges
9. `ElectionTimerTask` - 4 edges
10. `FOLLOWER` - 1 edges

## Surprising Connections (you probably didn't know these)
- `MessageHandler` --references--> `NodeState`  [EXTRACTED]
  MessageHandler.java → NodeState.java
- `ServerTask` --references--> `NodeState`  [EXTRACTED]
  Node.java → NodeState.java
- `HeartBeatTask` --references--> `NodeState`  [EXTRACTED]
  Node.java → NodeState.java
- `ElectionTimerTask` --references--> `NodeState`  [EXTRACTED]
  Node.java → NodeState.java
- `SendTask` --references--> `NodeState`  [EXTRACTED]
  SendTask.java → NodeState.java

## Import Cycles
- None detected.

## Communities (10 total, 8 thin omitted)

### Community 3 - "Node Bootstrap & Tasks"
Cohesion: 0.36
Nodes (4): Node, ElectionTimerTask, HeartBeatTask, ServerTask

### Community 7 - "Raft Roles"
Cohesion: 0.50
Nodes (4): Role, CANDIDATE, FOLLOWER, LEADER

## Knowledge Gaps
- **3 isolated node(s):** `FOLLOWER`, `CANDIDATE`, `LEADER`
  These have ≤1 connection - possible missing edges. (Counts symbols only; 13 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **8 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `NodeState` connect `Raft State Transitions` to `Networking & File Imports`, `Timer Task Runners`, `Node Bootstrap & Tasks`, `Message Sending`, `Raft Roles`?**
  _High betweenness centrality (0.592) - this node is a cross-community bridge._
- **What connects `FOLLOWER`, `CANDIDATE`, `LEADER` to the rest of the system?**
  _3 weakly-connected nodes found - possible missing edges._
- **Why does `Message` connect `Message Sending` to `Networking & File Imports`, `Message Accessors`, `Vote Reply Accessors`, `Message Deserialization`, `Message Serialization`?**
  _High betweenness centrality (0.162) - this node is a cross-community bridge._
- **Why does `SendTask` connect `Message Sending` to `Networking & File Imports`, `Raft State Transitions`, `Vote Reply Accessors`?**
  _High betweenness centrality (0.135) - this node is a cross-community bridge._