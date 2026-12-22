package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ChildOfNight;
import com.github.laxika.magicalvibes.cards.g.GreenwoodSentinel;
import com.github.laxika.magicalvibes.cards.r.Revitalize;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AjaniResolute.class, ChildOfNight.class,GreenwoodSentinel.class, Revitalize.class})
class AjaniResoluteTest extends BaseCardTest {

    @Test
    @DisplayName("0 gains 1 life, which puts a loyalty counter on Ajani")
    void zeroGainsLifeAndAddsLoyalty() {
        Permanent ajani = addReadyAjani(player1, 3);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(21);
        assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("Gaining life from another source puts a loyalty counter on Ajani")
    void lifeGainFromSpellAddsLoyalty() {
        Permanent ajani = addReadyAjani(player1, 3);
        castRevitalize(player1);

        assertThat(gd.getLife(player1.getId())).isEqualTo(23);
        assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("An opponent gaining life does not add loyalty")
    void opponentLifeGainDoesNotAddLoyalty() {
        Permanent ajani = addReadyAjani(player1, 3);
        castRevitalize(player2);

        assertThat(gd.getLife(player2.getId())).isEqualTo(23);
        assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("−4 creates an Ajani's Pridemate token that grows when you gain life")
    void minusFourCreatesPridemate() {
        Permanent ajani = addReadyAjani(player1, 5);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        Permanent pridemate = findPermanent(player1, "Ajani's Pridemate");
        assertThat(gqs.getEffectivePower(gd, pridemate)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, pridemate)).isEqualTo(2);

        castRevitalize(player1);
        harness.passBothPriorities();

        assertThat(pridemate.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("−10 emblem gives creatures you control +2/+2, including later ones, but not opponents'")
    void minusTenEmblemBoostsYourCreatures() {
        addReadyAjani(player1, 10);
        Permanent mine = harness.addToBattlefieldAndReturn(player1, new GreenwoodSentinel());
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel());

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gd.emblems).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard() instanceof AjaniResolute);
        assertThat(gqs.getEffectivePower(gd, mine)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, mine)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, theirs)).isEqualTo(2);

        Permanent later = harness.addToBattlefieldAndReturn(player1, new GreenwoodSentinel());
        assertThat(gqs.getEffectivePower(gd, later)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, later)).isEqualTo(4);
    }

    @Test
    @DisplayName("Two lifelink creatures dealing combat damage together put two loyalty counters on Ajani")
    void eachLifelinkCreatureTriggersSeparately() {
        Permanent ajani = addReadyAjani(player1, 3);
        addCreatureReady(player1, new ChildOfNight());
        addCreatureReady(player1, new ChildOfNight());

        declareAttackers(List.of(1, 2));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(24);
        assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
    }

    @Test
    @DisplayName("A Pridemate token dealt lethal damage as you gain life dies before its counter can save it")
    void pridemateDiesWhenLifeIsGainedWithLethalDamage() {
        Permanent ajani = addReadyAjani(player1, 5);
        Permanent lifelinker = addCreatureReady(player1, new ChildOfNight());
        Permanent blocker = addCreatureReady(player2, new GreenwoodSentinel());
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();
        Permanent pridemate = findPermanent(player1, "Ajani's Pridemate");
        pridemate.setSummoningSick(false);
        List<Permanent> battlefield = gd.playerBattlefields.get(player1.getId());
        int pridemateIndex = battlefield.indexOf(pridemate);

        declareAttackersAndPrepareBlockers(List.of(battlefield.indexOf(lifelinker), pridemateIndex));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, pridemateIndex)));
        resolveCombat();
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
        assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        assertThat(battlefield).contains(lifelinker).doesNotContain(pridemate);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(blocker);
    }

    @Test
    @DisplayName("−4 with exactly four loyalty puts Ajani into the graveyard and still creates the token")
    void minusFourWithExactLoyaltyStillCreatesPridemate() {
        Permanent ajani = addReadyAjani(player1, 4);

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ajani);
        harness.assertInGraveyard(player1, "Ajani Resolute");
        harness.assertOnBattlefield(player1, "Ajani's Pridemate");
    }

    @Test
    @DisplayName("−4 can't be activated with only three loyalty counters")
    void minusFourNeedsFourLoyalty() {
        Permanent ajani = addReadyAjani(player1, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough loyalty");
        assertThat(ajani.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    private void castRevitalize(Player player) {
        harness.setLibrary(player, List.of(new GreenwoodSentinel()));
        harness.setHand(player, List.of(new Revitalize()));
        harness.addMana(player, ManaColor.WHITE, 1);
        harness.addMana(player, ManaColor.COLORLESS, 1);
        harness.castInstant(player, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private Permanent addReadyAjani(Player player, int loyalty) {
        Permanent perm = addCreatureReady(player, new AjaniResolute());
        perm.setCounterCount(CounterType.LOYALTY, loyalty);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return perm;
    }
}
