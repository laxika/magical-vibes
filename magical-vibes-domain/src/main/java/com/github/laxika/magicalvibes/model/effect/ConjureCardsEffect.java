package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.List;
import java.util.Objects;

/**
 * The conjure step (digital only): new cards from outside the game go into one of their owner's zones
 * ({@link ConjureDestination}), and the step records {@code StepKind.CONJURE} with each card in the zone it is in
 * afterwards, so later steps read them: "you may cast that card" is
 * {@code AllowPlayCardsFromExileEffect(Subjects.cardsThisWay(StepKind.CONJURE))}, "the duplicate perpetually gets
 * +1/+1" is {@code PerpetuallyBoostCardEffect.toCards(cardsThisWay(CONJURE), 1, 1)}, "then shuffle those duplicates
 * into your library" puts them there and shuffles.
 *
 * <p>The cards are one of {@link Cards}: a random one of listed printings each time ("a random card from [this]'s
 * spellbook"; "a card named X" is one printing), a random one of every implemented card of a type and mana value
 * ("a duplicate of a random creature card with mana value X") or one of each mana value up to an amount ("for each
 * number between 1 and X"), each of listed printings ("a card named A and a card
 * named B", "each card from [this]'s spellbook"), a duplicate of each of different random cards from a library seated
 * relative to each conjurer ("from the library of the player to their right"), or a duplicate of each object a subject names, which copies the
 * copiable values of that object as it is or last was (CR 707.2, 608.2h; a face-down permanent's are a nameless 2/2,
 * CR 708.2a). A token has no card and no duplicate.
 *
 * <p>Who gets them: by default the controller conjures into their own zone and owns the cards. {@link #into} names
 * other players whose zones get them, each owning their cards, while the controller conjures ("into each player's
 * library"); {@link #conjuredBy} names the players who conjure, each into their own zone ("that player conjures a card
 * named Juggernaut into their hand"). Each conjuring player's cards are one conjure event (CR 603.2c). Cards conjured
 * onto the battlefield ({@link ConjureDestination#ontoBattlefield()}) enter as one batch under their owner's control
 * (CR 603.6a), tapped when the destination says so and attacking with {@link #enteringAttacking}; the step then records
 * the permanents, also as created this resolution ({@code Subjects.createdThisResolution()}).
 *
 * <p>The log names a card only where the zone it goes to is public, the card was public already, or the text names
 * it (CR 400.2): a card going onto the battlefield, a duplicate of a card in a graveyard, in exile, on the battlefield
 * or on the stack (unless it was secretly chosen, {@link #secretDuplicateOf}), or a card of a single printing; a random
 * pick or a duplicate of a hidden card (in a hand, a library or chosen from outside the game) going into a hand or
 * library is "a card"
 * ({@code GameLog.conjuresIntoHand} for a hand), and no library position is logged.
 *
 * @param cards                     what is conjured
 * @param count                     how many cards: for printings, the number of picks; for each of several printings,
 *                                  how many times each one's number; for duplicates, the number of duplicates of each
 *                                  original ("conjure X duplicates of it"); for random library cards, how many
 *                                  different cards
 * @param destination               where they go
 * @param owners                    whose zone gets the cards, each owning those put into theirs
 * @param ownersConjure             whether {@code owners} conjure (each into their own zone) rather than the controller
 * @param abilities                 abilities the new cards perpetually have from the start ("they perpetually gain
 *                                  storm"), part of each card as it is made, so they follow it to any zone
 * @param repeatWhileHandSmallerThan "then if you have fewer cards in hand than N, repeat this process": the conjure is
 *                                  done again while each owner's hand is smaller than this amount, evaluated after each
 *                                  time; {@code null} for once
 * @param entering                  for the battlefield: what each permanent is as it enters beyond its card (the
 *                                  counters it enters with, {@link #withCounters}, and whether it enters attacking); {@code null} for nothing
 * @param draft                     whether the cards are drafted from a spellbook rather than conjured
 *                                  ({@link #drafted()}): not conjured cards, and no conjure event
 */
public record ConjureCardsEffect(Cards cards, DynamicAmount count, ConjureDestination destination,
                                 PlayerSubject owners, boolean ownersConjure, List<Ability> abilities,
                                 DynamicAmount repeatWhileHandSmallerThan,
                                 PutCardsOntoBattlefieldEffect.EnteringAs entering, boolean draft)
        implements CardEffect {

    public ConjureCardsEffect {
        Objects.requireNonNull(cards, "cards");
        Objects.requireNonNull(count, "count");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(owners, "owners");
        abilities = List.copyOf(abilities);
        if (owners.declaresTarget()) {
            throw new IllegalArgumentException("Who gets conjured cards is no target of this step: " + owners);
        }
        if (repeatWhileHandSmallerThan != null && destination.zone() != Zone.HAND) {
            throw new IllegalArgumentException("Only a conjure into a hand repeats while the hand is small");
        }
        if (entering != null && destination.zone() != Zone.BATTLEFIELD) {
            throw new IllegalArgumentException("Only cards conjured onto the battlefield enter with counters or attacking");
        }
    }

    public ConjureCardsEffect(Cards cards, DynamicAmount count, ConjureDestination destination) {
        this(cards, count, destination, Subjects.you(), false, List.of(), null, null, false);
    }

    /** "Conjure a card named [it] into [destination]": the one printing the text names. */
    public static ConjureCardsEffect named(String setCode, String collectorNumber, ConjureDestination destination) {
        return atRandomFrom(List.of(new DraftFromSpellbookEffect.SpellbookCard(setCode, collectorNumber)),
                destination);
    }

    /** "Conjure a card named A and a card named B [onto the battlefield]": one card of each printing. */
    public static ConjureCardsEffect eachOf(List<DraftFromSpellbookEffect.SpellbookCard> printings,
                                            ConjureDestination destination) {
        return of(printings.stream().map(EachOf.Printing::once).toList(), destination);
    }

    /** "Conjure a card named A and X cards named B [onto the battlefield]": each printing that many times. */
    public static ConjureCardsEffect of(List<EachOf.Printing> printings, ConjureDestination destination) {
        return new ConjureCardsEffect(new EachOf(printings), new Fixed(1), destination);
    }

    /** "Conjure a random card from [this]'s spellbook into [destination]." */
    public static ConjureCardsEffect atRandomFrom(List<DraftFromSpellbookEffect.SpellbookCard> printings,
                                                  ConjureDestination destination) {
        return new ConjureCardsEffect(new AtRandomFrom(printings), new Fixed(1), destination);
    }

    /**
     * "Conjure a duplicate of a random {@code type} card with mana value {@code manaValue} into [destination]": each
     * card a random pick among every implemented card of that type and mana value, the mana value read as the step
     * resolves.
     */
    public static ConjureCardsEffect atRandomWithManaValue(CardType type, DynamicAmount manaValue,
                                                           ConjureDestination destination) {
        return new ConjureCardsEffect(new AtRandomWithManaValue(type, manaValue), new Fixed(1), destination);
    }

    /**
     * "For each number between 1 and {@code highest}, conjure a duplicate of a random {@code type} card with that mana
     * value [onto the battlefield]": one conjure of a random pick for each mana value, none for a mana value no
     * implemented card of the type has.
     */
    public static ConjureCardsEffect atRandomWithEachManaValueUpTo(CardType type, DynamicAmount highest,
                                                                   ConjureDestination destination) {
        return new ConjureCardsEffect(new AtRandomWithEachManaValueUpTo(type, highest), new Fixed(1), destination);
    }

    /**
     * "Conjure a duplicate of [it] into [destination]": the permanents {@code of} names, not targeted; for
     * {@code Subjects.targetSpell()} "a duplicate of target spell", which this step declares.
     */
    public static ConjureCardsEffect duplicateOf(PermanentSubject of, ConjureDestination destination) {
        return new ConjureCardsEffect(new DuplicatesOf(of, null), new Fixed(1), destination);
    }

    /** "Conjure a duplicate of target [filter] permanent into [destination]." */
    public static ConjureCardsEffect duplicateOfTarget(PermanentPredicate filter, ConjureDestination destination) {
        return new ConjureCardsEffect(new DuplicatesOf(Subjects.target(), filter), new Fixed(1), destination);
    }

    /**
     * "Conjure a duplicate of [that card] into [destination]": the cards {@code of} names in a public zone; for
     * {@code Subjects.triggeringCardsInHand()} the cards an event put into a hand, as last known (CR 608.2h).
     */
    public static ConjureCardsEffect duplicateOf(CardSubject of, ConjureDestination destination) {
        return new ConjureCardsEffect(new DuplicatesOfCards(of), new Fixed(1), destination);
    }

    /**
     * "Secretly choose a card in your graveyard and conjure a duplicate of it into your hand": a duplicate of each card
     * {@code of} names, the original a secret choice ({@code ChooseCardEffect.secretly()}), so the log names neither it
     * nor the duplicate; only into a hand or library, where the duplicate stays hidden (CR 400.2).
     */
    public static ConjureCardsEffect secretDuplicateOf(CardSubject of, ConjureDestination destination) {
        if (destination.zone() != Zone.HAND && destination.zone() != Zone.LIBRARY) {
            throw new IllegalArgumentException("A duplicate of a secret choice is kept secret only in a hidden zone: "
                    + destination);
        }
        return new ConjureCardsEffect(new DuplicatesOfCards(of, true), new Fixed(1), destination);
    }

    /**
     * "Conjure a duplicate of each of [N] random cards from the library of the player to your {@code seat}" (with
     * {@link #times} for N; {@code null} for the conjurer's own library): read for each conjurer, so with
     * {@link #conjuredBy} each player's cards come from the library of the player to their {@code seat}.
     */
    public static ConjureCardsEffect duplicatesOfRandomLibraryCards(PlayerDirection seat,
                                                                    ConjureDestination destination) {
        return new ConjureCardsEffect(new AtRandomFromLibrary(seat), new Fixed(1), destination);
    }

    /** This step conjuring {@code count} cards, or {@code count} duplicates of each original. */
    public ConjureCardsEffect times(DynamicAmount count) {
        return new ConjureCardsEffect(cards, count, destination, owners, ownersConjure, abilities,
                repeatWhileHandSmallerThan, entering, draft);
    }

    /** {@link #times(DynamicAmount)} with a fixed number. */
    public ConjureCardsEffect times(int count) {
        return times(new Fixed(count));
    }

    /** "Into each player's [zone]", "into target player's hand": the controller conjures into those players' zones. */
    public ConjureCardsEffect into(PlayerSubject players) {
        return new ConjureCardsEffect(cards, count, destination, players, false, abilities,
                repeatWhileHandSmallerThan, entering, draft);
    }

    /** "That player conjures ... into their [zone]": each of {@code players} conjures into their own zone. */
    public ConjureCardsEffect conjuredBy(PlayerSubject players) {
        return new ConjureCardsEffect(cards, count, destination, players, true, abilities,
                repeatWhileHandSmallerThan, entering, draft);
    }

    /** "They perpetually gain [abilities]": each new card has them from the start. */
    public ConjureCardsEffect withAbilities(List<? extends Ability> perpetual) {
        return new ConjureCardsEffect(cards, count, destination, owners, ownersConjure, List.copyOf(perpetual),
                repeatWhileHandSmallerThan, entering, draft);
    }

    /** "Then if you have fewer cards in hand than {@code amount}, repeat this process." */
    public ConjureCardsEffect repeatingWhileHandSmallerThan(DynamicAmount amount) {
        return new ConjureCardsEffect(cards, count, destination, owners, ownersConjure, abilities,
                Objects.requireNonNull(amount, "amount"), entering, draft);
    }

    /**
     * "Onto the battlefield with {@code count} {@code counter} counters on it": each permanent is given them as it
     * enters, part of that entry only, so a later entry of the same card has none.
     */
    public ConjureCardsEffect withCounters(CounterType counter, DynamicAmount counters) {
        return new ConjureCardsEffect(cards, count, destination, owners, ownersConjure, abilities,
                repeatWhileHandSmallerThan, new PutCardsOntoBattlefieldEffect.EnteringAs(null,
                Objects.requireNonNull(counter, "counter"), counters, List.of(), null), draft);
    }

    /**
     * "Onto the battlefield tapped and attacking": each permanent enters attacking what its controller chooses as it
     * enters (CR 508.4), tapped when the {@code destination} says so.
     */
    public ConjureCardsEffect enteringAttacking() {
        return new ConjureCardsEffect(cards, count, destination, owners, ownersConjure, abilities,
                repeatWhileHandSmallerThan, PutCardsOntoBattlefieldEffect.EnteringAs.ATTACKING, draft);
    }

    /** {@link #withCounters(CounterType, DynamicAmount)} with a fixed number. */
    public ConjureCardsEffect withCounters(CounterType counter, int counters) {
        return withCounters(counter, new Fixed(counters));
    }

    /**
     * "Draft a card from [this] spellbook and put it [into its zone]": the cards are drafted, not conjured, so they
     * aren't conjured cards and the step makes no conjure event ("whenever you conjure" doesn't trigger).
     */
    public ConjureCardsEffect drafted() {
        return new ConjureCardsEffect(cards, count, destination, owners, ownersConjure, abilities,
                repeatWhileHandSmallerThan, entering, true);
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return cards instanceof DuplicatesOfCards of ? of.of().targetGraveyardCards() : List.of();
    }

    @Override
    public TargetSpec targetSpec() {
        return switch (cards) {
            // "Conjure a duplicate of target spell": the spell target is this step's own (CR 115.1).
            case DuplicatesOf of when of.of() instanceof PermanentSubject.TargetSpell ->
                    TargetSpec.benign(TargetPredicates.spellOnStack());
            case DuplicatesOf of when of.of().declaresTarget() -> of.targetFilter() == null
                    ? TargetSpec.benign(TargetPredicates.permanent())
                    : TargetSpec.benign(TargetPredicates.permanent(), of.targetFilter());
            case DuplicatesOfCards of -> of.of().targetSpec();
            default -> TargetSpec.NONE;
        };
    }

    /** What a {@link ConjureCardsEffect} conjures. */
    public sealed interface Cards permits AtRandomFrom, AtRandomWithManaValue, AtRandomWithEachManaValueUpTo,
            AtRandomFromLibrary, EachOf, DuplicatesOf, DuplicatesOfCards {
    }

    /**
     * Each of {@code printings}, each its own number of cards, among those implemented; a printing named twice is
     * conjured for each mention.
     *
     * @param printings the printings and how many cards of each
     */
    public record EachOf(List<Printing> printings) implements Cards {

        public EachOf {
            printings = List.copyOf(printings);
            if (printings.isEmpty()) {
                throw new IllegalArgumentException("Each of no printings conjures nothing");
            }
        }

        /**
         * One printing of an {@link EachOf} and how many cards of it.
         *
         * @param printing the printing
         * @param count    how many cards of it
         */
        public record Printing(DraftFromSpellbookEffect.SpellbookCard printing, DynamicAmount count) {

            public Printing {
                Objects.requireNonNull(printing, "printing");
                Objects.requireNonNull(count, "count");
            }

            /** One card of {@code printing}. */
            public static Printing once(DraftFromSpellbookEffect.SpellbookCard printing) {
                return new Printing(printing, new Fixed(1));
            }

            /** {@code count} cards of the printing {@code setCode} {@code collectorNumber}. */
            public static Printing of(String setCode, String collectorNumber, DynamicAmount count) {
                return new Printing(new DraftFromSpellbookEffect.SpellbookCard(setCode, collectorNumber), count);
            }
        }
    }

    /**
     * Each card a random one of {@code printings}, among those implemented.
     *
     * @param printings the printings picked from
     */
    public record AtRandomFrom(List<DraftFromSpellbookEffect.SpellbookCard> printings) implements Cards {

        public AtRandomFrom {
            printings = List.copyOf(printings);
            if (printings.isEmpty()) {
                throw new IllegalArgumentException("A random conjure picks from at least one printing");
            }
        }
    }

    /**
     * Each card a random one of every implemented card of {@code type} whose mana value is {@code manaValue}, read as
     * the step resolves; none when no such card is implemented.
     *
     * @param type      the card type each pick has
     * @param manaValue the mana value each pick has
     */
    public record AtRandomWithManaValue(CardType type, DynamicAmount manaValue) implements Cards, CatalogCardGenerator {

        public AtRandomWithManaValue {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(manaValue, "manaValue");
        }
    }

    /**
     * For each mana value from 1 through {@code highest}, read as the step resolves, what {@link AtRandomWithManaValue}
     * makes for it.
     *
     * @param type    the card type each pick has
     * @param highest the highest mana value
     */
    public record AtRandomWithEachManaValueUpTo(CardType type, DynamicAmount highest)
            implements Cards, CatalogCardGenerator {

        public AtRandomWithEachManaValueUpTo {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(highest, "highest");
        }
    }

    /**
     * A duplicate of each of {@code count} different random cards from a library, as many as it has ("each of seven
     * random cards", CR 609.3): the library of the player seated to each conjurer's {@code seat}, read from the turn
     * order as {@code PlayerSeatedInDirectionPredicate} reads it, or the conjurer's own for {@code null}. A hidden pick
     * is named in no log (CR 400.2).
     *
     * @param seat whose library, relative to the conjurer; {@code null} for the conjurer's own
     */
    public record AtRandomFromLibrary(PlayerDirection seat) implements Cards {
    }

    /**
     * A duplicate of each permanent {@code of} names, read as {@code SubjectResolutionService.cardsToDuplicate} reads
     * it.
     *
     * @param of           the originals
     * @param targetFilter what a target original must be, for a targeting subject; {@code null} for any permanent
     */
    public record DuplicatesOf(PermanentSubject of, PermanentPredicate targetFilter) implements Cards {

        public DuplicatesOf {
            Objects.requireNonNull(of, "of");
            if (targetFilter != null && !of.declaresTarget()) {
                throw new IllegalArgumentException("Only a target original has a target filter");
            }
        }
    }

    /**
     * A duplicate of each card {@code of} names, as it is in its zone.
     *
     * @param of     the originals
     * @param secret whether the originals were secretly chosen, so the log names no duplicate even of a public card
     *               ({@link #secretDuplicateOf})
     */
    public record DuplicatesOfCards(CardSubject of, boolean secret) implements Cards {

        public DuplicatesOfCards {
            Objects.requireNonNull(of, "of");
        }

        /** A duplicate of each card {@code of} names, named in the log where the original is public. */
        public DuplicatesOfCards(CardSubject of) {
            this(of, false);
        }
    }
}
