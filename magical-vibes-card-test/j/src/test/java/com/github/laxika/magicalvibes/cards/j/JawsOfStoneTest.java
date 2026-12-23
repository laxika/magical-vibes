package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.b.BoggartArsonists;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({JawsOfStone.class, Mountain.class, BoggartArsonists.class})
class JawsOfStoneTest extends BaseCardTest {

    @Test
    @DisplayName("Divides Mountain-count damage among a creature and a player")
    void dividesDamageAmongCreatureAndPlayer() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        Permanent boggart = harness.addToBattlefieldAndReturn(player2, new BoggartArsonists());
        harness.setHand(player1, List.of(new JawsOfStone()));
        harness.addMana(player1, ManaColor.RED, 6);

        // 3 Mountains -> X = 3: 2 to the 2/1 (lethal), 1 to the opponent.
        harness.castSorcery(player1, 0, Map.of(boggart.getId(), 2, player2.getId(), 1));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Boggart Arsonists");
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Can assign all damage to a single target")
    void dealsAllDamageToOnePlayer() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.setHand(player1, List.of(new JawsOfStone()));
        harness.addMana(player1, ManaColor.RED, 6);

        // 4 Mountains -> X = 4, all to the opponent.
        harness.castSorcery(player1, 0, Map.of(player2.getId(), 4));
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("Counts only the caster's Mountains, not the opponent's")
    void countsOnlyControllersMountains() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player2, new Mountain());
        harness.addToBattlefield(player2, new Mountain());
        harness.addToBattlefield(player2, new Mountain());
        harness.setHand(player1, List.of(new JawsOfStone()));
        harness.addMana(player1, ManaColor.RED, 6);

        // Only player1's 2 Mountains count, so X = 2 (not 5).
        harness.castSorcery(player1, 0, Map.of(player2.getId(), 2));
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Assignments must sum to the number of Mountains controlled")
    void assignmentsMustSumToMountainCount() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.setHand(player1, List.of(new JawsOfStone()));
        harness.addMana(player1, ManaColor.RED, 6);

        // 2 Mountains -> X = 2, but 3 is assigned.
        assertThatThrownBy(() ->
                harness.castSorcery(player1, 0, Map.of(player2.getId(), 3))
        ).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("With no Mountains, it is cast with no targets and deals no damage")
    void noMountainsMeansNoTargets() {
        harness.setHand(player1, List.of(new JawsOfStone()));
        harness.addMana(player1, ManaColor.RED, 6);

        harness.castSorcery(player1, 0, Map.of());
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Each selected target must receive at least one damage")
    void rejectsZeroDamageAssignment() {
        Permanent boggart = harness.addToBattlefieldAndReturn(player2, new BoggartArsonists());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.setHand(player1, List.of(new JawsOfStone()));
        harness.addMana(player1, ManaColor.RED, 6);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0,
                Map.of(boggart.getId(), 2, player2.getId(), 0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Total is locked at cast time, not recomputed at resolution")
    void locksMountainCountAtCastTime() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.setHand(player1, List.of(new JawsOfStone()));
        harness.addMana(player1, ManaColor.RED, 6);

        harness.castSorcery(player1, 0, Map.of(player2.getId(), 3));

        // Sacrifice/remove all Mountains after the spell is on the stack.
        harness.getGameData().playerBattlefields.get(player1.getId())
                .removeIf(p -> p.getCard().getName().equals("Mountain"));

        harness.passBothPriorities();

        // Damage was fixed at cast time, so the opponent still takes 3.
        harness.assertLife(player2, 17);
    }

    @Test
    void additionalMountainsDoNotIncreaseDamage() {
        harness.addToBattlefield(player1, new Mountain());
        harness.setHand(player1, List.of(new JawsOfStone()));
        harness.addMana(player1, ManaColor.RED, 6);

        harness.castSorcery(player1, 0, Map.of(player2.getId(), 1));
        harness.addToBattlefield(player1, new Mountain());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    @Test
    void doesNotRedistributeDamageFromDepartedTarget() {
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        harness.addToBattlefield(player1, new Mountain());
        Permanent boggart = harness.addToBattlefieldAndReturn(player2, new BoggartArsonists());
        harness.setHand(player1, List.of(new JawsOfStone()));
        harness.addMana(player1, ManaColor.RED, 6);

        harness.castSorcery(player1, 0, Map.of(boggart.getId(), 2, player2.getId(), 1));
        harness.getGameData().playerBattlefields.get(player2.getId()).remove(boggart);
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Can be cast with no targets, dealing no damage (CR 107.1c, 115.6)")
    void canChooseNoTargetsWithMountains() {
        harness.addToBattlefield(player1, new Mountain());
        harness.setHand(player1, List.of(new JawsOfStone()));
        harness.addMana(player1, ManaColor.RED, 6);

        harness.castSorcery(player1, 0, Map.of());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Jaws of Stone");
    }
}
