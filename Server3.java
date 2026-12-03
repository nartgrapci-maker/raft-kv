import java.io.*;          // BufferedReader, InputStreamReader, PrintWriter
import java.net.*;         // ServerSocket, Socket
import java.util.*;        // Map, HashMap, Scanner
import java.util.concurrent.*; // ExecutorService, Executors


public class Server3{
    public static void main(String[] args){
        Scanner scan = new Scanner(System.in);
        Integer nodeID = scan.nextInt();
        scan.close();

        HashMap<Integer, Integer> portValues = new HashMap<>();
        portValues.put(1,8000);
        portValues.put(2,8001);
        portValues.put(3,8002); // Putting the Port Values in the map 
        int LOCALPORT = (int)portValues.get(nodeID);


        NodeState nodeState = new NodeState(nodeID, portValues.size());

        /*Since we want a Server+Client kind of Server/Computer,
        the best way to do it is just to make 2 seperate threads. 
        1 per client and 1 per server */

        ServerTask serverTask = new ServerTask(nodeID, LOCALPORT, nodeState);
        Thread ServerThread = new Thread(serverTask);
        ServerThread.start();

        ClientTask clientTask = new ClientTask(portValues, nodeID, nodeState);
        Thread ClientThread = new Thread(clientTask);
        ClientThread.start();

        ElectionTimerTask electionTimer = new ElectionTimerTask(nodeState,nodeID, portValues);
        Thread ElectionTimerThread = new Thread(electionTimer);
        ElectionTimerThread.start();
    }

//--------------------------------------//

    public static class ServerTask implements Runnable{ //SERVER CODE
        private final int nodeID;
        private final int LOCALPORT;
        private final NodeState nodeState;

        public ServerTask(int nodeID, int LOCALPORT, NodeState nodeState){
            this.nodeID = nodeID;
            this.LOCALPORT = LOCALPORT;
            this.nodeState = nodeState;
        }
        @Override
        public void run(){
            try(ServerSocket server = new ServerSocket(LOCALPORT)){
                ExecutorService pool = Executors.newCachedThreadPool();
                while(true){
                    Socket socket = server.accept();
                    PrintingTask task = new PrintingTask(socket, nodeID, nodeState);
                    pool.execute(task);
                }
            }
            catch(IOException ex){
                ex.printStackTrace();
            }
        }
    }

//-----------------------------------//

    public static class ClientTask implements Runnable{ //CLIENT CODE
    private final HashMap<Integer,Integer> portValues;
    private final int nodeID;
    private final NodeState nodeState;

    public ClientTask(HashMap<Integer,Integer> portValues, int nodeID, NodeState nodeState){
        this.portValues = portValues;
        this.nodeID = nodeID;
        this.nodeState = nodeState;
    }

    @Override
    public void run(){
        ExecutorService pool = Executors.newCachedThreadPool();
        while (true) {
            try {Thread.sleep(1000);} 
            catch (Exception ex) {
            ex.printStackTrace();
            }
            if(nodeState.getRole() != NodeState.Role.LEADER) continue; 
                for (int i = 1; i<=portValues.size(); i++){
                    if(i==nodeID) continue;
                        pool.execute(new SendTask(new Message("HEARTBEAT", nodeState.getCurrentTerm(), nodeID, false), portValues.get(i), nodeID, nodeState));}
                }
        }
    }



    //-------------------------------------------------//

    public static class ElectionTimerTask implements Runnable{ //ElectionTimerTask
        private final NodeState nodeState;
        private final int nodeID;
        private final HashMap<Integer,Integer> portValues;

        public ElectionTimerTask(NodeState nodeState, int nodeID, HashMap<Integer,Integer> portValues){
            this.nodeState = nodeState;
            this.nodeID = nodeID;
            this.portValues = portValues;
        }

        @Override
        public void run(){
            long timeout = ThreadLocalRandom.current().nextLong(1500, 3001);
            ExecutorService pool = Executors.newCachedThreadPool(); //Picks a timeout for the thread between 1500 and 3000. Neet.
            while (true) {
                try{Thread.sleep(100);}
                catch(Exception ex)
                {ex.printStackTrace();}
                
                if(nodeState.getRole() == NodeState.Role.LEADER) continue;
                
                if(System.currentTimeMillis() - nodeState.getLastReset() > timeout){
                    int term = nodeState.becomeCandidate();
                    Message msg = new Message("REQUEST_VOTE", term, nodeID, false);
                    for(int i=1; i<=portValues.size(); i++){
                        if(i==nodeID) continue;
                        pool.execute(new SendTask(msg, (int)portValues.get(i), nodeID, nodeState));
                    }

                    System.out.println(nodeID + " timeout, starting election for term " + term);
                    timeout = ThreadLocalRandom.current().nextLong(1500,3001);
                }
            }
            
        }
}}