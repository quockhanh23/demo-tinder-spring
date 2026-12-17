package com.example.tinder.repositories;

import com.example.tinder.models.DropHeartMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DropHeartRepository extends JpaRepository<DropHeartMessage, Long> {

    boolean existsByIdUserDropHeartAndIdUserReceive(Long idUserDropHeart, Long idUserReceive);
}
