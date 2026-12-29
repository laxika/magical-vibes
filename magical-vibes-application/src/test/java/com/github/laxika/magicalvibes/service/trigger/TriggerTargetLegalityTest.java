package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetCreaturesUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilter;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.FightTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetSpellToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.TriggerChoices;
import com.github.laxika.magicalvibes.model.filter.PlayerHasMoreLifeThanControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The legal targets and modes of a triggered ability going on the stack")
@CardUsed({GrizzlyBears.class, HillGiant.class})
class TriggerTargetLegalityTest extends BaseCardTest {

    private static final PermanentPredicateTargetFilter YOURS = new PermanentPredicateTargetFilter(
            new PermanentControlledBySourceControllerPredicate(), "Yours");
    private static final PermanentPredicateTargetFilter NOT_YOURS = new PermanentPredicateTargetFilter(
            new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()), "Not yours");

    private TriggerTargetLegality legality;
    private StackEntry trigger;

    @BeforeEach
    void parkTrigger() {
        legality = GameTestEngineContext.get().getBean(TriggerTargetLegality.class);
        trigger = trigger(List.of());
    }

    private StackEntry trigger(List<CardEffect> effects) {
        Card source = new Card();
        source.setName("Test Source");
        StackEntry entry = TestStackDoor.triggered(source, player1.getId(), "Test trigger", effects);
        entry.setParkedAtStackDoor(true);
        return entry;
    }

    /** An ability whose {@code effect} acts on {@code minTargets} to {@code maxTargets} targets. */
    private StackEntry trigger(MultiTargetConstraint constraint, int minTargets, int maxTargets, CardEffect effect) {
        Card source = new Card();
        source.setName("Test Source");
        source.setMultiTargetConstraint(constraint);
        source.target(null, minTargets, maxTargets).bindEffect(effect);
        return TestStackDoor.triggered(source, player1.getId(), "Test trigger", List.of(effect));
    }

    private static StackEntry onStack(StackEntryType type, UUID controllerId) {
        return new StackEntry(type, new GrizzlyBears(), controllerId, "On the stack", List.of());
    }

    private boolean legal(ChooseOneEffect.ChooseOneOption mode) {
        return legality.hasLegalMode(gd, trigger, mode);
    }

    private TriggerTargetLegality.TargetChoice next(StackEntry parked) {
        return legality.nextTargetChoice(gd, parked, TriggerTargetLegality.instructionsOf(parked));
    }

    private List<UUID> ids(StackEntry parked) {
        return next(parked).ids();
    }

    /** An ability that destroys what each of {@code groups} targets. */
    private StackEntry destroying(Consumer<Card> restriction, TargetFilter... groups) {
        Card source = new Card();
        source.setName("Test Source");
        restriction.accept(source);
        List<CardEffect> effects = new ArrayList<>();
        for (TargetFilter filter : groups) {
            CardEffect destroy = new DestroyTargetPermanentEffect();
            source.target(filter).bindEffect(destroy);
            effects.add(destroy);
        }
        StackEntry entry = TestStackDoor.triggered(source, player1.getId(), "Test trigger", effects);
        entry.setParkedAtStackDoor(true);
        return entry;
    }

    @Test
    @DisplayName("A mode with one filter per target needs a legal target for each filter (CR 603.3c, 700.2b)")
    void modeWithSeveralFiltersNeedsATargetForEach() {
        var fight = new ChooseOneEffect.ChooseOneOption("Fight",
                List.of(FightTargetsEffect.boundTargetGroupAndNext()), List.of(YOURS, NOT_YOURS));
        harness.addToBattlefield(player1, new GrizzlyBears());

        assertThat(legal(fight)).isFalse();

        harness.addToBattlefield(player2, new GrizzlyBears());
        assertThat(legal(fight)).isTrue();
    }

    @Test
    @DisplayName("A mode with two targets needs two legal objects; one with \"up to two\" needs none")
    void modeNeedsAsManyTargetsAsItsMinimum() {
        List<CardEffect> destroy = List.of(new DestroyTargetPermanentEffect());
        var two = new ChooseOneEffect.ChooseOneOption("Two", destroy, NOT_YOURS, null, 2, 2, false, null);
        var upToTwo = new ChooseOneEffect.ChooseOneOption("Up to two", destroy, NOT_YOURS, null, 0, 2, false, null);
        assertThat(legal(upToTwo)).isTrue();
        harness.addToBattlefield(player2, new GrizzlyBears());

        assertThat(legal(two)).isFalse();

        harness.addToBattlefield(player2, new GrizzlyBears());
        assertThat(legal(two)).isTrue();
    }

    @Test
    @DisplayName("A mode that targets a spell is legal only while a spell its filter admits is on the stack")
    void spellTargetModeNeedsAMatchingSpell() {
        var mode = new ChooseOneEffect.ChooseOneOption("Return target spell you don't control to its owner's hand",
                new ReturnTargetSpellToHandEffect(), new StackEntryPredicateTargetFilter(
                new StackEntryNotPredicate(new StackEntryControlledByPredicate()), "Not yours"));
        gd.stack.add(onStack(StackEntryType.CREATURE_SPELL, player1.getId()));
        gd.stack.add(onStack(StackEntryType.ACTIVATED_ABILITY, player2.getId()));

        assertThat(legal(mode)).isFalse();

        gd.stack.add(onStack(StackEntryType.CREATURE_SPELL, player2.getId()));
        assertThat(legal(mode)).isTrue();
    }

    @Test
    @DisplayName("A mode without targets is legal on an empty board")
    void modeWithoutTargetsIsLegal() {
        assertThat(legal(new ChooseOneEffect.ChooseOneOption("Gain", new GainLifeEffect(1)))).isTrue();
    }

    @Test
    @DisplayName("A mode that targets a card in your graveyard needs one there")
    void graveyardModeNeedsACard() {
        var mode = new ChooseOneEffect.ChooseOneOption("Return", ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.HAND).source(GraveyardSearchScope.CONTROLLERS_GRAVEYARD)
                .targetGraveyard(true).build(),
                new GraveyardCardPredicateTargetFilter(null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));

        assertThat(legal(mode)).isFalse();

        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        assertThat(legal(mode)).isTrue();
    }

    @Test
    @DisplayName("An ability's candidates are the permanents or players its effects and own filter admit")
    void candidatesFollowTheAbility() {
        Permanent mine = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        StackEntry destroy = trigger(List.of(new DestroyTargetPermanentEffect()));
        destroy.setTargetFilter(NOT_YOURS);

        assertThat(ids(destroy)).containsExactly(theirs.getId());
        destroy.setTargetFilter(YOURS);
        assertThat(ids(destroy)).containsExactly(mine.getId());
        assertThat(ids(trigger(List.of(new GainLifeEffect(1, Subjects.targetPlayer())))))
                .containsExactlyInAnyOrder(player1.getId(), player2.getId());
    }

    @Test
    @DisplayName("\"Target player who has more life than they do\" is judged by the player who chooses the target")
    void playerFilterIsJudgedByTheChooser() {
        StackEntry gain = trigger(List.of(new GainLifeEffect(1, Subjects.targetPlayer())));
        gain.setTargetFilter(new PlayerPredicateTargetFilter(new PlayerHasMoreLifeThanControllerPredicate(true),
                "Target player must have more life"));
        harness.setLife(player1, 20);
        harness.setLife(player2, 10);

        assertThat(ids(gain)).isEmpty();
        gain.setProgress(TriggerChoices.NONE.withChooser(player2.getId()));
        assertThat(ids(gain)).containsExactly(player1.getId());
    }

    @Test
    @DisplayName("A target group whose effect the ability lacks asks for no target")
    void groupWithoutItsEffectIsNoInstruction() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        StackEntry both = destroying(card -> { }, YOURS, NOT_YOURS);
        assertThat(TriggerTargetLegality.instructionsOf(both)).hasSize(2);

        both.replaceEffectsToResolve(List.of(both.getEffectsToResolve().getLast()));

        assertThat(TriggerTargetLegality.instructionsOf(both)).hasSize(1);
        assertThat(ids(both)).containsExactly(theirs.getId());
    }

    @Test
    @DisplayName("Another instruction's target can't be chosen again, unless the card lets its instructions share targets")
    void instructionsShareTargetsOnlyWhereTheCardSaysSo() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        StackEntry distinct = destroying(card -> { }, YOURS, YOURS);
        StackEntry shared = destroying(card -> card.setAllowSharedTargets(true), YOURS, YOURS);
        distinct.setProgress(TriggerChoices.NONE.withTargets(List.of(first.getId())));
        shared.setProgress(TriggerChoices.NONE.withTargets(List.of(first.getId())));

        assertThat(ids(distinct)).containsExactly(second.getId());
        assertThat(ids(shared)).containsExactlyInAnyOrder(first.getId(), second.getId());
    }

    @Test
    @DisplayName("A first target is offered only while it leaves a legal one for a later instruction")
    void firstTargetLeavesALegalSecondOne() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        StackEntry exchange = destroying(card -> card.setMultiTargetConstraint(
                MultiTargetConstraint.POWER_AT_MOST_FIRST_TARGET), YOURS, NOT_YOURS);

        assertThat(ids(exchange)).containsExactly(giant.getId()).doesNotContain(bears.getId());

        exchange.setProgress(TriggerChoices.NONE.withTargets(List.of(giant.getId())));
        assertThat(ids(exchange)).containsExactly(theirs.getId());
    }

    @Test
    @DisplayName("A first target isn't offered when two later instructions would need the same one")
    void firstTargetLeavesOneForEachLaterInstruction() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        StackEntry three = destroying(card -> { }, YOURS, YOURS, YOURS);
        assertThat(ids(three)).isEmpty();

        harness.addToBattlefield(player1, new GrizzlyBears());
        assertThat(ids(three)).hasSize(3);
    }

    @Test
    @DisplayName("A target only another ability of the card reads isn't asked for")
    void targetOfAnotherAbilityIsNotAskedFor() {
        Card source = new Card();
        source.setName("Test Source");
        source.target(YOURS);
        source.target(NOT_YOURS).bindEffect(new DestroyTargetPermanentEffect());
        StackEntry gain = TestStackDoor.triggered(source, player1.getId(), "Test trigger",
                List.of(new GainLifeEffect(1, Subjects.targetPlayer())));

        assertThat(TriggerTargetLegality.instructionsOf(gain)).singleElement()
                .satisfies(instruction -> assertThat(instruction.group()).isNull());
    }

    @Test
    @DisplayName("An ability bound to no target group may target whatever its effects say, not only what another ability of its card may")
    void unboundAbilityTakesNoFilterFromTheCard() {
        Permanent mine = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card source = new Card();
        source.setName("Test Source");
        source.target(YOURS).bindEffect(new DestroyTargetPermanentEffect());
        StackEntry destroy = TestStackDoor.triggered(source, player1.getId(), "Test trigger",
                List.of(new DestroyTargetPermanentEffect()));

        assertThat(ids(destroy)).containsExactlyInAnyOrder(mine.getId(), theirs.getId());
    }

    @Test
    @DisplayName("\"Up to one target\" can't be the only legal target of a later instruction")
    void optionalTargetLeavesTheRequiredOne() {
        Permanent only = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card source = new Card();
        source.setName("Test Source");
        CardEffect first = new DestroyTargetPermanentEffect();
        CardEffect second = new DestroyTargetPermanentEffect();
        source.target(YOURS, 0, 1).bindEffect(first);
        source.target(YOURS).bindEffect(second);
        StackEntry parked = TestStackDoor.triggered(source, player1.getId(), "Test trigger", List.of(first, second));

        assertThat(ids(parked)).isEmpty();
        assertThat(next(parked).minTargets()).isZero();

        parked.setProgress(TriggerChoices.NONE.withTargets(List.of()));
        assertThat(ids(parked)).containsExactly(only.getId());
    }

    @Test
    @DisplayName("\"For each player\" asks for as many targets as players, and offers none when a player has none")
    void onePerPlayerNeedsATargetOfEach() {
        Permanent mine = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        StackEntry each = trigger(MultiTargetConstraint.ONE_PER_PLAYER, 0, 99, new DestroyTargetPermanentEffect());

        assertThat(ids(each)).isEmpty();
        assertThat(next(each).minTargets()).isEqualTo(2);

        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        assertThat(ids(each)).hasSize(3);
        assertThat(legality.refusal(gd, each, List.of(mine.getId(), theirs.getId()))).isEmpty();
        assertThat(legality.refusal(gd, each, next(each).ids().subList(0, 2))).isPresent();
    }

    @Test
    @DisplayName("\"For each player, if able\" asks for a target of each player who has one")
    void onePerControllerIfAbleNeedsEveryPlayerWithACandidate() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        StackEntry each = trigger(MultiTargetConstraint.ONE_PER_CONTROLLER_IF_ABLE, 0, 99, new DestroyTargetPermanentEffect());

        assertThat(next(each).minTargets()).isEqualTo(1);
        assertThat(next(each).maxTargets()).isEqualTo(1);
    }

    @Test
    @DisplayName("Damage divided among any number of targets has at most as many targets as damage (CR 601.2d)")
    void dividedAmountCapsTheTargets() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player2, new GrizzlyBears());
        }
        StackEntry parked = trigger(null, 1, 99, DealDividedDamageEffect.chosenAmongAnyTargetsAtResolution(new Fixed(3)));

        assertThat(next(parked).minTargets()).isEqualTo(1);
        assertThat(next(parked).maxTargets()).isEqualTo(3);
        assertThat(legality.divisionOf(gd, parked).total()).isEqualTo(3);
    }

    @Test
    @DisplayName("\"From a single graveyard\" offers the cards of every graveyard, but not two of different ones together")
    void singleGraveyardIsJudgedOverTheWholeAnswer() {
        Card mine = new GrizzlyBears();
        Card first = new GrizzlyBears();
        Card second = new HillGiant();
        harness.setGraveyard(player1, List.of(mine));
        harness.setGraveyard(player2, List.of(first, second));
        StackEntry exile = trigger(List.of(ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                GraveyardSearchScope.ALL_GRAVEYARDS, 2).fromASingleGraveyard())));

        assertThat(ids(exile)).containsExactlyInAnyOrder(mine.getId(), first.getId(), second.getId());
        assertThat(next(exile).minTargets()).isZero();
        assertThat(next(exile).maxTargets()).isEqualTo(2);
        assertThat(legality.refusal(gd, exile, List.of(first.getId(), second.getId()))).isEmpty();
        assertThat(legality.refusal(gd, exile, List.of(mine.getId(), first.getId()))).isPresent();
    }

    @Test
    @DisplayName("\"Two target cards from a single graveyard\" needs one graveyard with two, for an ability and for a mode")
    void exactCountFromSingleGraveyardNeedsAGraveyardWithEnough() {
        Card first = new GrizzlyBears();
        Card second = new HillGiant();
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(first));
        List<CardEffect> effects = List.of(ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                GraveyardSearchScope.ALL_GRAVEYARDS, 2).exactly().fromASingleGraveyard()));
        StackEntry exile = trigger(effects);
        var mode = new ChooseOneEffect.ChooseOneOption("Exile two", effects);

        assertThat(ids(exile)).isEmpty();
        assertThat(legal(mode)).isFalse();

        harness.setGraveyard(player2, List.of(first, second));
        assertThat(ids(exile)).containsExactly(first.getId(), second.getId());
        assertThat(legal(mode)).isTrue();
    }

    @Test
    @DisplayName("A limit on total mana value rules out a card above it, and cards above it together")
    void totalManaValueLimitsGraveyardCards() {
        Card bears = new GrizzlyBears();
        Card otherBears = new GrizzlyBears();
        Card giant = new HillGiant();
        harness.setGraveyard(player1, List.of(bears, otherBears, giant));
        StackEntry returning = trigger(List.of(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3))));

        returning.setGraveyardTargetMaxManaValue(3);
        assertThat(ids(returning)).containsExactly(bears.getId(), otherBears.getId());
        assertThat(legality.refusal(gd, returning, List.of(bears.getId()))).isEmpty();
        assertThat(legality.refusal(gd, returning, List.of(bears.getId(), otherBears.getId()))).isPresent();

        returning.setGraveyardTargetMaxManaValue(4);
        assertThat(legality.refusal(gd, returning, List.of(bears.getId(), otherBears.getId()))).isEmpty();
        assertThat(ids(returning)).contains(giant.getId());
    }

    @Test
    @DisplayName("\"Target player\" and \"target cards from their graveyard\" are two instructions, the cards of that player alone")
    void targetPlayerThenCardsOfThatPlayer() {
        Card theirs = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(theirs));
        StackEntry shuffle = trigger(List.of(
                PutCardsIntoLibraryEffect.shuffledIn(
                        Subjects.anyNumberOfTargetCardsFromTargetPlayersGraveyard(null))
                        .alwaysShuffling(Subjects.targetPlayer())));

        assertThat(TriggerTargetLegality.instructionsOf(shuffle)).hasSize(2);
        assertThat(ids(shuffle)).containsExactlyInAnyOrder(player1.getId(), player2.getId());

        shuffle.setProgress(TriggerChoices.NONE.withTargets(List.of(player2.getId())));
        assertThat(ids(shuffle)).containsExactly(theirs.getId());
        assertThat(next(shuffle).minTargets()).isZero();
    }

    @Test
    @DisplayName("Creatures and creature cards in graveyards are candidates of one instruction")
    void creaturesAndGraveyardCardsAreCandidatesTogether() {
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card card = new HillGiant();
        harness.setGraveyard(player1, List.of(card));
        StackEntry exile = trigger(null, 0, 3, new ExileTargetCreaturesUntilSourceLeavesEffect(true, false));

        assertThat(ids(exile)).containsExactlyInAnyOrder(theirs.getId(), card.getId());
        assertThat(TriggerTargetLegality.instructionsOf(exile)).singleElement()
                .satisfies(instruction -> assertThat(instruction.graveyardCards()).isNull());
    }

    @Test
    @DisplayName("A limit on total mana value below zero leaves no card to target")
    void negativeManaValueLimitLeavesNoCard() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Ornithopter()));
        StackEntry returning = trigger(List.of(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3))));

        returning.setGraveyardTargetMaxManaValue(-1);
        assertThat(ids(returning)).isEmpty();

        returning.setGraveyardTargetMaxManaValue(null);
        assertThat(ids(returning)).hasSize(2);
    }

    @Test
    @DisplayName("\"Exile target card from a graveyard\" needs its target, \"exile up to one\" doesn't")
    void onlyUpToOneGraveyardCardIsOptional() {
        harness.setGraveyard(player2, List.of(new GrizzlyBears()));

        assertThat(next(trigger(List.of(ExileCardsEffect.cards(Subjects.targetCard(null,
                GraveyardSearchScope.ALL_GRAVEYARDS)))))
                .minTargets()).isEqualTo(1);
        assertThat(next(trigger(List.of(ExileCardsEffect.cards(Subjects.targetGraveyardCards(null,
                GraveyardSearchScope.ALL_GRAVEYARDS, 1))))).minTargets()).isZero();
    }

    @Test
    @DisplayName("A \"when you do\" ability doesn't have the target of the step before it, but has the one no step before it takes")
    void reflexiveAbilityDoesNotShareTheTargetOfItsMaker() {
        CardEffect draw = new DrawCardEffect();
        Card card = new GrizzlyBears().createRuntimeCopy();
        card.registerEffectTargetIndex(SequenceEffect.of(new DestroyTargetPermanentEffect(),
                new QueueReflexiveAbilityEffect(draw)), 0);
        assertThat(card.hasEffectTargetIndex(draw)).isFalse();

        CardEffect destroy = new DestroyTargetPermanentEffect();
        card.registerEffectTargetIndex(SequenceEffect.of(new DrawCardEffect(2),
                new QueueReflexiveAbilityEffect(destroy)), 0);
        assertThat(card.hasEffectTargetIndex(destroy)).isTrue();
    }
}
