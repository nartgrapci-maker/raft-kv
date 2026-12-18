package raft.messages;
import java.io.*; //streams

public class AppendReplyMessage {
    private final int term;
    private final int from;
    private final boolean success;
    private final int matchIndex;

    public AppendReplyMessage(int term, int from, boolean success, int matchIndex){
        this.term = term;
        this.from = from;
        this.success = success;
        this.matchIndex = matchIndex;
    }

    public int getTerm(){
        return term;
    }

    public int getFrom(){
        return from;
    }

    public boolean getSuccess(){
        return success;
    }

    public int getMatchIndex(){
        return matchIndex;
    }

//-------------------------------------------------------------//

    public void writeTo(DataOutputStream o) throws IOException{
        o.writeUTF("APPEND_REPLY");
        o.writeInt(term);
        o.writeInt(from);
        o.writeBoolean(success);
        o.writeInt(matchIndex);
    }

    public static AppendReplyMessage readFrom(DataInputStream i) throws IOException{
        int term = i.readInt();
        int from = i.readInt();
        boolean success = i.readBoolean();
        int matchIndex = i.readInt();

        return new AppendReplyMessage(term, from, success, matchIndex);
    }

    public String toString(){
        return "APPEND_REPLY term=" + term + " from=" + from
         + " success=" + success + " match=" + matchIndex;
    }
}

