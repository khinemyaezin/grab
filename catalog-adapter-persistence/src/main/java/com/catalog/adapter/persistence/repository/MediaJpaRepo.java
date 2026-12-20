package com.catalog.adapter.persistence.repository;

import com.catalog.adapter.persistence.entity.MediaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface MediaJpaRepo extends JpaRepository<MediaEntity, Long> {
    List<MediaEntity> findByUuidIn(Collection<String> uuids);

    List<MediaEntity> findByStorageKeyIn(Collection<String> storageKeys);
}
