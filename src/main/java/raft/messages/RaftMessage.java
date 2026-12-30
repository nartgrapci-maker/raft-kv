package raft.messages;
import java.io.*;

public interface RaftMessage {
    void writeTo(DataOutputStream o) throws IOException;
    String getType();
}
