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

        ConcurrentHashMap<Integer,Long> LastHeardValues = new ConcurrentHashMap<>();

        /*Since we want a Server+Client kind of Server/Computer,
         the best way to do it is just to make 2 seperate threads. 
         1 per client and 1 per server */

        ServerTask serverTask = new ServerTask(nodeID, LOCALPORT, LastHeardValues);
        Thread ServerThread = new Thread(serverTask);
        ServerThread.start();

        ClientTask clientTask = new ClientTask(portValues, nodeID);
        Thread ClientThread = new Thread(clientTask);
        ClientThread.start();

        DetectorTask detectorTask = new DetectorTask(nodeID, portValues, LastHeardValues);
        Thread DetectorThread = new Thread(detectorTask);
        DetectorThread.start();
    }

//--------------------------------------//

    public static class ServerTask implements Runnable{ //SERVER CODE
        private final int nodeID;
        private final int LOCALPORT;
        private ConcurrentHashMap<Integer,Long> LastHeardValues;

        public ServerTask(int nodeID, int LOCALPORT, ConcurrentHashMap<Integer,Long> LastHeardValues){
            this.nodeID = nodeID;
            this.LOCALPORT = LOCALPORT;
            this.LastHeardValues=LastHeardValues;
        }
        @Override
        public void run(){
            try(ServerSocket server = new ServerSocket(LOCALPORT)){
                ExecutorService pool = Executors.newCachedThreadPool();
                while(true){
                    Socket socket = server.accept();
                    PrintingTask task = new PrintingTask(socket, nodeID, LastHeardValues);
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

    public ClientTask(HashMap<Integer,Integer> portValues, int nodeID){
        this.portValues = portValues;
        this.nodeID = nodeID;
    }

    @Override
    public void run(){
        ExecutorService pool = Executors.newCachedThreadPool();
        while (true) { 
            for (int i = 1; i<=portValues.size(); i++){
                if(i==nodeID) continue;
                pool.execute(new SendTask(nodeID, portValues.get(i)));}
                try {
                    Thread.sleep(1000);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }
    }



    //-------------------------------------------------//

    public static class DetectorTask implements Runnable{ //DETECTOR CODE
        private final int nodeID;
        private HashMap<Integer,Integer> portValues;
        private ConcurrentHashMap<Integer, Long> LastHeardValues;
        
        public DetectorTask(int nodeID, HashMap<Integer,Integer> portValues, ConcurrentHashMap<Integer,Long> LastHeardValues){
            this.nodeID = nodeID;
            this.portValues = portValues;
            this.LastHeardValues = LastHeardValues;
        }

        @Override
        public void run(){
            HashMap<Integer,Boolean> status = new HashMap<>();
            while (true) { 
                long now = System.currentTimeMillis();
                for(int i=1; i<=portValues.size(); i++){ 
                    if(i==nodeID) continue;
                    Long heardValue = LastHeardValues.get(i);
                    if(heardValue==null) continue;
                    boolean alive = now - heardValue <= 3000;
                    Boolean previous = status.get(i);
                    if(previous == null || previous != alive){
                        System.out.println("Node:" + i + " is " + (alive ? "UP" : "DOWN" ));
                    }
                    status.put(i, alive);
                }
                try{Thread.sleep(500);}
                catch(InterruptedException ex){ex.printStackTrace();}
                /*/This took a while but finally got it working, I just had to first check if its alive, get the previous status and
                 then check if the previous status is different from the previous one, or if there was no previous one and its just starting
                 so you just say that it turned back UP if it was down and vice-versa. Cool. then you insert the new status/*/


            }
        }
    }
}