import java.io.*; // BufferedReader, InputStreamReader, PrintWriter

public class Message{
    private final String type;
    private final int term;
    private final int from;
    private final boolean granted;

    public Message(String type, int term, Integer from, boolean granted){
        this.type = type;
        this.term = term;
        this.from = from;
        this.granted = granted;
    }

    public String getType(){
        return type;
    }

    public int getTerm(){
        return term;
    }

    public int getFrom(){
        return from;
    }

    public boolean getGranted(){
        return granted;
    }
//--------------------------------------------------//
    public void writeTo(DataOutputStream o) throws IOException { //This is a bit better than just always repeating write and read manually//
        o.writeUTF(type);
        o.writeInt(term);
        o.writeInt(from);
        o.writeBoolean(granted);
    }
    
    public static Message readFrom(DataInputStream i) throws IOException{
        String type = i.readUTF();
        int term = i.readInt();
        int from = i.readInt();
        boolean granted = i.readBoolean();
        
        return new Message(type,term,from,granted);
    }

    public String toString(){
        return type + " " + term + " " + from + " " + granted;
    }
}