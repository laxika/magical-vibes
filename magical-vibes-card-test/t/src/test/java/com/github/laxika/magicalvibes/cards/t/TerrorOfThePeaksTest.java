package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.b.BenalishMarshal;
import com.github.laxika.magicalvibes.cards.v.VampireNighthawk;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TerrorOfThePeaks.class, BenalishMarshal.class, HillGiant.class, GrizzlyBears.class, LightningBolt.class, VampireNighthawk.class})
class TerrorOfThePeaksTest extends BaseCardTest {

    @Test
    @DisplayName("Another creature entering deals damage equal to its power to any target")
    void anotherCreatureDealsItsPowerToAnyTarget() {
        harness.addToBattlefield(player1, new TerrorOfThePeaks());
        harness.setHand(player1, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("The entering creature's power is evaluated when the trigger resolves")
    void enteringPowerIsEvaluatedOnResolution() {
        harness.addToBattlefield(player1, new TerrorOfThePeaks());
        harness.setHand(player1, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent entering = findPermanent(player1, "Hill Giant");
        PermanentGrants.setPowerBoost(gd, entering, 2);

        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(15);
    }

    @Test
    @DisplayName("The entering creature's last known power is used if it leaves before resolution")
    void usesEnteringCreatureLastKnownPower() {
        harness.addToBattlefield(player1, new TerrorOfThePeaks());
        harness.setHand(player1, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        UUID enteringId = harness.getPermanentId(player1, "Hill Giant");
        harness.handlePermanentChosen(player1, player2.getId());

        // The Giant dies with the ability on the stack, after its target was chosen as it was put there.
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, enteringId);
        harness.assertNotOnBattlefield(player1, "Hill Giant");
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("An opponent pays 3 life when targeting Terror of the Peaks")
    void opponentPaysLifeWhenTargetingTerror() {
        Permanent terror = harness.addToBattlefieldAndReturn(player1, new TerrorOfThePeaks());
        prepareOpponentCast(new LightningBolt(), ManaColor.RED, 1);

        harness.castInstant(player2, 0, terror.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Terror of the Peaks does not tax a spell targeting another permanent")
    void spellTargetingAnotherPermanentIsNotTaxed() {
        harness.addToBattlefield(player1, new TerrorOfThePeaks());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        prepareOpponentCast(new LightningBolt(), ManaColor.RED, 1);

        harness.castInstant(player2, 0, bears.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("An opponent with insufficient life cannot target Terror of the Peaks")
    void opponentNeedsEnoughLifeToTargetTerror() {
        Permanent terror = harness.addToBattlefieldAndReturn(player1, new TerrorOfThePeaks());
        harness.setLife(player2, 2);
        prepareOpponentCast(new LightningBolt(), ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, terror.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("targeting life cost");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    void doesNotTriggerForItself() {
        harness.setHand(player1, List.of(new TerrorOfThePeaks()));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player2, 20);
    }

    @Test
    void doesNotTriggerForOpponentsCreature() {
        harness.addToBattlefield(player1, new TerrorOfThePeaks());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new HillGiant()));
        harness.addMana(player2, ManaColor.RED, 4);

        harness.castCreature(player2, 0);
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player1, 20);
    }

    @Test
    void controllerDoesNotPayLifeToTargetTerror() {
        Permanent terror = harness.addToBattlefieldAndReturn(player1, new TerrorOfThePeaks());
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, terror.getId());

        harness.assertLife(player1, 20);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    void usesModifiedLastKnownPowerAfterCreatureDiesInResponse() {
        harness.addToBattlefield(player1, new TerrorOfThePeaks());
        harness.setHand(player1, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handlePermanentChosen(player1, player2.getId());

        Permanent giant = findPermanent(player1, "Hill Giant");
        PermanentGrants.setPowerBoost(gd, giant, 2);
        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, giant.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Hill Giant");
        harness.assertLife(player2, 15);
    }

    @Test
    @DisplayName("The entering creature's last known power counts a lord that left the battlefield with it")
    void lastKnownPowerCountsALordThatLeftWithIt() {
        harness.addToBattlefield(player1, new TerrorOfThePeaks());
        Permanent marshal = harness.addToBattlefieldAndReturn(player1, new BenalishMarshal());
        harness.setHand(player1, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handlePermanentChosen(player1, player2.getId());

        // The Marshal and the 4/4 Giant leave as one event, the Marshal first in the batch's own order.
        Permanent giant = findPermanent(player1, "Hill Giant");
        var removal = harness.getPermanentRemovalService();
        removal.removeTogether(gd, List.of(marshal, giant), () -> {
            removal.removePermanentToGraveyard(gd, marshal);
            removal.removePermanentToGraveyard(gd, giant);
        });
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Hill Giant");
        harness.assertLife(player2, 16);
    }

    private void prepareOpponentCast(LightningBolt spell, ManaColor color, int amount) {
        harness.forceActivePlayer(player2);
        harness.forceStep(gd.currentStep);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(spell));
        harness.addMana(player2, color, amount);
    }

    @Test
    @DisplayName("Terror of the Peaks deals the damage, not the entering creature: the entering creature's lifelink gains no life")
    void terrorOfThePeaksIsTheSourceOfTheDamage() {
        harness.addToBattlefield(player1, new TerrorOfThePeaks());
        harness.setHand(player1, List.of(new VampireNighthawk()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player2, 18);
        harness.assertLife(player1, 20);
        UUID terrorId = harness.getPermanentId(player1, "Terror of the Peaks");
        assertThat(DamageHistory.sum(gd.turnHistory(), DamageHistory.by(terrorId))).isEqualTo(2);
    }

    @Test
    @CardUsed(Shock.class)
    @DisplayName("An opponent pays 3 life when targeting Terror of the Peaks with a spell cast from exile")
    void opponentPaysLifeWhenTargetingTerrorFromExile() {
        Permanent terror = harness.addToBattlefieldAndReturn(player1, new TerrorOfThePeaks());
        Shock shock = exileWithPlayPermission(player2, new Shock());
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castFromExile(player2, shock.getId(), terror.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
        assertThat(gd.stack).hasSize(1);
    }
}
