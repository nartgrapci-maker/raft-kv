import java.io.*; // BufferedReader, InputStreamReader, PrintWriter
import java.net.*; // ServerSocket, Socket

class PrintingTask implements Runnable{ 
    // Prints the word that it is sent. Cool
    private final Socket socket;
    private final int nodeID;
    private final NodeState nodeState;

    public PrintingTask(Socket socket, int nodeID, NodeState nodeState){
        this.socket = socket;
        this.nodeID = nodeID;
        this.nodeState = nodeState;
    }

    @Override
    public void run(){
        try(DataInputStream i = new DataInputStream(socket.getInputStream());
            DataOutputStream o = new DataOutputStream(socket.getOutputStream());){
            Message msg = Message.readFrom(i);
            if(!msg.getType().equals("HEARTBEAT")){
                System.out.println(nodeID + " recieved: " + msg);
            }
            if(msg.getType().equals("REQUEST_VOTE")){  //If it's a request for their vote, it'll return them a message back either granting or refusing their request
                boolean granted = nodeState.handleVoteRequest(msg.getTerm(),msg.getFrom());
                new Message("VOTE", nodeState.getCurrentTerm(), nodeID, granted).writeTo(o);
            }
            if(msg.getType().equals("HEARTBEAT")){
                nodeState.handleHeartBeat(msg.getTerm(),msg.getFrom());
            }
        }
        
        catch (IOException  ex){
            ex.printStackTrace();   
        }
    }
}

//---------------------------------//

class SendTask implements Runnable{ 
    // Sends the word or SIGNAL
    private final int PORT;
    private final Message msg;
    private final int nodeID;
    private final NodeState nodeState;

    public SendTask(Message msg, int PORT, int nodeID, NodeState nodeState){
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