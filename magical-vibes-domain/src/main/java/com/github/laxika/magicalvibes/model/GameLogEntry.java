package com.github.laxika.magicalvibes.model;

import java.util.List;
import java.util.UUID;

/**
 * One line of the game log, which every player reads, rendered for each reader: a card segment names a face-down
 * object only to the players who could look at it when the line was written (CR 708.5, 406.3).
 *
 * @param segments the line's parts, in order
 */
public record GameLogEntry(List<GameLogSegment> segments) {

    public GameLogEntry {
        segments = List.copyOf(segments);
    }

    public static GameLogEntry text(String text) {
        return new GameLogEntry(List.of(GameLogSegment.text(text)));
    }

    /**
     * The text the card segment at {@code index} reads as for {@code viewerId}, or nobody in particular when null,
     * when they aren't sent the card itself ({@link GameLogSegment.CardSegment#showsCardTo}): its public label, or a
     * nameless card's description, capitalized where it begins a sentence.
     */
    public String cardTextFor(int index, UUID viewerId) {
        GameLogSegment.CardSegment segment = (GameLogSegment.CardSegment) segments.get(index);
        String text = segment.ref().renderFor(viewerId);
        return startsSentence(index) ? capitalized(text) : text;
    }

    /** This line as {@code viewerId}, or nobody in particular when null, reads it. */
    public String renderFor(UUID viewerId) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < segments.size(); i++) {
            switch (segments.get(i)) {
                case GameLogSegment.Text text -> sb.append(text.value());
                case GameLogSegment.CardSegment card -> sb.append(
                        card.showsCardTo(viewerId) ? card.ref().label() : cardTextFor(i, viewerId));
            }
        }
        return sb.toString();
    }

    /** This line as every player may read it ({@link #renderFor} for nobody in particular): no hidden card's name. */
    public String plainText() {
        return renderFor(null);
    }

    private boolean startsSentence(int index) {
        return index == 0
                || segments.get(index - 1) instanceof GameLogSegment.Text text && text.value().endsWith(". ");
    }

    private static String capitalized(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }
}
