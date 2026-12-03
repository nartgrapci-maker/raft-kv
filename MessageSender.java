import java.io.*; // BufferedReader, InputStreamReader, PrintWriter
import java.net.*; // ServerSocket, Socket

public class MessageSender implements Runnable{ 
    private final int PORT;
    private final Message msg;
    private final int nodeID;
    private final NodeState nodeState;

    public MessageSender(Message msg, int PORT, int nodeID, NodeState nodeState){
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
            if(msg.getType().equals("REQUEST_VOTE")){
                socket.setSoTimeout(1000);
                Message reply = Message.readFrom(i);
                System.out.println(nodeID + " got " + reply);
                nodeState.handleVoteReply(reply.getTerm(),reply.getGranted());
            }
        }
        catch(IOException ex){}
    }
    
}
