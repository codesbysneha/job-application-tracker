package com.sneha.jobapplicationtracker.enums;

// RECORDED: the change happened while history tracking was running.
// BACKFILLED: a starting row created for applications that existed before
// history tracking. It only says what the status was at that point, never
// how the application got there.
public enum StatusChangeSource {
    RECORDED,
    BACKFILLED
}
