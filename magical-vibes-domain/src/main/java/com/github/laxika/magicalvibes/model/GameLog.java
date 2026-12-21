package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.text.GameText;

import java.util.ArrayList;
import java.util.List;

public final class GameLog {

    private GameLog() {}

    public static GameLogEntry text(String message) {
        return GameLogEntry.text(message);
    }

    public static GameLogEntry entersBattlefieldUnder(Card card, String controllerName) {
        return builder().card(card).text(" enters the battlefield under " + controllerName + "'s control.").build();
    }

    public static GameLogEntry entersBattlefieldTappedUnder(Card card, String controllerName) {
        return builder().card(card).text(" enters the battlefield tapped under " + controllerName + "'s control.").build();
    }

    public static GameLogEntry entersBattlefieldWithUnder(Card card, String withPhrase, String controllerName) {
        return builder().card(card).text(" enters the battlefield with " + withPhrase + " under " + controllerName + "'s control.").build();
    }

    public static GameLogEntry playerChoosesForCard(String playerName, String choice, Card card) {
        return builder().text(playerName + " chooses ").text(choice).text(" for ").card(card).text(".").build();
    }

    public static GameLogEntry playerPlays(String playerName, Card card) {
        return playerPlays(playerName, card, ".");
    }

    public static GameLogEntry playerPlays(String playerName, Card card, String suffix) {
        return builder().text(playerName + " plays ").card(card).text(suffix).build();
    }

    public static GameLogEntry playerTaps(String playerName, Card card) {
        return playerTaps(playerName, card, ".");
    }

    public static GameLogEntry playerTaps(String playerName, Card card, String suffix) {
        return builder().text(playerName + " taps ").card(card).text(suffix).build();
    }

    /**
     * "{player} puts no card onto the battlefield." for a put from a hidden zone that puts nothing, whether nothing
     * matched or the player declined: the line tells the other players nothing about the hand or library (CR 400.2).
     */
    public static GameLogEntry putsNoCardOntoBattlefield(String playerName) {
        return text(playerName + " puts no card onto the battlefield.");
    }

    /**
     * "{player} conjures a card into their hand." for a conjure into a hand whose card the text doesn't name: a random
     * card, a duplicate of a card in a hidden zone, a card chosen or drafted from a spellbook. The hand is hidden
     * (CR 400.2) but its size isn't, so the line counts the cards.
     */
    public static GameLogEntry conjuresIntoHand(String playerName, int count) {
        return text(playerName + " conjures " + (count == 1 ? "a card" : count + " cards") + " into their hand.");
    }

    public static GameLogEntry isDestroyed(Card card) {
        return builder().card(card).text(" is destroyed.").build();
    }

    /**
     * Logs that a stack entry resolves. When {@code description} is the card name (spells) this is
     * "{card} resolves."; when it starts with the card name (e.g. "Iron Star's ability") the
     * remainder is kept after the card segment; when the card name appears mid-description
     * (e.g. "Copy of Lightning Bolt") the surrounding text is kept around the card segment.
     */
    public static GameLogEntry resolves(Card card, String description) {
        if (card == null) {
            return text(description + " resolves.");
        }
        String name = card.getName();
        if (description != null && description.startsWith(name)) {
            return builder().card(card).text(description.substring(name.length()) + " resolves.").build();
        }
        int nameIndex = description != null ? description.indexOf(name) : -1;
        if (nameIndex > 0) {
            return builder().text(description.substring(0, nameIndex)).card(card)
                    .text(description.substring(nameIndex + name.length()) + " resolves.").build();
        }
        return builder().card(card).text(" resolves.").build();
    }

    public static GameLogEntry playerDeclinesAbility(String playerName, Card card) {
        return builder().text(playerName + " declines ").card(card).text("'s ability.").build();
    }

    /** "{card}{suffix}" — for messages that start with a card name. */
    public static GameLogEntry cardThen(Card card, String suffix) {
        return builder().card(card).text(suffix).build();
    }

    /** As {@link #cardThen}, but a card that is in exile face down isn't named (CR 406.3). */
    public static GameLogEntry cardThenUnlessHidden(GameData gameData, Card card, String suffix) {
        return gameData.isExiledFaceDown(card.getId())
                ? text("A face-down card in exile" + suffix) : cardThen(card, suffix);
    }

    /**
     * As {@link #cardThen}, but a card that was in exile face down ({@code hidden}, read before the card moved on)
     * isn't named (CR 406.3).
     */
    public static GameLogEntry cardThenUnlessHidden(boolean hidden, Card card, String suffix) {
        return hidden ? text("A face-down card" + suffix) : cardThen(card, suffix);
    }

    /** "{prefix}{card}{suffix}" — for messages with a card name in the middle. */
    public static GameLogEntry textCardText(String prefix, Card card, String suffix) {
        return builder().text(prefix).card(card).text(suffix).build();
    }

    /** "{cardA}{mid}{cardB}{suffix}" — for messages naming two cards. */
    public static GameLogEntry cardTextCard(Card cardA, String mid, Card cardB, String suffix) {
        return builder().card(cardA).text(mid).card(cardB).text(suffix).build();
    }

    public static GameLogEntry abilityTriggers(Card card) {
        return cardThen(card, "'s ability triggers.");
    }

    public static GameLogEntry isExiled(Card card) {
        return cardThen(card, " is exiled.");
    }

    public static GameLogEntry isIndestructible(Card card) {
        return cardThen(card, " is indestructible.");
    }

    public static GameLogEntry playerSacrifices(String playerName, Card card) {
        return textCardText(playerName + " sacrifices ", card, ".");
    }

    public static GameLogEntry playerDiscards(String playerName, Card card) {
        return textCardText(playerName + " discards ", card, ".");
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final List<GameLogSegment> segments = new ArrayList<>();

        public Builder text(String text) {
            if (text != null && !text.isEmpty()) {
                segments.add(GameLogSegment.text(text));
            }
            return this;
        }

        public Builder card(Card card) {
            if (card != null) {
                segments.add(GameLogSegment.card(card));
            }
            return this;
        }

        /** Appends each of {@code cards} as {@link #card(Card)} does, separated by {@code ", "}. */
        public Builder cards(List<Card> cards) {
            for (int i = 0; i < cards.size(); i++) {
                if (i > 0) {
                    text(", ");
                }
                card(cards.get(i));
            }
            return this;
        }

        /** Appends {@code ref} as {@link #text(GameText)} appends a reference. */
        public Builder ref(GameText.ObjectRef ref) {
            return text(GameText.of(ref));
        }

        /**
         * Appends {@code text}: its fixed parts as text and each reference to a named card as a card segment that
         * keeps who may look at it, so the line names a face-down object only to those players (CR 708.5); any other
         * reference by its public label.
         */
        public Builder text(GameText text) {
            for (GameText.Segment segment : text.segments()) {
                switch (segment) {
                    case GameText.Plain plain -> text(plain.value());
                    case GameText.ObjectRef ref -> {
                        if (ref.card() != null && ref.label().equals(Permanent.displayName(ref.card()))) {
                            segments.add(new GameLogSegment.CardSegment(ref));
                        } else {
                            text(ref.publicLabel());
                        }
                    }
                }
            }
            return this;
        }

        public GameLogEntry build() {
            return new GameLogEntry(List.copyOf(segments));
        }
    }
}
