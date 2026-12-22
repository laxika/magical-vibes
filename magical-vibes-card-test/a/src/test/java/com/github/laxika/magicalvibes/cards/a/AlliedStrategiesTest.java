package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DarigaazsCaldera;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.TropicalIsland;
import com.github.laxika.magicalvibes.cards.u.UrborgTombOfYawgmoth;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlliedStrategies.class, DarigaazsCaldera.class, Forest.class, Island.class, Mountain.class,
        Plains.class, Swamp.class, TropicalIsland.class, UrborgTombOfYawgmoth.class})
class AlliedStrategiesTest extends BaseCardTest {

    @Test
    @DisplayName("Target player draws one card for each distinct basic land type they control")
    void targetPlayerDrawsForTheirDomainCount() {
        harness.addToBattlefield(player2, new Forest());
        harness.addToBattlefield(player2, new Island());
        harness.addToBattlefield(player2, new Mountain());
        harness.addToBattlefield(player2, new Plains());
        harness.addToBattlefield(player2, new Swamp());
        harness.addToBattlefield(player2, new Forest());

        harness.setHand(player1, List.of(new AlliedStrategies()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        int handBefore = gd.playerHands.get(player2.getId()).size();
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 5);
    }

    @Test
    @DisplayName("Can target the caster and counts the caster's distinct basic land types")
    void canTargetCaster() {
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player1, new Island());

        harness.setHand(player1, List.of(new AlliedStrategies()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castAndResolveSorcery(player1, 0, player1.getId());

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Nonbasic lands without basic land types do not contribute to Domain")
    void nonbasicLandWithoutBasicLandTypeDoesNotCount() {
        harness.addToBattlefield(player1, new Plains());
        harness.addToBattlefield(player1, new Island());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new DarigaazsCaldera());

        harness.setHand(player1, List.of(new AlliedStrategies()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        int handBefore = gd.playerHands.get(player2.getId()).size();
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore);
    }

    @Test
    @DisplayName("Domain is counted when the spell resolves")
    void countsLandTypesAtResolution() {
        harness.addToBattlefield(player2, new Forest());
        harness.setLibrary(player2, List.of(new Plains(), new Island(), new Mountain()));
        harness.setHand(player1, List.of(new AlliedStrategies()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        int handBefore = gd.playerHands.get(player2.getId()).size();
        harness.castSorcery(player1, 0, player2.getId());
        harness.addToBattlefield(player2, new Island());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 2);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A player with no lands draws nothing even with an empty library")
    void zeroDomainDoesNotAttemptToDraw() {
        harness.setLibrary(player2, List.of());
        harness.setHand(player1, List.of(new AlliedStrategies()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        int handBefore = gd.playerHands.get(player2.getId()).size();
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore);
        assertThat(gd.status).isEqualTo(com.github.laxika.magicalvibes.model.GameStatus.RUNNING);
    }

    @Test
    @DisplayName("A nonbasic land with two basic land types contributes both, without double-counting a shared type")
    void dualLandContributesBothTypes() {
        harness.addToBattlefield(player2, new TropicalIsland());
        harness.addToBattlefield(player2, new Island());
        harness.setLibrary(player2, List.of(new Plains(), new Plains(), new Plains(), new Plains()));
        harness.setHand(player1, List.of(new AlliedStrategies()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        int handBefore = gd.playerHands.get(player2.getId()).size();
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 2);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("A basic land type granted by a continuous effect counts for the target player")
    void grantedBasicLandTypeCounts() {
        harness.addToBattlefield(player1, new UrborgTombOfYawgmoth());
        harness.addToBattlefield(player2, new Forest());
        harness.setLibrary(player2, List.of(new Plains(), new Plains(), new Plains(), new Plains()));
        harness.setHand(player1, List.of(new AlliedStrategies()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        int handBefore = gd.playerHands.get(player2.getId()).size();
        harness.castAndResolveSorcery(player1, 0, player2.getId());

        assertThat(gd.playerHands.get(player2.getId())).hasSize(handBefore + 2);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Cannot target a permanent")
    void cannotTargetPermanent() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setHand(player1, List.of(new AlliedStrategies()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
