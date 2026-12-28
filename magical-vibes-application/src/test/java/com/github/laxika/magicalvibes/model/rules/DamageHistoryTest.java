package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DamageHistory")
class DamageHistoryTest {

    private final UUID active = UUID.randomUUID();
    private final UUID controller = UUID.randomUUID();
    private final UUID opponent = UUID.randomUUID();

    @Nested
    @DisplayName("Totals and sets")
    class TotalsAndSets {

        @Test
        @DisplayName("Sums the damage matching a filter and tells combat from noncombat damage")
        void sumsMatchingDamage() {
            DamageRecord.Source source = source(UUID.randomUUID(), controller, creatureCard("Bear"));
            TurnHistory history = TurnHistory.EMPTY
                    .append(new DamageRecord(source, DamageRecord.Recipient.player(opponent), 3, true, 0), active)
                    .append(new DamageRecord(source, DamageRecord.Recipient.player(opponent), 2, false, 0), active)
                    .append(new DamageRecord(source, DamageRecord.Recipient.player(controller), 4, false, 0), active);

            assertThat(DamageHistory.sum(history, DamageHistory.toPlayer(opponent))).isEqualTo(5);
            assertThat(DamageHistory.sum(history, DamageHistory.toPlayer(opponent).and(DamageHistory.combat())))
                    .isEqualTo(3);
            assertThat(DamageHistory.sum(history, DamageHistory.noncombat())).isEqualTo(6);
            assertThat(DamageHistory.any(history, DamageHistory.toPlayerOtherThan(opponent))).isTrue();
            assertThat(DamageHistory.playersDealtDamage(history, DamageHistory.combat())).containsExactly(opponent);
        }

        @Test
        @DisplayName("Reads the source as it dealt the damage: its subtypes, color and controller")
        void readsTheSourceSnapshot() {
            Card goblin = creatureCard("Goblin");
            goblin.setSubtypes(List.of(CardSubtype.GOBLIN));
            UUID goblinId = UUID.randomUUID();
            TurnHistory history = TurnHistory.EMPTY.append(new DamageRecord(new DamageRecord.Source(goblinId,
                    goblinId, goblin, "Goblin", Set.of(CardColor.RED), controller, null, false, false, false),
                    DamageRecord.Recipient.player(opponent), 1, true, 0), active);

            assertThat(DamageHistory.any(history, DamageHistory.bySubtype(CardSubtype.GOBLIN))).isTrue();
            assertThat(DamageHistory.any(history, DamageHistory.bySubtype(CardSubtype.ELF))).isFalse();
            assertThat(DamageHistory.any(history, DamageHistory.byColor(CardColor.RED))).isTrue();
            assertThat(DamageHistory.sources(history, DamageHistory.byController(controller)))
                    .containsExactly(goblinId);
            assertThat(DamageHistory.sourceNames(history, DamageHistory.byCreature())).containsExactly("Goblin");
            assertThat(DamageHistory.damage(history, DamageHistory.toAnyPlayer())
                    .map(damage -> damage.source().controllerId()).distinct())
                    .containsExactly(controller);
        }

        @Test
        @DisplayName("The greatest damage is the most one source dealt to one recipient, summed over the turn")
        void greatestDamageBySourceToOneRecipient() {
            DamageRecord.Source first = source(UUID.randomUUID(), controller, null);
            DamageRecord.Source second = source(UUID.randomUUID(), controller, null);
            TurnHistory history = TurnHistory.EMPTY
                    .append(new DamageRecord(first, DamageRecord.Recipient.player(opponent), 2, false, 0), active)
                    .append(new DamageRecord(first, DamageRecord.Recipient.player(opponent), 2, false, 0), active)
                    .append(new DamageRecord(second, DamageRecord.Recipient.player(opponent), 3, false, 0), active)
                    .append(new DamageRecord(first, DamageRecord.Recipient.player(controller), 1, false, 0), active);

            assertThat(DamageHistory.greatestDamageBySourceToOneRecipient(history, damage -> true)).isEqualTo(4);
        }

        @Test
        @DisplayName("A mark tells the damage dealt after it apart from the damage dealt before")
        void marksAndReadsSince() {
            DamageRecord.Source source = source(UUID.randomUUID(), controller, null);
            UUID permanentId = UUID.randomUUID();
            TurnHistory before = TurnHistory.EMPTY
                    .append(new DamageRecord(source, creature(permanentId, UUID.randomUUID()), 1, false, 0), active);
            int mark = DamageHistory.mark(before);
            UUID laterId = UUID.randomUUID();
            TurnHistory after = before
                    .append(new DamageRecord(source, creature(laterId, UUID.randomUUID()), 2, false, 1), active);

            assertThat(DamageHistory.permanentsDealtDamage(DamageHistory.since(after, mark)))
                    .containsExactly(laterId);
            assertThat(DamageHistory.since(before, mark)).isEmpty();
            assertThat(DamageHistory.any(after, DamageHistory.excess().and(DamageHistory.toPermanent(laterId))))
                    .isTrue();
        }

        @Test
        @DisplayName("The last red spell that dealt a player damage names its controller")
        void lastRedSpellDamager() {
            UUID otherPlayer = UUID.randomUUID();
            TurnHistory history = TurnHistory.EMPTY
                    .append(new DamageRecord(redSpell(otherPlayer), DamageRecord.Recipient.player(controller), 1,
                            false, 0), active)
                    .append(new DamageRecord(redSpell(opponent), DamageRecord.Recipient.player(controller), 1,
                            false, 0), active)
                    .append(new DamageRecord(source(UUID.randomUUID(), otherPlayer, null),
                            DamageRecord.Recipient.player(controller), 1, false, 0), active);

            assertThat(DamageHistory.lastRedSpellControllerThatDealtDamageTo(history, controller)).isEqualTo(opponent);
            assertThat(DamageHistory.lastRedSpellControllerThatDealtDamageTo(history, opponent)).isNull();
        }
    }

    @Nested
    @DisplayName("Damaged creatures and their deaths")
    class DamagedCreatures {

        @Test
        @DisplayName("A damaged creature that left the battlefield is a new object and no longer counts as damaged")
        void forgetsCreaturesThatLeft() {
            UUID sourceId = UUID.randomUUID();
            Card bear = creatureCard("Bear");
            Permanent damaged = new Permanent(bear);
            Permanent other = new Permanent(creatureCard("Other"));
            TurnHistory dealt = TurnHistory.EMPTY
                    .append(new DamageRecord(source(sourceId, controller, null),
                            creature(damaged.getId(), bear.getId()), 1, false, 0), active)
                    .append(new DamageRecord(source(sourceId, controller, null),
                            creature(other.getId(), other.getCard().getId()), 1, false, 0), active);

            assertThat(DamageHistory.creatureCardsDamaged(dealt, DamageHistory.by(sourceId)))
                    .containsExactlyInAnyOrder(bear.getId(), other.getCard().getId());

            TurnHistory bounced = dealt.append(new ZoneChangeEvent(bear, opponent, Zone.BATTLEFIELD, Zone.HAND,
                    ZoneChangeCause.OTHER, damaged, opponent), active);

            assertThat(DamageHistory.creatureCardsDamaged(bounced, DamageHistory.by(sourceId)))
                    .containsExactly(other.getCard().getId());
            assertThat(DamageHistory.damagedCreatureDeaths(bounced, DamageHistory.by(sourceId))).isEmpty();
        }

        @Test
        @DisplayName("A damaged creature that died is a death of a creature the source damaged, its card returnable "
                + "while it stays in the graveyard")
        void tracksDeathsOfDamagedCreatures() {
            UUID sourceId = UUID.randomUUID();
            Card bear = creatureCard("Bear");
            Permanent damaged = new Permanent(bear);
            TurnHistory died = TurnHistory.EMPTY
                    .append(new DamageRecord(source(sourceId, controller, null),
                            creature(damaged.getId(), bear.getId()), 1, false, 0), active)
                    .append(new ZoneChangeEvent(bear, opponent, Zone.BATTLEFIELD, Zone.GRAVEYARD,
                            ZoneChangeCause.OTHER, damaged, opponent), active);

            assertThat(DamageHistory.damagedCreatureDeaths(died, DamageHistory.by(sourceId))).hasSize(1);
            assertThat(DamageHistory.damagedCreatureDeaths(died, DamageHistory.by(UUID.randomUUID()))).isEmpty();
            assertThat(DamageHistory.damagedCreatureCardsInGraveyard(died, DamageHistory.by(sourceId)))
                    .containsExactly(bear.getId());

            TurnHistory exiled = died.append(new ZoneChangeEvent(bear, opponent, Zone.GRAVEYARD, Zone.EXILE,
                    ZoneChangeCause.OTHER, null, null), active);

            assertThat(DamageHistory.damagedCreatureCardsInGraveyard(exiled, DamageHistory.by(sourceId))).isEmpty();
        }
    }

    private static Card creatureCard(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        return card;
    }

    private static DamageRecord.Source source(UUID id, UUID controllerId, Card card) {
        return new DamageRecord.Source(id, id, card, card == null ? null : card.getName(), Set.of(), controllerId,
                null, false, false, false);
    }

    private static DamageRecord.Source redSpell(UUID controllerId) {
        Card spell = new Card();
        spell.setType(CardType.INSTANT);
        return new DamageRecord.Source(spell.getId(), null, spell, "Bolt", Set.of(CardColor.RED), controllerId,
                StackEntryType.INSTANT_SPELL, false, true, false);
    }

    private static DamageRecord.Recipient creature(UUID permanentId, UUID cardId) {
        return new DamageRecord.Recipient(null, permanentId, cardId, null, true, false);
    }

    @Test
    @DisplayName("Damage of a card cast twice belongs to the cast it was dealt by, and a copy's to neither")
    void damageDealtByEachCastOfACard() {
        Card firebolt = new Card();
        firebolt.setType(CardType.SORCERY);
        SpellEvent.Cast cast = new SpellEvent.Cast(firebolt, controller, Zone.HAND, null);
        TurnHistory history = TurnHistory.EMPTY
                .append(cast, active)
                .append(spellDamage(firebolt, 2, false), active)
                .append(spellDamage(firebolt, 7, true), active)
                .append(new SpellEvent.Cast(firebolt, controller, Zone.GRAVEYARD, null), active)
                .append(spellDamage(firebolt, 3, false), active);

        List<UUID> casts = List.copyOf(CastHistory.castsById(history, controller).keySet());
        assertThat(DamageHistory.dealtByCastSpell(history, casts.getFirst())).isEqualTo(2);
        assertThat(DamageHistory.dealtByCastSpell(history, casts.getLast())).isEqualTo(3);
        assertThat(DamageHistory.dealtByCastSpell(history, UUID.randomUUID())).isZero();
        assertThat(DamageHistory.dealtByCastSpell(history, null)).isZero();
    }

    private DamageRecord spellDamage(Card spell, int amount, boolean copy) {
        return new DamageRecord(new DamageRecord.Source(spell.getId(), null, spell, "Firebolt", Set.of(CardColor.RED),
                controller, StackEntryType.SORCERY_SPELL, copy, true, false),
                DamageRecord.Recipient.player(opponent), amount, false, 0);
    }
}
