# Raft Core State Machines

## Node Role State Machine

```mermaid
stateDiagram-v2
    [*] --> Follower
    Follower --> Candidate: election timeout
    Candidate --> Leader: quorum of votes
    Candidate --> Follower: AppendEntries from current leader
    Candidate --> Follower: higher term observed
    Leader --> Follower: higher term observed
    Leader --> Leader: heartbeat interval / replicate entries
    Follower --> Follower: valid heartbeat resets timeout
```

## Log Replication State Machine

```mermaid
stateDiagram-v2
    [*] --> ReceiveClientCommand
    ReceiveClientCommand --> AppendLocalLog
    AppendLocalLog --> ReplicateToFollowers
    ReplicateToFollowers --> AdvanceCommitIndex: quorum matchIndex reached
    ReplicateToFollowers --> BacktrackNextIndex: follower conflict response
    BacktrackNextIndex --> ReplicateToFollowers
    AdvanceCommitIndex --> ApplyCommittedEntries
    ApplyCommittedEntries --> SnapshotCheck
    SnapshotCheck --> [*]
```

## Snapshot Installation State Machine

```mermaid
stateDiagram-v2
    [*] --> SnapshotAvailable
    SnapshotAvailable --> StreamChunk
    StreamChunk --> StreamChunk: more chunks
    StreamChunk --> FollowerInstall: final chunk
    FollowerInstall --> PruneCoveredLog
    PruneCoveredLog --> [*]
```

## Membership Change Flow

```mermaid
stateDiagram-v2
    [*] --> AddLearner
    AddLearner --> PromoteLearner: learner catches up
    PromoteLearner --> ActiveVoter
    ActiveVoter --> RemoveMember
    RemoveMember --> [*]
```

