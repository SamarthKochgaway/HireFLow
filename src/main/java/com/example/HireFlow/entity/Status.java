package com.example.HireFlow.entity;

import java.util.Arrays;
import java.util.List;

public enum Status {
    APPLIED,
    INTERVIEW,
    OFFER,
    ACCEPTED,
    REJECTED,
    CLOSED;

    // All statuses this one is allowed to move to, based on canMoveto().
    // Sent to the frontend so it only offers valid transitions.
    public List<Status> allowedNext() {
        return Arrays.stream(values()).filter(this::canMoveto).toList();
    }

    public boolean canMoveto(Status next){

        return switch(this){

           case APPLIED -> next==INTERVIEW||next==REJECTED||next==CLOSED;
            case INTERVIEW -> next==OFFER||next==REJECTED||next==CLOSED;
            case OFFER -> next==ACCEPTED||next==REJECTED||next==CLOSED;
            case ACCEPTED, REJECTED , CLOSED -> false;
        };


    }

}
