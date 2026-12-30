package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WayOfTheParadox.class, ChandraNalaar.class})
class WayOfTheParadoxTest extends BaseCardTest {

    @Test
    @DisplayName("Entering creates a Jace token with 5 loyalty")
    void entersEmpowersJaceFive() {
        harness.setHand(player1, List.of(new WayOfTheParadox()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        List<Permanent> jaces = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
        assertThat(jaces).hasSize(1);
        assertThat(jaces.getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
    }

    @Test
    @DisplayName("Activating a loyalty ability gains 1 life and grants an additional land play this turn")
    void loyaltyAbilityGainsLifeAndLandPlay() {
        harness.addToBattlefield(player1, new WayOfTheParadox());
        Permanent chandra = addReadyPlaneswalker(player1, 4);
        int life = gd.playerLifeTotals.get(player1.getId());
        int maxLands = gqs.getMaxLandsThisTurn(gd, player1.getId());

        harness.activateAbility(player1, indexOf(player1, chandra), null, player2.getId());
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(life + 1);
        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(maxLands + 1);
    }

    @Test
    @DisplayName("An opponent's loyalty ability doesn't trigger it")
    void opponentLoyaltyAbilityDoesNotTrigger() {
        harness.addToBattlefield(player1, new WayOfTheParadox());
        Permanent chandra = addReadyPlaneswalker(player2, 4);
        int maxLands = gqs.getMaxLandsThisTurn(gd, player1.getId());

        harness.activateAbility(player2, indexOf(player2, chandra), null, player2.getId());
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(maxLands);
    }

    private int indexOf(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }

    private Permanent addReadyPlaneswalker(Player player, int loyalty) {
        Permanent planeswalker = new Permanent(new ChandraNalaar());
        planeswalker.setCounterCount(CounterType.LOYALTY, loyalty);
        planeswalker.setSummoningSick(false);
        gd.playerBattlefields.get(player.getId()).add(planeswalker);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        return planeswalker;
    }
}
