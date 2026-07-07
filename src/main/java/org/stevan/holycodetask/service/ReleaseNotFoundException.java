package org.stevan.holycodetask.service;

public class ReleaseNotFoundException extends RuntimeException {

    public ReleaseNotFoundException(Long id) {
        super("Release with id " + id + " not found!");
    }
}
