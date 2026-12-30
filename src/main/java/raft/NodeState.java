package raft;
import java.util.ArrayList;
import java.util.HashMap; //Hashmap, Arraylist
import java.util.List;

import raft.messages.AppendEntriesMessage;
import raft.messages.AppendReplyMessage;

public class NodeState{
    public enum Role {FOLLOWER, CANDIDATE, LEADER};
    private Role role;
    private int currentTerm;
    private Integer votedFor;
    private long lastReset;
    private int votesReceived;
    private final int nodeID;
    private final int ClusterSize; 
    private int leaderID;
    private int lastApplied = 0;
    
    public NodeState(int nodeID, int ClusterSize){
        role = Role.FOLLOWER;
        currentTerm = 0;
        votedFor = null; 
        lastReset = System.currentTimeMillis();
        this.nodeID = nodeID;
        this.ClusterSize = ClusterSize;

        log.add(new LogEntry(0,null)); // it's a cool little trick, a dummy at index 0 so the real entries can start from 1
    }

//----------------------------------------------//

    public synchronized  void becomeFollower(int newTerm){
    if(newTerm > currentTerm){
        currentTerm = newTerm;
        votedFor = null;
    }
    role = Role.FOLLOWER;
    }

    public synchronized void becomeLeader(){
        for(int i=1; i<=ClusterSize;i++){
            if(i==nodeID) continue;
            nextIndex.put(i,log.size());
            matchIndex.put(i,0);
        }
        role = Role.LEADER;
    }

    public synchronized int becomeCandidate(){
        currentTerm++;
        votedFor = nodeID;
        role = Role.CANDIDATE;
        votesReceived = 1;
        resetElectionTimer();

        return currentTerm;
    }

    public synchronized void resetElectionTimer(){
        lastReset = System.currentTimeMillis();
    }

    public synchronized boolean handleVoteRequest(int candidateTerm, int candidateID, int lastLogIndex, int lastLogTerm){
        int myLastIndex = getLastLogIndex();
        int myLastTerm = getLastLogTerm();
        if(candidateTerm<currentTerm) return false; //OUTDATED CANDIDATE TERM CASE
        if(candidateTerm>currentTerm) becomeFollower(candidateTerm); //NEW TERM CASE
        if(!(lastLogTerm > myLastTerm || (lastLogTerm == myLastTerm && lastLogIndex >= myLastIndex))){
            System.out.println(nodeID + " refused vote for " + candidateID + ": its log is behind mine");
             return false;
        }
        if(votedFor == null || votedFor == candidateID){ //if the node hasn't voted for anyone or has already voted for the Candidate then just return true
            votedFor = candidateID;
            resetElectionTimer();
            return true;
        }
        if(votedFor != candidateID) return false;


        else return false;
    }

    public synchronized void handleVoteReply(int replyTerm, boolean granted){
        if(replyTerm>currentTerm){  //If it's in an outdated term, it would become a follower
            becomeFollower(replyTerm);
            return;
        } 
        if(role != Role.CANDIDATE || replyTerm!=currentTerm){ //If it's not a candidate or it's term is not the same as the reply's term then just do nothing
            return;
        }

        if(granted==true) votesReceived++; // increase your votes Received count
        if(votesReceived>ClusterSize/2){ //Become leader if you have more that half the votes
            becomeLeader();
            System.out.println("[Node " + nodeID + "] became LEADER for term " + currentTerm);
        } 
    }

//--------------------------------------------------------------------//   

    public synchronized Role getRole(){
        return role;
    }

    public synchronized int getCurrentTerm(){
        return currentTerm;
    }

    public synchronized Integer getVote(){
        return votedFor;
    }

    public synchronized long getLastReset(){
        return lastReset;
    }


//---------------------------------------------------------------------//

private final ArrayList<LogEntry> log = new ArrayList<>();
private int commitIndex; //We'll count from 1
private HashMap<Integer,Integer> nextIndex = new HashMap<>(); //Only the leader uses it so it can give the next entry which it think it should give to the follower (it's a guess by the leader)
private HashMap<Integer,Integer> matchIndex = new HashMap<>(); //this comes from the reply, to let the leader know how many of the entries (that the leader sent) it wrote on its own log.
private final HashMap<String,String> kvStore = new HashMap<>();



    public synchronized boolean AppendCommand(String command){
        if(role != Role.LEADER){
            return false;
        }
        log.add(new LogEntry(currentTerm, command));
        System.out.println(nodeID + " appended " + command + " at index " + (log.size()-1) + "(term: " + currentTerm +" )");
        return true;
    }



    public synchronized int handleAppendEntries(AppendEntriesMessage msg){
        if(msg.getTerm() < currentTerm){
            return -1;
        }
        if(msg.getTerm() == currentTerm && role == Role.LEADER){
            return -1;
        }
        if(this.leaderID != msg.getFrom() || msg.getTerm() > currentTerm){
            System.out.println(nodeID + " following Leader "+ msg.getFrom() + " (term " + msg.getTerm() + ")");
        }
        this.leaderID = msg.getFrom();
        becomeFollower(msg.getTerm());
        resetElectionTimer();

        if(msg.getPrevLogIndex() > log.size() - 1) return -1;
        if(log.get(msg.getPrevLogIndex()).term() != msg.getPrevLogTerm()) return -1;

        List<LogEntry> entries = msg.getEntries();

        for(int k=0;k<entries.size();k++){
            int position = msg.getPrevLogIndex() + 1 + k; // when we add the entries, we added into this position
            LogEntry newEntry = entries.get(k);

            if(position < log.size()){ // I already have something there
                if(log.get(position).term() == newEntry.term()) continue;  // same entry then just skip
                log.subList(position, log.size()).clear(); // conflict then just delete it and everything after
            }
            log.add(newEntry); // add to the end
        }

        int lastNew = msg.getPrevLogIndex() + entries.size();
        if(msg.getLeaderCommit() > commitIndex){
            commitIndex = Math.min(msg.getLeaderCommit(), lastNew);
            applyCommitted();
        }
        
        return lastNew;

    }

    public synchronized void handleAppendReply(AppendReplyMessage reply){
        if(reply.getTerm() > currentTerm){
            becomeFollower(reply.getTerm());
            return;
        }

        if(role != Role.LEADER) return;

        if(reply.getSuccess())
        {
            matchIndex.put(reply.getFrom(), reply.getMatchIndex());
            nextIndex.put(reply.getFrom(), (reply.getMatchIndex() + 1));
            updateCommitIndex();
        }
        
        else{
            int peer = reply.getFrom();
            int next = nextIndex.get(peer);
            if(next>1){
                nextIndex.put(peer, next-1);
            }
        }
    }

    public synchronized AppendEntriesMessage buildAppendedEntries(int peerID){
        int next = nextIndex.get(peerID);
        int prevLogIndex = next-1;
        int prevLogTerm = (log.get(prevLogIndex)).term();
        return new AppendEntriesMessage(currentTerm, nodeID, prevLogIndex, prevLogTerm, log.subList(next, log.size()), commitIndex);
    }

    public void updateCommitIndex(){
        for(int n = log.size()-1; n>commitIndex; n--){
            int count = 1;
            for(Integer i: matchIndex.values()){
                if(i>=n) count++;
            }
            if(count > ClusterSize/2 && (log.get(n)).term() == currentTerm){
                commitIndex = n;
                applyCommitted();
                System.out.println("commitIndex -> " + n);
                break;
            } 
        } 
    }

    public void applyCommitted(){
        while(lastApplied < commitIndex){
            lastApplied++;
            String command = (log.get(lastApplied)).command();
            String[] parts = command.split(" ");
            kvStore.put(parts[1], parts[2]);
            System.out.println(nodeID + " applied " + command + " (index " + lastApplied + ")");
        }
    }

    public synchronized String getValue(String key){
        return kvStore.get(key);
    }

    public synchronized int getLastLogIndex(){
        return log.size()-1;
    }

    public synchronized int getLastLogTerm(){
        return (log.get(getLastLogIndex())).term();
    }

    //------SpringBoot-------//

    public synchronized NodeStatus getStatus(){
        return new NodeStatus(nodeID, role.name(), currentTerm, role==Role.LEADER?nodeID:leaderID, commitIndex);
    }
}