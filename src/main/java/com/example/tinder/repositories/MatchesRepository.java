package com.example.tinder.repositories;

import com.example.tinder.models.Matches;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface MatchesRepository extends JpaRepository<Matches, Long> {

    /** Kiểm tra 2 user đã match chưa (không phân biệt thứ tự). */
    @Query("SELECT COUNT(m) > 0 FROM Matches m WHERE (m.idUser1 = :a AND m.idUser2 = :b) OR (m.idUser1 = :b AND m.idUser2 = :a)")
    boolean existsMatch(@Param("a") Long a, @Param("b") Long b);

    @Modifying
    @Query("DELETE FROM Matches m WHERE (m.idUser1 = :a AND m.idUser2 = :b) OR (m.idUser1 = :b AND m.idUser2 = :a)")
    int deleteMatch(@Param("a") Long a, @Param("b") Long b);
}
