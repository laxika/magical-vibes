package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class EntryHistoryTest {

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Test
    @DisplayName("Entries are grouped by the controller they entered under, oldest first")
    void cardsEnteredByController() {
        Card first = new Card();
        Card second = new Card();
        Card bobs = new Card();
        TurnHistory history = TurnHistory.EMPTY
                .append(entry(first, alice, alice, ZoneChangeCause.OTHER), alice)
                .append(entry(bobs, bob, bob, ZoneChangeCause.OTHER), alice)
                .append(entry(second, alice, alice, ZoneChangeCause.OTHER), alice);

        assertThat(EntryHistory.cardsEnteredUnder(history, alice)).extracting(Card::getId)
                .containsExactly(first.getId(), second.getId());
        assertThat(EntryHistory.cardsEnteredUnder(history, bob)).extracting(Card::getId).containsExactly(bobs.getId());
        assertThat(EntryHistory.cardsEnteredByController(history).values().stream().flatMap(List::stream)).hasSize(3);
    }

    @Test
    @DisplayName("A card entered under its controller, not under another player")
    void enteredUnderMatchesTheController() {
        Card card = new Card();
        TurnHistory history = TurnHistory.EMPTY.append(entry(card, alice, alice, ZoneChangeCause.OTHER), alice);

        assertThat(EntryHistory.entered(history, card.getId())).isTrue();
        assertThat(EntryHistory.enteredUnder(history, card.getId(), alice)).isTrue();
        assertThat(EntryHistory.enteredUnder(history, card.getId(), bob)).isFalse();
        assertThat(EntryHistory.entered(history, new Card().getId())).isFalse();
        assertThat(EntryHistory.entered(history, null)).isFalse();
    }

    @Test
    @DisplayName("A departure is not an entry")
    void departureIsNotAnEntry() {
        Card card = new Card();
        TurnHistory history = TurnHistory.EMPTY.append(new ZoneChangeEvent(card, alice, Zone.BATTLEFIELD,
                Zone.GRAVEYARD, ZoneChangeCause.DESTROY, new Permanent(card), alice), alice);

        assertThat(EntryHistory.entered(history, card.getId())).isFalse();
        assertThat(EntryHistory.cardsEnteredUnder(history, alice)).isEmpty();
    }

    @Test
    @DisplayName("An entry is read with the characteristics recorded as it entered")
    void enteredAsIsTheRecordedCharacteristics() {
        Card card = new Card();
        Card asEntered = new Card();
        ZoneChangeEvent entry = entry(card, alice, alice, ZoneChangeCause.OTHER).withEnteredAs(asEntered);

        assertThat(EntryHistory.enteredAs(entry)).isSameAs(asEntered);
        assertThat(EntryHistory.enteredAs(entry(card, alice, alice, ZoneChangeCause.OTHER)).getId())
                .isEqualTo(card.getId());
    }

    @Test
    @DisplayName("Only tokens that entered by being created count as created, by their owner")
    void tokensCreatedCountsCreatedTokensByOwner() {
        Card treasure = token(CardSubtype.TREASURE);
        Card soldier = token(CardSubtype.SOLDIER);
        Card copiedSpell = token(CardSubtype.SOLDIER);
        TurnHistory history = TurnHistory.EMPTY
                .append(entry(treasure, alice, bob, ZoneChangeCause.CREATE), alice)
                .append(entry(soldier, alice, alice, ZoneChangeCause.CREATE), alice)
                .append(entry(copiedSpell, bob, bob, ZoneChangeCause.OTHER), alice);

        assertThat(EntryHistory.countTokensCreatedBy(history, alice)).isEqualTo(2);
        assertThat(EntryHistory.countTreasuresCreatedBy(history, alice)).isEqualTo(1);
        assertThat(EntryHistory.createdToken(history, alice)).isTrue();
        assertThat(EntryHistory.createdToken(history, bob)).isFalse();
        assertThat(EntryHistory.countTreasuresCreatedBy(history, bob)).isZero();
    }

    @Test
    @DisplayName("A face-down permanent entry is told apart from a face-down creature entry")
    void faceDownEntries() {
        Card creature = new Card();
        Permanent faceDownCreature = new Permanent(creature);
        faceDownCreature.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        Card artifact = new Card();
        Permanent faceDownArtifact = new Permanent(artifact);
        faceDownArtifact.setFaceDown(0, 0, Set.of(CardType.ARTIFACT));
        TurnHistory history = TurnHistory.EMPTY
                .append(new ZoneChangeEvent(creature, alice, Zone.HAND, Zone.BATTLEFIELD, ZoneChangeCause.OTHER,
                        faceDownCreature, alice), alice)
                .append(new ZoneChangeEvent(artifact, bob, Zone.HAND, Zone.BATTLEFIELD, ZoneChangeCause.OTHER,
                        faceDownArtifact, bob), alice);

        assertThat(EntryHistory.faceDownCreatureEnteredUnder(history, alice)).isTrue();
        assertThat(EntryHistory.faceDownEnteredUnder(history, bob)).isTrue();
        assertThat(EntryHistory.faceDownCreatureEnteredUnder(history, bob)).isFalse();
    }

    @Test
    @DisplayName("A view's pending entries are counted on top of its drained history's kept answer")
    void pendingEntriesAreFoldedOnTop() {
        Card drained = new Card();
        Card pending = new Card();
        TurnHistory history = TurnHistory.EMPTY.append(entry(drained, alice, alice, ZoneChangeCause.OTHER), alice);
        assertThat(EntryHistory.cardsEnteredUnder(history, alice)).hasSize(1);

        TurnHistory view = history.withPending(List.of(new RulesEventBatch(1,
                List.of(entry(pending, alice, alice, ZoneChangeCause.OTHER)), new TurnStamp(1, alice))), 1);

        assertThat(EntryHistory.cardsEnteredUnder(view, alice)).extracting(Card::getId)
                .containsExactly(drained.getId(), pending.getId());
        assertThat(EntryHistory.cardsEnteredUnder(history, alice)).hasSize(1);
    }

    private static Card token(CardSubtype subtype) {
        Card token = new Card();
        token.setToken(true);
        token.setSubtypes(List.of(subtype));
        return token;
    }

    private static ZoneChangeEvent entry(Card card, UUID ownerId, UUID controllerId, ZoneChangeCause cause) {
        return new ZoneChangeEvent(card, ownerId, null, Zone.BATTLEFIELD, cause, new Permanent(card), controllerId);
    }

    @Test
    @DisplayName("A permanent that became a copy since it entered still entered, under the player it entered under")
    void permanentThatBecameACopyStillEntered() {
        Permanent permanent = new Permanent(new Card());
        TurnHistory history = TurnHistory.EMPTY.append(new ZoneChangeEvent(permanent.getCard(), alice, null,
                Zone.BATTLEFIELD, ZoneChangeCause.OTHER, permanent, alice), alice);
        permanent.setCard(new Card());

        assertThat(EntryHistory.permanentEntered(history, permanent)).isTrue();
        assertThat(EntryHistory.permanentEnteredUnder(history, permanent, alice)).isTrue();
        assertThat(EntryHistory.permanentEnteredUnder(history, permanent, bob)).isFalse();
        assertThat(EntryHistory.permanentEntered(history, new Permanent(new Card()))).isFalse();
    }
}
