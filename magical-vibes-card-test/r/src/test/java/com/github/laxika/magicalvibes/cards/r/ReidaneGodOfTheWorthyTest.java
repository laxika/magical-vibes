package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.d.DayOfJudgment;
import com.github.laxika.magicalvibes.cards.f.Fireball;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.cards.v.ValkmiraProtectorsShield;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredPlains;
import com.github.laxika.magicalvibes.cards.z.ZuranSpellcaster;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ReidaneGodOfTheWorthy.class, SnowCoveredPlains.class, DayOfJudgment.class,
        GrizzlyBears.class, Shock.class, ZuranSpellcaster.class, Fireball.class,
        Shatter.class, ValkmiraProtectorsShield.class})
class ReidaneGodOfTheWorthyTest extends BaseCardTest {

    @Test
    void opponentsSnowLandsEnterTapped() {
        harness.addToBattlefield(player1, new ReidaneGodOfTheWorthy());
        harness.setHand(player2, List.of(new SnowCoveredPlains()));
        prepareOpponentMainPhase();

        harness.playLand(player2, 0);

        assertThat(findPermanent(player2, "Snow-Covered Plains").isTapped()).isTrue();
    }

    @Test
    void controllersSnowLandsDoNotEnterTapped() {
        harness.addToBattlefield(player1, new ReidaneGodOfTheWorthy());
        harness.setHand(player1, List.of(new SnowCoveredPlains()));
        harness.playLand(player1, 0);

        assertThat(findPermanent(player1, "Snow-Covered Plains").isTapped()).isFalse();
    }

    @Test
    void opponentsHighManaValueNoncreatureSpellsCostTwoMore() {
        harness.addToBattlefield(player1, new ReidaneGodOfTheWorthy());
        harness.setHand(player2, List.of(new DayOfJudgment()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        prepareOpponentMainPhase();

        assertThatThrownBy(() -> harness.castSorcery(player2, 0, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    void castingBackFaceUsesItsTargetingAbility() {
        harness.setHand(player1, List.of(new ReidaneGodOfTheWorthy()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        gs.playCard(gd, player1, CastRequest.forCard(0).xValue(1).build());
        harness.passBothPriorities();

        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.castAndResolveInstant(player2, 0, player1.getId());

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    void backFaceCountersOpponentSpellTargetingControlledPermanent() {
        addValkmira(player1);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castAndResolveInstant(player2, 0, bears.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    void backFaceCountersOpponentAbilityTargetingController() {
        addValkmira(player1);
        Permanent spellcaster = addCreatureReady(player2, new ZuranSpellcaster());

        harness.activateAbility(player2,
                gd.playerBattlefields.get(player2.getId()).indexOf(spellcaster), null, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    void backFacePreventsOneDamageFromOpponentSourceWhenOpponentPays() {
        addValkmira(player1);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveInstant(player2, 0, player1.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
    }

    private void prepareOpponentMainPhase() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    void opponentSpellWithChosenXReachingFourCostsTwoMore() {
        harness.addToBattlefield(player1, new ReidaneGodOfTheWorthy());
        harness.setHand(player2, List.of(new Fireball()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        prepareOpponentMainPhase();

        // X=3 makes the spell's mana value 4 on the stack (CR 202.3e); Reidane's +2 makes the cost
        // 6, more than the 4 mana available.
        assertThatThrownBy(() -> harness.castSorcery(player2, 0, 3, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    void backFaceDoesNotTriggerWhenItselfIsTargeted() {
        Permanent shield = addValkmira(player1);
        harness.setHand(player2, List.of(new Shatter()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveInstant(player2, 0, shield.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(shield);
        harness.assertInGraveyard(player2, "Shatter");
    }

    @Test
    void backFacePreventsOneDamageToControlledCreature() {
        addValkmira(player1);
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveInstant(player2, 0, bears.getId());
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        assertThat(bears.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    void controllersHighManaValueSpellIsNotTaxed() {
        harness.addToBattlefield(player1, new ReidaneGodOfTheWorthy());
        harness.setHand(player1, List.of(new DayOfJudgment()));
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.assertInGraveyard(player1, "Day of Judgment");
        harness.assertInGraveyard(player1, "Reidane, God of the Worthy");
    }

    @Test
    void opponentCanCastHighManaValueSpellWithTaxPaid() {
        harness.addToBattlefield(player1, new ReidaneGodOfTheWorthy());
        harness.setHand(player2, List.of(new DayOfJudgment()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        prepareOpponentMainPhase();

        harness.castAndResolveSorcery(player2, 0, 0);

        harness.assertInGraveyard(player2, "Day of Judgment");
        harness.assertInGraveyard(player1, "Reidane, God of the Worthy");
    }

    @Test
    void backFaceDoesNotPreventDamageFromControllersOwnSource() {
        addValkmira(player1);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, player1.getId());

        harness.assertLife(player1, 18);
    }

    private Permanent addValkmira(Player player) {
        ReidaneGodOfTheWorthy card = new ReidaneGodOfTheWorthy();
        return harness.addToBattlefieldAndReturn(player, card.getBackFaceCard());
    }
}
