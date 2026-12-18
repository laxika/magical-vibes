package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.s.SnapcasterMage;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GiantTortoise;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ToxicDeluge.class, GrizzlyBears.class, GiantTortoise.class, Counterspell.class, BloodbraidElf.class})
class ToxicDelugeTest extends BaseCardTest {

    @Test
    @DisplayName("Pays X life and gives all creatures -X/-X")
    void paysLifeAndShrinksAllCreatures() {
        Permanent ownBear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ToxicDeluge()));
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.castAndResolveSorcery(player1, 0, 2);

        harness.assertLife(player1, 18);
        assertThat(PermanentGrants.powerBoostOf(gd, ownBear)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, ownBear)).isEqualTo(-2);
        assertThat(PermanentGrants.powerBoostOf(gd, opposingBear)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, opposingBear)).isEqualTo(-2);
    }

    @Test
    @DisplayName("X=0 pays no life and leaves creatures unchanged")
    void zeroXPaysNoLifeAndDoesNotShrinkCreatures() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ToxicDeluge()));
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.assertLife(player1, 20);
        assertThat(PermanentGrants.powerBoostOf(gd, bear)).isEqualTo(0);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bear)).isEqualTo(0);
    }

    @Test
    @DisplayName("Cannot cast when X life cannot be paid")
    void cannotPayMoreLifeThanAvailable() {
        harness.setHand(player1, List.of(new ToxicDeluge()));
        harness.setLife(player1, 1);
        harness.addMana(player1, ManaColor.BLACK, 5);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 2))
                .isInstanceOf(IllegalStateException.class);
        harness.assertLife(player1, 1);
    }

    @Test
    @DisplayName("Life is paid when casting and is not refunded if countered")
    void counteringDoesNotRefundLifeOrShrinkCreatures() {
        Permanent tortoise = harness.addToBattlefieldAndReturn(player1, new GiantTortoise());
        ToxicDeluge deluge = new ToxicDeluge();
        harness.setHand(player1, List.of(deluge));
        harness.setHand(player2, List.of(new Counterspell()));
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0, 3);

        harness.assertLife(player1, 17);
        assertThat(PermanentGrants.toughnessBoostOf(gd, tortoise)).isZero();

        harness.castInstant(player2, 0, deluge.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 17);
        harness.assertInGraveyard(player1, "Toxic Deluge");
        harness.assertOnBattlefield(player1, "Giant Tortoise");
        assertThat(PermanentGrants.powerBoostOf(gd, tortoise)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, tortoise)).isZero();
    }

    @Test
    @DisplayName("Creatures with zero toughness die on both sides")
    void killsCreaturesWithZeroToughness() {
        harness.addToBattlefield(player1, new GiantTortoise());
        harness.addToBattlefield(player2, new GiantTortoise());
        harness.setHand(player1, List.of(new ToxicDeluge()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveSorcery(player1, 0, 4);

        harness.assertNotOnBattlefield(player1, "Giant Tortoise");
        harness.assertNotOnBattlefield(player2, "Giant Tortoise");
        harness.assertInGraveyard(player1, "Giant Tortoise");
        harness.assertInGraveyard(player2, "Giant Tortoise");
    }

    @Test
    @DisplayName("Surviving creatures recover at cleanup and later creatures are unaffected")
    void reductionExpiresAndDoesNotAffectLaterCreatures() {
        Permanent tortoise = harness.addToBattlefieldAndReturn(player1, new GiantTortoise());
        harness.setHand(player1, List.of(new ToxicDeluge()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveSorcery(player1, 0, 2);

        assertThat(gqs.getEffectivePower(gd, tortoise)).isEqualTo(-1);
        assertThat(gqs.getEffectiveToughness(gd, tortoise)).isEqualTo(2);
        Permanent laterTortoise = harness.enterBattlefieldAndReturn(player2, new GiantTortoise());
        assertThat(PermanentGrants.powerBoostOf(gd, laterTortoise)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, laterTortoise)).isZero();

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(PermanentGrants.powerBoostOf(gd, tortoise)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, tortoise)).isZero();
        assertThat(gqs.getEffectivePower(gd, tortoise)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, tortoise)).isEqualTo(4);
    }

    @Test
    @DisplayName("Only the fixed mana cost is paid even when X is large")
    void largeXDoesNotIncreaseManaCost() {
        harness.setHand(player1, List.of(new ToxicDeluge()));
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveSorcery(player1, 0, 10);

        harness.assertLife(player1, 10);
        harness.assertInGraveyard(player1, "Toxic Deluge");
    }

    @Test
    @DisplayName("Paying all remaining life is legal but loses the game before resolution")
    void canPayEntireLifeTotalButLosesBeforeResolution() {
        Permanent tortoise = harness.addToBattlefieldAndReturn(player2, new GiantTortoise());
        harness.setHand(player1, List.of(new ToxicDeluge()));
        harness.setLife(player1, 3);
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorcery(player1, 0, 3);

        harness.assertLife(player1, 0);
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(PermanentGrants.powerBoostOf(gd, tortoise)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, tortoise)).isZero();
    }

    @Test
    @DisplayName("Cast from exile, it pays X life and gives all creatures -X/-X")
    void castFromExilePaysXLife() {
        Permanent opposingBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        ToxicDeluge deluge = exileWithPlayPermission(player1, new ToxicDeluge());
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.ensurePriority(player1);

        gs.playCardFromExile(gd, player1, CastRequest.forCard(deluge.getId()).xValue(2).build());
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        assertThat(PermanentGrants.toughnessBoostOf(gd, opposingBear)).isEqualTo(-2);
    }

    @Test
    @CardUsed(SnapcasterMage.class)
    @DisplayName("Flashed back through Snapcaster Mage, it still costs X life")
    void flashbackPaysXLife() {
        ToxicDeluge deluge = new ToxicDeluge();
        harness.setGraveyard(player1, List.of(deluge));
        grantFlashbackWithSnapcaster(deluge);
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castFlashback(player1, 0, 3, null);

        assertThat(gd.stack).hasSize(1);
        harness.assertLife(player1, 17);
    }

    private void grantFlashbackWithSnapcaster(Card card) {
        harness.castFromHand(player1, new SnapcasterMage(), "{1}{U}");
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(card.getId()));
        harness.passBothPriorities();
    }

    @Test
    @DisplayName("A cascade cast asks X up to the caster's life total and pays X life (CR 107.3a, 119.4)")
    void cascadeCastAsksXUpToTheLifeTotal() {
        Permanent opposingBear = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setLife(player1, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setLibrary(player1, List.of(new ToxicDeluge()));
        harness.castFromHand(player1, new BloodbraidElf(), "{2}{R}{G}");
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        PendingInteraction.XValueChoice x = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(x.maxValue()).isEqualTo(5);
        assertThat(x.lifePayment()).isTrue();
        harness.handleXValueChosen(player1, 2);
        harness.passBothPriorities();

        harness.assertLife(player1, 3);
        assertThat(PermanentGrants.toughnessBoostOf(gd, opposingBear)).isEqualTo(-2);
    }
}
