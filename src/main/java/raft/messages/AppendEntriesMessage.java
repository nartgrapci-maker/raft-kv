package raft.messages;
import raft.LogEntry;
import java.io.*; //streams
import java.util.*; // List, ArrayList

public class AppendEntriesMessage implements RaftMessage{
    private final int term;
    private final int from;
    private final int prevLogIndex;
    private final int prevLogTerm;
    private final List<LogEntry> entries;
    private final int leaderCommit;

    public AppendEntriesMessage(int term, int from, int prevLogIndex, int prevLogTerm, List<LogEntry> entries,int leaderCommit){
        this.term=term;
        this.from = from;
        this.prevLogIndex = prevLogIndex;
        this.prevLogTerm = prevLogTerm;
        this.entries = List.copyOf(entries);
        this.leaderCommit = leaderCommit;
    }

    public int getTerm(){
        return term;
    }

    public int getFrom(){
        return from;
    }

    public int getPrevLogIndex(){
        return prevLogIndex;
    }

    public int getPrevLogTerm(){
        return prevLogTerm;
    }

    public List<LogEntry> getEntries(){
        return entries;
    }

    public int getLeaderCommit(){
        return leaderCommit;
    }

//------------------------------------------------------------------//
    public void writeTo(DataOutputStream o) throws IOException{
        o.writeUTF("APPEND_ENTRIES");
        o.writeInt(term);
        o.writeInt(from);
        o.writeInt(prevLogIndex);
        o.writeInt(prevLogTerm);

        o.writeInt(entries.size());
        for(LogEntry entry: entries){
            o.writeInt(entry.term());
            o.writeUTF(entry.command());
        }
        o.writeInt(leaderCommit);
    }

    public static AppendEntriesMessage readFrom(DataInputStream i) throws IOException{
        int term = i.readInt();
        int from = i.readInt();
        int prevLogIndex = i.readInt();
        int prevLogTerm = i.readInt();
        
        int size = i.readInt();
        ArrayList<LogEntry> entries = new ArrayList<>(size);
        for(int k=0; k<size; k++){
            int logTerm = i.readInt();
            String command = i.readUTF();
            entries.add(new LogEntry(logTerm, command));
        }
        int leaderCommit = i.readInt();

        return new AppendEntriesMessage(term, from, prevLogIndex, prevLogTerm, entries, leaderCommit);
    }

    public String toString(){
        return "APPEND_ENTRIES term=" + term + " from=" + from
     + " prev=(" + prevLogIndex + "," + prevLogTerm + ")"
     + " entries=" + entries.size() + " commit=" + leaderCommit; 
    }

    public String getType() { return "APPEND_ENTRIES"; }
}