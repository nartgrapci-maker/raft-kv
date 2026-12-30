package raft;
import raft.messages.*;
import java.io.*; // BufferedReader, InputStreamReader, PrintWriter
import java.net.*; // ServerSocket, Socket

public class MessageHandler implements Runnable{ 
    private final Socket socket;
    private final int nodeID;
    private final NodeState nodeState;

    public MessageHandler(Socket socket, int nodeID, NodeState nodeState){
        this.socket = socket;
        this.nodeID = nodeID;
        this.nodeState = nodeState;
    }

    @Override
    public void run(){
        try(DataInputStream i = new DataInputStream(socket.getInputStream());
            DataOutputStream o = new DataOutputStream(socket.getOutputStream());){
            String type = i.readUTF();
            if(type.equals("REQUEST_VOTE")){
                VoteMessage msg = VoteMessage.readFrom(i, type);  //If it's a request for their vote, it'll return them a message back either granting or refusing their request
                boolean granted = nodeState.handleVoteRequest(msg.getTerm(),msg.getFrom(), msg.getLastLogIndex(), msg.getLastLogTerm());
                new VoteMessage("VOTE", nodeState.getCurrentTerm(), nodeID, granted, 0 , 0).writeTo(o);
            }
            else if(type.equals("APPEND_ENTRIES")){
                AppendEntriesMessage msg = AppendEntriesMessage.readFrom(i);
                int match = nodeState.handleAppendEntries(msg);
                new AppendReplyMessage(nodeState.getCurrentTerm(), nodeID, match != -1, match).writeTo(o);
            }
        }
        
        catch (IOException  ex){
            ex.printStackTrace();   
        }
    }
}