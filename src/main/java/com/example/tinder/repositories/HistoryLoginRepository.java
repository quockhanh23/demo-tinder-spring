package com.example.tinder.repositories;

import com.example.tinder.models.HistoryLogin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HistoryLoginRepository extends JpaRepository<HistoryLogin, Long> {
}
