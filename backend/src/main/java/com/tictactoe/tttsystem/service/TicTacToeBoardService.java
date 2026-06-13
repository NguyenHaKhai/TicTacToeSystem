package com.tictactoe.tttsystem.service;

public class TicTacToeBoardService {
    private 

    public List<Node> getAllNodes() {
        return nodeRepository.findAll();
    }

    public Node getNodeById(String id) {

        return nodeRepository
                .findById(id)
                .orElse(null);
    }
}
