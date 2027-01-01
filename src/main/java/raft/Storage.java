package raft;

import java.nio.file.Files; 
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.io.*;
import java.util.List;
import java.util.ArrayList;

public class Storage {
    private final Path statePath;
    private final Path logPath; //logPath and statePath are necessary paths where we'll be keeping the reading and writing from the storage
    private final RandomAccessFile logFile;
    private final List<Long> offsets = new ArrayList<>();


    public Storage(int nodeID) throws IOException{
        Path folder = Path.of("data", "node-" + nodeID);
        Files.createDirectories(folder);
        statePath = folder.resolve("state.bin");
        logPath = folder.resolve("log.bin");

        logFile = new RandomAccessFile(logPath.toFile(), "rw");
        offsets.add(0L);
    }

    public void saveState(int term, Integer votedFor) throws IOException{
        Path tmp = statePath.resolveSibling("state.tmp");
        
        try(FileOutputStream fos = new FileOutputStream(tmp.toFile());
            DataOutputStream out = new DataOutputStream(fos)){
                out.writeInt(term);
                out.writeInt(votedFor!=null?votedFor:-1);
                out.flush();
                fos.getFD().sync();
            }
    
            Files.move(tmp, statePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        }

    public PersistedState loadState() throws IOException{
        if(!Files.exists(statePath)){
            return new PersistedState(0,null);
        }
        
        try(FileInputStream fis = new FileInputStream(statePath.toFile());
            DataInputStream in = new DataInputStream(fis)){
                int term = in.readInt();
                int raw = in.readInt();
                Integer votedFor = (raw==-1)?null:raw;
                 return new PersistedState(term, votedFor);
            }
    }

    public void appendEntry(LogEntry entry) throws IOException{
        long startPosition = logFile.length();
        offsets.add(startPosition);

        logFile.seek(startPosition);
        logFile.writeInt(entry.term());
        logFile.writeUTF(entry.command());
        logFile.getFD().sync();
    }

    public void truncateFrom(int index) throws IOException{
        logFile.setLength(offsets.get(index));
        offsets.subList(index, offsets.size()).clear();
        logFile.getFD().sync();
    }

    public List<LogEntry> loadLog() throws IOException{
        List<LogEntry> entries = new ArrayList<>();
        logFile.seek(0);
        while (logFile.getFilePointer() < logFile.length()) {
            long start = logFile.getFilePointer();
            try {
                int term = logFile.readInt();
                String command = logFile.readUTF();
                offsets.add(start);
                entries.add(new LogEntry(term, command));
            } 
            catch (EOFException e) {
            logFile.setLength(start);
            break;
            }
        }
    return entries;
    }
}
