package com.uco.eoi.borrower;

/** A borrower of the branch whose report for the quarter has not been started. */
public record NotStarted(long borrowerId, String name, String consortiumName) {
}
