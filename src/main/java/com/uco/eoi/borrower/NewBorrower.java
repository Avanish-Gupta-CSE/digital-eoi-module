package com.uco.eoi.borrower;

/** What the maker types to add a borrower. */
public record NewBorrower(String name, String address, String constitution, String mainActivity,
        String consortiumName) {
}
