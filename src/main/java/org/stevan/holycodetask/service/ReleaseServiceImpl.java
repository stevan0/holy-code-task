package org.stevan.holycodetask.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.stevan.holycodetask.dao.ReleaseDao;
import org.stevan.holycodetask.dto.ReleaseRequest;
import org.stevan.holycodetask.model.Release;
import org.stevan.holycodetask.model.Status;
import org.stevan.holycodetask.validation.Validator;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReleaseServiceImpl implements ReleaseService {

    private final ReleaseDao dao;
    private final Validator<ReleaseRequest> requestValidator;

    public ReleaseServiceImpl(ReleaseDao dao, Validator<ReleaseRequest> requestValidator) {
        this.dao = dao;
        this.requestValidator = requestValidator;
    }

    @Override
    public List<Release> list(Status status, String name) {
        return dao.findByFilters(status, name);
    }

    @Override
    public Release getById(Long id) {
        return dao.findById(id)
                .orElseThrow(() -> new ReleaseNotFoundException(id));
    }

    @Override
    @Transactional
    public Release create(ReleaseRequest request) {
        requestValidator.validateAndThrow(request);
        Release release = new Release(
                null,
                request.name(),
                request.description(),
                request.status(),
                request.releaseDate(),
                null,
                null
        );
        Release result = dao.insert(release);
        return getById(result.id());
    }

    @Override
    @Transactional
    public Release update(Long id, ReleaseRequest request) {
        if (!dao.existsById(id)) {
            throw new ReleaseNotFoundException(id);
        }
        requestValidator.validateAndThrow(request);
        Release toUpdate = new Release(
                id,
                request.name(),
                request.description(),
                request.status(),
                request.releaseDate(),
                null,
                null
        );
        dao.update(toUpdate);
        return getById(id);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (!dao.existsById(id)) {
            throw new ReleaseNotFoundException(id);
        }
        dao.deleteById(id);
    }
}
