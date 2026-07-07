package org.stevan.holycodetask.model;

public enum Status {

    CREATED("Created"),
    IN_DEVELOPMENT("In Development"),
    ON_DEV("On DEV"),
    QA_DONE_ON_DEV("QA done on DEV"),
    ON_STAGING("On staging"),
    QA_DONE_ON_STAGING("QA done on staging"),
    ON_PROD("On PROD"),
    DONE("Done");

    private final String label;

    Status(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
