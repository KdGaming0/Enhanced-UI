package com.github.kdgaming0.enhancedui.widget;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

class UiSegmentedControlTest {

    private static void check(int width, int[] textWidths, int... edges) {
        assertArrayEquals(edges, UiSegmentedControl.edges(textWidths, width));
    }

    @Test
    void segmentsShareTheSpaceLeftOver() {
        check(100, new int[] {10, 30}, 0, 40, 100);
        check(100, new int[] {7, 8, 9}, 0, 32, 65, 100);
    }

    @Test
    void onlyLongTextsAreCutIfThereIsNotEnoughSpace() {
        check(150, new int[] {12, 160}, 0, 16, 150);
        check(150, new int[] {18, 18, 170}, 0, 22, 44, 150);
        check(150, new int[] {170, 18, 170}, 0, 64, 86, 150);
    }

    @Test
    void segmentsAreEquallyWideIfAllTextsAreTooLong() {
        check(100, new int[] {200, 300, 400}, 0, 33, 66, 100);
    }
}
