package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.j.JewelThief;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GetawayCar.class, JewelThief.class})
class GetawayCarTest extends BaseCardTest {

    @Test
    void attackingReturnsTheCreatureThatCrewedItThisTurn() {
        addReadyCar(player1);
        Permanent crewer = addCreatureReady(player1, new JewelThief());
        Permanent bystander = addCreatureReady(player1, new JewelThief());

        crewCar(player1, crewer);
        declareAttackers(List.of(0));
        harness.passBothPriorities();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(crewer.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(crewer.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(crewer);
        assertThat(gd.playerHands.get(player1.getId())).contains(crewer.getCard());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bystander);
        assertThat(crewer.isTapped()).isTrue();
    }

    @Test
    void blockingReturnsTheCreatureThatCrewedItThisTurn() {
        Permanent attacker = addCreatureReady(player1, new JewelThief());
        attacker.setAttacking(true);
        addReadyCar(player2);
        Permanent crewer = addCreatureReady(player2, new JewelThief());
        Permanent bystander = addCreatureReady(player2, new JewelThief());

        crewCar(player2, crewer);
        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(crewer.getId());
        assertThat(choice.validPlayerIds()).isEmpty();

        harness.handleMultiplePermanentsChosen(player2, List.of(crewer.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(crewer);
        assertThat(gd.playerHands.get(player2.getId())).contains(crewer.getCard());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bystander);
        assertThat(crewer.isTapped()).isTrue();
    }

    @Test
    void attackTriggerCanTargetNothing() {
        addReadyCar(player1);
        Permanent crewer = addCreatureReady(player1, new JewelThief());
        crewCar(player1, crewer);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(crewer);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(crewer.getCard());
    }

    @Test
    void blockTriggerCanTargetNothing() {
        Permanent attacker = addCreatureReady(player1, new JewelThief());
        attacker.setAttacking(true);
        addReadyCar(player2);
        Permanent crewer = addCreatureReady(player2, new JewelThief());
        crewCar(player2, crewer);

        prepareDeclareBlockers(player1);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.handleMultiplePermanentsChosen(player2, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(crewer);
        assertThat(gd.playerHands.get(player2.getId())).doesNotContain(crewer.getCard());
    }

    @Test
    void hasteAllowsAttackingOnTheTurnItEntersWithASummoningSickCrewer() {
        Permanent car = harness.addToBattlefieldAndReturn(player1, new GetawayCar());
        Permanent crewer = harness.addToBattlefieldAndReturn(player1, new JewelThief());

        crewCar(player1, crewer);
        declareAttackers(List.of(0));
        assertThat(car.isAttacking()).isTrue();
        harness.handleMultiplePermanentsChosen(player1, List.of(crewer.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(crewer.getCard());
    }

    @Test
    void canChooseEitherCreatureFromSeparateCrewActivationsButReturnsOnlyOne() {
        addReadyCar(player1);
        Permanent firstCrewer = addCreatureReady(player1, new JewelThief());
        Permanent secondCrewer = addCreatureReady(player1, new JewelThief());
        Permanent bystander = addCreatureReady(player1, new JewelThief());
        crewCar(player1, firstCrewer);
        crewCar(player1, secondCrewer);

        declareAttackers(List.of(0));
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactlyInAnyOrder(firstCrewer.getId(), secondCrewer.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(firstCrewer.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(firstCrewer.getCard());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(secondCrewer, bystander);
    }

    private Permanent addReadyCar(Player player) {
        return addCreatureReady(player, new GetawayCar());
    }

    private void crewCar(Player player, Permanent crewer) {
        harness.activateAbility(player, 0, null, null);
        if (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null) {
            harness.handlePermanentChosen(player, crewer.getId());
        }
        PendingInteraction.PermanentChoice extraCrewers =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        if (extraCrewers != null && extraCrewers.validPlayerIds().contains(player.getId())) {
            // Crew may tap any number of creatures (CR 702.122a); stop after the chosen crewer.
            harness.handlePermanentChosen(player, player.getId());
        }
        harness.passBothPriorities();
    }
}
