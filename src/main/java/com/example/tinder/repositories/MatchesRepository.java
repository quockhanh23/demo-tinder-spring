package com.example.tinder.repositories;

import com.example.tinder.models.Matches;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MatchesRepository extends JpaRepository<Matches, Long> {

    /** Kiểm tra 2 user đã match chưa (không phân biệt thứ tự). */
    @Query("SELECT COUNT(m) > 0 FROM Matches m WHERE (m.idUser1 = :a AND m.idUser2 = :b) OR (m.idUser1 = :b AND m.idUser2 = :a)")
    boolean existsMatch(@Param("a") Long a, @Param("b") Long b);

    /** Id của mọi người đang match với idUser. */
    @Query("SELECT CASE WHEN m.idUser1 = :idUser THEN m.idUser2 ELSE m.idUser1 END FROM Matches m " +
            "WHERE m.idUser1 = :idUser OR m.idUser2 = :idUser")
    List<Long> findMatchedUserIds(@Param("idUser") Long idUser);

    @Modifying
    @Query("DELETE FROM Matches m WHERE (m.idUser1 = :a AND m.idUser2 = :b) OR (m.idUser1 = :b AND m.idUser2 = :a)")
    int deleteMatch(@Param("a") Long a, @Param("b") Long b);
}
