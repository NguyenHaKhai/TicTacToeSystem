package com.tictactoe.tttsystem.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.Optional;

import com.tictactoe.tttsystem.model.GameInfo;

import jakarta.persistence.LockModeType;

@Repository
public interface InfoRepository extends JpaRepository<GameInfo, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM GameInfo g WHERE g.id = :id")
    Optional<GameInfo> findByIdWithLock(String id);
}
