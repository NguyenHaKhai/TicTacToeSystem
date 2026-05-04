package com.tictactoe.TicTacToeSystem;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
public class TicTacToeSystemController {
    
    @GetMapping("/")
    public String Hello(){
        return "Hello World from Spring Boot!";
    }
}
