package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.SpentMana;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Zone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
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

    private static SpellEvent.Cast cast(Card spell, UUID caster, SpellEvent.AsCast asCast) {
        return new SpellEvent.Cast(spell, caster, Zone.HAND, null, false, false, 0, 0, 0, 0, null, false, asCast);
    }

    @Test
    @DisplayName("What a spell was as it became cast is read from its latest cast, not from its card")
    void asCastIsReadFromTheLatestCast() {
        Card spell = new Card();
        SpellEvent.AsCast first = new SpellEvent.AsCast(Set.of(CardColor.RED),
                2, 2, Set.of(CardType.ARTIFACT), Set.of(), false, false,
                SpentMana.of(ManaColor.RED, 2, ManaSourceTrait.TREASURE), false, false);
        SpellEvent.AsCast again = new SpellEvent.AsCast(Set.of(CardColor.BLUE),
                5, 5, Set.of(CardType.CREATURE), Set.of(), false, false,
                SpentMana.of(ManaColor.BLUE, 5), true, false);
        TurnHistory once = TurnHistory.EMPTY.append(cast(spell, alice, first), alice);
        TurnHistory twice = once.append(cast(spell, alice, again), alice);

        assertThat(CastHistory.colorsWhenCast(once, spell.getId())).containsExactly(CardColor.RED);
        assertThat(CastHistory.latestCastOf(once, spell.getId()).wasOfType(CardType.ARTIFACT)).isTrue();
        assertThat(CastHistory.latestCastOf(once, spell.getId()).asCast().manaSpent().treasure()).isEqualTo(2);
        assertThat(CastHistory.castWithConvokeGrant(once, spell.getId())).isFalse();
        assertThat(CastHistory.colorsWhenCast(twice, spell.getId())).containsExactly(CardColor.BLUE);
        assertThat(CastHistory.latestCastOf(twice, spell.getId()).wasOfType(CardType.ARTIFACT)).isFalse();
        assertThat(CastHistory.latestCastOf(twice, spell.getId()).asCast().manaSpent().treasure()).isZero();
        assertThat(CastHistory.castWithConvokeGrant(twice, spell.getId())).isTrue();
        assertThat(CastHistory.latestCastOf(twice, UUID.randomUUID())).isNull();
        assertThat(CastHistory.colorsWhenCast(TurnHistory.EMPTY, spell.getId())).isNull();
    }

    @Test
    @DisplayName("A cast with nothing recorded is an artifact spell only when its card is an artifact")
    void unrecordedCastFallsBackToTheCard() {
        Card artifact = new Card();
        artifact.setType(CardType.ARTIFACT);
        Card sorcery = new Card();
        sorcery.setType(CardType.SORCERY);
        TurnHistory history = TurnHistory.EMPTY
                .append(new SpellEvent.Cast(artifact, alice, Zone.HAND, null), alice)
                .append(new SpellEvent.Cast(sorcery, alice, Zone.HAND, null), alice);

        assertThat(CastHistory.latestCastOf(history, artifact.getId()).wasOfType(CardType.ARTIFACT)).isTrue();
        assertThat(CastHistory.latestCastOf(history, sorcery.getId()).wasOfType(CardType.ARTIFACT)).isFalse();
        assertThat(CastHistory.colorsWhenCast(history, sorcery.getId())).isNull();
    }

    @Test
    @DisplayName("Mana spent, creature targets and warp are read per caster from the casts")
    void castFactsByCaster() {
        Card kicked = new Card();
        Card plain = new Card();
        Card bobs = new Card();
        TurnHistory history = TurnHistory.EMPTY
                .append(cast(kicked, alice, new SpellEvent.AsCast(Set.of(), 3, 3, null, null, true, false,
                        SpentMana.of(ManaColor.RED, 4), false, false)), alice)
                .append(cast(plain, alice, new SpellEvent.AsCast(Set.of(), 1, 1, null, null, false, false,
                        SpentMana.of(ManaColor.RED, 1), false, false)), alice)
                .append(cast(bobs, bob, new SpellEvent.AsCast(Set.of(), 2, 2, null, null, false, true,
                        SpentMana.of(ManaColor.RED, 2), false, true)), bob);

        assertThat(CastHistory.manaSpentToCast(history, alice)).isEqualTo(5);
        assertThat(CastHistory.manaSpentToCast(history, bob)).isEqualTo(2);
        assertThat(CastHistory.castTargetingCreature(history, alice)).isFalse();
        assertThat(CastHistory.castTargetingCreature(history, bob)).isTrue();
        assertThat(CastHistory.spellWarped(history)).isTrue();
        assertThat(CastHistory.spellWarped(history.withoutActivePlayer(bob))).isFalse();
    }

    @Test
    @DisplayName("Each cast has its own id: the card's for its first cast, a stable other one for a later cast")
    void castsById() {
        Card flashedBack = new Card();
        Card bobs = new Card();
        TurnHistory history = TurnHistory.EMPTY
                .append(new SpellEvent.Cast(flashedBack, alice, Zone.HAND, null), alice)
                .append(new SpellEvent.Cast(bobs, bob, Zone.HAND, null), alice)
                .append(new SpellEvent.Cast(flashedBack, alice, Zone.GRAVEYARD, null), alice);

        List<UUID> ids = List.copyOf(CastHistory.castsById(history, alice).keySet());
        assertThat(ids).hasSize(2).first().isEqualTo(flashedBack.getId());
        assertThat(ids.getLast()).isNotEqualTo(flashedBack.getId());
        assertThat(CastHistory.castsById(history, alice).keySet()).containsExactlyElementsOf(ids);
        assertThat(CastHistory.castsById(history, bob)).containsOnlyKeys(bobs.getId());
    }
}
