package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({NightmareSower.class, GrizzlyBears.class, Shock.class, Forest.class})
class NightmareSowerTest extends BaseCardTest {

    private void setOpponentTurn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private UUID addTargetCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        return harness.getPermanentId(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Putting a counter on a target creature is optional")
    void putsCounterOnChosenCreatureOrDeclines() {
        Permanent nightmareSower = harness.addToBattlefieldAndReturn(player1, new NightmareSower());
        UUID targetId = addTargetCreature();
        setOpponentTurn();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, targetId);

        PendingInteraction.MultiPermanentChoice choice = gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(nightmareSower.getId(), targetId);
        assertThat(choice.validPlayerIds()).isEmpty();
        harness.handleMultiplePermanentsChosen(player1, List.of(targetId));
        harness.passBothPriorities();

        Permanent target = findPermanent(player2, "Grizzly Bears");
        assertThat(target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The trigger can resolve without choosing a creature")
    void triggerCanChooseNoTarget() {
        harness.addToBattlefield(player1, new NightmareSower());
        UUID targetId = addTargetCreature();
        setOpponentTurn();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, targetId);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        Permanent target = findPermanent(player2, "Grizzly Bears");
        assertThat(target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The trigger only offers creatures as targets")
    void onlyCreaturesAreTargets() {
        harness.addToBattlefield(player1, new NightmareSower());
        UUID creatureId = addTargetCreature();
        harness.addToBattlefield(player2, new Forest());
        UUID landId = harness.getPermanentId(player2, "Forest");
        setOpponentTurn();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, creatureId);

        PendingInteraction.MultiPermanentChoice choice = gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(creatureId).doesNotContain(landId);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("The source creature remains a legal optional target when no other creature is present")
    void sourceRemainsALegalTarget() {
        Permanent nightmareSower = harness.addToBattlefieldAndReturn(player1, new NightmareSower());
        harness.addToBattlefield(player2, new Forest());
        setOpponentTurn();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());

        PendingInteraction.MultiPermanentChoice choice = gd.interaction
                .activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(nightmareSower.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Casting during your own turn does not trigger the ability")
    void ownTurnDoesNotTrigger() {
        harness.addToBattlefield(player1, new NightmareSower());
        addTargetCreature();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        harness.passBothPriorities();
        Permanent target = findPermanent(player2, "Grizzly Bears");
        assertThat(target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
    }

    @Test
    @DisplayName("An opponent's spell does not trigger Nightmare Sower")
    void opponentsSpellDoesNotTrigger() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new NightmareSower());
        setOpponentTurn();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, player1.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(source.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
        harness.assertLife(player1, 18);
    }

    @Test
    @DisplayName("Each spell during an opponent's turn triggers and can target the source")
    void eachSpellCanPutACounterOnSource() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new NightmareSower());
        setOpponentTurn();
        harness.setHand(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castInstant(player1, 0, player2.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(source.getId()));
        harness.passBothPriorities();
        assertThat(source.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        harness.assertLife(player2, 20);
        harness.passBothPriorities();
        harness.assertLife(player2, 18);

        harness.castInstant(player1, 0, player2.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(source.getId()));
        harness.passBothPriorities();
        assertThat(source.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(2);
        harness.assertOnBattlefield(player1, "Nightmare Sower");
        harness.passBothPriorities();
        harness.assertLife(player2, 16);
        assertThat(gd.stack).isEmpty();
    }
}
