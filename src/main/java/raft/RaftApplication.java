package raft;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class RaftApplication {
    public static void main(String[] args) {
        SpringApplication.run(RaftApplication.class, args);
    } 

    @Bean
    public NodeState nodeState(@Value("${node.id}") int nodeID){
        return Node.start(nodeID);
    }
}
