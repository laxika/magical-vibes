package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The id a card exiled face down is sent by to a player who may not look at it: new each time the card becomes hidden,
 * kept while it stays so, and mapped back to the card by {@link GameData#cardIdOfHiddenExile} (CR 400.7, 406.3).
 */
class ExiledCardEntryHiddenIdTest {

    private GameData gd;
    private UUID playerId;
    private Card card;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        card = new Card();
        card.setName("Exiled");
    }

    @Test
    @DisplayName("A card exiled face down gets a hidden id other than its own; one exiled face up has none")
    void onlyAFaceDownCardHasAHiddenId() {
        ExiledCardEntry faceDown = new ExiledCardEntry(card, playerId, null, true);
        ExiledCardEntry faceUp = new ExiledCardEntry(card, playerId, null, false);

        assertThat(faceDown.hiddenId()).isNotNull().isNotEqualTo(card.getId());
        assertThat(faceUp.hiddenId()).isNull();
        assertThat(faceDown.isIdentifiedBy(faceDown.hiddenId())).isTrue();
        assertThat(faceDown.isIdentifiedBy(card.getId())).isTrue();
        assertThat(faceUp.isIdentifiedBy(UUID.randomUUID())).isFalse();
    }

    @Test
    @DisplayName("Each face-down exile of the same card gets a new hidden id")
    void eachFaceDownExileGetsANewHiddenId() {
        ExiledCardEntry first = new ExiledCardEntry(card, playerId, null, true);
        ExiledCardEntry second = new ExiledCardEntry(card, playerId, null, true);

        assertThat(second.hiddenId()).isNotEqualTo(first.hiddenId());
    }

    @Test
    @DisplayName("An entry derived from a face-down one keeps its hidden id while the card stays face down")
    void derivedEntriesKeepTheHiddenId() {
        ExiledCardEntry entry = new ExiledCardEntry(card, playerId, null, true);
        UUID otherPlayer = UUID.randomUUID();

        assertThat(entry.withOwnerId(otherPlayer).hiddenId()).isEqualTo(entry.hiddenId());
        assertThat(entry.withExilerId(otherPlayer).hiddenId()).isEqualTo(entry.hiddenId());
        assertThat(entry.withSource(UUID.randomUUID(), null).hiddenId()).isEqualTo(entry.hiddenId());
        assertThat(entry.withAbilityLink("link").hiddenId()).isEqualTo(entry.hiddenId());
        assertThat(entry.withFaceDown(true).hiddenId()).isEqualTo(entry.hiddenId());
    }

    @Test
    @DisplayName("Turning an exiled card face up drops its hidden id, and turning it face down again draws a new one")
    void turningFaceUpAndDownAgainDrawsANewHiddenId() {
        ExiledCardEntry faceDown = new ExiledCardEntry(card, playerId, null, true);

        ExiledCardEntry faceUp = faceDown.withFaceDown(false);
        ExiledCardEntry downAgain = faceUp.withFaceDown(true);

        assertThat(faceUp.hiddenId()).isNull();
        assertThat(downAgain.hiddenId()).isNotNull().isNotEqualTo(faceDown.hiddenId());
    }

    @Test
    @DisplayName("A hidden id is read back as its card's id; any other id is left as it is")
    void hiddenIdMapsBackToTheCard() {
        gd.addToExile(playerId, card, null, true);
        UUID hiddenId = gd.findExiledCard(card.getId()).hiddenId();
        UUID otherId = UUID.randomUUID();

        assertThat(gd.cardIdOfHiddenExile(hiddenId)).isEqualTo(card.getId());
        assertThat(gd.cardIdOfHiddenExile(card.getId())).isEqualTo(card.getId());
        assertThat(gd.cardIdOfHiddenExile(otherId)).isEqualTo(otherId);
        assertThat(gd.cardIdOfHiddenExile(null)).isNull();
    }

    @Test
    @DisplayName("Foretelling a card already exiled face down keeps its hidden id")
    void foretellingKeepsTheHiddenId() {
        gd.addToExile(playerId, card, null, true);
        UUID hiddenId = gd.findExiledCard(card.getId()).hiddenId();

        gd.markExiledCardAsForetold(card.getId(), playerId, null);

        assertThat(gd.findExiledCard(card.getId()).hiddenId()).isEqualTo(hiddenId);
    }

    @Test
    @DisplayName("Foretelling a card exiled face up turns it face down under a new hidden id")
    void foretellingAFaceUpCardDrawsAHiddenId() {
        gd.addToExile(playerId, card);

        gd.markExiledCardAsForetold(card.getId(), playerId, null);

        ExiledCardEntry entry = gd.findExiledCard(card.getId());
        assertThat(entry.faceDown()).isTrue();
        assertThat(entry.hiddenId()).isNotNull().isNotEqualTo(card.getId());
    }
}
