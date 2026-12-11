package com.app.pdf.shared.enums;

public enum SizeStrategy {
    SMALLEST,   // match the smallest page across uploaded PDFs
    LARGEST,    // match the largest page across uploaded PDFs
    FIRST_PAGE, // match the first page of the first PDF
    CUSTOM      // use customWidth x customHeight (defaults to A4 if null)
}
