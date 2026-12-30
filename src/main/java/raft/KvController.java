package raft;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

@RestController
public class KvController {
    private final NodeState nodeState;
    public KvController(NodeState nodeState){
        this.nodeState=nodeState;
    } 

    @GetMapping("/kv/{key}")
    public ResponseEntity<String> getKV(@PathVariable String key){
        String value = nodeState.getValue(key);
        if(value==null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(value);
    }

    @PutMapping("/kv/{key}")
    public ResponseEntity<String> putKV(@PathVariable String key, @RequestBody String value){
        if(key.contains(" ")||value.contains(" ")) return ResponseEntity.badRequest().body("no spaces allowed");
        if(nodeState.AppendCommand("SET "+ key + " " + value)) return ResponseEntity.ok("appended");
        else return ResponseEntity.status(409).body("not the leader, try node " + nodeState.getStatus().leaderId());
    }

}

