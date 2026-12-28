package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FeralShadow;
import com.github.laxika.magicalvibes.cards.f.FemerefScouts;
import com.github.laxika.magicalvibes.cards.i.Incinerate;
import com.github.laxika.magicalvibes.cards.m.MindBend;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AuspiciousAncestor.class, FemerefScouts.class, FeralShadow.class, Incinerate.class, MindBend.class,
        Plains.class})
class AuspiciousAncestorTest extends BaseCardTest {

    private void setUpOpponentTurn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("When Auspicious Ancestor dies, its controller gains 3 life")
    void diesGainsThreeLife() {
        harness.addToBattlefield(player1, new AuspiciousAncestor());
        int startingLife = gd.playerLifeTotals.get(player1.getId());

        harness.setHand(player2, List.of(new Incinerate()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, harness.getPermanentId(player1, "Auspicious Ancestor"));
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(startingLife + 3);
    }

    @Test
    @DisplayName("Opponent's white spell: paying {1} gains 1 life")
    void payGainsOneLife() {
        harness.addToBattlefield(player1, new AuspiciousAncestor());
        setUpOpponentTurn();
        int startingLife = gd.playerLifeTotals.get(player1.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromHand(player2, new FemerefScouts(), "{2}{W}");

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());

        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(startingLife + 1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Declining to pay {1} gains no life")
    void declineGainsNoLife() {
        harness.addToBattlefield(player1, new AuspiciousAncestor());
        setUpOpponentTurn();
        int startingLife = gd.playerLifeTotals.get(player1.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromHand(player2, new FemerefScouts(), "{2}{W}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(startingLife);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("A nonwhite spell does not trigger the ability")
    void nonwhiteSpellDoesNotTrigger() {
        harness.addToBattlefield(player1, new AuspiciousAncestor());
        setUpOpponentTurn();
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromHand(player2, new FeralShadow(), "{2}{B}");

        // Only the spell itself is on the stack: the payment would be asked for only as a trigger resolves.
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isInstanceOf(FeralShadow.class);
    }

    @Test
    @DisplayName("Mana can be made from a land while the payment is being asked for")
    void landCanBeTappedForThePaymentDuringResolution() {
        harness.addToBattlefield(player1, new AuspiciousAncestor());
        Permanent plains = harness.addToBattlefieldAndReturn(player1, new Plains());
        setUpOpponentTurn();
        int startingLife = gd.playerLifeTotals.get(player1.getId());
        harness.castFromHand(player2, new FemerefScouts(), "{2}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        gs.tapPermanent(gd, player1, gd.playerBattlefields.get(player1.getId()).indexOf(plains), null);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, startingLife + 1);
        assertThat(plains.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
    }

    @Test
    @DisplayName("Killing Ancestor in response gains 3 life and leaves the white spell trigger able to be paid for")
    void castTriggerStillResolvesAfterAncestorDies() {
        harness.addToBattlefield(player1, new AuspiciousAncestor());
        setUpOpponentTurn();
        int startingLife = gd.playerLifeTotals.get(player1.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromHand(player2, new FemerefScouts(), "{2}{W}");

        harness.setHand(player2, List.of(new Incinerate()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, harness.getPermanentId(player1, "Auspicious Ancestor"));
        harness.assertInGraveyard(player1, "Auspicious Ancestor");
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.assertLife(player1, startingLife + 3);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, startingLife + 4);
    }

    @Test
    @DisplayName("After Mind Bend changes white to black, black spells trigger the ability and white spells don't")
    void mindBendChangesTheWatchedColor() {
        Permanent ancestor = harness.addToBattlefieldAndReturn(player1, new AuspiciousAncestor());
        setUpOpponentTurn();
        harness.setHand(player2, List.of(new MindBend()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player2, 0, ancestor.getId());
        harness.handleListChoice(player2, "WHITE");
        harness.handleListChoice(player2, "BLACK");

        int startingLife = gd.playerLifeTotals.get(player1.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromHand(player2, new FemerefScouts(), "{2}{W}");
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        harness.castFromHand(player2, new FeralShadow(), "{2}{B}");
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, startingLife + 1);
    }

    @Test
    @DisplayName("The controller's own white spell triggers the ability too")
    void ownWhiteSpellTriggers() {
        harness.addToBattlefield(player1, new AuspiciousAncestor());
        int startingLife = gd.playerLifeTotals.get(player1.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromHand(player1, new FemerefScouts(), "{2}{W}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(startingLife + 1);
    }

    @Test
    @DisplayName("Without any way to pay, nothing is asked and it gains no life")
    void cannotPayGainsNoLife() {
        harness.addToBattlefield(player1, new AuspiciousAncestor());
        setUpOpponentTurn();
        int startingLife = gd.playerLifeTotals.get(player1.getId());
        harness.castFromHand(player2, new FemerefScouts(), "{2}{W}");

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(startingLife);
    }

    @Test
    @DisplayName("Payment is chosen during resolution and life is gained without another response window")
    void paymentAndLifeGainOccurDuringResolution() {
        harness.addToBattlefield(player1, new AuspiciousAncestor());
        setUpOpponentTurn();
        int startingLife = gd.playerLifeTotals.get(player1.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromHand(player2, new FemerefScouts(), "{2}{W}");

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(startingLife + 1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        harness.assertNotOnBattlefield(player2, "Femeref Scouts");
    }

    @Test
    @DisplayName("Two Ancestors each require a separate payment for the same white spell")
    void multipleAncestorsRequireSeparatePayments() {
        harness.addToBattlefield(player1, new AuspiciousAncestor());
        harness.addToBattlefield(player1, new AuspiciousAncestor());
        setUpOpponentTurn();
        int startingLife = gd.playerLifeTotals.get(player1.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castFromHand(player2, new FemerefScouts(), "{2}{W}");

        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(startingLife + 2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }
}
