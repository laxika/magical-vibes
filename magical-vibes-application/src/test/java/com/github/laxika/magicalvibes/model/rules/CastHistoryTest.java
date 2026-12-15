package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CastHistoryTest {

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();

    @Test
    @DisplayName("Casts are counted by caster and listed in the order they were cast")
    void castsByCasterInOrder() {
        Card first = new Card();
        Card bobs = new Card();
        Card second = new Card();
        TurnHistory history = TurnHistory.EMPTY
                .append(new SpellEvent.Cast(first, alice, Zone.HAND, null), alice)
                .append(new SpellEvent.Cast(bobs, bob, Zone.HAND, null), alice)
                .append(new SpellEvent.Cast(second, alice, Zone.GRAVEYARD, null), alice);

        assertThat(CastHistory.spellsCastBy(history, alice)).containsExactly(first, second);
        assertThat(CastHistory.countCastBy(history, bob)).isEqualTo(1);
        assertThat(CastHistory.countCast(history)).isEqualTo(3);
        assertThat(CastHistory.castOrder(history)).containsExactly(first.getId(), bobs.getId(), second.getId());
        assertThat(CastHistory.mostRecentSpell(history)).isSameAs(second);
        assertThat(CastHistory.mostRecentSpell(TurnHistory.EMPTY)).isNull();
    }

    @Test
    @DisplayName("A spell cast from another player's hand was cast from outside its caster's hand")
    void castFromAnotherPlayersHandIsOutsideTheHand() {
        Card own = new Card();
        Card stolen = new Card();
        TurnHistory history = TurnHistory.EMPTY
                .append(new SpellEvent.Cast(own, alice, Zone.HAND, null), alice)
                .append(new SpellEvent.Cast(stolen, alice, Zone.HAND, null, false, false, 0, 0, 0, 0, null, true),
                        alice);

        assertThat(CastHistory.spellsCastFrom(history, alice, Zone.HAND)).containsExactly(own);
        assertThat(CastHistory.countCastFromOutsideHand(history, alice)).isEqualTo(1);
        assertThat(CastHistory.castFromAHand(history, stolen.getId())).isTrue();
        assertThat(CastHistory.playedOrCastFromOutsideHand(history, alice)).isTrue();
    }

    @Test
    @DisplayName("A cast from no recorded zone counts as a cast but from no zone")
    void castFromNoZone() {
        Card spell = new Card();
        TurnHistory history = TurnHistory.EMPTY.append(new SpellEvent.Cast(spell, alice, null, null), alice);

        assertThat(CastHistory.countCastBy(history, alice)).isEqualTo(1);
        assertThat(CastHistory.spellsCastFrom(history, alice, Zone.HAND)).isEmpty();
        assertThat(CastHistory.countCastFromOutsideHand(history, alice)).isZero();
        assertThat(CastHistory.playedOrCastFromOutsideHand(history, alice)).isFalse();
    }

    @Test
    @DisplayName("Playing a card from exile counts a land played or a card cast from exile, not a copy")
    void playedCardFromExile() {
        Card copy = new Card();
        copy.setToken(true);
        TurnHistory copyOnly = TurnHistory.EMPTY.append(new SpellEvent.Cast(copy, alice, Zone.EXILE, null), alice);
        TurnHistory land = TurnHistory.EMPTY.append(new SpellEvent.LandPlayed(bob, new Card(), Zone.EXILE, null), bob);
        TurnHistory spell = TurnHistory.EMPTY.append(new SpellEvent.Cast(new Card(), alice, Zone.EXILE, null), alice);

        assertThat(CastHistory.playedCardFromExile(copyOnly, alice)).isFalse();
        assertThat(CastHistory.playedCardFromExile(land, bob)).isTrue();
        assertThat(CastHistory.playedOrCastFromOutsideHand(land, bob)).isTrue();
        assertThat(CastHistory.playedCardFromExile(spell, alice)).isTrue();
        assertThat(CastHistory.playedCardFromExile(spell, bob)).isFalse();
    }

    @Test
    @DisplayName("Lands played are counted by player; a land played from the hand is not from outside it")
    void landsPlayed() {
        Card forest = new Card();
        TurnHistory history = TurnHistory.EMPTY
                .append(new SpellEvent.LandPlayed(alice, forest, Zone.HAND, null), alice)
                .append(new SpellEvent.Cast(new Card(), alice, Zone.HAND, null), alice);

        assertThat(CastHistory.landsPlayedBy(history, alice)).containsExactly(forest);
        assertThat(CastHistory.countLandsPlayedBy(history, alice)).isEqualTo(1);
        assertThat(CastHistory.countLandsPlayedBy(history, bob)).isZero();
        assertThat(CastHistory.playedOrCastFromOutsideHand(history, alice)).isFalse();
    }

    @Test
    @DisplayName("Counts read from a view include its pending casts and leave the drained history's answer alone")
    void pendingCastsAreCounted() {
        TurnHistory drained = TurnHistory.EMPTY.append(new SpellEvent.Cast(new Card(), alice, Zone.HAND, null), alice);
        assertThat(CastHistory.countCastBy(drained, alice)).isEqualTo(1);

        TurnHistory view = drained.withPending(List.of(new RulesEventBatch(1,
                List.of(new SpellEvent.Cast(new Card(), alice, Zone.HAND, null)), new TurnStamp(1, alice))), 1);

        assertThat(CastHistory.countCastBy(view, alice)).isEqualTo(2);
        assertThat(CastHistory.countCastBy(drained, alice)).isEqualTo(1);
        assertThat(CastHistory.countCastBy(drained.append(
                new SpellEvent.Cast(new Card(), alice, Zone.HAND, null), alice), alice)).isEqualTo(2);
    }
}
