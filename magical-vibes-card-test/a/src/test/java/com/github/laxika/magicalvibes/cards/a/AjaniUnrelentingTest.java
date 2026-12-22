package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AjaniUnrelenting.class, GrizzlyBears.class, ChandraNalaar.class, Shock.class})
class AjaniUnrelentingTest extends BaseCardTest {

    @Test
    @DisplayName("+1 creates a Cadet, then creatures you control get +1/+0 and haste, opponent's creatures don't")
    void plusOneBoostsAndGrantsHaste() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent ajani = addReadyPlaneswalker(player1, new AjaniUnrelenting(), 5);

        harness.activateAbility(player1, indexOf(player1, ajani), 0, null, null);
        resolveAllTriggers();

        assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
        Permanent cadet = findPermanent(player1, "Cadet");
        assertThat(cadet.getCard().isToken()).isTrue();
        assertThat(gqs.getEffectivePower(gd, cadet)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, cadet, Keyword.HASTE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, opposingBears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, opposingBears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("−2 discards your hand, then draws a card for each creature you control, Cadet included")
    void minusTwoDiscardsAndDraws() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent ajani = addReadyPlaneswalker(player1, new AjaniUnrelenting(), 5);
        harness.setHand(player1, List.of(new Shock(), new Shock(), new Shock()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        harness.activateAbility(player1, indexOf(player1, ajani), 1, null, null);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(c -> c.getName().equals("Shock")).hasSize(3);
        assertThat(gd.playerHands.get(player1.getId()))
                .hasSize(2)
                .allMatch(c -> c.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("−3 deals 4 damage to each creature except tokens you control")
    void minusThreeSparesYourTokens() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent ajani = addReadyPlaneswalker(player1, new AjaniUnrelenting(), 5);

        harness.activateAbility(player1, indexOf(player1, ajani), 2, null, null);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        Permanent cadet = findPermanent(player1, "Cadet");
        assertThat(cadet.getMarkedDamage()).isZero();
        assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("Activating another planeswalker's loyalty ability creates a Cadet")
    void otherPlaneswalkerLoyaltyAbilityCreatesCadet() {
        addReadyPlaneswalker(player1, new AjaniUnrelenting(), 5);
        Permanent chandra = addReadyPlaneswalker(player1, new ChandraNalaar(), 4);

        harness.activateAbility(player1, indexOf(player1, chandra), null, player2.getId());
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Cadet")).hasSize(1);
    }

    @Test
    @DisplayName("An opponent's loyalty ability doesn't create a Cadet")
    void opponentLoyaltyAbilityDoesNotTrigger() {
        addReadyPlaneswalker(player1, new AjaniUnrelenting(), 5);
        Permanent chandra = addReadyPlaneswalker(player2, new ChandraNalaar(), 4);

        harness.activateAbility(player2, indexOf(player2, chandra), null, player1.getId());
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Cadet")).isEmpty();
        assertThat(findPermanents(player2, "Cadet")).isEmpty();
    }

    @Test
    @DisplayName("The Cadet is a 2/2 colorless Wizard Soldier that enters before the loyalty ability resolves")
    void cadetEntersBeforeLoyaltyAbilityResolves() {
        Permanent ajani = addReadyPlaneswalker(player1, new AjaniUnrelenting(), 5);

        harness.activateAbility(player1, indexOf(player1, ajani), 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.stack).hasSize(1);
        Permanent cadet = findPermanent(player1, "Cadet");
        assertThat(gqs.getEffectivePower(gd, cadet)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, cadet)).isEqualTo(2);
        assertThat(gqs.getEffectiveColors(gd, cadet)).isEmpty();
        assertThat(gqs.getEffectiveSubtypes(gd, cadet))
                .containsExactlyInAnyOrder(CardSubtype.WIZARD, CardSubtype.SOLDIER);
        assertThat(gqs.hasKeyword(gd, cadet, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("+1 doesn't affect a creature that comes under your control after it resolves")
    void plusOneDoesNotAffectLaterCreatures() {
        Permanent ajani = addReadyPlaneswalker(player1, new AjaniUnrelenting(), 5);
        harness.activateAbility(player1, indexOf(player1, ajani), 0, null, null);
        resolveAllTriggers();

        Permanent lateBears = harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, lateBears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, lateBears, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("−2 with an empty hand still draws, and counts only creatures you control")
    void minusTwoWithEmptyHandStillDraws() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent ajani = addReadyPlaneswalker(player1, new AjaniUnrelenting(), 5);
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Shock(), new Shock(), new Shock()));

        harness.activateAbility(player1, indexOf(player1, ajani), 1, null, null);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("−3 deals damage to tokens an opponent controls")
    void minusThreeDamagesOpposingTokens() {
        Permanent opposingAjani = addReadyPlaneswalker(player2, new AjaniUnrelenting(), 5);
        harness.activateAbility(player2, indexOf(player2, opposingAjani), 0, null, null);
        resolveAllTriggers();
        assertThat(findPermanents(player2, "Cadet")).hasSize(1);
        Permanent ajani = addReadyPlaneswalker(player1, new AjaniUnrelenting(), 5);

        harness.activateAbility(player1, indexOf(player1, ajani), 2, null, null);
        resolveAllTriggers();

        assertThat(findPermanents(player2, "Cadet")).isEmpty();
        assertThat(findPermanents(player1, "Cadet")).hasSize(1);
        assertThat(opposingAjani.getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
    }

    @Test
    @DisplayName("−3 with the last loyalty counters still creates a Cadet and spares your tokens after Ajani is gone")
    void minusThreeWithLastLoyaltyStillWorks() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent ajani = addReadyPlaneswalker(player1, new AjaniUnrelenting(), 3);

        harness.activateAbility(player1, indexOf(player1, ajani), 2, null, null);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Ajani Unrelenting");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(findPermanent(player1, "Cadet").getMarkedDamage()).isZero();
    }

    private int indexOf(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }

    private Permanent addReadyPlaneswalker(Player player, Card card, int loyalty) {
        Permanent planeswalker = new Permanent(card);
        planeswalker.setCounterCount(CounterType.LOYALTY, loyalty);
        planeswalker.setSummoningSick(false);
        gd.playerBattlefields.get(player.getId()).add(planeswalker);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        return planeswalker;
    }
}
