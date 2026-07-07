package org.stevan.holycodetask.dao;

import org.stevan.holycodetask.model.Release;
import org.stevan.holycodetask.model.Status;

import java.util.List;
import java.util.Optional;

public interface ReleaseDao {

    List<Release> findByFilters(Status status, String name);

    Optional<Release> findById(Long id);

    Release insert(Release release);

    void update(Release release);

    boolean existsById(Long id);

    void deleteById(Long id);

    long count();

    void deleteAll();
}
