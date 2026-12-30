package raft;

public record NodeStatus(int id, String role, int term, int leaderId, int commitIndex) {
}
