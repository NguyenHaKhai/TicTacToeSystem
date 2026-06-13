package com.tictactoe.tttsystem.service;

import java.util.List;

import com.tictactoe.tttsystem.model.GameInfo;
import com.tictactoe.tttsystem.persistence.InfoRepository;

public class TicTacToeInfoService {
    private InfoRepository infoRepository;

    public List<GameInfo> getAllNodes() {
        return infoRepository.findAll();
    }

    public GameInfo getNodeById(String id) {

        return infoRepository
                .findById(id)
                .orElse(null);
    }
}
