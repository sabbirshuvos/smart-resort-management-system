package com.srms.room.service;

import com.srms.common.exception.BusinessRuleException;

public class DuplicateRoomNumberException extends BusinessRuleException {

    public DuplicateRoomNumberException(String roomNumber) {
        super("Room number " + roomNumber + " is already in use.");
    }
}
