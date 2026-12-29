package com.example.demo.entity;
public enum LeadStatus {
    // Existing Lead Status
    NEW,
    CONTACTED,
    QUALIFIED,
    FOLLOW_UP,
    PROPOSAL,
    WON,
    LOST,

    // Call Status
    CALL_PENDING,
    CALL_DONE,
    SORTED_OUT,

    // Callback & Follow-up
    CALLBACK_REQUESTED,
    CALLBACK_TODAY,
    CALLBACK_TOMORROW,
    CALLBACK_SCHEDULED,
    FOLLOW_UP_REQUIRED,

    // Customer Response
    INTERESTED,
    NOT_INTERESTED,
    MORE_INFORMATION_REQUIRED,
    DISCUSS_WITH_FAMILY,
    BRANCH_VISIT_REQUESTED,

    // Loan & Documents
    DOCUMENTS_REQUIRED,
    DOCUMENTS_PROMISED,
    LOAN_REQUIRED_LATER,
    ALREADY_TAKEN_LOAN,
    NOT_ELIGIBLE,

    // Call Connectivity
    NO_ANSWER,
    BUSY,
    SWITCHED_OFF,
    NOT_REACHABLE,
    CALL_REJECTED,

    // Number Issues
    WRONG_NUMBER,
    INVALID_NUMBER
}