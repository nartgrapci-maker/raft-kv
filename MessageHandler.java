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
            VoteMessage msg = VoteMessage.readFrom(i, type);
            if(!msg.getType().equals("HEARTBEAT")){
                System.out.println(nodeID + " received: " + msg);
            }
            if(msg.getType().equals("REQUEST_VOTE")){  //If it's a request for their vote, it'll return them a message back either granting or refusing their request
                boolean granted = nodeState.handleVoteRequest(msg.getTerm(),msg.getFrom());
                new VoteMessage("VOTE", nodeState.getCurrentTerm(), nodeID, granted).writeTo(o);
            }
            if(msg.getType().equals("HEARTBEAT")){
                nodeState.handleHeartBeat(msg.getTerm(), msg.getFrom());
            }
        }
        
        catch (IOException  ex){
            ex.printStackTrace();   
        }
    }
}