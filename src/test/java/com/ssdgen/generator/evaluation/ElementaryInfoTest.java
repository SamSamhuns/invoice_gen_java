package com.ssdgen.generator.evaluation;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The order of the words of the evaluation: by row, then by column. */
public class ElementaryInfoTest {

    @Test
    public void wordsOnOneRowAreInTheOrderOfTheirColumns() {
        // Rows of more than 127 pixels give two Integer objects for one value. Before the fix, compareTo compared the
        // objects with ==, and two words on the row 1000 were equal.
        assertTrue(new ElementaryInfo(5, 1000, "a").compareTo(new ElementaryInfo(7, 1000, "b")) < 0);
        assertTrue(new ElementaryInfo(9, 999, "a").compareTo(new ElementaryInfo(7, 1000, "b")) < 0);
        assertEquals(0, new ElementaryInfo(7, 1000, "a").compareTo(new ElementaryInfo(7, 1000, "b")));
    }
}
