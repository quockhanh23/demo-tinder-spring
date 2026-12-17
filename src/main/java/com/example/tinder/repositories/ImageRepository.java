package com.example.tinder.repositories;

import com.example.tinder.models.Image;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ImageRepository extends JpaRepository<Image, Long> {

    /** Ảnh đang hiển thị của user (status null là dữ liệu cũ; code cũ xoá ảnh bằng status "" nên không tính). */
    @Query("SELECT i FROM Image i WHERE i.idUser = :idUser AND (i.status IS NULL OR i.status = 'ACTIVE') ORDER BY i.id DESC")
    Page<Image> findAllByUser(@Param("idUser") Long idUser, Pageable pageable);
}
