package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FortressCrab;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AmbushViper.class, FortressCrab.class})
class AmbushViperTest extends BaseCardTest {

    @Test
    @DisplayName("Can be cast and resolves during an opponent's turn")
    void canCastAndResolveDuringOpponentsTurn() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new AmbushViper(), "{1}{G}");

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Ambush Viper");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can be cast during combat")
    void canCastDuringCombat() {
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new AmbushViper(), "{1}{G}");

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Ambush Viper");
    }

    @Test
    @DisplayName("Cast after attackers are declared, it can block that combat and destroy the attacker with deathtouch")
    void castAfterAttackersAreDeclaredCanBlockAndDestroyAttacker() {
        addCreatureReady(player2, new FortressCrab());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(player2, List.of(0));
            harness.castFromHand(player1, new AmbushViper(), "{1}{G}");
            harness.passBothPriorities();
        });
        harness.assertOnBattlefield(player1, "Ambush Viper");

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        resolveCombat(player2);

        harness.assertInGraveyard(player2, "Fortress Crab");
        harness.assertInGraveyard(player1, "Ambush Viper");
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Deathtouch destroys a high-toughness blocker even when Ambush Viper dies in the same combat")
    void deathtouchDestroysHighToughnessBlockerEvenWhenViperDies() {
        addCreatureReady(player1, new AmbushViper());
        harness.addToBattlefield(player2, new FortressCrab());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertInGraveyard(player1, "Ambush Viper");
        harness.assertInGraveyard(player2, "Fortress Crab");
        harness.assertNotOnBattlefield(player2, "Fortress Crab");
    }

    @Test
    @DisplayName("Deathtouch destroys a high-toughness attacker that Ambush Viper blocks")
    void deathtouchDestroysHighToughnessAttackerWhenBlocking() {
        addCreatureReady(player1, new FortressCrab());
        harness.addToBattlefield(player2, new AmbushViper());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertInGraveyard(player1, "Fortress Crab");
        harness.assertInGraveyard(player2, "Ambush Viper");
        harness.assertNotOnBattlefield(player1, "Fortress Crab");
    }
}
