package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InvasionOfZendikar;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.l.LeadGolem;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SibilantSpirit.class, LeadGolem.class, Forest.class, GrizzlyBears.class,
        JaceBeleren.class, InvasionOfZendikar.class})
class SibilantSpiritTest extends BaseCardTest {

    @Test
    @DisplayName("When it attacks a player, that defending player may draw (accept)")
    void defendingPlayerDraws() {
        addCreatureReady(player1, new SibilantSpirit());
        harness.setLibrary(player2, List.of(new Forest()));

        declareAttackers(List.of(0));
        harness.passBothPriorities(); // resolve attack trigger → may prompt

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());

        int handBefore = gd.playerHands.get(player2.getId()).size();
        int attackingPlayerHandBefore = gd.playerHands.get(player1.getId()).size();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerHands.get(player2.getId()).size()).isEqualTo(handBefore + 1);
        assertThat(gd.playerHands.get(player1.getId()).size()).isEqualTo(attackingPlayerHandBefore);
    }

    @Test
    @DisplayName("Defending player may decline the draw")
    void defendingPlayerDeclines() {
        addCreatureReady(player1, new SibilantSpirit());
        harness.setLibrary(player2, List.of(new Forest()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        int handBefore = gd.playerHands.get(player2.getId()).size();
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerHands.get(player2.getId()).size()).isEqualTo(handBefore);
    }

    @Test
    @DisplayName("Attacking a planeswalker still offers the draw to its controller")
    void attackingPlaneswalkerOffersDrawToController() {
        addCreatureReady(player1, new SibilantSpirit());
        Permanent planeswalker = addPlaneswalker(player2);
        harness.setLibrary(player2, List.of(new Forest()));

        declareAttackersAtTarget(player1, List.of(0), Map.of(0, planeswalker.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());

        int handBefore = gd.playerHands.get(player2.getId()).size();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerHands.get(player2.getId()).size()).isEqualTo(handBefore + 1);
    }

    @Test
    @DisplayName("Does not trigger for another attacking creature")
    void doesNotTriggerForOtherAttacker() {
        addCreatureReady(player1, new GrizzlyBears());
        harness.setLibrary(player2, List.of(new Forest()));

        declareAttackers(List.of(0));

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Each attacking Sibilant Spirit offers a separate draw")
    void eachAttackingSibilantSpiritTriggersSeparately() {
        addCreatureReady(player1, new SibilantSpirit());
        addCreatureReady(player1, new SibilantSpirit());
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        int handBefore = gd.playerHands.get(player2.getId()).size();

        declareAttackers(List.of(0, 1));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerHands.get(player2.getId()).size()).isEqualTo(handBefore + 2);
    }

    @Test
    @DisplayName("Its attack trigger is controlled by the attacking player for trigger ordering")
    void attackTriggerUsesAttackingPlayerForApnapOrdering() {
        addCreatureReady(player1, new SibilantSpirit());
        Permanent leadGolem = addCreatureReady(player1, new LeadGolem());
        harness.setLibrary(player2, List.of(new Forest()));

        declareAttackers(List.of(0, 1));
        harness.passBothPriorities();

        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, leadGolem.getId())).isEqualTo(1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Offers the draw if the attacked planeswalker leaves before resolution")
    void attackedPlaneswalkerLeavingBeforeResolutionStillOffersDraw() {
        addCreatureReady(player1, new SibilantSpirit());
        Permanent planeswalker = addPlaneswalker(player2);
        harness.setLibrary(player2, List.of(new Forest()));
        int handBefore = gd.playerHands.get(player2.getId()).size();

        declareAttackersAtTarget(player1, List.of(0), Map.of(0, planeswalker.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(planeswalker);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.playerHands.get(player2.getId()).size()).isEqualTo(handBefore + 1);
    }

    @Test
    @DisplayName("Uses a battle's protector as the defending player")
    void attackingBattleOffersDrawToProtector() {
        addCreatureReady(player1, new SibilantSpirit());

        Permanent battle = addBattleProtectedBy(player2);

        harness.setLibrary(player2, List.of(new Forest()));
        declareAttackersAtTarget(player1, List.of(0), Map.of(0, battle.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());

        int handBefore = gd.playerHands.get(player2.getId()).size();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerHands.get(player2.getId()).size()).isEqualTo(handBefore + 1);
    }

    @Test
    @DisplayName("Offers the draw if the attacked battle leaves before resolution")
    void attackedBattleLeavingBeforeResolutionStillOffersDraw() {
        addCreatureReady(player1, new SibilantSpirit());
        Permanent battle = addBattleProtectedBy(player2);
        harness.setLibrary(player2, List.of(new Forest()));
        int handBefore = gd.playerHands.get(player2.getId()).size();

        declareAttackersAtTarget(player1, List.of(0), Map.of(0, battle.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(battle);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.playerHands.get(player2.getId()).size()).isEqualTo(handBefore + 1);
    }

    @Test
    @DisplayName("The attack trigger survives Sibilant Spirit leaving the battlefield")
    void sourceLeavingDoesNotPreventDraw() {
        Permanent spirit = addCreatureReady(player1, new SibilantSpirit());
        harness.setLibrary(player2, List.of(new Forest()));
        int handBefore = gd.playerHands.get(player2.getId()).size();

        declareAttackers(List.of(0));
        gd.playerBattlefields.get(player1.getId()).remove(spirit);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.playerHands.get(player2.getId()).size()).isEqualTo(handBefore + 1);
    }

    @Test
    @DisplayName("The other player's attack offers the draw to player one")
    void otherPlayerAttackingOffersDrawToPlayerOne() {
        addCreatureReady(player2, new SibilantSpirit());
        harness.setLibrary(player1, List.of(new Forest()));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.playerHands.get(player1.getId()).size()).isEqualTo(handBefore + 1);
    }

    private void declareAttackersAtTarget(Player player, List<Integer> attackerIndices,
                                          Map<Integer, UUID> attackTargets) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player, attackerIndices, attackTargets);
    }

    private Permanent addPlaneswalker(Player player) {
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player, new JaceBeleren());
        planeswalker.setCounterCount(CounterType.LOYALTY, 3);
        return planeswalker;
    }

    private Permanent addBattleProtectedBy(Player protector) {
        Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfZendikar());
        battle.setCounterCount(CounterType.DEFENSE, 3);
        battle.setProtectorPlayerId(protector.getId());
        return battle;
    }

}
