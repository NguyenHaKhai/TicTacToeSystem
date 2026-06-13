package com.tictactoe.tttsystem.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.tictactoe.tttsystem.model.GameInfo;
import com.tictactoe.tttsystem.persistence.InfoRepository;

@Service
public class TicTacToeInfoService {
    private final InfoRepository infoRepository;

    public TicTacToeInfoService(InfoRepository infoRepository) {
        this.infoRepository = infoRepository;
    }

    public List<GameInfo> getAllNodes() {
        return infoRepository.findAll();
    }

    public GameInfo getNodeById(String id) {

        return infoRepository
                .findById(id)
                .orElse(null);
    }
}
