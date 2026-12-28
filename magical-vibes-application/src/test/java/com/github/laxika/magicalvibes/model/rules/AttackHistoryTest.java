package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AttackHistoryTest {

    private final UUID attacking = UUID.randomUUID();
    private final UUID defending = UUID.randomUUID();

    @Test
    @DisplayName("A player attacked once they declared attackers; another player didn't")
    void attackedIsPerDeclaringPlayer() {
        TurnHistory history = TurnHistory.EMPTY.append(attack(attacking, defending, creature()), attacking);

        assertThat(AttackHistory.attacked(history, attacking)).isTrue();
        assertThat(AttackHistory.attacked(history, defending)).isFalse();
        assertThat(AttackHistory.attacked(history, null)).isFalse();
    }

    @Test
    @DisplayName("A creature attacking in two combats counts once among the creatures attacked with, twice as declared")
    void distinctCreaturesAndDeclarations() {
        Permanent first = creature();
        Permanent second = creature();
        TurnHistory history = TurnHistory.EMPTY
                .append(attack(attacking, defending, first, second), attacking)
                .append(attack(attacking, defending, first), attacking);

        assertThat(AttackHistory.creaturesAttackedWith(history, attacking))
                .containsExactly(first.getId(), second.getId());
        assertThat(AttackHistory.creaturesAttackedWith(history, attacking,
                declared -> declared.getId().equals(first.getId()))).containsExactly(first.getId());
        assertThat(AttackHistory.countAttackersDeclaredBy(history, attacking, declared -> true)).isEqualTo(3);
        assertThat(AttackHistory.attacksOf(history, first.getId())).hasSize(2);
    }

    @Test
    @DisplayName("An attacker's characteristics are read as it was declared")
    void readsTheDeclaredSnapshot() {
        Permanent horror = creature();
        Card declaredCard = horror.getCard().createRuntimeCopy();
        declaredCard.setSubtypes(List.of(CardSubtype.HORROR));
        Permanent declared = new Permanent(horror);
        declared.setCard(declaredCard);
        TurnHistory history = TurnHistory.EMPTY.append(new AttackEvent(attacking, List.of(horror.getId()),
                Map.of(horror.getId(), defending), List.of(declared), Map.of(), Map.of()), attacking);

        assertThat(AttackHistory.countAttackersDeclaredBy(history, attacking,
                snapshot -> snapshot.getCard().getSubtypes().contains(CardSubtype.HORROR))).isEqualTo(1);
        assertThat(AttackHistory.playerAttackedWith(history, defending, attacking,
                snapshot -> snapshot.getCard().getSubtypes().contains(CardSubtype.HORROR))).isTrue();
        assertThat(AttackHistory.playerAttackedWith(history, defending, defending, snapshot -> true)).isFalse();
    }

    @Test
    @DisplayName("Attacking a planeswalker is attacking its controller's planeswalker, not that player")
    void planeswalkerAttackIsNotAPlayerAttack() {
        Permanent attacker = creature();
        UUID planeswalkerId = UUID.randomUUID();
        TurnHistory history = TurnHistory.EMPTY.append(new AttackEvent(attacking, List.of(attacker.getId()),
                Map.of(attacker.getId(), planeswalkerId), List.of(new Permanent(attacker)), Map.of(),
                Map.of(planeswalkerId, new AttackEvent.AttackedPermanent(defending, true, false))), attacking);

        assertThat(CombatHistoryFixtures.playersAttackedBy(history, attacker.getId())).isEmpty();
        assertThat(AttackHistory.attackedPlayer(history, attacker.getId(), defending)).isFalse();
        assertThat(AttackHistory.playersWhoAttackedPlayer(history, defending)).isEmpty();
        assertThat(AttackHistory.playersWhoAttackedPlayerOrPlaneswalker(history, defending)).containsExactly(attacking);
        assertThat(AttackHistory.attackedBattle(history, attacker.getId())).isFalse();
    }

    @Test
    @DisplayName("Attacking a battle is neither a player nor a planeswalker attack")
    void battleAttack() {
        Permanent attacker = creature();
        UUID battleId = UUID.randomUUID();
        TurnHistory history = TurnHistory.EMPTY.append(new AttackEvent(attacking, List.of(attacker.getId()),
                Map.of(attacker.getId(), battleId), List.of(new Permanent(attacker)), Map.of(),
                Map.of(battleId, new AttackEvent.AttackedPermanent(defending, false, true))), attacking);

        assertThat(AttackHistory.attackedBattle(history, attacker.getId())).isTrue();
        assertThat(AttackHistory.playersWhoAttackedPlayerOrPlaneswalker(history, defending)).isEmpty();
        assertThat(CombatHistoryFixtures.playersAttackedBy(history, attacker.getId())).isEmpty();
    }

    @Test
    @DisplayName("A player attack is credited to the attacker and to the player who declared it")
    void playerAttack() {
        Permanent attacker = creature();
        TurnHistory history = TurnHistory.EMPTY.append(attack(attacking, defending, attacker), attacking);

        assertThat(CombatHistoryFixtures.playersAttackedBy(history, attacker.getId())).containsExactly(defending);
        assertThat(AttackHistory.attackedPlayer(history, attacker.getId(), defending)).isTrue();
        assertThat(AttackHistory.playersWhoAttackedPlayer(history, defending)).containsExactly(attacking);
        assertThat(AttackHistory.playersWhoAttackedPlayerOrPlaneswalker(history, defending)).containsExactly(attacking);
    }

    private static AttackEvent attack(UUID attackingPlayerId, UUID target, Permanent... attackers) {
        List<UUID> ids = new ArrayList<>();
        Map<UUID, UUID> targets = new LinkedHashMap<>();
        List<Permanent> declared = new ArrayList<>();
        for (Permanent attacker : attackers) {
            ids.add(attacker.getId());
            targets.put(attacker.getId(), target);
            declared.add(new Permanent(attacker));
        }
        return new AttackEvent(attackingPlayerId, ids, targets, declared, Map.of(), Map.of());
    }

    private static Permanent creature() {
        Card card = new Card();
        card.setType(CardType.CREATURE);
        return new Permanent(card);
    }

    @Test
    @DisplayName("A creature's attacks are counted once per declaration it was in")
    void timesAttacked() {
        UUID player = UUID.randomUUID();
        UUID twice = UUID.randomUUID();
        UUID once = UUID.randomUUID();
        TurnHistory history = TurnHistory.EMPTY
                .append(new AttackEvent(player, List.of(twice, once), Map.of(), List.of(), Map.of(), Map.of()), player)
                .append(new AttackEvent(player, List.of(twice), Map.of(), List.of(), Map.of(), Map.of()), player);

        assertThat(AttackHistory.timesAttacked(history, twice)).isEqualTo(2);
        assertThat(AttackHistory.timesAttacked(history, once)).isEqualTo(1);
        assertThat(AttackHistory.timesAttacked(history, UUID.randomUUID())).isZero();
        assertThat(AttackHistory.timesAttacked(history, null)).isZero();
    }
}
