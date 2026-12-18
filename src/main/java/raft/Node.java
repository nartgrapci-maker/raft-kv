package raft;
import java.io.IOException;
import java.net.ServerSocket;          // BufferedReader, InputStreamReader, PrintWriter
import java.net.Socket;         // ServerSocket, Socket
import java.util.HashMap;        // Map, HashMap, Scanner
import java.util.Scanner; // ExecutorService, Executors
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;

import raft.messages.VoteMessage;


public class Node{
    public static NodeState start(int nodeID){
        Scanner scan = new Scanner(System.in);

        HashMap<Integer, Integer> portValues = new HashMap<>();
        portValues.put(1,8000);
        portValues.put(2,8001);
        portValues.put(3,8002); // Putting the Port Values in the map 
        int LOCALPORT = (int)portValues.get(nodeID);


        NodeState nodeState = new NodeState(nodeID, portValues.size());


        ServerTask ServerTask = new ServerTask(nodeID, LOCALPORT, nodeState);
        Thread ServerThread = new Thread(ServerTask);
        ServerThread.start();

        HeartBeatTask HeartBeatTask = new HeartBeatTask(portValues, nodeID, nodeState);
        Thread HeartBeatThread = new Thread(HeartBeatTask);
        HeartBeatThread.start();

        ElectionTimerTask electionTimer = new ElectionTimerTask(nodeState,nodeID, portValues);
        Thread ElectionTimerThread = new Thread(electionTimer);
        ElectionTimerThread.start();

        AcceptCommandTask acceptCommand = new AcceptCommandTask(nodeState, scan);
        Thread CommandThread = new Thread(acceptCommand);
        CommandThread.start();

        return nodeState;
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
                    MessageHandler task = new MessageHandler(socket, nodeID, nodeState);
                    pool.execute(task);
                }
            }
            catch(IOException ex){
                ex.printStackTrace();
            }
        }
    }

//-----------------------------------//

    public static class HeartBeatTask implements Runnable{ //HeatBeat Handler for the Leader
    private final HashMap<Integer,Integer> portValues;
    private final int nodeID;
    private final NodeState nodeState;

    public HeartBeatTask(HashMap<Integer,Integer> portValues, int nodeID, NodeState nodeState){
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
                        pool.execute(new MessageSender(nodeState.buildAppendedEntries(i), portValues.get(i), nodeID, nodeState));}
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
            long timeout = ThreadLocalRandom.current().nextLong(1500, 3001);    //Picks a timeout for the thread between 1500 and 3000. Neet.
            ExecutorService pool = Executors.newCachedThreadPool();
            while (true) {
                try{Thread.sleep(100);}
                catch(Exception ex)
                {ex.printStackTrace();}
                
                if(nodeState.getRole() == NodeState.Role.LEADER) continue;
                
                if(System.currentTimeMillis() - nodeState.getLastReset() > timeout){
                    int term = nodeState.becomeCandidate();
                    VoteMessage msg = new VoteMessage("REQUEST_VOTE", term, nodeID, false, nodeState.getLastLogIndex() ,nodeState.getLastLogTerm());
                    for(int i=1; i<=portValues.size(); i++){
                        if(i==nodeID) continue;
                        pool.execute(new MessageSender(msg, (int)portValues.get(i), nodeID, nodeState));
                    }

                    System.out.println(nodeID + " timeout, starting election for term " + term);
                    timeout = ThreadLocalRandom.current().nextLong(1500,3001);
                }
            }
            
        }
    }

    //------------------------------------------------------------------//
    public static class AcceptCommandTask implements Runnable{
        private final NodeState nodeState;
        private final Scanner scan;

        public AcceptCommandTask(NodeState nodeState,Scanner scan){
            this.scan = scan;
            this.nodeState = nodeState;
        }
        @Override
        public void run(){
            while(true){
                String command = scan.nextLine();
                if(command.isBlank()) continue;

                String[] parts = command.trim().split(" ");
                if(parts.length == 2 && parts[0].equals("GET")){
                    System.out.println(nodeState.getValue(parts[1]));
                    continue;
                }
                if(parts.length != 3 || !parts[0].equals("SET")){
                    System.out.println("usage: SET <key> <value> | GET <key>");
                    continue;
                }

                boolean response = nodeState.AppendCommand(command);

                if(response) System.out.println("Command successfully appended.");
                else System.out.println("not the leader, command rejected");
            }
        }
    }
}