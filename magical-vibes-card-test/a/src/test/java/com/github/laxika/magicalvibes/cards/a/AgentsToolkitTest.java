package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MarchOfTheMachines;
import com.github.laxika.magicalvibes.cards.r.RaiseTheAlarm;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.cards.t.Terror;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AgentsToolkit.class, GrizzlyBears.class, MarchOfTheMachines.class, RaiseTheAlarm.class, Shatter.class,
        Terror.class})
class AgentsToolkitTest extends BaseCardTest {

    private static final List<CounterType> INITIAL_COUNTERS = List.of(CounterType.PLUS_ONE_PLUS_ONE,
            CounterType.FLYING, CounterType.DEATHTOUCH, CounterType.SHIELD);

    @Test
    @DisplayName("Enters with +1/+1, flying, deathtouch, and shield counters")
    void entersWithCounters() {
        Permanent toolkit = addToolkit();

        assertThat(toolkit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(toolkit.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(toolkit.getCounterCount(CounterType.DEATHTOUCH)).isEqualTo(1);
        assertThat(toolkit.getCounterCount(CounterType.SHIELD)).isEqualTo(1);
    }

    @Test
    @DisplayName("May move a chosen counter onto a creature you control that enters")
    void movesChosenCounterOntoEnteringCreature() {
        Permanent toolkit = addToolkit();
        castBears(player1);
        Permanent bears = findPermanent(player1, "Grizzly Bears");

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "flying counters");
        harness.passBothPriorities();

        assertThat(toolkit.getCounterCount(CounterType.FLYING)).isZero();
        assertThat(bears.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(toolkit.getCounterCount(CounterType.SHIELD)).isEqualTo(1);
    }

    @Test
    @DisplayName("Sacrificing it for {2} draws a card")
    void sacrificesAndDraws() {
        Permanent toolkit = harness.addToBattlefieldAndReturn(player1, new AgentsToolkit());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 0, 0, null);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(toolkit);

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 1);
        assertThat(gd.playerHands.get(player1.getId())).anyMatch(card -> card instanceof GrizzlyBears);
    }

    @ParameterizedTest
    @EnumSource(value = CounterType.class, names = {"PLUS_ONE_PLUS_ONE", "FLYING", "DEATHTOUCH", "SHIELD"})
    @DisplayName("Moves exactly one counter when only one kind is left")
    void movesExactlyOneOfTheOnlyRemainingCounterType(CounterType counterType) {
        Permanent toolkit = addToolkit();
        for (CounterType type : CounterType.values()) {
            if (type == CounterType.ANY || type == CounterType.SILVER) continue;
            toolkit.setCounterCount(type, type == counterType ? 2 : 0);
        }
        castBears(player1);
        Permanent bears = findPermanent(player1, "Grizzly Bears");

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(toolkit.getCounterCount(counterType)).isEqualTo(1);
        assertThat(bears.getCounterCount(counterType)).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining leaves every counter on the Toolkit")
    void mayDeclineMovingACounter() {
        Permanent toolkit = addToolkit();
        castBears(player1);
        Permanent bears = findPermanent(player1, "Grizzly Bears");

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        for (CounterType type : List.of(CounterType.PLUS_ONE_PLUS_ONE, CounterType.FLYING,
                CounterType.DEATHTOUCH, CounterType.SHIELD)) {
            assertThat(toolkit.getCounterCount(type)).isEqualTo(1);
            assertThat(bears.getCounterCount(type)).isZero();
        }
    }

    @Test
    @DisplayName("Does not trigger for a creature an opponent controls")
    void doesNotTriggerForAnOpponentsCreature() {
        Permanent toolkit = addToolkit();
        castBears(player2);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(toolkit.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(findPermanent(player2, "Grizzly Bears").getCounterCount(CounterType.FLYING)).isZero();
    }

    @Test
    @DisplayName("Can move a counter of a kind it did not enter with")
    void canMoveACounterOtherThanTheFourInitialKinds() {
        Permanent toolkit = addToolkit();
        for (CounterType type : CounterType.values()) {
            if (type == CounterType.ANY || type == CounterType.SILVER) continue;
            toolkit.setCounterCount(type, type == CounterType.HASTE ? 1 : 0);
        }
        castBears(player1);
        Permanent bears = findPermanent(player1, "Grizzly Bears");

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(toolkit.getCounterCount(CounterType.HASTE)).isZero();
        assertThat(bears.getCounterCount(CounterType.HASTE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Offers an added kind of counter alongside the initial ones")
    void offersAdditionalCounterKindsAlongsideInitialCounters() {
        Permanent toolkit = addToolkit();
        toolkit.setCounterCount(CounterType.HASTE, 1);
        castBears(player1);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options()).contains("haste counters");
        harness.handleListChoice(player1, "haste counters");
        harness.passBothPriorities();

        assertThat(toolkit.getCounterCount(CounterType.HASTE)).isZero();
        assertThat(findPermanent(player1, "Grizzly Bears").getCounterCount(CounterType.HASTE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Triggers without counters and can move one added before the trigger resolves")
    void triggersWithoutCountersAndCanMoveACounterAddedBeforeResolution() {
        Permanent toolkit = addToolkit();
        for (CounterType type : CounterType.values()) {
            if (type == CounterType.ANY || type == CounterType.SILVER) continue;
            toolkit.setCounterCount(type, 0);
        }
        castBears(player1);
        Permanent bears = findPermanent(player1, "Grizzly Bears");

        assertThat(gd.stack).hasSize(1);
        toolkit.setCounterCount(CounterType.FLYING, 1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(toolkit.getCounterCount(CounterType.FLYING)).isZero();
        assertThat(bears.getCounterCount(CounterType.FLYING)).isEqualTo(1);
    }

    @Test
    @DisplayName("A shield counter does not prevent sacrificing the Toolkit")
    void shieldCounterDoesNotPreventSacrificingToolkit() {
        Permanent toolkit = addToolkit();
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        int handSizeBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 0, 0, null);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(toolkit);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handSizeBefore + 1);
        assertThat(gd.playerGraveyards.get(player1.getId())).anyMatch(card -> card instanceof AgentsToolkit);
    }

    @Test
    @DisplayName("Triggers for its own entry when it enters as a creature, but can't move a counter onto itself")
    void triggersForItsOwnEntryAsACreature() {
        harness.addToBattlefield(player1, new MarchOfTheMachines());
        Permanent toolkit = addToolkit();

        assertThat(gqs.isCreature(gd, toolkit)).isTrue();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(AgentsToolkit.class);

        resolveAcceptingAnyMayChoice();

        assertInitialCounters(toolkit);
    }

    @Test
    @DisplayName("A moved flying counter gives the creature flying, and a moved +1/+1 counter makes it bigger")
    void movedCountersAffectTheCreature() {
        addToolkit();
        castBears(player1);
        Permanent first = findPermanent(player1, "Grizzly Bears");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "flying counters");

        assertThat(gqs.hasKeyword(gd, first, Keyword.FLYING)).isTrue();
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(2);

        castBears(player1);
        Permanent second = findPermanents(player1, "Grizzly Bears").stream()
                .filter(bears -> bears != first).findFirst().orElseThrow();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "+1/+1 counters");

        assertThat(gqs.hasKeyword(gd, second, Keyword.FLYING)).isFalse();
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(3);
    }

    @Test
    @DisplayName("Triggers separately for each creature token that enters at the same time")
    void triggersForEachTokenEntering() {
        addToolkit();
        harness.castFromHand(player1, new RaiseTheAlarm(), "{1}{W}");
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack).allMatch(entry -> entry.getCard() instanceof AgentsToolkit);
    }

    @Test
    @DisplayName("The shield counter is removed instead of the Toolkit being destroyed, once")
    void shieldCounterReplacesDestruction() {
        Permanent toolkit = addToolkit();
        harness.setHand(player1, List.of(new Shatter(), new Shatter()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castAndResolveInstant(player1, 0, toolkit.getId());

        harness.assertOnBattlefield(player1, "Agent's Toolkit");
        assertThat(toolkit.getCounterCount(CounterType.SHIELD)).isZero();
        assertThat(toolkit.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        harness.castAndResolveInstant(player1, 0, toolkit.getId());

        harness.assertInGraveyard(player1, "Agent's Toolkit");
    }

    @Test
    @DisplayName("No counter moves when the Toolkit is sacrificed in response to its trigger")
    void nothingMovesAfterToolkitIsSacrificedInResponse() {
        addToolkit();
        castBears(player1);
        Permanent bears = findPermanent(player1, "Grizzly Bears");
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 0, null);
        resolveAcceptingAnyMayChoice();

        harness.assertInGraveyard(player1, "Agent's Toolkit");
        for (CounterType type : INITIAL_COUNTERS) {
            assertThat(bears.getCounterCount(type)).isZero();
        }
    }

    @Test
    @DisplayName("The Toolkit keeps its counters when the creature leaves before the trigger resolves")
    void nothingMovesAfterTheCreatureLeaves() {
        Permanent toolkit = addToolkit();
        castBears(player1);
        Permanent bears = findPermanent(player1, "Grizzly Bears");
        harness.setHand(player1, List.of(new Terror()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castInstant(player1, 0, bears.getId());
        resolveAcceptingAnyMayChoice();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertInitialCounters(toolkit);
    }

    /** Resolves the stack, accepting the move if it is offered though no counter can move. */
    private void resolveAcceptingAnyMayChoice() {
        resolveAllTriggers();
        if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
            harness.handleMayAbilityChosen(player1, true);
            resolveAllTriggers();
        }
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void assertInitialCounters(Permanent toolkit) {
        for (CounterType type : INITIAL_COUNTERS) {
            assertThat(toolkit.getCounterCount(type)).isEqualTo(1);
        }
    }

    private Permanent addToolkit() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new AgentsToolkit(), "{1}{G}{U}");
        harness.passBothPriorities();
        return findPermanent(player1, "Agent's Toolkit");
    }

    private void castBears(com.github.laxika.magicalvibes.model.Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
    }
}
