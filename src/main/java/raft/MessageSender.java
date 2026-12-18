package raft;
import raft.messages.*;
import java.io.*; // BufferedReader, InputStreamReader, PrintWriter
import java.net.*; // ServerSocket, Socket

public class MessageSender implements Runnable{ 
    private final int PORT;
    private final RaftMessage msg;
    private final int nodeID;
    private final NodeState nodeState;

    public MessageSender(RaftMessage msg, int PORT, int nodeID, NodeState nodeState){
        this.PORT = PORT;
        this.msg= msg;
        this.nodeID = nodeID;
        this.nodeState = nodeState;
    }

    @Override
    public void run(){
        try(Socket socket = new Socket();){
            socket.connect(new InetSocketAddress("localhost",PORT), 300);
            DataOutputStream o = new DataOutputStream(socket.getOutputStream());
            DataInputStream i = new DataInputStream(socket.getInputStream());
            msg.writeTo(o);
            socket.setSoTimeout(1000);
            if(msg.getType().equals("REQUEST_VOTE")){
                String replyType = i.readUTF();
                VoteMessage reply = VoteMessage.readFrom(i, replyType);
                System.out.println(nodeID + " got " + reply);
                nodeState.handleVoteReply(reply.getTerm(),reply.getGranted());
            }
            if(msg.getType().equals("APPEND_ENTRIES")){
                String replyType = i.readUTF();
                AppendReplyMessage reply = AppendReplyMessage.readFrom(i);
                nodeState.handleAppendReply(reply); //Leader updates the nextIndex and MatchIndex based on the follower's reply it gets sent.
                if (!reply.getSuccess()) {
                    System.out.println(nodeID + " got a failed reply: " + reply);
                }
            }
        }
        catch(IOException ex){}
    }
    
}
