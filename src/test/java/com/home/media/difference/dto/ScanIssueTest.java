package com.home.media.difference.dto;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScanIssueTest {
    private ScanIssue issue;

    @BeforeEach
    void setUp() {
        issue = new ScanIssue("root/folder", "Access denied");
    }

    @Test
    void retainsLocationAndFailureDescription() {
        assertEquals("root/folder", issue.path());
        assertEquals("Access denied", issue.message());
    }
}