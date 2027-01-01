package raft;

public record PersistedState(int term, Integer votedFor) {
    
}
