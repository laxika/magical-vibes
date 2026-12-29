package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.b.BattleOfHooverDam;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.j.JoragaAuxiliary;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.p.PeelFromReality;
import com.github.laxika.magicalvibes.cards.r.ReturnToDust;
import com.github.laxika.magicalvibes.cards.w.WyluliWolf;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GripOfChaos.class, Murder.class, PeelFromReality.class, ReturnToDust.class,
        FountainOfYouth.class, WyluliWolf.class, JoragaAuxiliary.class, GrizzlyBears.class,
        BattleOfHooverDam.class, GiantSpider.class})
class GripOfChaosTest extends BaseCardTest {

    @Test
    void reselectsSingleTargetSpellToAnotherLegalTarget() {
        harness.addToBattlefield(player1, new GripOfChaos());
        var originalTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        var alternateTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castInstant(player2, 0, originalTarget.getId());

        gd.playerBattlefields.get(player1.getId()).removeIf(permanent -> permanent.getId().equals(originalTarget.getId()));
        harness.passBothPriorities();

        StackEntry murder = gd.stack.stream()
                .filter(entry -> entry.getCard().getName().equals("Murder"))
                .findFirst()
                .orElseThrow();
        assertThat(murder.getTargetId()).isEqualTo(alternateTarget.getId());
    }

    @Test
    void reselectsSingleTargetActivatedAbility() {
        harness.addToBattlefield(player1, new GripOfChaos());
        var originalTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        var alternateTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        var wyluliWolf = addCreatureReady(player2, new WyluliWolf());

        harness.activateAbility(player2, 0, null, originalTarget.getId());
        gd.playerBattlefields.get(player1.getId()).removeIf(permanent -> permanent.getId().equals(originalTarget.getId()));
        harness.passBothPriorities();

        StackEntry ability = gd.stack.stream()
                .filter(entry -> entry.getCard().getName().equals("Wyluli Wolf"))
                .findFirst()
                .orElseThrow();
        assertThat(ability.getTargetId()).isIn(alternateTarget.getId(), wyluliWolf.getId());
    }

    @Test
    void leavesTargetUnchangedWhenNoLegalReplacementExists() {
        harness.addToBattlefield(player1, new GripOfChaos());
        var originalTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        var alternateTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castInstant(player2, 0, originalTarget.getId());

        gd.playerBattlefields.get(player1.getId()).removeIf(permanent ->
                permanent.getId().equals(originalTarget.getId())
                        || permanent.getId().equals(alternateTarget.getId()));
        harness.passBothPriorities();

        StackEntry murder = gd.stack.stream()
                .filter(entry -> entry.getCard().getName().equals("Murder"))
                .findFirst()
                .orElseThrow();
        assertThat(murder.getTargetId()).isEqualTo(originalTarget.getId());

        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void reselectsSingleTargetStoredInTargetList() {
        var gripOfChaos = harness.addToBattlefieldAndReturn(player1, new GripOfChaos());
        var originalTarget = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        var alternateTarget = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());

        harness.setHand(player1, List.of(new ReturnToDust()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castInstant(player1, 0, List.of(originalTarget.getId()));

        StackEntry returnToDust = gd.stack.stream()
                .filter(entry -> entry.getCard().getName().equals("Return to Dust"))
                .findFirst()
                .orElseThrow();
        assertThat(returnToDust.getTargetId()).isNull();
        assertThat(returnToDust.getTargetIds()).containsExactly(originalTarget.getId());

        gd.playerBattlefields.get(player1.getId()).removeIf(permanent ->
                permanent.getId().equals(gripOfChaos.getId()));
        gd.playerBattlefields.get(player2.getId()).removeIf(permanent ->
                permanent.getId().equals(originalTarget.getId()));
        harness.passBothPriorities();
        assertThat(returnToDust.getTargetIds()).containsExactly(alternateTarget.getId());
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .contains(alternateTarget.getCard())
                .doesNotContain(originalTarget.getCard());
    }

    @Test
    void leavesSingleChosenTargetOfMultiTargetAbilityUnchangedWhenNoLegalReplacementExists() {
        harness.addToBattlefield(player1, new GripOfChaos());
        addCreatureReady(player1, new JoragaAuxiliary());
        var originalTarget = addCreatureReady(player1, new GrizzlyBears());

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbilityWithMultiTargets(player1, 1, 0, List.of(originalTarget.getId()));

        gd.playerBattlefields.get(player1.getId()).removeIf(permanent ->
                permanent.getId().equals(originalTarget.getId()));
        harness.passBothPriorities();

        StackEntry ability = gd.stack.stream()
                .filter(entry -> entry.getCard().getName().equals("Joraga Auxiliary"))
                .findFirst()
                .orElseThrow();
        assertThat(ability.getTargetId()).isNull();
        assertThat(ability.getTargetIds()).containsExactly(originalTarget.getId());
    }

    @Test
    void reselectsSingleChosenTargetOfMultiTargetAbilityUsingItsFilter() {
        harness.addToBattlefield(player1, new GripOfChaos());
        addCreatureReady(player1, new JoragaAuxiliary());
        var originalTarget = addCreatureReady(player1, new GrizzlyBears());
        var replacement = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbilityWithMultiTargets(player1, 1, 0, List.of(originalTarget.getId()));

        gd.playerBattlefields.get(player1.getId()).remove(originalTarget);
        harness.passBothPriorities();

        StackEntry ability = gd.stack.stream()
                .filter(entry -> entry.getCard().getName().equals("Joraga Auxiliary"))
                .findFirst().orElseThrow();
        assertThat(ability.getTargetIds()).containsExactly(replacement.getId());
        harness.passBothPriorities();
        assertThat(replacement.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void doesNotReselectSpellWithMultipleTargets() {
        harness.addToBattlefield(player1, new GripOfChaos());
        var ownTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        var opposingTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.setHand(player2, List.of(new PeelFromReality()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castInstant(player2, 0, List.of(ownTarget.getId(), opposingTarget.getId()));

        StackEntry peelFromReality = gd.stack.stream()
                .filter(entry -> entry.getCard().getName().equals("Peel from Reality"))
                .findFirst()
                .orElseThrow();
        List<java.util.UUID> originalTargets = new ArrayList<>(peelFromReality.getTargetIds());

        harness.passBothPriorities();

        assertThat(peelFromReality.getTargetIds()).containsExactlyElementsOf(originalTargets);
    }

    @Test
    void doesNotTriggerForSpellWithMultipleTargets() {
        harness.addToBattlefield(player1, new GripOfChaos());
        var ownTarget = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        var opposingTarget = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new PeelFromReality()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castInstant(player1, 0, List.of(ownTarget.getId(), opposingTarget.getId()));

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertInHand(player2, "Grizzly Bears");
    }

    @Test
    void doesNotTriggerForAbilityWithMultipleTargets() {
        harness.addToBattlefield(player1, new GripOfChaos());
        addCreatureReady(player1, new JoragaAuxiliary());
        var firstTarget = addCreatureReady(player1, new GrizzlyBears());
        var secondTarget = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbilityWithMultiTargets(player1, 1, 0,
                List.of(firstTarget.getId(), secondTarget.getId()));

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(firstTarget.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(secondTarget.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void doesNotTriggerForUntargetedAbility() {
        harness.addToBattlefield(player1, new GripOfChaos());
        harness.addToBattlefield(player1, new FountainOfYouth());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, null);

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        harness.assertLife(player1, 21);
    }

    @Test
    void doesNotTriggerWhenSupportChoosesNoTargets() {
        harness.addToBattlefield(player1, new GripOfChaos());
        addCreatureReady(player1, new JoragaAuxiliary());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateAbilityWithMultiTargets(player1, 1, 0, List.of());

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void keepsOriginalTargetWhenItIsTheOnlyLegalTarget() {
        harness.addToBattlefield(player1, new GripOfChaos());
        var target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castInstant(player1, 0, target.getId());

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(target.getId());
        resolveAllTriggers();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Reselects the graveyard card a triggered ability targets among the cards it can target")
    void reselectsGraveyardCardTargetOfTriggeredAbility() {
        harness.addToBattlefield(player1, new GripOfChaos());
        harness.addToBattlefield(player1, new GrizzlyBears());
        Card original = new GrizzlyBears();
        Card alternate = new GrizzlyBears();
        Card tooExpensive = new GiantSpider();
        Card opposing = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(original, alternate, tooExpensive));
        harness.setGraveyard(player2, List.of(opposing));
        putBattleOfHooverDamTriggerOnStack(original);
        assertThat(gd.stack).hasSize(2);

        harness.setGraveyard(player1, List.of(tooExpensive, alternate));
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetCardIds()).containsExactly(alternate.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(alternate.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(tooExpensive);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opposing);
    }

    @Test
    @DisplayName("Keeps a targeted graveyard card that is the only legal target")
    void keepsOnlyLegalGraveyardCardTarget() {
        harness.addToBattlefield(player1, new GripOfChaos());
        Card target = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(target));
        putBattleOfHooverDamTriggerOnStack(target);

        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetCardIds()).containsExactly(target.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    private void putBattleOfHooverDamTriggerOnStack(Card target) {
        harness.setHand(player1, List.of(new BattleOfHooverDam()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "NCR");
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
    }
}
