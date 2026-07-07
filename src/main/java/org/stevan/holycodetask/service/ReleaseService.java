package org.stevan.holycodetask.service;

import org.stevan.holycodetask.dto.ReleaseRequest;
import org.stevan.holycodetask.model.Release;
import org.stevan.holycodetask.model.Status;

import java.util.List;

public interface ReleaseService {

    List<Release> list(Status status, String name);

    Release getById(Long id);

    Release create(ReleaseRequest request);

    Release update(Long id, ReleaseRequest request);

    void delete(Long id);
}
