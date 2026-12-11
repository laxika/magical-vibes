package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "Separate all creatures target player controls into two piles ... the pile of that player's choice": as the effect
 * resolves its controller puts each of the objects into one of two piles (CR 700.3a; a pile may be empty,
 * CR 700.3d), then a player chooses one of the piles. A CHOOSE step that pauses at its end on the choices:
 * {@code Subjects.thisWay(StepKind.CHOOSE)} (or {@code cardsThisWay(StepKind.CHOOSE)}) is the chosen pile, and the
 * other pile is the separated set {@code except(…)} it. Grouping objects into piles moves none of them (CR 700.3c).
 *
 * <p>{@link #permanents}: all permanents a {@code controlledBy(players, filter)} set names. The permanents each of
 * those players controls are separated on their own and that player chooses one of their piles ("for each defending
 * player, separate all creatures that player controls into two piles and that player chooses one", Stand or Fall);
 * the chosen piles are the step's result together. A player with none is skipped. With a {@code targetPlayer()} set,
 * this effect declares that player target (Do or Die, Liliana of the Veil).
 *
 * <p>{@link #eachSeparatesTheirOwn}: each of those players separates the permanents they control, in APNAP order, and
 * only once every one has separated does {@code chooser} choose one pile of each, in the same order (CR 608.2e: the
 * separations are one action, the choices the next; "each opponent separates the creatures they control into two
 * piles. For each opponent, you choose one of their piles", Make an Example).
 *
 * <p>{@link #cards}: the cards a subject names in a graveyard or in exile, a public zone each player may see (CR
 * 400.2), chosen between by {@code chooser} ("exile the pile of an opponent's choice", Death or Glory, after
 * {@code ChoosePlayerEffect.opponent()}; "exile up to five target permanent cards from your graveyard and separate
 * them into two piles. An opponent chooses one of those piles", over {@code cardsThisWay(StepKind.EXILE)}).
 * {@link #separatedBy} names another player who separates them ("an opponent separates those cards into two piles").
 *
 * @param permanents which permanents are separated, a {@code controlledBy} set; {@code null} for cards
 * @param cards      which graveyard or exiled cards are separated; {@code null} for permanents
 * @param chooser    who chooses a pile: of cards, or of each player's permanents when each of them separates their own;
 *                   {@code null} for permanents the effect's controller separates, whose controller chooses
 * @param separator  who separates the cards; {@code null} for the effect's controller
 * @param label      what is separated, for the prompts and the log ("creatures", "creature cards")
 */
public record SeparateIntoPilesEffect(PermanentSubject permanents, CardSubject cards, PlayerSubject chooser,
                                      PlayerSubject separator, String label) implements CardEffect {

    public SeparateIntoPilesEffect {
        Objects.requireNonNull(label, "label");
        if ((permanents == null) == (cards == null)) {
            throw new IllegalArgumentException("Piles are made of permanents or of cards");
        }
        if (permanents != null && (!(permanents instanceof PermanentSubject.ControlledBy) || separator != null
                || chooser != null && chooser.declaresTarget())) {
            throw new IllegalArgumentException("The permanents a set of players controls are separated by the "
                    + "effect's controller, each player choosing their own pile, or by each of those players, a "
                    + "player who is no target choosing: " + permanents + ", " + chooser);
        }
        if (cards != null && (cards.inHiddenZone() || cards.declaresTarget()
                || chooser == null || chooser.declaresTarget() || separator != null && separator.declaresTarget())) {
            throw new IllegalArgumentException("Graveyard or exiled cards nothing targets are separated and players "
                    + "who are no target separate and choose: " + cards + ", " + chooser + ", " + separator);
        }
    }

    /** "Separate all [filter] [players] control into two piles"; each of those players chooses one of theirs. */
    public static SeparateIntoPilesEffect permanents(PermanentSubject permanents, String label) {
        return new SeparateIntoPilesEffect(Objects.requireNonNull(permanents, "permanents"), null, null, null, label);
    }

    /**
     * "Each [player] separates the [filter] they control into two piles. For each [player], [chooser] chooses one of
     * their piles": every player of the set separates their own before {@code chooser} chooses any pile.
     */
    public static SeparateIntoPilesEffect eachSeparatesTheirOwn(PermanentSubject permanents, PlayerSubject chooser,
                                                                String label) {
        return new SeparateIntoPilesEffect(Objects.requireNonNull(permanents, "permanents"), null,
                Objects.requireNonNull(chooser, "chooser"), null, label);
    }

    /** Whether each player separates the permanents they control and {@link #chooser} chooses among their piles. */
    public boolean separatedByTheirControllers() {
        return permanents != null && chooser != null;
    }

    /** "Separate all [filter] cards in [graveyards] into two piles"; {@code chooser} chooses one. */
    public static SeparateIntoPilesEffect cards(CardSubject cards, PlayerSubject chooser, String label) {
        return new SeparateIntoPilesEffect(null, Objects.requireNonNull(cards, "cards"),
                Objects.requireNonNull(chooser, "chooser"), null, label);
    }

    /** "[Player] separates those cards into two piles": the one player {@code player} names separates the cards. */
    public SeparateIntoPilesEffect separatedBy(PlayerSubject player) {
        if (cards == null) {
            throw new IllegalArgumentException("Permanents are separated by the effect's controller or by each of "
                    + "the players who control them");
        }
        return new SeparateIntoPilesEffect(null, cards, chooser, Objects.requireNonNull(player, "player"), label);
    }

    /** A {@code targetPlayer()} set declares that player target. */
    @Override
    public TargetSpec targetSpec() {
        return permanents != null && permanents.declaresPlayerTarget()
                ? TargetSpec.benign(TargetPredicates.player()) : TargetSpec.NONE;
    }
}
