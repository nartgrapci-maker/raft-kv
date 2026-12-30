package raft;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StatusController {
    private final NodeState nodeState;
    public StatusController(NodeState nodeState){
        this.nodeState=nodeState;
    }
    @GetMapping("/status")
    public NodeStatus status(){
        return nodeState.getStatus();
    }
}
