package com.tictactoe.tttsystem.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.tictactoe.tttsystem.model.GameInfo;

@Repository
public interface InfoRepository extends JpaRepository<GameInfo, String> {
    
}
