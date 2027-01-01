package raft;

public record PersistedState(int term, Integer VotedFor) {
    
}
