package cinematicarrival.client.render;

import java.util.EnumSet;

/** Continuity of the four exposed surfaces at takeoff and landing of each sheet. */
public final class BookSequenceRegression {
    public static void main(String[] args) {
        var initial = BookSequence.at(0, 0);
        var middle = BookSequence.at(1, 0);
        var end = BookSequence.at(1, 1);
        checkTurn(initial, BookSequence.at(0.00001f, 0), BookSequence.at(0.99999f, 0), middle);
        checkTurn(middle, BookSequence.at(1, 0.00001f), BookSequence.at(1, 0.99999f), end);
        var pages = EnumSet.of(initial.left(), initial.right(), middle.left(), middle.right(), end.left(), end.right());
        require(pages.size() == 6, "Every printed page has a different illustration");
        require(end.right() == BookSequence.Page.WORLD, "Camera must enter the final world illustration");
        for (int i = 1; i < 100; i++) {
            require(BookSequence.at(i / 100f, 0) == BookSequence.FRAMES.get(1), "Stable first sheet during its flight");
            require(BookSequence.at(1, i / 100f) == BookSequence.FRAMES.get(3), "Stable second sheet during its flight");
        }
        System.out.println("Book sequence regression passed: six unique pages, both sheet faces continuous at takeoff and landing.");
    }

    private static void checkTurn(BookSequence.Frame before, BookSequence.Frame takeoff,
                                  BookSequence.Frame landing, BookSequence.Frame after) {
        require(before.right() == takeoff.front(), "Outgoing right picture travels on the front of the sheet");
        require(before.left() == takeoff.left(), "Old left page stays beneath the sheet");
        require(takeoff.right() == after.right(), "The next right page is revealed beneath the travelling sheet");
        require(landing.back() == after.left(), "Sheet reverse remains as the new left page on landing");
        require(before.right() != after.right() && before.left() != after.left(), "Both pictures advance");
    }

    private static void require(boolean condition, String why) {
        if (!condition) throw new AssertionError(why);
    }
}
