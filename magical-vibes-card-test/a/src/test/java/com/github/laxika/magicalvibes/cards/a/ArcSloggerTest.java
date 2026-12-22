package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.t.Terror;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArcSlogger.class, AlphaMyr.class, Island.class, Terror.class})
@DisplayName("Arc-Slogger")
class ArcSloggerTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles ten cards and deals 2 damage to a target creature")
    void exilesTenAndDamagesTargetCreature() {
        harness.addToBattlefield(player1, new ArcSlogger());
        harness.addToBattlefield(player2, new AlphaMyr());
        GameData gd = harness.getGameData();
        UUID targetId = harness.getPermanentId(player2, "Alpha Myr");
        int deckBefore = gd.playerDecks.get(player1.getId()).size();
        int exileBefore = gd.exiledCards.size();

        harness.addMana(player1, ManaColor.RED, 1);
        harness.activateAbility(player1, 0, null, targetId);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore - 10);
        assertThat(gd.exiledCards).hasSize(exileBefore + 10);
        harness.assertNotOnBattlefield(player2, "Alpha Myr");
        harness.assertInGraveyard(player2, "Alpha Myr");
    }

    @Test
    @DisplayName("Pays the exile cost before the damage resolves")
    void paysExileCostBeforeDamageResolves() {
        var slogger = harness.addToBattlefieldAndReturn(player1, new ArcSlogger());
        harness.setLife(player2, 20);
        int deckBefore = gd.playerDecks.get(player1.getId()).size();
        int exileBefore = gd.exiledCards.size();

        harness.addMana(player1, ManaColor.RED, 1);
        harness.activateAbility(player1, 0, null, player2.getId());

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore - 10);
        assertThat(gd.exiledCards).hasSize(exileBefore + 10);
        harness.assertLife(player2, 20);
        assertThat(slogger.isTapped()).isFalse();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Deals 2 damage to a target player")
    void damagesTargetPlayer() {
        harness.addToBattlefield(player1, new ArcSlogger());
        harness.setLife(player2, 20);

        harness.addMana(player1, ManaColor.RED, 1);
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Cannot activate with fewer than ten cards in the library")
    void cannotActivateWithShortLibrary() {
        harness.addToBattlefield(player1, new ArcSlogger());
        gd.playerDecks.get(player1.getId()).clear();
        harness.addMana(player1, ManaColor.RED, 1);
        int manaAfterAdding = gd.playerManaPools.get(player1.getId()).getTotal();
        int exileBefore = gd.exiledCards.size();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough cards in library to exile");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(manaAfterAdding);
        assertThat(gd.exiledCards).hasSize(exileBefore);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot activate without red mana")
    void cannotActivateWithoutRedMana() {
        harness.addToBattlefield(player1, new ArcSlogger());
        int deckBefore = gd.playerDecks.get(player1.getId()).size();
        int exileBefore = gd.exiledCards.size();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore);
        assertThat(gd.exiledCards).hasSize(exileBefore);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot target a land")
    void cannotTargetLand() {
        harness.addToBattlefield(player1, new ArcSlogger());
        harness.addToBattlefield(player2, new Island());
        UUID targetId = harness.getPermanentId(player2, "Island");
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, targetId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can pay with exactly ten cards without losing for an empty library")
    void canActivateWithExactlyTenCards() {
        harness.addToBattlefield(player1, new ArcSlogger());
        harness.setLibrary(player1, IntStream.range(0, 10).mapToObj(i -> new Island()).toList());
        harness.setLife(player2, 20);
        int exileBefore = gd.exiledCards.size();
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.exiledCards).hasSize(exileBefore + 10);
        harness.assertLife(player2, 18);
        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot partially pay the exile cost with nine cards")
    void cannotActivateWithNineCards() {
        harness.addToBattlefield(player1, new ArcSlogger());
        var library = IntStream.range(0, 9).mapToObj(i -> new Island()).toList();
        harness.setLibrary(player1, library);
        harness.addMana(player1, ManaColor.RED, 1);
        int exileBefore = gd.exiledCards.size();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough cards in library to exile");

        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyElementsOf(library);
        assertThat(gd.exiledCards).hasSize(exileBefore);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can activate a tapped Arc-Slogger twice before either ability resolves")
    void canActivateRepeatedlyWhileTapped() {
        var slogger = harness.addToBattlefieldAndReturn(player1, new ArcSlogger());
        slogger.tap();
        var library = IntStream.range(0, 21).mapToObj(i -> new Island()).toList();
        harness.setLibrary(player1, library);
        harness.setLife(player2, 20);
        int exileBefore = gd.exiledCards.size();
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.activateAbility(player1, 0, null, player2.getId());

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(library.get(20));
        assertThat(gd.exiledCards).hasSize(exileBefore + 20);
        assertThat(gd.stack).hasSize(2);
        harness.assertLife(player2, 20);

        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
        assertThat(slogger.isTapped()).isTrue();
    }

    @Test
    @CardUsed({ArcSlogger.class, Island.class, Terror.class})
    @DisplayName("Still deals 2 damage when Arc-Slogger is destroyed in response")
    void dealsDamageAfterSourceIsDestroyedInResponse() {
        var slogger = harness.addToBattlefieldAndReturn(player1, new ArcSlogger());
        harness.setLibrary(player1, IntStream.range(0, 11).mapToObj(i -> new Island()).toList());
        harness.setHand(player1, List.of(new Terror()));
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.activateAbility(player1, 0, null, player2.getId());

        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castInstant(player1, 0, slogger.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Arc-Slogger");
        harness.assertLife(player2, 20);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The exiled cards stay exiled when the target is gone before the ability resolves")
    void exileCostIsNotRefundedWhenTargetIsGone() {
        harness.addToBattlefield(player1, new ArcSlogger());
        var target = harness.addToBattlefieldAndReturn(player2, new AlphaMyr());
        var library = IntStream.range(0, 21).mapToObj(i -> new Island()).toList();
        harness.setLibrary(player1, library);
        harness.setLife(player2, 20);
        int exileBefore = gd.exiledCards.size();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.activateAbility(player1, 0, null, target.getId());
        harness.activateAbility(player1, 0, null, target.getId());

        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Alpha Myr");
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(library.get(20));
        assertThat(gd.exiledCards).hasSize(exileBefore + 20);
        harness.assertLife(player2, 20);
    }
}
