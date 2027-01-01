package raft;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.io.*;

public class Storage {
    private final Path statePath;
    private final Path logPath;

    public Storage(int nodeID) throws IOException{
        Path folder = Path.of("data", "node-" + nodeID);
        Files.createDirectories(folder);
        statePath = folder.resolve("state.bin");
        logPath = folder.resolve("log.bin");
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
}
