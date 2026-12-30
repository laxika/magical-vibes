package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.cards.c.CounselOfTheSoratami;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MysticRetrieval.class, HolyDay.class, CounselOfTheSoratami.class, GrizzlyBears.class})
class MysticRetrievalTest extends BaseCardTest {

    @Test
    @DisplayName("Returns target instant card from your graveyard to your hand")
    void returnsInstantFromGraveyardToHand() {
        Card instant = new HolyDay();
        harness.setGraveyard(player1, List.of(instant));
        harness.setHand(player1, List.of(new MysticRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castSorcery(player1, 0, instant.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Holy Day");
        harness.assertNotInGraveyard(player1, "Holy Day");
        harness.assertInGraveyard(player1, "Mystic Retrieval");
    }

    @Test
    @DisplayName("Returns target sorcery card from your graveyard to your hand")
    void returnsSorceryFromGraveyardToHand() {
        Card sorcery = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(sorcery));
        harness.setHand(player1, List.of(new MysticRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castSorcery(player1, 0, sorcery.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Counsel of the Soratami");
        harness.assertNotInGraveyard(player1, "Counsel of the Soratami");
    }

    @Test
    @DisplayName("Cannot target a non-instant non-sorcery card")
    void cannotTargetCreatureCard() {
        Card creature = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new MysticRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a card in an opponent's graveyard")
    void cannotTargetOpponentGraveyard() {
        Card instant = new HolyDay();
        harness.setGraveyard(player2, List.of(instant));
        harness.setHand(player1, List.of(new MysticRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, instant.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("your graveyard");
    }

    @Test
    @DisplayName("Fizzles if target card leaves graveyard before resolution")
    void fizzlesIfTargetLeavesGraveyard() {
        Card instant = new HolyDay();
        harness.setGraveyard(player1, List.of(instant));
        harness.setHand(player1, List.of(new MysticRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castSorcery(player1, 0, instant.getId());
        harness.getGameData().playerGraveyards.get(player1.getId()).clear();
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).anyMatch(log -> log.contains("fizzles"));
    }

    @Test
    @DisplayName("Flashback returns target instant and exiles Mystic Retrieval")
    void flashbackReturnsInstantAndExilesSpell() {
        Card retrieval = new MysticRetrieval();
        Card instant = new HolyDay();
        harness.setGraveyard(player1, List.of(retrieval, instant));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castFlashback(player1, 0, instant.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Holy Day");
        harness.assertNotInGraveyard(player1, "Holy Day");
        harness.assertNotInGraveyard(player1, "Mystic Retrieval");
        assertThat(harness.getGameData().getPlayerExiledCards(player1.getId())).anyMatch(c -> c.getId().equals(retrieval.getId()));
    }

    @Test
    @DisplayName("Flashback puts Mystic Retrieval on stack as a sorcery spell")
    void flashbackPutsSorceryOnStack() {
        Card instant = new HolyDay();
        harness.setGraveyard(player1, List.of(new MysticRetrieval(), instant));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castFlashback(player1, 0, instant.getId());

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
        assertThat(entry.getCard().getName()).isEqualTo("Mystic Retrieval");
        assertThat(entry.getTargetCardIds()).containsExactly(instant.getId());
        assertThat(entry.isCastWithFlashback()).isTrue();
    }

    @Test
    @DisplayName("Cannot cast flashback without enough mana")
    void flashbackFailsWithoutEnoughMana() {
        Card instant = new HolyDay();
        harness.setGraveyard(player1, List.of(new MysticRetrieval(), instant));
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, instant.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Flashback returns a sorcery using the red alternative cost")
    void flashbackReturnsSorcery() {
        Card retrieval = new MysticRetrieval();
        Card sorcery = new CounselOfTheSoratami();
        harness.setGraveyard(player1, List.of(retrieval, sorcery));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castFlashback(player1, 0, sorcery.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Counsel of the Soratami");
        harness.assertNotInGraveyard(player1, "Counsel of the Soratami");
        harness.assertNotInGraveyard(player1, "Mystic Retrieval");
        assertThat(harness.getGameData().getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getId().equals(retrieval.getId()));
    }

    @Test
    @DisplayName("Flashback exiles Mystic Retrieval when its target disappears")
    void flashbackExilesSpellWhenTargetBecomesIllegal() {
        Card retrieval = new MysticRetrieval();
        harness.setHand(player1, List.of());
        Card instant = new HolyDay();
        harness.setGraveyard(player1, List.of(retrieval, instant));
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castFlashback(player1, 0, instant.getId());
        harness.getGameData().playerGraveyards.get(player1.getId()).remove(instant);
        harness.getGameData().addToExile(player1.getId(), instant);
        harness.passBothPriorities();

        assertThat(harness.getGameData().playerHands.get(player1.getId())).isEmpty();
        harness.assertNotInGraveyard(player1, "Mystic Retrieval");
        assertThat(harness.getGameData().getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getId().equals(retrieval.getId()));
        assertThat(harness.getGameData().stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot cast without a graveyard target")
    void cannotCastWithoutTarget() {
        harness.setHand(player1, List.of(new MysticRetrieval()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot flash back without a graveyard target")
    void cannotFlashbackWithoutTarget() {
        harness.setGraveyard(player1, List.of(new MysticRetrieval()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }
}
