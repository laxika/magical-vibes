package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.l.LizardBlades;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({NoctisHeirApparent.class, GrizzlyBears.class, LeoninScimitar.class})
class NoctisHeirApparentTest extends BaseCardTest {

    @Test
    @DisplayName("May attach a controlled Equipment when a creature enters during combat")
    void attachesEquipmentWhenCreatureEntersDuringCombat() {
        addCreatureReady(player1, new NoctisHeirApparent());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.beginTriggerChoices();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, equipment.getId());
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(equipment.getAttachedTo()).isEqualTo(target.getId());
    }

    @Test
    @DisplayName("Warp-Strike returns Noctis tapped, attacking, and unblockable")
    void warpStrikeReturnsTappedAttackingAndUnblockable() {
        Permanent noctis = addCreatureReady(player1, new NoctisHeirApparent());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(noctis);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(noctis.getCard());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
            harness.clearPriorityPassed();
            harness.passBothPriorities();
            resolveAllTriggers();
        });

        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(noctis.getCard().getId()))
                .findFirst()
                .orElseThrow();
        assertThat(returned).isNotSameAs(noctis);
        assertThat(returned.isTapped()).isTrue();
        assertThat(returned.isAttacking()).isTrue();
        assertThat(returned.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(gqs.hasCantBeBlocked(gd, returned)).isTrue();
    }

    @Test
    @DisplayName("Warp-Strike returns a stolen Noctis under its owner's control at its owner's declare attackers step")
    void warpStrikeReturnsStolenNoctisToItsOwner() {
        Permanent noctis = addCreatureReady(player2, new NoctisHeirApparent());
        gd.stolenCreatures.put(noctis.getId(), player1.getId());
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player2, 0, null, null);
        harness.passBothPriorities();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(noctis.getCard());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
            harness.clearPriorityPassed();
            harness.passBothPriorities();
            resolveAllTriggers();
        });
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(noctis.getCard());

        harness.forceActivePlayer(player1);
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
            harness.clearPriorityPassed();
            harness.passBothPriorities();
            resolveAllTriggers();
        });

        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(noctis.getCard().getId()))
                .findFirst()
                .orElseThrow();
        assertThat(returned.isTapped()).isTrue();
        assertThat(returned.isAttacking()).isTrue();
        assertThat(returned.getAttackTarget()).isEqualTo(player2.getId());
        assertThat(gqs.hasCantBeBlocked(gd, returned)).isTrue();
    }

    @Test
    @DisplayName("A creature entering outside combat does not trigger the Equipment attachment")
    void doesNotTriggerOutsideCombat() {
        addCreatureReady(player1, new NoctisHeirApparent());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({NoctisHeirApparent.class, GrizzlyBears.class, LizardBlades.class})
    @DisplayName("An Equipment that is also a creature can be chosen for both targets and does not attach to itself")
    void equipmentCreatureCanBeBothTargets() {
        addCreatureReady(player1, new NoctisHeirApparent());
        Permanent blades = addCreatureReady(player1, new LizardBlades());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.beginTriggerChoices();
        harness.handlePermanentChosen(player1, blades.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds()).contains(blades.getId());
        harness.handlePermanentChosen(player1, blades.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.stack).isEmpty();
        assertThat(blades.getAttachedTo()).isNull();
    }
}
