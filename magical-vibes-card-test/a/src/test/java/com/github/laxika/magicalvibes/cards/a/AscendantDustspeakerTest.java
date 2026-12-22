package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AscendantDustspeaker.class, GrizzlyBears.class, GroundSeal.class, Shock.class})
class AscendantDustspeakerTest extends BaseCardTest {

    private void advanceToCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.BEGINNING_OF_COMBAT);
    }

    @Test
    @DisplayName("ETB puts a +1/+1 counter on another creature you control")
    void etbPutsCounterOnAnotherCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AscendantDustspeaker()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities(); // resolve creature
        harness.passBothPriorities(); // resolve ETB

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Casting a second copy targets another creature you control, not the entering one")
    void etbTargetsAnotherCreatureNotEnteringOne() {
        harness.addToBattlefield(player1, new AscendantDustspeaker());
        harness.setHand(player1, List.of(new AscendantDustspeaker()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        UUID firstDustspeakerId = harness.getPermanentId(player1, "Ascendant Dustspeaker");
        harness.castCreature(player1, 0, 0, firstDustspeakerId);
        harness.passBothPriorities(); // resolve creature

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(firstDustspeakerId);
    }

    @Test
    @DisplayName("Can cast without ETB target when no other creatures you control")
    void canCastWithoutEtbTarget() {
        harness.setHand(player1, List.of(new AscendantDustspeaker()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Ascendant Dustspeaker");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Beginning of combat exiles chosen card from opponent's graveyard")
    void beginningOfCombatExilesFromOpponentGraveyard() {
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, new ArrayList<>(List.of(bears)));
        harness.addToBattlefield(player1, new AscendantDustspeaker());

        advanceToCombat(player1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(c -> c.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Beginning of combat can exile noncreature card from graveyard")
    void beginningOfCombatExilesNoncreature() {
        Card shock = new Shock();
        harness.setGraveyard(player1, new ArrayList<>(List.of(shock)));
        harness.addToBattlefield(player1, new AscendantDustspeaker());

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player1, "Shock");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Shock"));
    }

    @Test
    @DisplayName("Beginning of combat can choose zero targets when graveyards are not empty")
    void beginningOfCombatCanChooseZeroTargets() {
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, new ArrayList<>(List.of(bears)));
        harness.addToBattlefield(player1, new AscendantDustspeaker());

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Beginning of combat triggers with empty graveyards and resolves doing nothing")
    void beginningOfCombatWithEmptyGraveyards() {
        harness.addToBattlefield(player1, new AscendantDustspeaker());

        advanceToCombat(player1);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Ascendant Dustspeaker");

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger during opponent's combat")
    void doesNotTriggerDuringOpponentCombat() {
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, new ArrayList<>(List.of(bears)));
        harness.addToBattlefield(player1, new AscendantDustspeaker());

        advanceToCombat(player2);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Combat trigger can select own graveyard when both graveyards have cards")
    void selectsOwnGraveyardWhenBothHaveCards() {
        Card ownCard = new AscendantDustspeaker();
        Card opponentCard = new AscendantDustspeaker();
        harness.setGraveyard(player1, List.of(ownCard));
        harness.setGraveyard(player2, List.of(opponentCard));
        harness.addToBattlefield(player1, new AscendantDustspeaker());

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of(ownCard.getId()));
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(ownCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opponentCard);
    }

    @Test
    @DisplayName("Combat trigger does not exile a target that has left the graveyard")
    void targetLeavesGraveyardBeforeResolution() {
        Card target = new AscendantDustspeaker();
        harness.setGraveyard(player2, List.of(target));
        harness.addToBattlefield(player1, new AscendantDustspeaker());

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        harness.setGraveyard(player2, List.of());
        harness.setHand(player2, List.of(target));
        harness.passBothPriorities();

        harness.assertInHand(player2, "Ascendant Dustspeaker");
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(target);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("ETB cannot put a counter on an opponent's creature or itself")
    void opponentCreatureIsNotAnEtbTarget() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new AscendantDustspeaker());
        harness.setHand(player1, List.of(new AscendantDustspeaker()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Ascendant Dustspeaker");
        assertThat(gd.stack).isEmpty();
        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst()
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Combat trigger does not exile a target that left the graveyard and came back")
    void targetLeavesGraveyardAndComesBack() {
        Card target = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(target));
        harness.addToBattlefield(player1, new AscendantDustspeaker());

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        gd.markGraveyardExit(target.getId());
        gd.markGraveyardEntry(target);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(target);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Combat trigger goes on the stack without a target while cards in graveyards can't be targeted")
    void combatTriggerHasNoTargetUnderGroundSeal() {
        Card card = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(card));
        harness.addToBattlefield(player2, new GroundSeal());
        harness.addToBattlefield(player1, new AscendantDustspeaker());

        advanceToCombat(player1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(card);
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("ETB still puts the counter on its target after the source leaves the battlefield")
    void etbResolvesWithoutSource() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card source = new AscendantDustspeaker();
        harness.setHand(player1, List.of(source));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).removeIf(p -> p != bears);
        harness.setGraveyard(player1, List.of(source));
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("ETB puts no counter on a target that an opponent controls as it resolves")
    void etbDoesNothingWhenTargetChangesController() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AscendantDustspeaker()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).remove(bears);
        gd.playerBattlefields.get(player2.getId()).add(bears);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Combat trigger still exiles its target after the source leaves the battlefield")
    void combatTriggerResolvesWithoutSource() {
        Card target = new AscendantDustspeaker();
        Card source = new AscendantDustspeaker();
        harness.setGraveyard(player2, List.of(target));
        harness.addToBattlefield(player1, source);

        advanceToCombat(player1);
        harness.handleMultipleCardsChosen(player1, List.of(target.getId()));
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.setGraveyard(player1, List.of(source));
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(source);
    }
}
