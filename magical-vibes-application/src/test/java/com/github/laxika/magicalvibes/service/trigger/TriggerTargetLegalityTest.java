package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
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

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The legal targets and modes of a triggered ability going on the stack")
@CardUsed(GrizzlyBears.class)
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

    private static StackEntry onStack(StackEntryType type, UUID controllerId) {
        return new StackEntry(type, new GrizzlyBears(), controllerId, "On the stack", List.of());
    }

    private boolean legal(ChooseOneEffect.ChooseOneOption mode) {
        return legality.hasLegalMode(gd, trigger, mode);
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
        var mode = new ChooseOneEffect.ChooseOneOption("Return", new DestroyTargetPermanentEffect(),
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

        assertThat(legality.candidates(gd, destroy).ids()).containsExactly(theirs.getId());
        destroy.setTargetFilter(YOURS);
        assertThat(legality.candidates(gd, destroy).ids()).containsExactly(mine.getId());
        assertThat(legality.candidates(gd, trigger(List.of(new GainLifeEffect(1, Subjects.targetPlayer())))).ids())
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

        assertThat(legality.candidates(gd, gain).ids()).isEmpty();
        gain.setProgress(TriggerChoices.NONE.withChooser(player2.getId()));
        assertThat(legality.candidates(gd, gain).ids()).containsExactly(player1.getId());
    }
}
