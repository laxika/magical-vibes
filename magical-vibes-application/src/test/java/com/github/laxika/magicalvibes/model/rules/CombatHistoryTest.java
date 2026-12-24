package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CombatHistoryTest {

    private final UUID attackingPlayer = UUID.randomUUID();
    private final UUID defendingPlayer = UUID.randomUUID();
    private final UUID attacker = UUID.randomUUID();
    private final UUID blocker = UUID.randomUUID();

    @Test
    @DisplayName("An attack is known by its attackers, the players attacked and who enlisted, not a planeswalker as a player")
    void attack() {
        UUID other = UUID.randomUUID();
        UUID planeswalker = UUID.randomUUID();
        TurnHistory history = with(beginning(), new AttackEvent(attackingPlayer, List.of(attacker, other),
                Map.of(attacker, defendingPlayer, other, planeswalker), List.of(), Map.of(other, UUID.randomUUID()),
                Map.of(planeswalker, new AttackEvent.AttackedPermanent(defendingPlayer, true, false))));

        assertThat(CombatHistory.attackerCount(history)).isEqualTo(2);
        assertThat(CombatHistory.attacked(history, attacker)).isTrue();
        assertThat(CombatHistory.attacked(history, blocker)).isFalse();
        assertThat(CombatHistory.playerWasAttacked(history, defendingPlayer)).isTrue();
        assertThat(CombatHistory.playerWasAttacked(history, planeswalker)).isFalse();
        assertThat(CombatHistory.enlisted(history, other)).isTrue();
        assertThat(CombatHistory.enlisted(history, attacker)).isFalse();
    }

    @Test
    @DisplayName("A creature put onto the battlefield blocking never blocked, but the attacker was blocked by it")
    void enteredBlocking() {
        UUID token = UUID.randomUUID();
        TurnHistory history = with(with(beginning(), block(BlockEvent.Kind.DECLARED, blocker)),
                block(BlockEvent.Kind.ENTERED_BLOCKING, token));

        assertThat(CombatHistory.blocked(history, blocker)).isTrue();
        assertThat(CombatHistory.attackersBlockedBy(history, blocker)).containsExactly(attacker);
        assertThat(CombatHistory.blocked(history, token)).isFalse();
        assertThat(CombatHistory.attackersBlockedBy(history, token)).isEmpty();
        assertThat(CombatHistory.opponents(history, attacker)).containsExactly(blocker, token);
        assertThat(CombatHistory.opponents(history, token)).containsExactly(attacker);
    }

    @Test
    @DisplayName("Only combat damage to a player counts, by the source that dealt it")
    void combatDamage() {
        TurnHistory history = with(with(beginning(), damage(attacker, true)), damage(blocker, false));

        assertThat(CombatHistory.playersDealtCombatDamageBy(history, attacker)).containsExactly(defendingPlayer);
        assertThat(CombatHistory.playersDealtCombatDamageBy(history, blocker)).isEmpty();
    }

    @Test
    @DisplayName("Only a card put into a graveyard during the combat phase was put there this combat")
    void graveyardArrivals() {
        Card before = new Card();
        Card during = new Card();
        Card after = new Card();
        TurnHistory history = with(with(TurnHistory.EMPTY, toGraveyard(before)), begins());
        history = with(history, toGraveyard(during));

        assertThat(CombatHistory.putIntoGraveyard(history, defendingPlayer, before.getId())).isFalse();
        assertThat(CombatHistory.putIntoGraveyard(history, defendingPlayer, during.getId())).isTrue();
        assertThat(CombatHistory.putIntoGraveyard(history, attackingPlayer, during.getId())).isFalse();

        history = with(with(history, ends()), toGraveyard(after));

        assertThat(CombatHistory.putIntoGraveyard(history, defendingPlayer, during.getId())).isFalse();
        assertThat(CombatHistory.putIntoGraveyard(history, defendingPlayer, after.getId())).isFalse();
    }

    @Test
    @DisplayName("Nothing happened this combat once it ended or another combat phase began, and the answer before it stays")
    void startsOverWithEachCombat() {
        TurnHistory first = with(with(beginning(), new AttackEvent(attackingPlayer, List.of(attacker),
                Map.of(attacker, defendingPlayer), List.of(), Map.of(), Map.of())),
                block(BlockEvent.Kind.DECLARED, blocker));
        assertThat(CombatHistory.attacked(first, attacker)).isTrue();

        for (RulesEvent end : List.of(ends(), begins())) {
            TurnHistory over = with(first, end);

            assertThat(CombatHistory.attacked(over, attacker)).isFalse();
            assertThat(CombatHistory.attackerCount(over)).isZero();
            assertThat(CombatHistory.playerWasAttacked(over, defendingPlayer)).isFalse();
            assertThat(CombatHistory.blocked(over, blocker)).isFalse();
            assertThat(CombatHistory.opponents(over, attacker)).isEmpty();
        }
        assertThat(CombatHistory.attacked(first, attacker)).isTrue();
        assertThat(CombatHistory.blocked(first, blocker)).isTrue();
    }

    private TurnHistory beginning() {
        return with(TurnHistory.EMPTY, begins());
    }

    private StepEvent begins() {
        return new StepEvent(StepTrigger.Moment.BEGINNING_OF_COMBAT, attackingPlayer);
    }

    private TurnEvent ends() {
        return new TurnEvent.StepEnded(TurnStep.END_OF_COMBAT, attackingPlayer);
    }

    private TurnHistory with(TurnHistory history, RulesEvent event) {
        return history.append(event, attackingPlayer);
    }

    private BlockEvent block(BlockEvent.Kind kind, UUID blockerId) {
        return new BlockEvent(kind, attackingPlayer, defendingPlayer,
                List.of(new BlockEvent.Block(blockerId, attacker)), List.of(attacker), List.of(), true, false);
    }

    private DamageRecord damage(UUID sourceId, boolean combat) {
        return new DamageRecord(new DamageRecord.Source(sourceId, sourceId, null, null, Set.of(), null, null, false,
                false, false), DamageRecord.Recipient.player(defendingPlayer), 1, combat, 0);
    }

    private ZoneChangeEvent toGraveyard(Card card) {
        return new ZoneChangeEvent(card, defendingPlayer, Zone.LIBRARY, Zone.GRAVEYARD, ZoneChangeCause.MILL, null, null);
    }
}
