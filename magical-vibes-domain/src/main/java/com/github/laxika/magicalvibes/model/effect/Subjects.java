package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithCardsPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsChosenPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceOrPairedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSpecificPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerIdPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The named factory behind every {@link PermanentSubject}, {@link PlayerSubject} and {@link CardSubject}, so an effect reads like its card
 * text: {@code controllerOf(triggering())} is "that creature's controller". The variants are listed in
 * {@code agent-docs/SUBJECTS_REFERENCE.md}.
 */
public final class Subjects {

    private static final PermanentSubject SOURCE = new PermanentSubject.Source();
    private static final PermanentSubject TARGET = new PermanentSubject.Target(null);
    private static final PermanentSubject TARGET_DECLARED_ELSEWHERE = new PermanentSubject.TargetDeclaredElsewhere();
    private static final PermanentSubject PAID_AS_COST = new PermanentSubject.PaidAsCost();
    private static final PermanentSubject CONVOKED = new PermanentSubject.Convoked();
    private static final PermanentSubject ALL_TARGETS = new PermanentSubject.AllTargets(null);
    private static final PermanentSubject ATTACHED = new PermanentSubject.Attached();
    private static final PermanentSubject ATTACHED_CREATURE = new PermanentSubject.Attached(true);
    private static final PermanentSubject LAST_ATTACHED_CREATURE = new PermanentSubject.Attached(true, true);
    private static final PermanentSubject LAST_ATTACHED_CREATURE_THAT_LEFT =
            new PermanentSubject.Attached(true, true, true);
    private static final PermanentSubject ATTACHED_OR_SOURCE = new PermanentSubject.AttachedOrSource();
    private static final PermanentSubject ATTACHED_AT_TRIGGER = new PermanentSubject.AttachedAtTrigger();
    private static final PermanentSubject TRIGGERING = new PermanentSubject.Triggering();
    private static final PermanentSubject TRIGGERING_ALL = new PermanentSubject.TriggeringAll();
    private static final PermanentSubject TRIGGERING_OR_SOURCE = new PermanentSubject.TriggeringOrSource();
    private static final PermanentSubject TRIGGERING_CARD = new PermanentSubject.TriggeringCard();
    private static final PermanentSubject TARGET_SPELL = new PermanentSubject.TargetSpell();
    private static final PermanentSubject TARGET_ABILITY_SOURCE = new PermanentSubject.TargetAbilitySource(null);
    private static final PermanentSubject TRIGGERING_SPELL = new PermanentSubject.TriggeringSpell();
    private static final PermanentSubject RETURNED = new PermanentSubject.Returned();
    private static final PermanentSubject GRANTER = new PermanentSubject.Granter(null);
    private static final PermanentSubject RETURNED_THIS_RESOLUTION = new PermanentSubject.ReturnedThisResolution();
    private static final PermanentSubject RETURNED_THIS_RESOLUTION_OR_SOURCE =
            new PermanentSubject.ReturnedThisResolutionOrSource();
    private static final PermanentSubject EXILED_THIS_RESOLUTION = new PermanentSubject.ExiledThisResolution();
    private static final PermanentSubject TRIGGERING_ATTACKERS = new PermanentSubject.TriggeringAttackers(null);
    private static final PermanentSubject TRIGGERING_SPELL_TARGETS = new PermanentSubject.TriggeringSpellTargets();
    private static final PermanentSubject CREATED_THIS_RESOLUTION = new PermanentSubject.CreatedThisResolution(false);
    private static final PermanentSubject CREATED_BY_EFFECT_THIS_RESOLUTION =
            new PermanentSubject.CreatedThisResolution(true);
    private static final PermanentSubject ATTACHED_AND_SHARING_CREATURE_TYPE =
            new PermanentSubject.AttachedAndSharingCreatureType();

    private static final PlayerSubject YOU = new PlayerSubject.You();
    private static final PlayerSubject TARGET_PLAYER = new PlayerSubject.TargetPlayer(null, true);
    private static final PlayerSubject TARGET_OPPONENT =
            new PlayerSubject.TargetPlayer(null, true, false, PlayerRelation.OPPONENT);
    private static final PlayerSubject TARGET_PLAYER_DECLARED_ELSEWHERE = new PlayerSubject.TargetPlayer(null, false);
    private static final PlayerSubject TARGET_PLAYER_CHOSEN_AT_RANDOM = new PlayerSubject.TargetPlayer(null, true, true);
    private static final PlayerSubject EACH_PLAYER = new PlayerSubject.Each(PlayerSubject.Relation.ALL);
    private static final PlayerSubject EACH_OPPONENT = new PlayerSubject.Each(PlayerSubject.Relation.OPPONENTS);
    private static final PlayerSubject TRIGGERING_PLAYER = new PlayerSubject.TriggeringPlayer();
    private static final PlayerSubject ACTIVE_PLAYER = new PlayerSubject.ActivePlayer();
    private static final PlayerSubject DEFENDING_PLAYER = new PlayerSubject.DefendingPlayer();
    private static final PlayerSubject ENCHANTED_PLAYER = new PlayerSubject.EnchantedPlayer();
    private static final PlayerSubject CHOSEN_PLAYER = new PlayerSubject.ChosenPlayer();
    private static final PlayerSubject CHOSEN_PLAYERS = new PlayerSubject.ChosenPlayers();
    private static final PlayerSubject GIFT_OPPONENT = new PlayerSubject.GiftOpponent();
    private static final PlayerSubject ACCEPTED_PLAYERS = new PlayerSubject.AcceptedPlayers();
    private static final PlayerSubject MODE_CHOOSER = new PlayerSubject.ModeChooser();
    private static final PlayerSubject FACING_PLAYER = new PlayerSubject.FacingPlayer();
    private static final PlayerSubject PLAYERS_DEALT_DAMAGE = new PlayerSubject.PlayersDealtDamage();
    private static final PlayerSubject SUBGAME_WINNERS = new PlayerSubject.SubgameWinners();

    private static final PermanentPredicate CREATURE = new PermanentIsCreaturePredicate();
    private static final PermanentPredicate LAND = new PermanentIsLandPredicate();
    private static final PermanentPredicate NOT_SOURCE =
            new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate());
    private static final PermanentPredicate TAPPED = new PermanentIsTappedPredicate();

    private static final PermanentSubject SOURCE_AND_PAIRED =
            new PermanentSubject.ControlledBy(EACH_PLAYER, new PermanentIsSourceOrPairedPredicate());
    private static final PermanentSubject CREATURES_YOU_CONTROL = new PermanentSubject.ControlledBy(YOU, CREATURE);
    private static final PermanentSubject OTHER_CREATURES_YOU_CONTROL =
            new PermanentSubject.ControlledBy(YOU, allOfPredicates(NOT_SOURCE, CREATURE));
    private static final PermanentSubject OTHER_TAPPED_CREATURES_YOU_CONTROL =
            new PermanentSubject.ControlledBy(YOU, allOfPredicates(TAPPED, NOT_SOURCE, CREATURE));
    private static final PermanentSubject OTHER_UNTAPPED_CREATURES_YOU_CONTROL =
            new PermanentSubject.ControlledBy(YOU,
                    allOfPredicates(new PermanentNotPredicate(TAPPED), NOT_SOURCE, CREATURE));
    private static final PermanentSubject CREATURES_YOUR_OPPONENTS_CONTROL =
            new PermanentSubject.ControlledBy(EACH_OPPONENT, CREATURE);
    private static final PermanentSubject PERMANENTS_YOU_CONTROL =
            new PermanentSubject.ControlledBy(YOU, new PermanentTruePredicate());
    private static final PermanentSubject OTHER_PERMANENTS_YOU_CONTROL =
            new PermanentSubject.ControlledBy(YOU, NOT_SOURCE);
    private static final PermanentSubject CREATURES_TARGET_PLAYER_CONTROLS =
            new PermanentSubject.ControlledBy(TARGET_PLAYER, CREATURE);
    private static final PermanentSubject LANDS_TARGET_PLAYER_CONTROLS =
            new PermanentSubject.ControlledBy(TARGET_PLAYER, LAND);
    private static final PermanentSubject ALL_CREATURES = new PermanentSubject.ControlledBy(EACH_PLAYER, CREATURE);
    private static final PermanentSubject OTHER_CREATURES =
            new PermanentSubject.ControlledBy(EACH_PLAYER, allOfPredicates(NOT_SOURCE, CREATURE));
    private static final PermanentSubject ALL_PERMANENTS =
            new PermanentSubject.ControlledBy(EACH_PLAYER, new PermanentTruePredicate());
    private static final PermanentSubject OTHER_PERMANENTS = new PermanentSubject.ControlledBy(EACH_PLAYER, NOT_SOURCE);
    private static final PermanentSubject CREATURES_ENCHANTED_PLAYER_CONTROLS =
            new PermanentSubject.ControlledBy(ENCHANTED_PLAYER, CREATURE);
    private static final PermanentSubject LANDS_YOU_CONTROL = new PermanentSubject.ControlledBy(YOU, LAND);
    private static final PermanentSubject LANDS_YOUR_OPPONENTS_CONTROL =
            new PermanentSubject.ControlledBy(EACH_OPPONENT, LAND);
    private static final PermanentSubject ALL_LANDS = new PermanentSubject.ControlledBy(EACH_PLAYER, LAND);
    private static final PermanentSubject OTHER_LANDS =
            new PermanentSubject.ControlledBy(EACH_PLAYER, allOfPredicates(NOT_SOURCE, LAND));

    private Subjects() {
    }

    /** "This permanent". */
    public static PermanentSubject source() {
        return SOURCE;
    }

    /** "Target permanent": the targets the stack entry assigns to the effect. */
    public static PermanentSubject target() {
        return TARGET;
    }

    /** The targets chosen for target group {@code group}. */
    public static PermanentSubject target(int group) {
        return new PermanentSubject.Target(group);
    }

    /** Every permanent target of the stack entry, across all its target groups ("untap up to four target permanents"). */
    public static PermanentSubject allTargets() {
        return ALL_TARGETS;
    }

    /**
     * The targets of the stack entry that match {@code filter} as the effect applies ("destroy any of them that are
     * Walls"); the filter is no target restriction.
     */
    public static PermanentSubject allTargets(PermanentPredicate filter) {
        return filter == null ? ALL_TARGETS : new PermanentSubject.AllTargets(filter);
    }

    /** "Enchanted permanent": what the source Aura or Equipment is attached to, whatever it is. */
    public static PermanentSubject attached() {
        return ATTACHED;
    }

    /**
     * "Enchanted creature", "equipped creature": what the source Aura or Equipment is attached to, which a resolving
     * effect names only while it is a creature.
     */
    public static PermanentSubject attachedCreature() {
        return ATTACHED_CREATURE;
    }

    /**
     * "The creature it was last enchanting": {@link #attachedCreature()}, except that a source that left the
     * battlefield unattached (its host left first) still names the host the stack entry recorded. Only for cards
     * whose rulings say so (Bind the Monster); "enchanted creature" otherwise names nothing then.
     */
    public static PermanentSubject lastAttachedCreature() {
        return LAST_ATTACHED_CREATURE;
    }

    /**
     * {@link #lastAttachedCreature()}, except that an Aura that fell off a creature that stayed on the battlefield names
     * nothing (it last existed enchanting nothing, CR 608.2h, 704.5m); the recorded host is named only once it left
     * too (Dizzying Gaze: the enchanted creature died before the ability resolved).
     */
    public static PermanentSubject lastAttachedCreatureThatLeft() {
        return LAST_ATTACHED_CREATURE_THAT_LEFT;
    }

    /** "This creature ... If it's an Aura, enchanted creature ... instead": the host while attached, else the source. */
    public static PermanentSubject attachedOrSource() {
        return ATTACHED_OR_SOURCE;
    }

    /**
     * "That creature" naming the host from the trigger condition: the permanent the source was attached to when the
     * ability triggered or was activated, or the one the triggering Aura became attached to.
     */
    public static PermanentSubject attachedAtTrigger() {
        return ATTACHED_AT_TRIGGER;
    }

    /** "It", "that creature": the permanent the trigger event was about. */
    public static PermanentSubject triggering() {
        return TRIGGERING;
    }

    /** "Them", "each of them": every permanent the trigger event was about (the group of a "one or more" event). */
    public static PermanentSubject triggeringAll() {
        return TRIGGERING_ALL;
    }

    /** "It" after "whenever this creature or equipped creature attacks": the recorded permanent, else the source. */
    public static PermanentSubject triggeringOrSource() {
        return TRIGGERING_OR_SOURCE;
    }

    /**
     * "That card": the spell cast or land played the trigger was about; with {@link #ownerOf}, also the card a
     * graveyard or zone-change event was about, or the permanent that entered, as it is or last was.
     */
    public static PermanentSubject triggeringCard() {
        return TRIGGERING_CARD;
    }

    /** "Target spell", for {@link #controllerOf}: "that spell's controller". Declares nothing by itself. */
    public static PermanentSubject targetSpell() {
        return TARGET_SPELL;
    }

    /**
     * "That permanent" after "counter target activated or triggered ability": the permanent the targeted ability came
     * from, on the stack or as the counter step recorded it. Declares nothing by itself.
     */
    public static PermanentSubject targetAbilitySource() {
        return TARGET_ABILITY_SOURCE;
    }

    /** {@link #targetAbilitySource()} while that permanent matches {@code filter} as the reading effect is applied. */
    public static PermanentSubject targetAbilitySource(PermanentPredicate filter) {
        return new PermanentSubject.TargetAbilitySource(filter);
    }

    /**
     * "Each spell and ability {@code controllers} control", for {@link UnlessPaysEffect#forEach}: those on the stack as
     * the effect is applied, not the resolving one.
     */
    public static PermanentSubject spellsAndAbilitiesControlledBy(PlayerSubject controllers) {
        return new PermanentSubject.SpellsAndAbilities(controllers);
    }

    /** "That spell or ability", for {@link #controllerOf}: the spell or ability the trigger event was about. */
    public static PermanentSubject triggeringSpell() {
        return TRIGGERING_SPELL;
    }

    /** The permanent a preceding "return target card from a graveyard to the battlefield" put onto the battlefield. */
    public static PermanentSubject returned() {
        return RETURNED;
    }

    /** Every permanent an earlier step of the same resolution returned to the battlefield ("exile them again"). */
    public static PermanentSubject returnedThisResolution() {
        return RETURNED_THIS_RESOLUTION;
    }

    /**
     * "It" after "return it to the battlefield" of a dies trigger: the permanent an earlier step of the same resolution
     * returned, else the source as it last existed (Bail Out's "It deals 1 damage to each opponent").
     */
    public static PermanentSubject returnedThisResolutionOrSource() {
        return RETURNED_THIS_RESOLUTION_OR_SOURCE;
    }

    /** The card an earlier step of the same resolution exiled from the effect's target ("return that card"). */
    public static PermanentSubject exiledThisResolution() {
        return EXILED_THIS_RESOLUTION;
    }

    /** "They", "those creatures" in a "whenever you attack" ability: the attackers the trigger event recorded. */
    public static PermanentSubject triggeringAttackers() {
        return TRIGGERING_ATTACKERS;
    }

    /**
     * "Those creatures that are still [filter]": the attackers the trigger event recorded that match {@code filter} as
     * the effect resolves ("each creature in that band", those still attacking, CR 702.22f).
     */
    public static PermanentSubject triggeringAttackers(PermanentPredicate filter) {
        return new PermanentSubject.TriggeringAttackers(Objects.requireNonNull(filter, "filter"));
    }

    /**
     * "Those creatures": the targets of the spell the trigger event was about, else, with no triggering spell, the
     * effect's own targets (declared by the card, not by this subject).
     */
    public static PermanentSubject triggeringSpellTargets() {
        return TRIGGERING_SPELL_TARGETS;
    }

    /**
     * "Those tokens": the permanents an earlier step of the same resolution created, those a replacement added included
     * ("that token gains haste" applies to Chatterfang's Squirrels too, its ruling).
     */
    public static PermanentSubject createdThisResolution() {
        return CREATED_THIS_RESOLUTION;
    }

    /**
     * "It" of "create a token, then attach this to it": the permanents an earlier step of the same resolution created
     * itself, not those a replacement added to the creation (Chatterfang's Squirrels).
     */
    public static PermanentSubject createdByEffectThisResolution() {
        return CREATED_BY_EFFECT_THIS_RESOLUTION;
    }

    /** "Enchanted creature and other creatures that share a creature type with it" (the Crowns). */
    public static PermanentSubject attachedAndSharingCreatureType() {
        return ATTACHED_AND_SHARING_CREATURE_TYPE;
    }

    /**
     * "Those creatures": the permanents the most recent {@code kind} step of the same resolution acted on, still on the
     * battlefield ({@link StepKind#PUT_COUNTERS}, {@link StepKind#REMOVE_COUNTERS}, {@link StepKind#DEAL_DAMAGE} only;
     * see {@link PermanentSubject.ThisWay}). A step result.
     */
    public static PermanentSubject thisWay(StepKind kind) {
        return new PermanentSubject.ThisWay(kind);
    }

    /**
     * "If a Dragon is dealt damage this way, destroy it": the permanents {@link #thisWay(StepKind)} names that match
     * {@code filter} as the reading effect is applied.
     */
    public static PermanentSubject thisWay(StepKind kind, PermanentPredicate filter) {
        return new PermanentSubject.ThisWay(kind, filter);
    }

    /**
     * "The first creature they chose", "the second creature they chose": the {@code position}th permanent each chooser
     * chose in the most recent choice step, counted from 1, in the order they chose (see
     * {@link PermanentSubject.NthChosenByEach}). A step result.
     */
    public static PermanentSubject nthChosenByEach(int position) {
        return new PermanentSubject.NthChosenByEach(position);
    }

    /**
     * "Each nontoken artifact destroyed this way", "a duplicate of it" after a return to a hand: the permanents the most
     * recent {@code kind} step moved off the battlefield, as they last existed there (see
     * {@link PermanentSubject.DepartedThisWay}). A step result.
     */
    public static PermanentSubject departedThisWay(StepKind kind) {
        return new PermanentSubject.DepartedThisWay(kind);
    }

    /**
     * "That permanent" naming the target another effect of the same ability declares, read without declaring one (see
     * {@link PermanentSubject.TargetDeclaredElsewhere}).
     */
    public static PermanentSubject targetDeclaredElsewhere() {
        return TARGET_DECLARED_ELSEWHERE;
    }

    /**
     * "The sacrificed creature", "the exiled creature": the permanents the spell's or ability's cost sacrificed, exiled
     * or tapped, as they last existed (see {@link PermanentSubject.PaidAsCost}).
     */
    public static PermanentSubject paidAsCost() {
        return PAID_AS_COST;
    }

    /**
     * "Each creature that convoked this spell": the creatures tapped to pay its convoke cost (see
     * {@link PermanentSubject.Convoked}).
     */
    public static PermanentSubject convokedThisSpell() {
        return CONVOKED;
    }

    /**
     * "Destroy each creature whose coin comes up tails" ({@code false}), "if you win the flip, prevent all combat damage
     * that would be dealt by that creature" ({@code true}): the permanents the resolution's last flip for each of several
     * objects flipped a coin for, by how it came up (see {@link PermanentSubject.FlippedFor}). A step result.
     */
    public static PermanentSubject flippedFor(boolean heads) {
        return new PermanentSubject.FlippedFor(heads);
    }

    /**
     * "Each permanent with the most votes or tied for most votes": the permanents the resolution's last vote named most
     * (see {@link PermanentSubject.Voted}). A step result.
     */
    public static PermanentSubject mostVoted() {
        return new PermanentSubject.Voted(VoteEffect.Tally.MOST);
    }

    /**
     * "Each creature with one or more votes": the permanents the resolution's last vote named (see
     * {@link PermanentSubject.Voted}). A step result.
     */
    public static PermanentSubject votedFor() {
        return new PermanentSubject.Voted(VoteEffect.Tally.ANY);
    }

    /**
     * The permanents {@code permanents} names but those {@code excluded} names ("then exile all other Nightmare tokens
     * you control" after the copy step: {@code except(controlledBy(you(), filter), createdThisResolution())}).
     */
    public static PermanentSubject except(PermanentSubject permanents, PermanentSubject excluded) {
        return new PermanentSubject.Except(permanents, excluded);
    }

    /**
     * "The exiled card", "each card put into a graveyard this way": the cards the most recent step of that kind of the
     * same resolution moved, in the zone it put them in ({@code EXILE}, {@code DESTROY}, {@code SACRIFICE},
     * {@code DISCARD}: "the discarded card"; {@code COUNTER_SPELL}: "that card" after "counter target spell … exile it
     * instead"). A step result.
     */
    public static CardSubject cardsThisWay(StepKind kind) {
        return new CardSubject.CardsThisWay(kind);
    }

    /**
     * {@link #cardsThisWay(StepKind)} narrowed to the cards matching {@code filter} as they are now: "that card" after
     * "exile cards from the top of your library until you exile a nonland card" is
     * {@code cardsThisWay(EXILE, nonland)}. A step result.
     */
    public static CardSubject cardsThisWay(StepKind kind, CardPredicate filter) {
        return new CardSubject.CardsThisWay(kind, filter);
    }

    /**
     * "Each card with the most votes or tied for most votes": the cards the resolution's last vote named most, still
     * where they were voted for (see {@link CardSubject.Voted}). A step result.
     */
    public static CardSubject mostVotedCards() {
        return new CardSubject.Voted(VoteEffect.Tally.MOST);
    }

    /**
     * "That card", "it" after "search your library for a card and [put it into your hand | put it into your graveyard |
     * exile it | reveal it]": the cards the resolution's most recent library search found, still in the zone the search
     * left them in (the library, until a following step moves them). Only "becomes a copy of that card" names a card a
     * step has moved, wherever it went. A step result.
     */
    public static CardSubject foundThisWay() {
        return cardsThisWay(StepKind.SEARCH);
    }

    /**
     * "The rest", "the other": the cards the last step of {@code kind} looked at, revealed or exiled, but those the last
     * choice of cards chose. It names them where they are, so it is right before the step that moves the chosen cards
     * and after it.
     */
    public static CardSubject theRest(StepKind kind) {
        return except(cardsThisWay(kind), cardsThisWay(StepKind.CHOOSE));
    }

    /** "All cards revealed this way": those still where the last reveal step showed them. */
    public static CardSubject revealedThisWay() {
        return cardsThisWay(StepKind.REVEAL);
    }

    /** "That card", "the creature cards revealed this way": of those, the ones matching {@code filter}. */
    public static CardSubject revealedThisWay(CardPredicate filter) {
        return cardsThisWay(StepKind.REVEAL, filter);
    }

    /** "The rest" after "put that card ...": the revealed cards that don't match {@code filter}. */
    public static CardSubject restRevealedThisWay(CardPredicate filter) {
        return except(revealedThisWay(), revealedThisWay(filter));
    }

    /**
     * "One of them": the cards the trigger event was about that match {@code filter}, each still in the graveyard stay
     * the event put it in.
     */
    public static CardSubject triggeringCards(CardPredicate filter) {
        return new CardSubject.TriggeringCards(filter);
    }

    /**
     * "An artifact or creature card from among those cards" after "whenever one or more cards leave your graveyard":
     * the event's cards matching {@code filter}, one that has left its zone as it last existed there
     * ({@link CardSubject.TriggeringCards#asLastKnown()}), for a choice and a copy of the chosen card.
     */
    public static CardSubject triggeringCardsAsTheyLastExisted(CardPredicate filter) {
        return new CardSubject.TriggeringCards(filter, true);
    }

    /** "That card", "it": {@link #triggeringCards(CardPredicate)} without a filter. */
    public static CardSubject triggeringCards() {
        return new CardSubject.TriggeringCards(null);
    }

    /**
     * "That card", "those cards" after "whenever a card is put into your hand from [zone]" or "whenever you seek one or
     * more cards": the event's cards in the hand they were put into.
     */
    public static CardSubject triggeringCardsInHand() {
        return new CardSubject.TriggeringCardsInHand();
    }

    /**
     * "The exiled card" after "exile a card from your graveyard" as a cost, "the exiled cards" after "exile two creature
     * cards from your graveyard": {@link CardSubject.ExiledAsCost}.
     */
    public static CardSubject exiledAsCost() {
        return new CardSubject.ExiledAsCost();
    }

    /**
     * "All cards put into a graveyard this way", "those creature cards" after an activated ability's sacrifice cost:
     * {@link CardSubject.SacrificedAsCost}.
     */
    public static CardSubject sacrificedAsCost() {
        return new CardSubject.SacrificedAsCost();
    }

    /**
     * "That creature", "that spell", "it" of a perpetual change to a permanent or a spell (digital only): the cards of the
     * permanents {@code permanents} names while they are still those permanents, or the triggering spell's card while
     * that spell is on the stack ({@link CardSubject.CardsOf}); only for the perpetual verbs, and for
     * {@link BecomeCopyOfSubjectEffect}'s "becomes a copy of that spell" and a filter bound to it ("with that name"),
     * which read the spell as it last existed on the stack once it has left.
     */
    public static CardSubject cardsOf(PermanentSubject permanents) {
        return new CardSubject.CardsOf(permanents);
    }

    /**
     * "This card", "it" of the ability's own object wherever the ability refers to it, while it is still that object
     * ({@link CardSubject.SourceObjectCard}): for the perpetual verbs, a graveyard cast permission and "return this card
     * / it to the battlefield" ({@link PutCardsOntoBattlefieldEffect}), where a copy's dies trigger returns the copying
     * card and a card that left the graveyard and came back is a new object (CR 400.7, 400.7e).
     */
    public static CardSubject sourceObjectCard() {
        return new CardSubject.SourceObjectCard();
    }

    /**
     * "It" of "if a Dragon creature was beheld, it perpetually gets +2/+2": the permanent's card or the hand card beheld
     * to pay the spell's behold cost, while it is still that object ({@link CardSubject.Beheld}); only for the perpetual
     * verbs.
     */
    public static CardSubject beheld() {
        return new CardSubject.Beheld();
    }

    /**
     * "The enchanted card" of an Aura that enchants a card in a graveyard ({@link CardSubject.EnchantedCard}), as the
     * Aura is now or last existed on the battlefield.
     */
    public static CardSubject enchantedCard() {
        return new CardSubject.EnchantedCard();
    }

    /** "This card" in an ability that works from a graveyard. */
    public static CardSubject sourceCard() {
        return new CardSubject.SourceCard();
    }

    /** "A [filter] card from your graveyard", chosen or acted on without a target. */
    public static CardSubject cardsInYourGraveyard(CardPredicate filter) {
        return new CardSubject.InGraveyards(you(), filter);
    }

    /**
     * "[That card] and all other cards with the same name as that card from your graveyard": every card in your
     * graveyard with the same name as one of the cards {@code cards} names, found as the effect applies (CR 608.2h),
     * those cards included while they are there. It declares no target: "target creature card and all other cards
     * with the same name" is {@code allOf(target, cardsInYourGraveyardSharingNameWith(target))} (Echoing Return).
     */
    public static CardSubject cardsInYourGraveyardSharingNameWith(CardSubject cards) {
        return new CardSubject.InGraveyards(you(),
                new CardSharesNameWithCardsPredicate(cards));
    }

    /** The cards matching {@code filter} in the graveyards of the players {@code owners} names. */
    public static CardSubject cardsInGraveyards(PlayerSubject owners, CardPredicate filter) {
        return new CardSubject.InGraveyards(owners, filter);
    }

    /** "An exiled [filter] card", whoever owns it. */
    public static CardSubject exiledCards(CardPredicate filter) {
        return new CardSubject.InExile(null, filter);
    }

    /** "A [filter] card you own in exile": the exiled cards the players {@code owners} names own. */
    public static CardSubject exiledCards(PlayerSubject owners, CardPredicate filter) {
        return new CardSubject.InExile(owners, filter);
    }

    /** "A face-up exiled card they own": the cards the players {@code owners} names own exiled face up. */
    public static CardSubject faceUpExiledCards(PlayerSubject owners, CardPredicate filter) {
        return new CardSubject.InExile(owners, filter, CardSubject.InExile.FaceDownCards.EXCLUDED);
    }

    /**
     * "A [filter] card you own in exile", where the cards exiled face down that you may look at count by their face
     * (CR 406.3): "cast a creature spell from among cards you own in exile with hatching counters on them" of cards
     * exiled face down that their exiler may look at. A card exiled face down that you may not look at is judged as a
     * card with no characteristics (CR 406.3a).
     */
    public static CardSubject exiledCardsAsYouSeeThem(PlayerSubject owners, CardPredicate filter) {
        return new CardSubject.InExile(owners, filter, CardSubject.InExile.FaceDownCards.BY_FACE_IF_YOU_MAY_LOOK);
    }

    /** "The cards exiled with this", "the exiled card" of a linked ability. */
    public static CardSubject exiledWithSource() {
        return new CardSubject.ExiledWithSource(null, null);
    }

    /**
     * "A [filter] card exiled with this": of {@link #exiledWithSource()}, those {@code filter} matches; a card exiled face
     * down has no characteristics to match (CR 406.3a).
     */
    public static CardSubject exiledWithSourceMatching(CardPredicate filter) {
        return new CardSubject.ExiledWithSource(null, filter, null);
    }

    /** "The cards you own exiled with this": of {@link #exiledWithSource()}, those {@code owners} own. */
    public static CardSubject exiledWithSource(PlayerSubject owners) {
        return new CardSubject.ExiledWithSource(owners, null);
    }

    /**
     * "The [filter] cards exiled with this" where the source can exile with more than one ability, a gained one
     * included: of {@link #exiledWithSource()}, those its ability of {@code abilityLink} exiled (CR 607.2a, 607.5).
     */
    public static CardSubject exiledWithSourceBy(String abilityLink, CardPredicate filter) {
        return new CardSubject.ExiledWithSource(null, filter, abilityLink);
    }

    /**
     * "The exiled card" of an imprint ability, "a creature card exiled with it" where what the source exiles as a copy
     * of something else doesn't count: of {@link #exiledWithSourceMatching}, those an ability recording no link
     * exiled, never one an ability it gained or copied exiled under a link of its own (CR 607.2a; Dermotaxi's ruling).
     */
    public static CardSubject exiledWithSourceUnlinked(CardPredicate filter) {
        return new CardSubject.ExiledWithSource(null, filter, CardSubject.ExiledWithSource.UNLINKED);
    }

    /**
     * "The last chosen card" of "choose a creature card exiled with this" (Koh, the Face Stealer): the card the
     * source's {@link LinkedChoice#CHOSEN_EXILED_CARD} last chose, while it is still exiled with the source.
     */
    public static CardSubject lastChosenExiledWithSource() {
        return new CardSubject.LinkedChosen(exiledWithSource(), LinkedChoice.CHOSEN_EXILED_CARD);
    }

    /** "The top card of the face-down pile exiled with this": {@code topOf(exiledWithSource())}. */
    public static CardSubject topOf(CardSubject cards) {
        return topOf(cards, 1);
    }

    /** The first {@code count} of {@code cards} in their order: the first cards a search found, {@code foundThisWay()}. */
    public static CardSubject topOf(CardSubject cards, int count) {
        return new CardSubject.TopOf(cards, count);
    }

    /** "The last chosen card" after choices added up: {@code lastOf(cardsThisWay(StepKind.CHOOSE))}. */
    public static CardSubject lastOf(CardSubject cards) {
        return new CardSubject.LastOf(cards);
    }

    /** "The rest": those of {@code cards} that {@code excluded} doesn't name. */
    public static CardSubject except(CardSubject cards, CardSubject excluded) {
        return new CardSubject.Except(cards, excluded);
    }

    /**
     * "Cards in your graveyard and/or hand": every card one of {@code subjects} names, each once
     * ({@code allOf(cardsInYourGraveyard(filter), cardsInYourHand(filter))}, Invoke Calamity).
     */
    public static CardSubject allOf(CardSubject... subjects) {
        return new CardSubject.AllOf(List.of(subjects));
    }

    /** "The card you discarded": those of {@code cards} that a player {@code owners} names owns, wherever they are. */
    public static CardSubject ownedBy(CardSubject cards, PlayerSubject owners) {
        return new CardSubject.OwnedBy(cards, owners);
    }

    /** "[Cards] in your graveyard": those of {@code cards} in the controller's graveyard. */
    public static CardSubject inYourGraveyard(CardSubject cards) {
        return new CardSubject.InYourGraveyard(cards);
    }

    /** "[Cards] put into graveyards this way": those of {@code cards} in a graveyard, whoever's it is. */
    public static CardSubject inAGraveyard(CardSubject cards) {
        return new CardSubject.InAGraveyard(cards);
    }

    /** "Target face-up exiled card", "target exiled card with warp": a card in exile the effect targets. */
    public static CardSubject targetExiledCard(CardPredicate filter) {
        return new CardSubject.TargetExiledCard(filter, false,
                com.github.laxika.magicalvibes.model.filter.PlayerRelation.ANY);
    }

    /** "Target card you don't own in exile": a target card in exile of the owner {@code owner} names. */
    public static CardSubject targetExiledCard(CardPredicate filter,
                                               com.github.laxika.magicalvibes.model.filter.PlayerRelation owner) {
        return new CardSubject.TargetExiledCard(filter, false, owner);
    }

    /** "Target [filter] card exiled with this creature". */
    public static CardSubject targetCardExiledWithSource(CardPredicate filter) {
        return new CardSubject.TargetExiledCard(filter, true,
                com.github.laxika.magicalvibes.model.filter.PlayerRelation.ANY);
    }

    /** "The top card of [owners'] graveyard", if it matches {@code filter}. */
    public static CardSubject topOfGraveyard(PlayerSubject owners, CardPredicate filter) {
        return new CardSubject.TopOfGraveyard(owners, filter);
    }

    /** "The top {@code count} cards of [owners'] graveyard" ("the top two cards of your graveyard"). */
    public static CardSubject topCardsOfGraveyard(PlayerSubject owners, int count) {
        return new CardSubject.TopOfGraveyard(owners, null, count, false);
    }

    /** "The top [filter] card of [owners'] graveyard" ("the top creature card of your graveyard"), whatever is above it. */
    public static CardSubject topMatchingOfGraveyard(PlayerSubject owners, CardPredicate filter) {
        return new CardSubject.TopOfGraveyard(owners, filter, 1, true);
    }

    /** "A [filter] card from your hand". */
    public static CardSubject cardsInYourHand(CardPredicate filter) {
        return new CardSubject.InHand(you(), filter);
    }

    /** The cards matching {@code filter} in the hands of the players {@code owners} names. */
    public static CardSubject cardsInHands(PlayerSubject owners, CardPredicate filter) {
        return new CardSubject.InHand(owners, filter);
    }

    /**
     * The cards matching {@code filter} in the controller's library: only for a choice at random, a step over all of
     * them that nobody chooses among ("exile all Mountain cards from your library", Caldera Breaker), and as a static
     * grant's reach past the battlefield ("land cards in your library are basic", Rootpath Purifier).
     */
    public static CardSubject cardsInYourLibrary(CardPredicate filter) {
        return new CardSubject.InLibrary(you(), filter);
    }

    /**
     * "A random [filter] card from their library": the cards matching {@code filter} in the libraries of the players
     * {@code owners} names, only for a choice at random.
     */
    public static CardSubject cardsInLibraries(PlayerSubject owners, CardPredicate filter) {
        return new CardSubject.InLibrary(owners, filter);
    }

    /** "The topmost creature card in your library": the matching card nearest the top of your library. */
    public static CardSubject topmostCardInYourLibrary(CardPredicate filter) {
        return new CardSubject.TopmostInLibrary(you(), filter);
    }

    /** "The top card of [owners'] library": of each of those players' libraries. */
    public static CardSubject topCardOfLibrary(PlayerSubject owners) {
        return new CardSubject.TopmostInLibrary(owners, null);
    }

    /**
     * "All [filter] cards you own" (digital only): those cards in every zone, the battlefield and the stack included;
     * only for the perpetual verbs.
     */
    public static CardSubject cardsYouOwn(CardPredicate filter) {
        return new CardSubject.Owned(you(), filter);
    }

    /**
     * "[filter] spells {@code spellControllers} control(s) and [filter] cards {@code owners} own(s) that aren't on the
     * battlefield": a static characteristic grant's reach past the battlefield; {@code null} for a part the wording
     * leaves out.
     */
    public static CardSubject cardsOutsideTheBattlefield(PlayerSubject owners, PlayerSubject spellControllers,
                                                         CardPredicate filter) {
        return new CardSubject.OutsideTheBattlefield(owners, spellControllers, filter);
    }

    /** "All cards that aren't on the battlefield, spells": every card outside the battlefield and every spell. */
    public static CardSubject allCardsOutsideTheBattlefield() {
        return new CardSubject.OutsideTheBattlefield(eachPlayer(), eachPlayer(), null);
    }

    /** "Up to four cards you own from outside the game": the matching cards {@code owners} owns outside the game. */
    public static CardSubject cardsOutsideTheGame(PlayerSubject owners, CardPredicate filter) {
        return new CardSubject.OutsideTheGame(owners, filter);
    }

    /** "From the command zone": the cards matching {@code filter} in the controller's command zone. */
    public static CardSubject cardsInYourCommandZone(CardPredicate filter) {
        return new CardSubject.InCommandZone(you(), filter);
    }

    /**
     * "Target [filter] card from your graveyard / from a graveyard": a target group of exactly one card in a graveyard of
     * {@code scope}; {@code null} for any card. Steps of one spell or ability that name the same one read the same target.
     */
    public static CardSubject.TargetGraveyardCards targetCard(CardPredicate filter, GraveyardSearchScope scope) {
        return targetGraveyardCards(filter, scope, 1).exactly();
    }

    /** "Up to one target [filter] card from your graveyard / from a graveyard": {@link #targetCard}, or none. */
    public static CardSubject.TargetGraveyardCards upToOneTargetCard(CardPredicate filter, GraveyardSearchScope scope) {
        return targetGraveyardCards(filter, scope, 1);
    }

    /**
     * "Up to N target cards in graveyards / in your graveyard", read by every step of the spell without declaring a
     * target (see {@link CardSubject.TargetGraveyardCards}); {@code .fromASingleGraveyard()} for "from a single
     * graveyard", {@code .exactly()} for "two target cards" (exactly that many).
     */
    public static CardSubject.TargetGraveyardCards targetGraveyardCards(CardPredicate filter, GraveyardSearchScope scope,
                                                                        int upTo) {
        return CardSubject.TargetGraveyardCards.upTo(filter, scope, new Fixed(upTo));
    }

    /** "Up to X target cards": as many as {@code upTo} counts when they are chosen, exactly so with {@code .exactly()}. */
    public static CardSubject.TargetGraveyardCards targetGraveyardCards(CardPredicate filter, GraveyardSearchScope scope,
                                                                         DynamicAmount upTo) {
        return CardSubject.TargetGraveyardCards.upTo(filter, scope, upTo);
    }

    /**
     * "Up to one target creature card and up to one target land card from your graveyard": up to one card for each of
     * {@code filters}, a target word each.
     */
    public static CardSubject.TargetGraveyardCards upToOneTargetGraveyardCardForEach(List<CardPredicate> filters,
                                                                                    GraveyardSearchScope scope) {
        return targetGraveyardCards(new CardAnyOfPredicate(filters), scope, filters.size())
                .choosing(new CardSubject.TargetGraveyardCards.Together.OneForEach(filters));
    }

    /** "Any number of target cards in graveyards / in your graveyard": {@link #targetGraveyardCards} without a cap. */
    public static CardSubject.TargetGraveyardCards anyNumberOfTargetGraveyardCards(CardPredicate filter,
                                                                                   GraveyardSearchScope scope) {
        return CardSubject.TargetGraveyardCards.upTo(filter, scope, CardSubject.TargetGraveyardCards.ANY_NUMBER);
    }

    /**
     * "Up to N target cards from target player's graveyard": as {@link #xTargetCardsFromTargetPlayersGraveyard}, in the
     * graveyard of the player the step that reads it, or another one, targets.
     */
    public static CardSubject.TargetGraveyardCards targetCardsFromTargetPlayersGraveyard(CardPredicate filter,
                                                                                         int upTo) {
        return CardSubject.TargetGraveyardCards.upToOfTargetPlayer(filter, new Fixed(upTo));
    }

    /** "Any number of target cards from target player's graveyard": {@link #targetCardsFromTargetPlayersGraveyard}. */
    public static CardSubject.TargetGraveyardCards anyNumberOfTargetCardsFromTargetPlayersGraveyard(
            CardPredicate filter) {
        return CardSubject.TargetGraveyardCards.upToOfTargetPlayer(filter, CardSubject.TargetGraveyardCards.ANY_NUMBER);
    }

    /**
     * "X target [filter] cards from target player's graveyard": exactly X, the spell's announced value, all in the
     * graveyard of the player another step's {@code targetPlayer()} targets (see
     * {@link CardSubject.TargetGraveyardCards#xFromTargetPlayersGraveyard}); {@code null} for any card.
     */
    public static CardSubject.TargetGraveyardCards xTargetCardsFromTargetPlayersGraveyard(CardPredicate filter) {
        return CardSubject.TargetGraveyardCards.xFromTargetPlayersGraveyard(filter);
    }

    /** "Each other creature banded with it": the other attacking creatures in {@code permanent}'s band. */
    public static PermanentSubject bandmatesOf(PermanentSubject permanent) {
        return new PermanentSubject.BandmatesOf(permanent);
    }

    /**
     * "That creature" of "if it's paired with a creature, that creature also gets ..." (soulbond, CR 702.95): the
     * creature the one permanent {@code permanent} names is paired with as the effect resolves.
     */
    public static PermanentSubject pairedWith(PermanentSubject permanent) {
        return new PermanentSubject.PairedWith(permanent);
    }

    /** "Target creature and each other creature that shares a color with it". */
    public static PermanentSubject withCreaturesSharingAColor(PermanentSubject permanent) {
        return new PermanentSubject.WithCreaturesSharingAColor(permanent);
    }

    /**
     * "Each other creature that shares a color with it" (and a name, a creature type): the creatures other than the one
     * {@code permanent} names that share {@code quality} with it as the effect resolves (as it last existed once it left
     * the battlefield, CR 608.2h). Declares no target.
     */
    public static PermanentSubject otherCreaturesSharing(PermanentSubject permanent,
                                                         PermanentSubject.OtherPermanentsSharing.SharedQuality quality) {
        return new PermanentSubject.OtherPermanentsSharing(permanent, quality, CREATURE);
    }

    /**
     * "All other permanents with the same name as that permanent", "each other nonland permanent with the same mana
     * value as that permanent": the permanents matching {@code filter}, other than the one {@code permanent} names,
     * that share {@code quality} with it as the effect resolves (as it last existed once it left the battlefield,
     * CR 608.2h: "destroy all other permanents with that name" of an entering permanent already gone); {@code filter}
     * describes the others only. Declares no target.
     */
    public static PermanentSubject otherPermanentsSharing(PermanentSubject permanent,
                                                          PermanentSubject.OtherPermanentsSharing.SharedQuality quality,
                                                          PermanentPredicate filter) {
        return new PermanentSubject.OtherPermanentsSharing(permanent, quality, filter);
    }

    /**
     * "All other creatures that player controls with the same name as that creature", "all tokens that player controls
     * with the same name as that permanent": the others matching {@code filter} of the controller of the permanent
     * {@code permanent} names that share {@code quality} with it.
     */
    public static PermanentSubject othersItsControllerControlsSharing(
            PermanentSubject permanent, PermanentSubject.OtherPermanentsSharing.SharedQuality quality,
            PermanentPredicate filter) {
        return new PermanentSubject.OtherPermanentsSharing(permanent, quality, filter, true);
    }

    /**
     * "This creature and the creature it's paired with" (soulbond, CR 702.95): the source and its pair, judged as a
     * set.
     */
    public static PermanentSubject sourceAndPaired() {
        return SOURCE_AND_PAIRED;
    }

    /** "Creatures you control", the source included. */
    public static PermanentSubject creaturesYouControl() {
        return CREATURES_YOU_CONTROL;
    }

    /** "Other creatures you control". */
    public static PermanentSubject otherCreaturesYouControl() {
        return OTHER_CREATURES_YOU_CONTROL;
    }

    /** "Other tapped creatures you control". */
    public static PermanentSubject otherTappedCreaturesYouControl() {
        return OTHER_TAPPED_CREATURES_YOU_CONTROL;
    }

    /** "Other untapped creatures you control". */
    public static PermanentSubject otherUntappedCreaturesYouControl() {
        return OTHER_UNTAPPED_CREATURES_YOU_CONTROL;
    }

    /** "Creatures your opponents control". */
    public static PermanentSubject creaturesYourOpponentsControl() {
        return CREATURES_YOUR_OPPONENTS_CONTROL;
    }

    /** "Permanents you control", the source included. */
    public static PermanentSubject permanentsYouControl() {
        return PERMANENTS_YOU_CONTROL;
    }

    /** "Other permanents you control". */
    public static PermanentSubject otherPermanentsYouControl() {
        return OTHER_PERMANENTS_YOU_CONTROL;
    }

    /** "Creatures target player controls"; declares the player target. */
    public static PermanentSubject creaturesTargetPlayerControls() {
        return CREATURES_TARGET_PLAYER_CONTROLS;
    }

    /** "Lands target player controls"; declares the player target. */
    public static PermanentSubject landsTargetPlayerControls() {
        return LANDS_TARGET_PLAYER_CONTROLS;
    }

    /** "All creatures", the source included. */
    public static PermanentSubject allCreatures() {
        return ALL_CREATURES;
    }

    /** "All other creatures", every player's. */
    public static PermanentSubject otherCreatures() {
        return OTHER_CREATURES;
    }

    /** "All permanents", the source included. */
    public static PermanentSubject allPermanents() {
        return ALL_PERMANENTS;
    }

    /**
     * "The chosen creature", "the chosen permanent": the permanent the source chose as it entered
     * ({@link ChoosePermanentOnEnterEffect}, its {@code LinkedChoice.CHOSEN_PERMANENT}), while it is on the battlefield.
     */
    public static PermanentSubject chosenPermanent() {
        return narrowed(ALL_PERMANENTS, new PermanentIsChosenPermanentPredicate());
    }

    /** "All other permanents", every player's. */
    public static PermanentSubject otherPermanents() {
        return OTHER_PERMANENTS;
    }

    /** "Creatures enchanted player controls". */
    public static PermanentSubject creaturesEnchantedPlayerControls() {
        return CREATURES_ENCHANTED_PLAYER_CONTROLS;
    }

    /** "Lands you control". */
    public static PermanentSubject landsYouControl() {
        return LANDS_YOU_CONTROL;
    }

    /** "Lands your opponents control". */
    public static PermanentSubject landsYourOpponentsControl() {
        return LANDS_YOUR_OPPONENTS_CONTROL;
    }

    /** "All lands", the source included. */
    public static PermanentSubject allLands() {
        return ALL_LANDS;
    }

    /** "All other lands", every player's. */
    public static PermanentSubject otherLands() {
        return OTHER_LANDS;
    }

    /** "This Equipment" in an ability it grants: the permanent that granted the resolving ability. */
    public static PermanentSubject granter() {
        return GRANTER;
    }

    /** {@link #granter()} bound to the granting permanent an activated ability recorded as it was activated. */
    public static PermanentSubject granter(UUID grantingPermanentId) {
        return new PermanentSubject.Granter(grantingPermanentId);
    }

    /** "That creature" bound by the effect that created a delayed ability: the permanent {@code permanentId}. */
    public static PermanentSubject named(UUID permanentId) {
        return new PermanentSubject.Named(permanentId);
    }

    /**
     * The permanents of {@code permanentIds} still on the battlefield, whoever controls them: the candidates a handler
     * found, for the steps it puts next in the resolution.
     */
    public static PermanentSubject anyOf(Collection<UUID> permanentIds) {
        return controlledBy(eachPlayer(), new PermanentAnyOfPredicate(permanentIds.stream()
                .<PermanentPredicate>map(PermanentIsSpecificPermanentPredicate::new).toList()));
    }

    /** Every permanent matching {@code filter} that {@code players} control. */
    public static PermanentSubject controlledBy(PlayerSubject players, PermanentPredicate filter) {
        return new PermanentSubject.ControlledBy(players, filter);
    }

    /** Every permanent {@code players} control. */
    public static PermanentSubject controlledBy(PlayerSubject players) {
        return new PermanentSubject.ControlledBy(players, new PermanentTruePredicate());
    }

    /**
     * The set {@code set} names, narrowed to the permanents that also match {@code filter} ("creatures you control" with
     * an effect's own filter); a {@code null} filter leaves it as it is.
     *
     * @throws IllegalArgumentException if {@code set} is not a set ({@link PermanentSubject#isSet()})
     */
    public static PermanentSubject narrowed(PermanentSubject set, PermanentPredicate filter) {
        if (filter == null) {
            return set;
        }
        return switch (set) {
            case PermanentSubject.ControlledBy controlledBy ->
                    new PermanentSubject.ControlledBy(controlledBy.players(), and(controlledBy.filter(), filter));
            case PermanentSubject.OwnedBy ownedBy ->
                    new PermanentSubject.OwnedBy(ownedBy.players(), and(ownedBy.filter(), filter));
            case PermanentSubject.AttachmentsOf attachmentsOf ->
                    new PermanentSubject.AttachmentsOf(attachmentsOf.permanents(), and(attachmentsOf.filter(), filter));
            case PermanentSubject.AttachedToPlayers attached ->
                    new PermanentSubject.AttachedToPlayers(attached.players(), and(attached.filter(), filter));
            case PermanentSubject.BlockersOf blockers ->
                    new PermanentSubject.BlockersOf(blockers.blocked(), and(blockers.filter(), filter));
            case PermanentSubject.BlockedBy blocked ->
                    new PermanentSubject.BlockedBy(blocked.blockers(), and(blocked.filter(), filter));
            default -> throw new IllegalArgumentException("Only a set is narrowed by a filter: " + set);
        };
    }

    private static PermanentPredicate allOfPredicates(PermanentPredicate... predicates) {
        return new PermanentAllOfPredicate(List.of(predicates));
    }

    private static PermanentPredicate and(PermanentPredicate base, PermanentPredicate filter) {
        return base instanceof PermanentTruePredicate ? filter : new PermanentAllOfPredicate(List.of(base, filter));
    }

    /** Every permanent matching {@code filter} that {@code players} own, whoever controls it. */
    public static PermanentSubject ownedBy(PlayerSubject players, PermanentPredicate filter) {
        return new PermanentSubject.OwnedBy(players, filter);
    }

    /**
     * Every permanent matching {@code filter} attached to a permanent {@code permanents} names ("all Auras attached to
     * it"); for one an earlier step of the resolution removed, the Auras and Equipment attached to it as it left
     * ("all Equipment that were attached to it", Murderous Spoils).
     */
    public static PermanentSubject attachmentsOf(PermanentSubject permanents, PermanentPredicate filter) {
        return new PermanentSubject.AttachmentsOf(permanents, filter);
    }

    /**
     * Every creature matching {@code filter} blocking a permanent {@code blocked} names ("creatures you control blocking
     * that creature": {@code blockersOf(thisWay(CHOOSE), new PermanentControlledBySourceControllerPredicate())}).
     */
    public static PermanentSubject blockersOf(PermanentSubject blocked, PermanentPredicate filter) {
        return new PermanentSubject.BlockersOf(blocked, filter);
    }

    /**
     * "Those creatures" of "whenever [it] blocks or becomes blocked by one or more creatures": the permanents a permanent
     * {@code creatures} names blocked or was blocked by in this combat, on the battlefield now, whether or not they are
     * still in combat ({@code combatOpponentsOf(triggering())}, Godsend).
     */
    public static PermanentSubject combatOpponentsOf(PermanentSubject creatures) {
        return new PermanentSubject.CombatOpponentsOf(creatures);
    }

    /**
     * Every creature matching {@code filter} that a permanent {@code blockers} names is blocking ("creatures blocking or
     * blocked by target creature": {@code allOf(blockersOf(target(), creature), blockedBy(target(), creature))} beside
     * the {@link DeclareTargetEffect} that declares the target).
     */
    public static PermanentSubject blockedBy(PermanentSubject blockers, PermanentPredicate filter) {
        return new PermanentSubject.BlockedBy(blockers, filter);
    }

    /**
     * The permanent matching {@code filter} that a permanent {@code attachments} names is attached to, as it is or last
     * existed ("the creature it was attached to" after "destroy target Equipment": {@code attachedTo(target(),
     * creature)}).
     */
    public static PermanentSubject attachedTo(PermanentSubject attachments, PermanentPredicate filter) {
        return new PermanentSubject.AttachedTo(attachments, filter);
    }

    /** Every permanent matching {@code filter} attached to a player {@code players} names ("each Curse attached to enchanted player"). */
    public static PermanentSubject attachedToPlayers(PlayerSubject players, PermanentPredicate filter) {
        return new PermanentSubject.AttachedToPlayers(players, filter);
    }

    /** Several subjects together, each permanent once. */
    public static PermanentSubject allOf(PermanentSubject... subjects) {
        return new PermanentSubject.AllOf(List.of(subjects));
    }

    /** One of {@code options}, chosen by the controller as the effect resolves ("this permanent or target creature"). */
    public static PermanentSubject oneOf(PermanentSubject... options) {
        return new PermanentSubject.OneOf(List.of(options));
    }

    /** "You". */
    public static PlayerSubject you() {
        return YOU;
    }

    /** "Target player": the player targets the stack entry assigns to the effect. */
    public static PlayerSubject targetPlayer() {
        return TARGET_PLAYER;
    }

    /**
     * "Target opponent" of an effect that passes on which players it may target
     * ({@code CardEffect.targetPlayerRelation()}); elsewhere a target filter says so.
     */
    public static PlayerSubject targetOpponent() {
        return TARGET_OPPONENT;
    }

    /** The player targets chosen for target group {@code group}. */
    public static PlayerSubject targetPlayer(int group) {
        return new PlayerSubject.TargetPlayer(group, true);
    }

    /**
     * "Target player chosen at random", "target opponent chosen at random", "select target player at random": the
     * effect's player target, picked at random among the legal players as the spell or ability is put on the stack
     * (CR 601.2c, 603.3d). An opponent-only target is the card's target filter.
     */
    public static PlayerSubject targetPlayerChosenAtRandom() {
        return TARGET_PLAYER_CHOSEN_AT_RANDOM;
    }

    /**
     * "Target player" read without this effect declaring a target: another effect of the same spell or ability, or
     * the card's target filter, declares it ("target player draws two cards and loses 2 life" with the life loss
     * declaring the target).
     */
    public static PlayerSubject targetPlayerDeclaredElsewhere() {
        return TARGET_PLAYER_DECLARED_ELSEWHERE;
    }

    /**
     * The player targets of target group {@code group}, read without this effect declaring them: the ability's target
     * filters declare them ("prevent the next 2 damage to target creature. Target opponent may draw a card",
     * Soldevi Heretic, the opponent in group 1).
     */
    public static PlayerSubject targetPlayerDeclaredElsewhere(int group) {
        return new PlayerSubject.TargetPlayer(group, false);
    }

    /** "Each player". */
    public static PlayerSubject eachPlayer() {
        return EACH_PLAYER;
    }

    /** "Each opponent". */
    public static PlayerSubject eachOpponent() {
        return EACH_OPPONENT;
    }

    /** "Each of that player's opponents": every player other than those {@code player} names. */
    public static PlayerSubject opponentsOf(PlayerSubject player) {
        return new PlayerSubject.OpponentsOf(player);
    }

    /** "Its controller", "that creature's controller". */
    public static PlayerSubject controllerOf(PermanentSubject permanent) {
        return new PlayerSubject.ControllerOf(permanent);
    }

    /** "Its owner". */
    public static PlayerSubject ownerOf(PermanentSubject permanent) {
        return new PlayerSubject.OwnerOf(permanent);
    }

    /** "The exiled card's owner": the owner of each card {@code cards} names. */
    public static PlayerSubject ownersOf(CardSubject cards) {
        return new PlayerSubject.OwnersOfCards(cards);
    }

    /** "That player": the player the trigger event was about. */
    public static PlayerSubject triggeringPlayer() {
        return TRIGGERING_PLAYER;
    }

    /** "The active player". */
    public static PlayerSubject activePlayer() {
        return ACTIVE_PLAYER;
    }

    /** "Defending player". */
    public static PlayerSubject defendingPlayer() {
        return DEFENDING_PLAYER;
    }

    /** "Enchanted player". */
    public static PlayerSubject enchantedPlayer() {
        return ENCHANTED_PLAYER;
    }

    /** "The chosen player": the player the source chose as it entered. */
    public static PlayerSubject chosenPlayer() {
        return CHOSEN_PLAYER;
    }

    /** "The chosen players": every player the source chose as it entered. */
    public static PlayerSubject chosenPlayers() {
        return CHOSEN_PLAYERS;
    }

    /**
     * "The chosen player" of gift: the opponent the gift was promised to, who gets the gift ("gift a card": the chosen
     * player draws a card, CR 702.174e). Today the controller's one opponent (see {@link PlayerSubject.GiftOpponent}).
     */
    public static PlayerSubject giftOpponent() {
        return GIFT_OPPONENT;
    }

    /** The players who said yes to the preceding "each player may" choice of this resolution. */
    public static PlayerSubject acceptedPlayers() {
        return ACCEPTED_PLAYERS;
    }

    /** "That player" of "an opponent chooses one —": the opponent who chose the spell's mode (CR 700.2e). */
    public static PlayerSubject modeChooser() {
        return MODE_CHOOSER;
    }

    /**
     * "That player", "they" in a villainous choice's options: the player facing it in this step (CR 701.55a), found
     * by {@code TargetPlayerChoosesOneEffect.villainousChoiceFacedBy}; the entry's target is left alone.
     */
    public static PlayerSubject facingPlayer() {
        return FACING_PLAYER;
    }

    /** The players an earlier step of this resolution dealt damage to ("each player dealt damage this way"). */
    public static PlayerSubject playersDealtDamageThisResolution() {
        return PLAYERS_DEALT_DAMAGE;
    }

    /**
     * "That player", "each player who [drew | milled | lost life] this way", "its controller" of what a step removed: the
     * players the most recent {@code kind} step of the same resolution recorded (see {@link PlayerSubject.PlayersThisWay}).
     * A step result.
     */
    public static PlayerSubject playersThisWay(StepKind kind) {
        return new PlayerSubject.PlayersThisWay(kind);
    }

    /**
     * "Each player who discarded a nonland card this way": the owners of the cards the most recent {@code kind} step
     * recorded that match {@code cardFilter} where they are now (see {@link PlayerSubject.PlayersThisWay}).
     */
    public static PlayerSubject playersThisWay(StepKind kind, CardPredicate cardFilter) {
        return new PlayerSubject.PlayersThisWay(kind, Objects.requireNonNull(cardFilter, "cardFilter"), null);
    }

    /**
     * "Each player who discarded two nonland cards this way": the owners of at least {@code minimumCards} of the cards
     * the most recent {@code kind} step recorded that match {@code cardFilter} where they are now (see
     * {@link PlayerSubject.PlayersThisWay}).
     */
    public static PlayerSubject playersThisWay(StepKind kind, CardPredicate cardFilter, int minimumCards) {
        return new PlayerSubject.PlayersThisWay(kind, Objects.requireNonNull(cardFilter, "cardFilter"), null,
                minimumCards);
    }

    /**
     * "Each player who sacrificed a Plains this way": the controllers of the permanents the most recent {@code kind}
     * step recorded that match {@code permanentFilter} as they are or last were on the battlefield (see
     * {@link PlayerSubject.PlayersThisWay}).
     */
    public static PlayerSubject playersThisWay(StepKind kind, PermanentPredicate permanentFilter) {
        return new PlayerSubject.PlayersThisWay(kind, null, Objects.requireNonNull(permanentFilter, "permanentFilter"));
    }

    /**
     * "Each player whose coin comes up tails" ({@code false}), "for each flip you lose, ... that player": the players the
     * resolution's last flip for each of several players flipped a coin for, by how it came up (see
     * {@link PlayerSubject.PlayersFlippedFor}). A step result.
     */
    public static PlayerSubject playersFlippedFor(boolean heads) {
        return new PlayerSubject.PlayersFlippedFor(heads);
    }

    /**
     * "Each player who chose [option]": the players who chose {@code option} in the resolution's last option choice
     * ({@code ChooseOptionEffect}; see {@link PlayerSubject.PlayersWhoChose}). A step result.
     */
    public static PlayerSubject playersWhoChose(String option) {
        return new PlayerSubject.PlayersWhoChose(option);
    }

    /**
     * "Each player with the highest number", ties included: the players whose own part of the resolution's last
     * {@code kind} step is the greatest (see {@link PlayerSubject.PlayersByAmount}). A step result.
     */
    public static PlayerSubject playersWithGreatest(StepKind kind) {
        return new PlayerSubject.PlayersByAmount(kind, true);
    }

    /**
     * "The player who revealed the fewest items", ties included: the players whose own part of the resolution's last
     * {@code kind} step is the least (see {@link PlayerSubject.PlayersByAmount}). A step result.
     */
    public static PlayerSubject playersWithLeast(StepKind kind) {
        return new PlayerSubject.PlayersByAmount(kind, false);
    }

    /**
     * "The player who chose it", "the creature they chose": for a verb over {@code thisWay(CHOOSE)}, each permanent's
     * own chooser in the resolution's last permanent choice ("each player gains control of the creature they chose";
     * see {@link PlayerSubject.ItsChooser}). A step result.
     */
    public static PlayerSubject itsChooser() {
        return new PlayerSubject.ItsChooser();
    }

    /**
     * "Each player who received no votes": the players in the game the resolution's last vote named none of (see
     * {@link PlayerSubject.Voted}). A step result.
     */
    public static PlayerSubject playersWithNoVotes() {
        return new PlayerSubject.Voted(VoteEffect.Tally.NONE);
    }

    /**
     * "Each opponent who voted for a choice you voted for" over {@code eachOpponent()}: the players {@code players}
     * names who voted, in the vote that triggered the ability ("whenever players finish voting"), for a choice the
     * controller voted for (see {@link PlayerSubject.VotedForAChoice}).
     */
    public static PlayerSubject votedForAChoiceYouVotedFor(PlayerSubject players) {
        return new PlayerSubject.VotedForAChoice(players, true);
    }

    /**
     * "Each opponent who voted for a choice you didn't vote for" over {@code eachOpponent()}: the players
     * {@code players} names who voted, in the vote that triggered the ability, for a choice the controller didn't vote
     * for (see {@link PlayerSubject.VotedForAChoice}).
     */
    public static PlayerSubject votedForAChoiceYouDidNotVoteFor(PlayerSubject players) {
        return new PlayerSubject.VotedForAChoice(players, false);
    }

    /** The players who won the subgame an earlier step of this resolution played. */
    public static PlayerSubject subgameWinners() {
        return SUBGAME_WINNERS;
    }

    /** The players {@code players} names but those {@code excluded} names ("the other chosen player"). */
    public static PlayerSubject except(PlayerSubject players, PlayerSubject excluded) {
        return new PlayerSubject.Except(players, excluded);
    }

    /** Every player any of {@code subjects} names, each once ("that player or that planeswalker's controller"). */
    public static PlayerSubject allOf(PlayerSubject... subjects) {
        return new PlayerSubject.AllOf(List.of(subjects));
    }

    /** The players {@code players} names who match {@code filter} ("each player who controls the most lands"). */
    public static PlayerSubject matching(PlayerSubject players, PlayerPredicate filter) {
        return new PlayerSubject.Matching(players, filter);
    }

    /**
     * The player {@code playerId}, fixed by engine code that builds a step about a player an earlier part of the
     * resolution decided (Endure's "that permanent's controller"), or that fixes a floated rule's player as it begins
     * ({@link PlayersFixedWhenFloatedEffect}); nobody once that player has left the game. A card names its players
     * with the other subjects.
     */
    public static PlayerSubject player(UUID playerId) {
        return matching(eachPlayer(), new PlayerIdPredicate(Objects.requireNonNull(playerId, "playerId")));
    }
}
