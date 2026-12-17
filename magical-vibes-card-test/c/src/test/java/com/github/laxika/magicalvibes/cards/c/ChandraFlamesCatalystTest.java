package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ChandraFlamesCatalyst.class, GrizzlyBears.class, Shock.class})
class ChandraFlamesCatalystTest extends BaseCardTest {

    @Test
    void plusOneDealsDamageToEachOpponent() {
        Permanent chandra = addReadyChandra(4);
        int opponentLife = gd.playerLifeTotals.get(player2.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(opponentLife - 3);
    }

    @Test
    void minusTwoCastsDuringResolutionAndExilesTheSpell() {
        Permanent chandra = addReadyChandra(4);
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 1, null, shock.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        harness.assertLife(player2, 18);
        harness.assertNotInGraveyard(player1, "Shock");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getId).contains(shock.getId());
    }

    @Test
    void minusTwoRejectsNonRedInstantOrSorceryTarget() {
        addReadyChandra(4);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));

        assertThatThrownBy(() -> harness.activateAbility(
                player1, 0, 1, null, bears.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void decliningMinusTwoDoesNotAllowCastingLaterInTheTurn() {
        addReadyChandra(4);
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 1, null, shock.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThatThrownBy(() -> harness.castFromGraveyardTargeting(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Shock");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    void minusTwoRejectsOpponentsGraveyard() {
        addReadyChandra(4);
        Shock shock = new Shock();
        harness.setGraveyard(player2, List.of(shock));

        assertThatThrownBy(() -> harness.activateAbility(
                player1, 0, 1, null, shock.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void minusTwoCannotBeUsedAfterGainingManaLaterInTheTurn() {
        addReadyChandra(4);
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));

        harness.activateAbility(player1, 0, 1, null, shock.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.addMana(player1, ManaColor.RED, 1);
        assertThatThrownBy(() -> harness.castFromGraveyardTargeting(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void minusEightWorksWithAnEmptyHandAndPreservesSorceryTiming() {
        addReadyChandra(8);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(7);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    void minusEightDiscardsDrawsSevenAndMakesHandSpellsFreeUntilEndOfTurn() {
        Permanent chandra = addReadyChandra(8);
        GrizzlyBears discarded = new GrizzlyBears();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isZero();
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId).contains(discarded.getId());
        assertThat(gd.playerHands.get(player1.getId())).hasSize(7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(5);

        forceEndStepAndAdvanceTurn();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({BurstLightning.class})
    @DisplayName("−2 offers a kicker before the target and pays it with the spell's mana cost")
    void minusTwoCastPaysTheKickerWithTheManaCost() {
        addReadyChandra(4);
        BurstLightning burstLightning = new BurstLightning();
        harness.setGraveyard(player1, List.of(burstLightning));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.activateAbility(player1, 0, 1, null, burstLightning.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Pay the kicker cost ({4})", "Don't pay the kicker cost");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(5);
        harness.handleListChoice(player1, "Pay the kicker cost ({4})");
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.stack.getLast().isKicked()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        harness.passBothPriorities();
        harness.assertLife(player2, 16);
    }

    @Test
    @CardUsed({BurstLightning.class})
    @DisplayName("−2 with the kicker declined pays only the spell's mana cost")
    void minusTwoCastWithTheKickerDeclined() {
        addReadyChandra(4);
        BurstLightning burstLightning = new BurstLightning();
        harness.setGraveyard(player1, List.of(burstLightning));
        harness.addMana(player1, ManaColor.RED, 5);

        harness.activateAbility(player1, 0, 1, null, burstLightning.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleListChoice(player1, "Don't pay the kicker cost");
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.stack.getLast().isKicked()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(4);
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
    }

    private Permanent addReadyChandra(int loyalty) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, new ChandraFlamesCatalyst());
        permanent.setCounterCount(CounterType.LOYALTY, loyalty);
        permanent.setSummoningSick(false);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return permanent;
    }

    private void forceEndStepAndAdvanceTurn() {
        harness.setHand(player1, List.of());
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
    }
}
