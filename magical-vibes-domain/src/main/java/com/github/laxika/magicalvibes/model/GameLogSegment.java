package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.Objects;
import java.util.UUID;

/** One part of a {@link GameLogEntry}: fixed text or a card. */
public sealed interface GameLogSegment permits GameLogSegment.Text, GameLogSegment.CardSegment {

    /**
     * Fixed text, the same for every player.
     *
     * @param value the text
     */
    record Text(String value) implements GameLogSegment {
        public Text {
            Objects.requireNonNull(value);
        }
    }

    /**
     * A card, kept as a {@link GameText.ObjectRef} so the line reads differently to different players: a player in
     * the reference's {@code mayLook} is sent the card itself, everybody else its public label (CR 708.5, 406.3).
     *
     * <p>A segment built from a card alone may be looked at by every player. {@code GameLogService.append} narrows it,
     * while the card's spell, permanent or face-down exile still exists, to who may look at that object then
     * ({@code FaceDownVisibility.ref(GameData, Card)}); the line keeps that visibility afterwards.
     *
     * @param ref the card, its labels and who may look at it; its card is never null
     */
    record CardSegment(GameText.ObjectRef ref) implements GameLogSegment {
        public CardSegment {
            Objects.requireNonNull(ref);
            Objects.requireNonNull(ref.card());
        }

        /** A segment for {@code card} that every player may look at, until the log narrows it. */
        public CardSegment(Card card) {
            this(GameText.ObjectRef.visible(Objects.requireNonNull(card)));
        }

        /** The real card. */
        public Card card() {
            return ref.card();
        }

        /**
         * Whether {@code viewerId}, or nobody in particular when null, is sent the card itself: they may look at it
         * and it has a name. A card with no name is described instead, since its printing would give away what it is
         * a copy of.
         */
        public boolean showsCardTo(UUID viewerId) {
            String name = card().getName();
            return ref.mayBeSeenBy(viewerId) && name != null && !name.isEmpty();
        }
    }

    static GameLogSegment text(String value) {
        return new Text(value);
    }

    static GameLogSegment card(Card card) {
        return new CardSegment(card);
    }
}
