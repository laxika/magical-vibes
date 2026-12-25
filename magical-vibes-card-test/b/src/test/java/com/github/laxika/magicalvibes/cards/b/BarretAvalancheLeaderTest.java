package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.l.LizardBlades;
import com.github.laxika.magicalvibes.cards.m.MaskwoodNexus;
import com.github.laxika.magicalvibes.cards.w.WordOfSeizing;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BarretAvalancheLeader.class, LeoninScimitar.class, LizardBlades.class, MaskwoodNexus.class,
        WordOfSeizing.class})
class BarretAvalancheLeaderTest extends BaseCardTest {

    @Test
    @DisplayName("Barret creates a 2/2 Rebel when an Equipment enters under your control")
    void createsRebelWhenEquipmentEnters() {
        addCreatureReady(player1, new BarretAvalancheLeader());
        harness.setHand(player1, List.of(new LeoninScimitar()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent rebel = findPermanent(player1, "Rebel");
        assertThat(rebel.getCard().getPower()).isEqualTo(2);
        assertThat(rebel.getCard().getToughness()).isEqualTo(2);
        assertThat(rebel.getCard().getColor()).isEqualTo(CardColor.RED);
        assertThat(rebel.getCard().getSubtypes()).contains(CardSubtype.REBEL);
    }

    @Test
    @DisplayName("Barret attaches up to one target Equipment to a target Rebel at combat")
    void attachesEquipmentToTargetRebelAtBeginningOfCombat() {
        addCreatureReady(player1, new BarretAvalancheLeader());
        Permanent rebel = addCreatureReady(player1, rebelToken());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        advanceToCombat(player1);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(equipment.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).contains(rebel.getId());
        harness.handlePermanentChosen(player1, rebel.getId());
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(rebel.getId());
    }

    @Test
    @DisplayName("An Equipment entering under an opponent's control does not create a Rebel")
    void opposingEquipmentDoesNotCreateRebel() {
        addCreatureReady(player1, new BarretAvalancheLeader());

        harness.enterBattlefieldAndReturn(player2, new LeoninScimitar());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("Each Equipment that enters under your control creates its own Rebel")
    void eachEquipmentEntryCreatesAnotherRebel() {
        addCreatureReady(player1, new BarretAvalancheLeader());

        harness.enterBattlefieldAndReturn(player1, new LeoninScimitar());
        harness.passBothPriorities();
        harness.enterBattlefieldAndReturn(player1, new LeoninScimitar());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(2);
    }

    @Test
    @DisplayName("Barret can be the target Rebel, and opposing Equipment and Rebels can't be targeted")
    void canAttachEquipmentToBarretHimselfAndExcludeOpposingPermanents() {
        Permanent barret = addCreatureReady(player1, new BarretAvalancheLeader());
        Permanent opposingBarret = addCreatureReady(player2, new BarretAvalancheLeader());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent opposingEquipment = harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());

        advanceToCombat(player1);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(equipment.getId()).doesNotContain(opposingEquipment.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(barret.getId()).doesNotContain(opposingBarret.getId());
        harness.handlePermanentChosen(player1, barret.getId());
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(barret.getId());
        assertThat(opposingEquipment.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("The controller can choose no Equipment but still targets a Rebel")
    void canDeclineEquipmentWhileStillChoosingRebel() {
        Permanent barret = addCreatureReady(player1, new BarretAvalancheLeader());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        advanceToCombat(player1);

        harness.handleMultiplePermanentsChosen(player1, List.of());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(barret.getId());
        harness.handlePermanentChosen(player1, barret.getId());
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
    }

    @Test
    @DisplayName("The combat ability still targets a Rebel when its controller has no Equipment")
    void stillTargetsRebelWhenNoEquipmentIsAvailable() {
        Permanent barret = addCreatureReady(player1, new BarretAvalancheLeader());

        advanceToCombat(player1);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(barret.getId());
        harness.handlePermanentChosen(player1, barret.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(barret);
    }

    @Test
    @DisplayName("The combat ability does not trigger on an opponent's turn")
    void doesNotTriggerAtOpponentsBeginningOfCombat() {
        addCreatureReady(player1, new BarretAvalancheLeader());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        advanceToCombat(player2);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(equipment.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Equipment moves from its current creature to the target Rebel")
    void movesEquipmentFromAnotherCreature() {
        Permanent barret = addCreatureReady(player1, new BarretAvalancheLeader());
        Permanent blades = addCreatureReady(player1, new LizardBlades());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        equipment.setAttachedTo(blades.getId());

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        harness.handlePermanentChosen(player1, barret.getId());
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(barret.getId());
        assertThat(gqs.getEffectivePower(gd, barret)).isEqualTo(5);
        assertThat(gqs.getEffectivePower(gd, blades)).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not attach an Equipment that an opponent gained control of before resolution")
    void doesNotAttachEquipmentStolenInResponse() {
        Permanent barret = addCreatureReady(player1, new BarretAvalancheLeader());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        harness.handlePermanentChosen(player1, barret.getId());
        harness.setHand(player2, List.of(new WordOfSeizing()));
        harness.addMana(player2, ManaColor.RED, 5);
        harness.castInstant(player2, 0, equipment.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(equipment);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(equipment.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("An Equipment that is also a Rebel can be chosen for both targets and does not attach to itself")
    void equipmentThatIsARebelCanBeBothTargets() {
        Permanent barret = addCreatureReady(player1, new BarretAvalancheLeader());
        harness.addToBattlefield(player1, new MaskwoodNexus());
        Permanent blades = addCreatureReady(player1, new LizardBlades());

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(blades.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactlyInAnyOrder(barret.getId(), blades.getId());
        harness.handlePermanentChosen(player1, blades.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(blades.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Does not attach the Equipment when the target Rebel leaves the battlefield before resolution")
    void doesNotAttachWhenTargetRebelLeavesBeforeResolution() {
        Permanent barret = addCreatureReady(player1, new BarretAvalancheLeader());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        advanceToCombat(player1);
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        harness.handlePermanentChosen(player1, barret.getId());
        gd.playerBattlefields.get(player1.getId()).remove(barret);
        gd.playerGraveyards.get(player1.getId()).add(barret.getCard());
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isNull();
    }

    private void advanceToCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(activePlayer, TurnStep.BEGINNING_OF_COMBAT);
    }

    private Card rebelToken() {
        Card token = new Card();
        token.setName("Rebel");
        token.setType(CardType.CREATURE);
        token.setColor(CardColor.RED);
        token.setSubtypes(List.of(CardSubtype.REBEL));
        token.setPower(2);
        token.setToughness(2);
        token.setToken(true);
        return token;
    }
}
