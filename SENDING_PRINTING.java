import java.io.*; // BufferedReader, InputStreamReader, PrintWriter
import java.net.*; // ServerSocket, Socket
import java.util.concurrent.*; // ConcurrentHashMap

class PrintingTask implements Runnable{ 
    // Prints the word that it is sent. Cool
    private final Socket socket;
    private final int nodeID;
    private ConcurrentHashMap<Integer,Long> LastHeardValues;

    public PrintingTask(Socket socket, int nodeID, ConcurrentHashMap<Integer,Long> LastHeardValues){
        this.socket = socket;
        this.nodeID = nodeID;
        this.LastHeardValues = LastHeardValues;
    }

    @Override
    public void run(){
        try(DataInputStream i = new DataInputStream(socket.getInputStream());){
            String Message = i.readUTF(); // Reads SIGNAL that was sent by the other server
            int SenderID = Integer.parseInt(Message.split("-")[1]);
            LastHeardValues.put(SenderID, System.currentTimeMillis());
        }
        
        catch (IOException | NumberFormatException ex){
            ex.printStackTrace();   
        }
    }
}

//---------------------------------//

class SendTask implements Runnable{ 
    // Sends the word or SIGNAL
    private final int nodeID;
    private final int PORT;

    public SendTask(int nodeID, int PORT){
        this.nodeID = nodeID;
        this.PORT = PORT;
    }

    @Override
    public void run(){
        try(Socket socket = new Socket();){
            socket.connect(new InetSocketAddress("localhost",PORT), 300);
            DataOutputStream o = new DataOutputStream(socket.getOutputStream());
            o.writeUTF("SIGNAL-" + nodeID); 
            /*/Basically writes the Signal with its nodeID intact. called the .connect method so that the node wouldn't try to connect multiple
            times with a dead node. So if it failed the connection can't be made and the IOException would fire./*/
        
        }
        catch(IOException ex){}
    }
    
}