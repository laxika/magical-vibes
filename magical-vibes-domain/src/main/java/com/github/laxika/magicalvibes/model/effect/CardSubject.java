package com.github.laxika.magicalvibes.model.effect;

import java.util.TreeSet;
import java.util.Set;
import java.util.Collections;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;

import java.util.List;
import java.util.Objects;

/**
 * Which cards outside the battlefield an effect acts on, the third subject type beside {@link PermanentSubject} and
 * {@link PlayerSubject}: "the exiled card", "each card put into a graveyard this way", "target creature card in your
 * graveyard". Built through {@link Subjects}; resolved only by the engine's {@code SubjectResolutionService}, which
 * names each card as it is now, in the zone it is expected to be in, and nothing for a card that has left that
 * zone (a card that moves is a new object, CR 400.7). Six variants name cards no other player may see, {@link InHand},
 * {@link InLibrary}, {@link TopmostInLibrary}, {@link TriggeringCardsInHand}, {@link Owned} and {@link OutsideTheGame}
 * ({@link #inHiddenZone()}): they say nothing about who may see those cards. {@link Owned}, {@link CardsOf} and
 * {@link SourceObjectCard} also name the cards of permanents and spells, so only the perpetual verbs and a verb that
 * looks at the zone it is given (a graveyard cast permission, a put onto the battlefield) read them.
 *
 * <p>{@link TargetCard} and {@link TargetExiledCard} declare a card target, and a variant of a target player's cards
 * that player ({@link #declaresTarget()}, {@link #targetSpec()}). A static ability can use {@link InExile},
 * {@link ExiledWithSource}, {@link InGraveyards}, {@link TopmostInLibrary} and {@link ExiledAsCost} with players it
 * names without a stack entry ({@code SubjectResolutionService.namedCards}), and {@link OutsideTheBattlefield} and
 * {@link InLibrary} are a static characteristic grant's reach outside the battlefield, read one card at a time
 * ({@code SubjectResolutionService.namesCardOutsideTheBattlefield}); every other variant reads a stack entry.
 *
 * <p>The variants and the wording each stands for are listed in {@code agent-docs/SUBJECTS_REFERENCE.md}.
 */
public sealed interface CardSubject permits CardSubject.CardsThisWay,
        CardSubject.TriggeringCards, CardSubject.TriggeringCardsInHand, CardSubject.SourceCard, CardSubject.InYourGraveyard,
        CardSubject.InAGraveyard, CardSubject.OwnedBy,
        CardSubject.InGraveyards, CardSubject.InExile, CardSubject.ExiledWithSource, CardSubject.TopOf, CardSubject.LastOf,
        CardSubject.Except,
        CardSubject.AllOf,
        CardSubject.TargetExiledCard, CardSubject.TopOfGraveyard, CardSubject.InHand, CardSubject.InLibrary,
        CardSubject.TopmostInLibrary, CardSubject.InCommandZone, CardSubject.ExiledAsCost, CardSubject.SacrificedAsCost,
        CardSubject.Voted,
        CardSubject.Owned, CardSubject.OutsideTheGame, CardSubject.TargetGraveyardCards, CardSubject.CardsOf,
        CardSubject.SourceObjectCard, CardSubject.OutsideTheBattlefield, CardSubject.LinkedChosen,
        CardSubject.Beheld, CardSubject.EnchantedCard {

    /** Whether this subject declares a target, chosen as the spell or ability is put on the stack. */
    default boolean declaresTarget() {
        return false;
    }

    /** The target an effect whose cards this subject names declares. */
    default TargetSpec targetSpec() {
        return declaresTarget() ? TargetSpec.benign(TargetPredicates.player()) : TargetSpec.NONE;
    }

    /**
     * The target groups of cards in graveyards this subject names, or some of ("the rest"), as an effect's
     * {@link CardEffect#graveyardTargets()}; empty for none.
     */
    default List<TargetGraveyardCards> targetGraveyardCards() {
        return List.of();
    }

    /** Whether it names targets: one its effect declares, or a target group's cards. */
    default boolean namesTargets() {
        return declaresTarget() || !targetGraveyardCards().isEmpty();
    }

    /** {@link #targetGraveyardCards()} of {@code cards}; none for {@code null}. */
    static List<TargetGraveyardCards> graveyardTargetsOf(CardSubject cards) {
        return cards == null ? List.of() : cards.targetGraveyardCards();
    }

    /** Whether this subject can name cards in a hand or library that no step revealed (CR 400.2). */
    default boolean inHiddenZone() {
        return false;
    }

    /**
     * Whether this subject names cards of a library an earlier step looked at, which its player may be told to move
     * (CR 701.20e): "put one of them into your hand and the rest into your graveyard".
     */
    default boolean lookedAt() {
        return false;
    }

    /**
     * The cards an earlier step of the same resolution moved: for {@link StepKind#EXILE} the cards it exiled, in exile;
     * for {@link StepKind#DESTROY} and {@link StepKind#SACRIFICE} the cards the permanents it removed became in the
     * zone they went to (a token, which ceases to exist, becomes none); for {@link StepKind#DISCARD} the discarded
     * cards, in the graveyard or the public zone a replacement put them in instead; for {@link StepKind#COUNTER_SPELL}
     * the card the countered spell became in its graveyard or in exile (a copy, an ability or a card put into a hidden
     * zone becomes none); for {@link StepKind#SEEK} the sought cards, in the hand, graveyard or exile they were put into (digital only);
     * for {@link StepKind#MILL} the milled cards, in the graveyard or in exile where a replacement put them
     * (CR 701.17c); for {@link StepKind#CHOOSE} the chosen cards, in the zone they were chosen in (also a revealed
     * hand), while they are still the objects that were chosen; for {@link StepKind#REVEAL} the cards revealed from the
     * top of libraries or from hands, while each is still in that library or hand (CR 701.20b), and the graveyard cards a
     * search of a library and graveyard found, while each is still in that graveyard; for {@link StepKind#RETURN} the cards
     * returned to a hand, followed into that hand as a sought card is, for "it perpetually gets +3/+3" and "discard
     * those cards" of a delayed ability about them (digital only:
     * otherwise a card put into a hidden zone is no longer found, CR 400.7j); for {@link StepKind#CONJURE} the conjured
     * cards, in the hand, graveyard, exile or library they were put into (digital only: "you may cast that card", "the
     * duplicate perpetually gets +1/+1"); for {@link StepKind#SEARCH} the cards a library search found, in the hand,
     * graveyard or exile it put them in, or in the library
     * (or the graveyard searched with it) for a search that keeps them there for a later step ("put that card into your
     * hand", CR 701.20b); a card a step put onto the battlefield is {@code Subjects.returnedThisResolution()}; for {@link StepKind#DRAW} "that card" of "draw a card and reveal
     * it": each card the draw instruction drew with no replacement effect changing its draw, while it is in the hand it
     * was drawn into (a replaced draw has no "that card", even when replaced by draws, CR 121.6c; a card that left the
     * hand is a new object, CR 400.7); for {@link StepKind#PUT_INTO_LIBRARY} the cards put into a library, while each
     * is still in it ("then they put it onto the battlefield"); for {@link StepKind#SHUFFLE_INTO_LIBRARY} the card each
     * permanent a shuffle of permanents shuffled became in a library, while it is still in it (a token becomes none, so
     * "each player who shuffled a nontoken creature into their library this way" is their owners); for
     * {@link StepKind#LOOK} the cards looked at in a library, while each is still in it ("you may put that card on the
     * bottom of that player's library").
     * The rest of the effect can find a card it moved to a public zone (CR 400.7j); a card that has
     * left that zone since is a new object and is not named.
     *
     * <p>With a {@code filter}, only the cards matching it as they are now: "that card" after "exile cards from the top
     * of your library until you exile a nonland card" is the one nonland card among them.
     *
     * @param kind   the step kind whose most recent step is read
     * @param filter which of the moved cards are named; {@code null} for all of them
     */
    record CardsThisWay(StepKind kind, CardPredicate filter) implements CardSubject {

        public CardsThisWay(StepKind kind) {
            this(kind, null);
        }

        public CardsThisWay {
            Objects.requireNonNull(kind, "kind");
            switch (kind) {
                case EXILE, DESTROY, SACRIFICE, DISCARD, COUNTER_SPELL, SEEK, MILL, CHOOSE, CHOOSE_APART, REVEAL, RETURN,
                     CONJURE, SEARCH, DRAW, PUT_INTO_LIBRARY, SHUFFLE_INTO_LIBRARY, PUT_INTO_GRAVEYARD, LOOK -> {
                }
                default -> throw new IllegalArgumentException("A " + kind + " step leaves no card for a card "
                        + "subject to name");
            }
        }

        /**
         * Sought cards are random cards of a library put into a hand that nothing revealed (CR 400.2): "choose one of
         * them" is a choice among hidden cards. So are drawn cards, until a step reveals them, and cards in a library
         * that were put there or only looked at (CR 401.2, 701.20e).
         */
        @Override
        public boolean inHiddenZone() {
            return kind == StepKind.SEEK || kind == StepKind.DRAW || kind == StepKind.PUT_INTO_LIBRARY
                    || kind == StepKind.SHUFFLE_INTO_LIBRARY || kind == StepKind.LOOK;
        }

        @Override
        public boolean lookedAt() {
            return kind == StepKind.LOOK;
        }
    }

    /**
     * "That card", "it" after "whenever a creature dies", "one of them" in "whenever you discard one or more nonland
     * cards, you may exile one of them from your graveyard": the cards the trigger event was about that match
     * {@code filter} and are still in the graveyard stay the event put them in, or, for a card the event exiled
     * ("dies or is put into exile"; a replacement exiled the sacrificed card), in that exile stay (CR 400.7). A card
     * exiled face down is named too, as exile is a public zone (CR 400.2, 400.7e), but {@code filter} sees it as a card
     * with no characteristics (CR 406.3a).
     *
     * <p>{@code asLastKnown}: "an artifact or creature card from among those cards" after "whenever one or more cards
     * leave your graveyard": the event's cards wherever they are, each one that has left the zone the event put it in
     * (or, for a departure, the zone it left) as the event recorded it, its last known information (CR 608.2h), for a
     * step that needs only information about the card (a choice and a copy of it).
     *
     * @param filter      which of the event's cards are named; {@code null} for all of them
     * @param asLastKnown whether a card that has left its zone is named as it last existed there
     */
    record TriggeringCards(CardPredicate filter, boolean asLastKnown) implements CardSubject {

        public TriggeringCards(CardPredicate filter) {
            this(filter, false);
        }
    }

    /**
     * "That card", "those cards" of an event that put cards into a hand: "whenever a Kithkin card is put into your hand
     * from your library", "whenever a card in your graveyard is put into your hand", "whenever you seek one or more
     * cards": the event's cards, each while it is still in the hand it was put into (CR 400.7). A hand is hidden
     * (CR 400.2), so a step that only needs information about such a card ("conjure a duplicate of that card") reads it
     * as the event last knew it, also once it has left the hand (CR 608.2h; {@code SubjectResolutionService
     * .cardsToDuplicate}).
     */
    record TriggeringCardsInHand() implements CardSubject {

        @Override
        public boolean inHiddenZone() {
            return true;
        }
    }

    /**
     * "This card" in an ability that works from a graveyard or from exile ("you may return this card from your
     * graveyard to the battlefield", "remove an egg counter from it. Then if this card has no egg counters on it, return
     * it to the battlefield"): the ability's card, while it is in the graveyard or exile stay it was in as the ability
     * was put on the stack (CR 400.7). A face-down card in exile is named too: it is the ability's own card.
     */
    record SourceCard() implements CardSubject {
    }

    /**
     * "This card", "this creature", "it" of the ability's own object in whichever zone the ability refers to it: the
     * source permanent's own card while it is that permanent, the card in the graveyard or exile stay its ability works
     * from or its dies trigger found it in (CR 400.7e), the card in the hand its ability was activated from, or the
     * permanent this resolution returned it as (CR 400.7j); nothing once it has changed zones since (CR 400.7). Unlike
     * {@link SourceCard} it never names the card a battlefield ability's permanent became in a graveyard; a copy's
     * ability names the copying card. Only for the perpetual verbs, "you may cast it from your graveyard this turn"
     * (Ichor Aberration), which grants the permission only to a card it names in a graveyard, and "return this card / it
     * to the battlefield" ({@link PutCardsOntoBattlefieldEffect}), which puts only a card it names outside the
     * battlefield.
     */
    record SourceObjectCard() implements CardSubject {
    }

    /**
     * "The enchanted card" of an Aura that enchants a card outside the battlefield ("copy the enchanted instant card",
     * "exile the enchanted card", Spellweaver Volute): the card the source Aura is attached to in a graveyard, read from
     * the Aura as it is now, else as it last existed on the battlefield (CR 608.2h). The Aura that left still identifies
     * the card it was enchanting, which is named in its graveyard or, once it has left it, as it last existed there;
     * an Aura that fell off because its card left enchanted nothing.
     */
    record EnchantedCard() implements CardSubject {
    }

    /**
     * "The exiled card" of an ability whose cost exiled it: the card this ability or spell exiled to pay for itself,
     * while it is in exile (CR 400.7j, 608.2h), whatever the source imprinted or exiled before or since; "the exiled
     * cards" of an activated ability whose cost exiled several from a graveyard (Coin of Fate), those still in exile.
     * For a static ability of a permanent, the cards exiled to pay the cost of the spell it was with delve (CR 702.66a):
     * "if a creature card with flying was exiled with this creature's delve ability" asks about the exile, so a card
     * that has left exile since still counts (Soulflayer).
     */
    record ExiledAsCost() implements CardSubject {
    }

    /**
     * "All cards put into a graveyard this way", "those creature cards" of an activated ability whose cost sacrificed
     * permanents ("Sacrifice this artifact and any number of creatures you control: ..., then exile this artifact and
     * those creature cards"): the cards the permanents its cost sacrificed became in a graveyard, while each is still in
     * that graveyard stay (CR 400.7). A token, which ceases to exist, and a card a replacement put elsewhere name none.
     */
    record SacrificedAsCost() implements CardSubject {
    }

    /**
     * "If a Dragon creature was beheld, it perpetually gets +2/+2": the object beheld to pay the spell's behold cost
     * (CR 701.4a), the physical card of the permanent chosen while it is still that permanent on the battlefield, or the
     * card revealed from the hand while it is still in that hand stay; nothing once it has left (CR 400.7) or when no
     * object was beheld. Only for the perpetual verbs, like {@link CardsOf}: it may name a permanent's card.
     */
    record Beheld() implements CardSubject {
    }

    /**
     * "That creature perpetually gets +1/+0", "it perpetually gains haste" of a permanent or a spell (digital only): the
     * physical card of each permanent {@code permanents} names while it is still that permanent on the battlefield (its
     * own card, which a copy effect doesn't change), or, for {@code Subjects.triggeringSpell()}, the card of the spell
     * the trigger event was about while that spell is still on the stack (no copy of a spell, which is no card,
     * CR 707.10). A permanent or spell that has left is a new object (CR 400.7), so nothing is named for it. Only for
     * the perpetual verbs, which change the cards themselves: it names cards no mover may move. The one other reader is
     * {@link BecomeCopyOfSubjectEffect}'s "becomes a copy of that spell" over {@code triggeringSpell()}, which needs only
     * information about the spell: it reads the spell by the characteristics it has on the stack, a copy of a spell's
     * included (CR 707.10), as it last existed there once it has left (CR 608.2h;
     * {@code SubjectResolutionService.cardsToDuplicate}).
     *
     * <p>Of {@code Subjects.target()} it declares that permanent target ("another target non-Goat creature perpetually
     * becomes a Goat", The Grand Goatnapper): only {@link PerpetuallyGrantCardCharacteristicsEffect} declares the target
     * its cards subject declares; another perpetual verb names a target's card by its own target subject.
     *
     * @param permanents the permanents (or the triggering spell) whose cards are named; no target but a lone
     *                   {@code Subjects.target()}
     */
    record CardsOf(PermanentSubject permanents) implements CardSubject {

        public CardsOf {
            Objects.requireNonNull(permanents, "permanents");
            if (permanents.declaresTarget() && !(permanents instanceof PermanentSubject.Target)) {
                throw new IllegalArgumentException("A perpetual change names one target's card at most: "
                        + permanents);
            }
        }

        @Override
        public boolean declaresTarget() {
            return permanents.declaresTarget();
        }

        @Override
        public TargetSpec targetSpec() {
            return declaresTarget() ? TargetSpec.benign(TargetPredicates.permanent()) : TargetSpec.NONE;
        }
    }

    /**
     * "All cards in your graveyard destroyed this way", "a creature card put into your graveyard this way": those of
     * the cards {@code cards} names that are in the controller's graveyard.
     *
     * @param cards among which cards
     */
    record InYourGraveyard(CardSubject cards) implements CardSubject {

        public InYourGraveyard {
            Objects.requireNonNull(cards, "cards");
            if (cards.namesTargets()) {
                throw new IllegalArgumentException("A target card's graveyard is the target's scope: " + cards);
            }
        }
    }

    /**
     * "Up to two creature cards put into graveyards this way" after "each player mills three cards" (Stitcher Geralf):
     * those of the cards {@code cards} names that are in a graveyard, whoever's it is, so a milled card a replacement
     * exiled instead is left out.
     *
     * @param cards among which cards
     */
    record InAGraveyard(CardSubject cards) implements CardSubject {

        public InAGraveyard {
            Objects.requireNonNull(cards, "cards");
            if (cards.namesTargets()) {
                throw new IllegalArgumentException("A target card's graveyard is the target's scope: " + cards);
            }
        }
    }

    /**
     * "The card you discarded" among the cards each player discarded (Creeping Dread): those of the cards {@code cards}
     * names that a player {@code owners} names owns, in whatever zone {@code cards} finds them (a discarded card a
     * replacement exiled instead too, which {@link InYourGraveyard} leaves out).
     *
     * @param cards  among which cards
     * @param owners whose cards
     */
    record OwnedBy(CardSubject cards, PlayerSubject owners) implements CardSubject {

        public OwnedBy {
            Objects.requireNonNull(cards, "cards");
            Objects.requireNonNull(owners, "owners");
            if (cards.namesTargets() || owners.declaresTarget()) {
                throw new IllegalArgumentException("Cards narrowed by owner declare no target: " + cards + ", "
                        + owners);
            }
        }
    }

    /**
     * "A creature card from your graveyard", "all land cards in each graveyard" where nothing is targeted: the cards
     * matching {@code filter} in the graveyards of the players {@code owners} names, as they are now.
     *
     * @param owners whose graveyards
     * @param filter which cards; {@code null} for every card
     */
    record InGraveyards(PlayerSubject owners, CardPredicate filter) implements CardSubject {

        public InGraveyards {
            Objects.requireNonNull(owners, "owners");
        }

        @Override
        public boolean declaresTarget() {
            return owners.declaresTarget();
        }
    }

    /**
     * "A card you own in exile with a study counter on it", "an exiled card named Sengir Nosferatu": the exiled cards
     * matching {@code filter} owned by the players {@code owners} names. How the filter sees a card exiled face down is
     * {@code faceDownCards}: by default as a card with no characteristics (CR 406.3a); "a face-up exiled card they own"
     * names none of those ({@link FaceDownCards#EXCLUDED}); and a card exiled face down that the controller may look at
     * (CR 406.3) can be judged by its face ({@link FaceDownCards#BY_FACE_IF_YOU_MAY_LOOK}).
     *
     * @param owners        whose cards; {@code null} for everybody's
     * @param filter        which cards; {@code null} for every card
     * @param faceDownCards how the cards exiled face down are named
     */
    record InExile(PlayerSubject owners, CardPredicate filter, FaceDownCards faceDownCards) implements CardSubject {

        public InExile {
            Objects.requireNonNull(faceDownCards, "faceDownCards");
        }

        /** The exiled cards, face up or face down, a face-down one judged as a card with no characteristics. */
        public InExile(PlayerSubject owners, CardPredicate filter) {
            this(owners, filter, FaceDownCards.WITHOUT_CHARACTERISTICS);
        }

        @Override
        public boolean declaresTarget() {
            return owners != null && owners.declaresTarget();
        }

        /** How {@link InExile} names a card exiled face down. */
        public enum FaceDownCards {

            /** Named when the filter admits a card with no characteristics (CR 406.3a). */
            WITHOUT_CHARACTERISTICS,

            /** Never named: "a face-up exiled card". */
            EXCLUDED,

            /**
             * Judged by its face when the controller of the effect may look at it (CR 406.3: "you may look at the
             * cards exiled with …", The Dragon-Kami Reborn's hatching cards), else as a card with no characteristics
             * (CR 406.3a).
             */
            BY_FACE_IF_YOU_MAY_LOOK
        }
    }

    /**
     * "The cards exiled with this artifact", "the exiled card" of a linked ability (CR 607.2a): the cards exiled with
     * the source, as the permanent it is or last was, that are still in exile, by an ability of the copy effect that
     * supplied the reading ability, so a reader the source has as a copy doesn't read what it exiled before it became
     * one (CR 607.1, 707.7; {@code ExiledCardEntry.copyScopeId}); with a {@code filter}, those matching
     * it as they are now, a card exiled face down as one with no characteristics (CR 406.3a). With an
     * {@code abilityLink}, only the cards the source's ability of that link exiled: an ability the source gained
     * exiles under a link of its own, so "creature cards exiled with it" doesn't read them (CR 607.2a, 607.5). With
     * {@link #UNLINKED}, only the cards an exiling ability that records no link exiled: the source's own imprint or
     * "exile target card" ability, not one it has as a copy (Dermotaxi's ruling).
     *
     * @param owners      "you own": whose cards of them; {@code null} for everybody's
     * @param filter      which of them; {@code null} for all of them
     * @param abilityLink the link the exiling ability records on each card it exiles; {@link #UNLINKED} for the cards
     *                    exiled with no link; {@code null} for every card exiled with the source
     */
    record ExiledWithSource(PlayerSubject owners, CardPredicate filter, String abilityLink) implements CardSubject {

        /** The {@code abilityLink} naming the cards exiled with the source under no link. */
        public static final String UNLINKED = "unlinked";

        /**
         * The link an imprint exile records ("Imprint — exile target artifact card from a graveyard", "exile another
         * artifact you control"), so "all cards exiled with it" of the same object reads only what that ability exiled,
         * not a card a borrowed or copier's exile put there (CR 607.2a).
         */
        public static final String IMPRINT = "imprint";

        /**
         * The link the craft cost records on the cards it exiles: "the exiled cards used to craft it" are only those
         * (CR 702.167c).
         */
        public static final String CRAFT = "craft";

        public ExiledWithSource {
            if (owners != null && owners.declaresTarget()) {
                throw new IllegalArgumentException("The effect reading the cards declares a player target: " + owners);
            }
        }

        public ExiledWithSource(PlayerSubject owners, CardPredicate filter) {
            this(owners, filter, null);
        }
    }

    /**
     * "The last chosen card" of a pair of linked abilities (CR 607.2d), "Pay 1 life: Choose a creature card exiled with
     * Koh. Koh has all activated and triggered abilities of the last chosen card": of the cards {@code cards} names,
     * the one the source's {@code choice} last chose, while it is still one of them ("still exiled with this"); none
     * when it chose none, or that card has left them. Only a choice made while the same copy effect supplied the
     * source's abilities counts (CR 607.1, 707.7).
     *
     * @param cards  among which cards ({@code Subjects.exiledWithSource()})
     * @param choice the linked choice that names the card
     */
    record LinkedChosen(CardSubject cards, LinkedChoice choice) implements CardSubject {

        public LinkedChosen {
            Objects.requireNonNull(cards, "cards");
            Objects.requireNonNull(choice, "choice");
            if (cards.namesTargets()) {
                throw new IllegalArgumentException("The chosen card is no target: " + cards);
            }
        }
    }

    /**
     * "The top card of the face-down pile exiled with this" (Mangara's Tome, Parallel Thoughts): the first {@code count}
     * of the cards {@code cards} names, in the order their zone keeps them; none when it names none. The cards exiled
     * with a source are kept in the order they were exiled, the pile's shuffle included, so the first is the pile's top
     * card; the cards a search found are named in the order they were found.
     *
     * @param cards among which cards, in their zone's order
     * @param count how many of them at most
     */
    record TopOf(CardSubject cards, int count) implements CardSubject {

        public TopOf {
            Objects.requireNonNull(cards, "cards");
            if (count < 1) {
                throw new IllegalArgumentException("The top of several cards is at least one: " + count);
            }
            if (cards.namesTargets()) {
                throw new IllegalArgumentException("The top card of a pile is no target: " + cards);
            }
        }

        @Override
        public boolean inHiddenZone() {
            return cards.inHiddenZone();
        }
    }

    /**
     * "The last chosen card" of several choices added up ({@code RepeatEffect.addingUp} of {@code StepKind.CHOOSE}): the
     * last of the cards {@code cards} names; none when it names none.
     *
     * @param cards among which cards, in the order they were chosen
     */
    record LastOf(CardSubject cards) implements CardSubject {

        public LastOf {
            Objects.requireNonNull(cards, "cards");
            if (cards.namesTargets()) {
                throw new IllegalArgumentException("The last of several cards is no target: " + cards);
            }
        }

        @Override
        public boolean inHiddenZone() {
            return cards.inHiddenZone();
        }
    }

    /**
     * "The rest", "each other card exiled with it": the cards {@code cards} names but those {@code excluded} names.
     *
     * @param cards    among which cards
     * @param excluded which of them aren't named
     */
    record Except(CardSubject cards, CardSubject excluded) implements CardSubject {

        public Except {
            Objects.requireNonNull(cards, "cards");
            Objects.requireNonNull(excluded, "excluded");
            if (cards.declaresTarget() || excluded.declaresTarget()) {
                throw new IllegalArgumentException("Neither part of \"the rest\" is a target");
            }
        }

        @Override
        public List<TargetGraveyardCards> targetGraveyardCards() {
            return cards.targetGraveyardCards();
        }

        @Override
        public boolean inHiddenZone() {
            return cards.inHiddenZone();
        }

        @Override
        public boolean lookedAt() {
            return cards.lookedAt();
        }
    }

    /**
     * "Cards in your graveyard and/or hand": every card each of {@code subjects} names, in their order, each card once.
     * None of them declares a target. "Target creature card and up to one target Wizard creature card from your
     * graveyard" is this of the two target groups.
     *
     * @param subjects the subjects joined, at least two
     */
    record AllOf(List<CardSubject> subjects) implements CardSubject {

        public AllOf {
            subjects = List.copyOf(subjects);
            if (subjects.size() < 2) {
                throw new IllegalArgumentException("AllOf joins at least two subjects: " + subjects);
            }
            if (subjects.stream().anyMatch(CardSubject::declaresTarget)) {
                throw new IllegalArgumentException("AllOf joins no target subject: " + subjects);
            }
        }

        @Override
        public List<TargetGraveyardCards> targetGraveyardCards() {
            return subjects.stream().flatMap(subject -> subject.targetGraveyardCards().stream()).toList();
        }

        @Override
        public boolean inHiddenZone() {
            return subjects.stream().anyMatch(CardSubject::inHiddenZone);
        }
    }

    /**
     * "Up to three target cards from a single graveyard", "up to four target cards in your graveyard": every card the
     * spell targets in a graveyard of {@code scope}, while it is still there and matches {@code filter}; an illegal
     * target is not named (CR 608.2b). It declares no target: the card declares the targets
     * ({@code target(new GraveyardCardPredicateTargetFilter(filter, scope), 0, maxTargets)}; an activated ability its
     * target filters, {@code List.of(new GraveyardCardPredicateTargetFilter(filter, scope))}, min 0, max
     * {@code maxTargets}), and as the spell is cast or the ability activated it is how the cast and activation paths
     * know to ask for up to {@code maxTargets} of them, from one graveyard where {@code singleGraveyard} says so; a
     * triggered ability's target group of graveyard cards is its graveyard target (The Moonbase's
     * {@code PutCardsOntoBattlefieldEffect}). So several steps of the spell can read the same targets: a put, a choice among
     * them, and "the rest" ({@link Except}). The steps that can name it are {@code PutCardsIntoLibraryEffect},
     * {@code PutCardsIntoHandEffect}, {@code PutCardsOntoBattlefieldEffect}, {@code ChooseCardEffect} and
     * {@code ExileCardsEffect.cards} (found by {@code CardEffect.graveyardTargets}).
     *
     * <p>"X target cards from target player's graveyard" ({@link #xFromTargetPlayersGraveyard}) is exactly X of them,
     * all in the graveyard of the player the spell targets (another step's {@code Subjects.targetPlayer()} declares
     * that target): a spell's cast path (not a flashback cast, an activation or a trigger) asks for exactly X there and
     * refuses the cast when there aren't X, and as the spell
     * resolves the subject names those still in that player's graveyard, even when the player has become an illegal
     * target (Suffer the Past's ruling).
     *
     * <p>"Two target creature cards in your graveyard" ({@link #exactly}) is exactly {@code maxTargets} of them: a
     * spell's cast path asks for that many and refuses the cast when there aren't that many it could target (CR 601.2c),
     * and the spell can't be cast then either. As it resolves the subject names those still legal, so one target that
     * left the graveyard leaves the other to be named (Victimize's ruling).
     *
     * <p>"Any number of target creature cards with total power 10 or less" ({@link #withTotalPowerAtMost}) caps the
     * total of the chosen cards' powers, as they are in the graveyard, as they are chosen. As the spell or ability
     * resolves, the targets still legal on their own are judged together again: when their total power has grown past
     * the cap (a characteristic-defining ability), every one of them is illegal (Nethroi's and Reunion of the House's
     * rulings), so a spell or ability with no other target doesn't resolve (CR 608.2b).
     *
     * @param filter          which cards; {@code null} for every card
     * @param scope           whose graveyards; with {@code ofTargetPlayer} every graveyard, as the player names it
     * @param min             how many have to be chosen at least: 0 for "up to", the same as {@code max} for exactly that
     *                        many
     * @param max             how many may be chosen at most, {@link #ANY_NUMBER} for "any number of"
     * @param singleGraveyard whether all of them come from one graveyard
     * @param ofTargetPlayer  whether they come from the graveyard of the player the spell targets
     * @param other           "other target card": whether they differ from the cards the target groups before this one
     *                        chose. Without it a card may be chosen for each of several groups (CR 115.3)
     * @param eachTimeChosen  whether every effect naming it takes cards of its own, though another names the same ones:
     *                        the effect of a mode that may be chosen more than once (CR 700.2d)
     * @param chosenByAnOpponent "of an opponent's choice": an opponent chooses them, not the player who targets with them
     * @param together        what the cards chosen have to be together; {@code null} for nothing
     */
    record TargetGraveyardCards(CardPredicate filter, GraveyardSearchScope scope, DynamicAmount min, DynamicAmount max,
                                boolean singleGraveyard, boolean ofTargetPlayer, boolean other,
                                boolean eachTimeChosen, boolean chosenByAnOpponent, Together together)
            implements CardSubject {

        /** "Any number of target cards": as many as there are. */
        public static final DynamicAmount ANY_NUMBER = new Fixed(Integer.MAX_VALUE);

        private static final DynamicAmount NONE = new Fixed(0);

        /** What the cards chosen for one target group have to be together, past matching its filter one by one. */
        public sealed interface Together {

            /** "Two target creature cards that share a creature type". */
            record SharingACreatureType() implements Together {
            }

            /**
             * "Up to one target creature card and up to one target land card", "for each color, up to one target creature
             * card of that color": each card is chosen for one of {@code filters}, and each of those takes one card at most.
             */
            record OneForEach(List<CardPredicate> filters) implements Together {
                public OneForEach {
                    filters = List.copyOf(filters);
                }
            }

            /**
             * "Target artifact card and target creature card": each of {@code types} has a card chosen for it, a card
             * with several of them possibly for each (CR 115.3).
             */
            record CoveringEach(Set<CardType> types) implements Together {
                public CoveringEach {
                    types = Collections.unmodifiableSet(new TreeSet<>(types));
                }
            }

            /**
             * "Target creature cards of the creature type of your choice": all of one creature type, chosen as the spell
             * is cast, before the cards (CR 601.2b). It holds for them as the spell resolves too.
             */
            record OfACreatureTypeOfYourChoice() implements Together {
            }

            /** "With total power {@code most} or less". */
            record TotalPowerAtMost(int most) implements Together {
                public TotalPowerAtMost {
                    if (most < 0) {
                        throw new IllegalArgumentException("A total power cap cannot be negative: " + most);
                    }
                }
            }

            /** "Target creature cards with different names" (CR 201.2b). */
            record WithDifferentNames() implements Together {
            }

            /** "Target cards with different mana values". */
            record WithDifferentManaValues() implements Together {
            }

            /** "With total mana value {@code most} or less". */
            record TotalManaValueAtMost(DynamicAmount most) implements Together {
            }
        }

        public TargetGraveyardCards {
            Objects.requireNonNull(scope, "scope");
            Objects.requireNonNull(min, "min");
            Objects.requireNonNull(max, "max");
            if (min instanceof Fixed(int least) && max instanceof Fixed(int most)
                    && (most < 0 || least < 0 || least > most)) {
                throw new IllegalArgumentException("Between how many target cards: " + least + " and " + most);
            }
        }

        /** Up to {@code max} target cards in the graveyards of {@code scope}. */
        public static TargetGraveyardCards upTo(CardPredicate filter, GraveyardSearchScope scope, DynamicAmount max) {
            return new TargetGraveyardCards(filter, scope, NONE, max, false, false, false, false, false, null);
        }

        /** Up to {@code max} target cards in the graveyard of the player the spell targets. */
        public static TargetGraveyardCards upToOfTargetPlayer(CardPredicate filter, DynamicAmount max) {
            return new TargetGraveyardCards(filter, GraveyardSearchScope.ALL_GRAVEYARDS, NONE, max, true, true, false,
                    false, false, null);
        }

        /** "X target [filter] cards from target player's graveyard"; {@code null} for any card. */
        public static TargetGraveyardCards xFromTargetPlayersGraveyard(CardPredicate filter) {
            return upToOfTargetPlayer(filter, new XValue()).exactly();
        }

        /** "From a single graveyard". */
        public TargetGraveyardCards fromASingleGraveyard() {
            return new TargetGraveyardCards(filter, scope, min, max, true, ofTargetPlayer, other, eachTimeChosen, chosenByAnOpponent, together);
        }

        /** "With total power {@code max} or less": the chosen cards' powers add up to no more than that. */
        public TargetGraveyardCards withTotalPowerAtMost(int max) {
            return choosing(new Together.TotalPowerAtMost(max));
        }

        /** "With total mana value {@code max} or less": the chosen cards' mana values add up to no more than that. */
        public TargetGraveyardCards withTotalManaValueAtMost(int max) {
            return withTotalManaValueAtMost(new Fixed(max));
        }

        /** {@link #withTotalManaValueAtMost(int)}, the most counted as the targets are chosen ("X or less"). */
        public TargetGraveyardCards withTotalManaValueAtMost(DynamicAmount max) {
            return choosing(new Together.TotalManaValueAtMost(max));
        }

        /** The cards chosen have to be {@code together}. */
        public TargetGraveyardCards choosing(Together together) {
            return new TargetGraveyardCards(filter, scope, min, max, singleGraveyard, ofTargetPlayer, other, eachTimeChosen,
                    chosenByAnOpponent, together);
        }

        /** "Two target creature cards": exactly as many as {@code max}, not up to that many (CR 601.2c). */
        public TargetGraveyardCards exactly() {
            return atLeast(max);
        }

        /** "One or two target cards": at least {@code least} of them (CR 601.2c). */
        public TargetGraveyardCards atLeast(DynamicAmount least) {
            return new TargetGraveyardCards(filter, scope, least, max, singleGraveyard, ofTargetPlayer, other,
                    eachTimeChosen, chosenByAnOpponent, together);
        }

        /** "Other target card": none that a target group before this one chose. */
        public TargetGraveyardCards otherThanEarlierTargets() {
            return new TargetGraveyardCards(filter, scope, min, max, singleGraveyard, ofTargetPlayer, true, eachTimeChosen,
                    chosenByAnOpponent, together);
        }

        /** Of a mode that may be chosen more than once: each time it is, the effect takes targets of its own (CR 700.2d). */
        public TargetGraveyardCards eachTimeItsModeIsChosen() {
            return new TargetGraveyardCards(filter, scope, min, max, singleGraveyard, ofTargetPlayer, other, true,
                    chosenByAnOpponent, together);
        }

        /** "Target creature card of an opponent's choice": an opponent the ability's controller chooses chooses it. */
        public TargetGraveyardCards ofAnOpponentsChoice() {
            return new TargetGraveyardCards(filter, scope, min, max, singleGraveyard, ofTargetPlayer, other, eachTimeChosen,
                    true, together);
        }

        /** The most that may be chosen where the text fixes it, and no bound where it is counted. */
        public int maxTargets() {
            return max instanceof Fixed(int most) ? most : Integer.MAX_VALUE;
        }

        /** The fewest that may be chosen where the text fixes it, and 0 where they are counted ("X target cards"). */
        public int minTargets() {
            return min instanceof Fixed(int least) ? least : 0;
        }

        /** The most their powers may add up to; {@code null} for no cap. */
        public Integer maxTotalPower() {
            return together instanceof Together.TotalPowerAtMost(int most) ? most : null;
        }

        @Override
        public List<TargetGraveyardCards> targetGraveyardCards() {
            return List.of(this);
        }
    }

    /**
     * "Target [filter] card exiled with this creature", "target face-up exiled card", "target card you don't own in
     * exile": the card the effect targets in exile, while it is still there, face up, and still matches (CR 608.2b). A
     * face-down card is never one (CR 406.3a).
     *
     * @param filter           which cards; {@code null} for every card
     * @param exiledWithSource whether it has to be exiled with the source, as the permanent it is or last was, by an
     *                         ability of the reading ability's copy effect (CR 607.1, 707.7)
     * @param owner            whose card it has to be
     * @param linkedScope      for an ability a copy kept through "has this ability", the copy effect it was kept from,
     *                         whose exiles it reads instead (CR 607.1a); {@code null} otherwise
     * @param abilityLink      for an ability gained with the exile ability it is linked to, the link that one records on
     *                         what it exiles (CR 607.5); {@code null} otherwise
     */
    record TargetExiledCard(CardPredicate filter, boolean exiledWithSource, PlayerRelation owner,
                            LinkedCopyScope linkedScope, String abilityLink) implements CardSubject {

        public TargetExiledCard {
            Objects.requireNonNull(owner, "owner");
        }

        public TargetExiledCard(CardPredicate filter, boolean exiledWithSource, PlayerRelation owner) {
            this(filter, exiledWithSource, owner, null, null);
        }

        /**
         * This subject as an ability kept from the copy effect {@code scope} reads it; one already kept keeps its first
         * link, so a chain of copies stays linked to the printed exile ability (CR 607.1a).
         */
        public TargetExiledCard keptFrom(LinkedCopyScope scope) {
            return !exiledWithSource || linkedScope != null ? this
                    : new TargetExiledCard(filter, exiledWithSource, owner, scope, abilityLink);
        }

        /** This subject among only the cards the source's ability of {@code link} exiled. */
        public TargetExiledCard exiledBy(String link) {
            return exiledWithSource ? new TargetExiledCard(filter, true, owner, linkedScope, link) : this;
        }

        @Override
        public boolean declaresTarget() {
            return true;
        }

        @Override
        public TargetSpec targetSpec() {
            return TargetSpec.benign(new TargetPredicate.ExiledCards(
                    filter == null ? new CardTruePredicate() : filter, exiledWithSource, owner, false, linkedScope,
                    abilityLink));
        }
    }

    /**
     * "The top card of your graveyard", "if the top card of target player's graveyard is a creature card, that card":
     * the last card put into each named player's graveyard, if it matches {@code filter}; "the top two cards of your
     * graveyard" is {@code count} 2, the last {@code count} cards put there (fewer if it holds fewer), each named if it
     * matches {@code filter}. "The top creature card of your graveyard" passes over the cards above it that don't match
     * ({@code topmostMatching}).
     *
     * @param owners whose graveyards
     * @param filter what each card has to be; {@code null} for any card
     * @param count  how many cards from the top are read
     * @param topmostMatching whether only cards matching {@code filter} count among those
     */
    record TopOfGraveyard(PlayerSubject owners, CardPredicate filter, int count, boolean topmostMatching)
            implements CardSubject, GraveyardOrderReader {

        public TopOfGraveyard {
            Objects.requireNonNull(owners, "owners");
            if (count < 1) {
                throw new IllegalArgumentException("The top of a graveyard is at least one card: " + count);
            }
        }

        public TopOfGraveyard(PlayerSubject owners, CardPredicate filter) {
            this(owners, filter, 1, false);
        }

        @Override
        public boolean declaresTarget() {
            return owners.declaresTarget();
        }
    }

    /**
     * "A creature card from your hand", "all land cards from it", "the cards in their hand": the cards matching
     * {@code filter} in the hands of the players {@code owners} names. A hand is hidden (CR 400.2): a player choosing
     * among them is shown only their own (CR 402.3), and a step that moves them to a hidden zone doesn't name them.
     *
     * @param owners whose hands
     * @param filter which cards; {@code null} for every card
     */
    record InHand(PlayerSubject owners, CardPredicate filter) implements CardSubject {

        public InHand {
            Objects.requireNonNull(owners, "owners");
        }

        @Override
        public boolean declaresTarget() {
            return owners.declaresTarget();
        }

        @Override
        public boolean inHiddenZone() {
            return true;
        }
    }

    /**
     * "A random instant card from your library": the cards matching {@code filter} in the libraries of the players
     * {@code owners} names. A library is hidden (CR 400.2): only a choice at random is made among them.
     *
     * @param owners whose libraries
     * @param filter which cards; {@code null} for every card
     */
    record InLibrary(PlayerSubject owners, CardPredicate filter) implements CardSubject {

        public InLibrary {
            Objects.requireNonNull(owners, "owners");
        }

        @Override
        public boolean declaresTarget() {
            return owners.declaresTarget();
        }

        @Override
        public boolean inHiddenZone() {
            return true;
        }
    }

    /**
     * "The topmost creature card in your library", "the top land card in your library": in the library of each player
     * {@code owners} names, the card nearest the top that matches {@code filter} as it is now, if one does. A library
     * is hidden (CR 400.2): nobody is shown which card it is.
     *
     * @param owners whose libraries
     * @param filter what that card has to be; {@code null} for the top card
     */
    record TopmostInLibrary(PlayerSubject owners, CardPredicate filter) implements CardSubject {

        public TopmostInLibrary {
            Objects.requireNonNull(owners, "owners");
        }

        @Override
        public boolean declaresTarget() {
            return owners.declaresTarget();
        }

        @Override
        public boolean inHiddenZone() {
            return true;
        }
    }

    /**
     * "Cards you own from outside the game": the matching cards the players {@code owners} names own outside the game
     * (their sideboards; CR 400.11), judged as they are, since no effect of the game applies to them. Nobody else may
     * see them, so a choice among them names none.
     *
     * @param owners whose cards
     * @param filter which cards; {@code null} for every card
     */
    record OutsideTheGame(PlayerSubject owners, CardPredicate filter) implements CardSubject {

        public OutsideTheGame {
            Objects.requireNonNull(owners, "owners");
        }

        @Override
        public boolean declaresTarget() {
            return owners.declaresTarget();
        }

        @Override
        public boolean inHiddenZone() {
            return true;
        }
    }

    /**
     * "Spells you control and cards you own that aren't on the battlefield" (Celestial Dawn), "creature spells you
     * control and creature cards you own that aren't on the battlefield" (Biotransference), "all cards that aren't on
     * the battlefield, spells" (Mycosynth Lattice): the part of a static characteristic grant
     * ({@link GrantColorEffect}, {@link GrantCardTypeEffect}, {@link GrantSubtypeEffect}, {@link GrantSupertypeEffect})
     * that reaches past the battlefield. It names each spell a player {@code spellControllers} names controls and each
     * card a player {@code owners} names owns in any zone but the battlefield (the stack included: a spell that is a
     * card is also a card outside the battlefield), matching {@code filter} as it is now. A token is no card, so only
     * the spell part names a spell copy. Read only as a static ability's one-card form
     * ({@code SubjectResolutionService.namesCardOutsideTheBattlefield}); a resolving effect can't use it.
     *
     * @param owners           whose cards outside the battlefield; {@code null} for nobody's
     * @param spellControllers whose spells; {@code null} for nobody's
     * @param filter           which cards and spells; {@code null} for every one
     */
    record OutsideTheBattlefield(PlayerSubject owners, PlayerSubject spellControllers, CardPredicate filter)
            implements CardSubject {

        public OutsideTheBattlefield {
            if (owners == null && spellControllers == null) {
                throw new IllegalArgumentException("Cards outside the battlefield need owners or spell controllers");
            }
            if (owners != null && owners.declaresTarget()
                    || spellControllers != null && spellControllers.declaresTarget()) {
                throw new IllegalArgumentException("A static grant's cards declare no target: " + owners + ", "
                        + spellControllers);
            }
        }

        @Override
        public boolean inHiddenZone() {
            return true;
        }
    }

    /**
     * "Your commander from the command zone", "this card from the command zone": the cards matching {@code filter} in
     * the command zones of the players {@code owners} names.
     *
     * @param owners whose command zones
     * @param filter which cards; {@code null} for every card
     */
    record InCommandZone(PlayerSubject owners, CardPredicate filter) implements CardSubject {

        public InCommandZone {
            Objects.requireNonNull(owners, "owners");
        }

        @Override
        public boolean declaresTarget() {
            return owners.declaresTarget();
        }
    }

    /**
     * "All creature cards you own with mana value 2 or less", "each card you own with {X} in its mana cost" (digital
     * only): every card matching {@code filter} that a player {@code owners} names owns, in every zone: library,
     * hand, graveyard, command zone, exile, the battlefield (a nontoken permanent's card, judged as the permanent is
     * now and named as its own physical card, which a copy effect doesn't change) and the stack (a spell's card; no
     * copy of a spell, which is no card, CR 707.10). Only for the perpetual verbs, which change the cards themselves:
     * it names cards no mover may move.
     *
     * @param owners whose cards
     * @param filter which cards; {@code null} for every card
     */
    record Owned(PlayerSubject owners, CardPredicate filter) implements CardSubject {

        public Owned {
            Objects.requireNonNull(owners, "owners");
            if (owners.declaresTarget()) {
                throw new IllegalArgumentException("The effect reading the cards declares a player target: " + owners);
            }
        }

        @Override
        public boolean inHiddenZone() {
            return true;
        }
    }

    /**
     * "Each card with the most votes or tied for most votes" ({@link VoteEffect.Tally#MOST}), "each card with one or more
     * votes" ({@link VoteEffect.Tally#ANY}): the cards the most recent vote of the same resolution ({@code VoteEffect})
     * was cast for, by the votes each received, those still in the graveyard or exile they were voted for in (a card
     * that moves is a new object, CR 400.7). A step result.
     *
     * @param tally which voted cards are named
     */
    record Voted(VoteEffect.Tally tally) implements CardSubject {

        public Voted {
            Objects.requireNonNull(tally, "tally");
            if (tally == VoteEffect.Tally.NONE) {
                throw new IllegalArgumentException("The cards that received no votes are not recorded");
            }
        }
    }
}
