package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.ThayanEvokers;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SolitaryStudyEndlessCorridor.class, GrizzlyBears.class, ThayanEvokers.class})
class SolitaryStudyEndlessCorridorTest extends BaseCardTest {

    private static final String ROOM_NAME = new SolitaryStudyEndlessCorridor().getName();

    @Test
    @DisplayName("Solitary Study gives creatures you control +1/+0")
    void solitaryStudyBoostsCreaturesYouControl() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castRoom(0);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, opponentCreature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Unlocking Endless Corridor conjures a duplicate and gives a creature you control first strike")
    void endlessCorridorConjuresADuplicateAndGivesAControlledCreatureFirstStrike() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent room = castRoom(0);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.unlockRoomDoor(player1, gd.playerBattlefields.get(player1.getId()).indexOf(room), 1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getName().equals(ROOM_NAME));
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Endless Corridor's reflexive trigger cannot target an opponent's creature")
    void endlessCorridorCannotTargetAnOpponentCreature() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent room = castRoom(0);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.unlockRoomDoor(player1, gd.playerBattlefields.get(player1.getId()).indexOf(room), 1);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Casting Endless Corridor conjures before the reflexive target is chosen")
    void castingEndlessCorridorConjuresBeforeChoosingTheReflexiveTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castRoom(1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1)
                .allMatch(card -> card.getName().equals(ROOM_NAME));
        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isFalse();
        harness.handlePermanentChosen(player1, target.getId());
        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isFalse();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isTrue();
    }

    @Test
    @DisplayName("Casting Endless Corridor leaves Solitary Study locked")
    void castingEndlessCorridorDoesNotEnableLockedSolitaryStudy() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castRoom(1);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("A Room put onto the battlefield without being cast has no unlocked door")
    void roomEnteringWithoutBeingCastHasNoActiveBoostOrUnlockTrigger() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of());
        harness.enterBattlefieldAndReturn(player1, new SolitaryStudyEndlessCorridor());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("First strike ends with the turn while the duplicate stays in hand")
    void firstStrikeExpiresAfterTheTurnWhileTheDuplicateRemainsInHand() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castRoom(1);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isTrue();

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1)
                .allMatch(card -> card.getName().equals(ROOM_NAME));
    }

    @Test
    @DisplayName("Endless Corridor conjures even without a creature to target")
    void endlessCorridorConjuresEvenWithoutACreatureToTarget() {
        castRoom(1);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1)
                .allMatch(card -> card.getName().equals(ROOM_NAME));
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private Permanent castRoom(int doorIndex) {
        harness.setHand(player1, List.of(new SolitaryStudyEndlessCorridor()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castModalSorcery(player1, 0, doorIndex, List.of());
        harness.passBothPriorities();
        if (doorIndex == 1) {
            harness.passBothPriorities();
        }
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getSubtypes().contains(CardSubtype.ROOM))
                .findFirst().orElseThrow();
    }

    @Test
    @DisplayName("Endless Corridor's duplicate triggers conjure abilities")
    void endlessCorridorDuplicateTriggersConjureAbilities() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent evokers = harness.addToBattlefieldAndReturn(player1, new ThayanEvokers());
        Permanent room = castRoom(0);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.unlockRoomDoor(player1, gd.playerBattlefields.get(player1.getId()).indexOf(room), 1);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getName().equals(ROOM_NAME));
        assertThat(evokers.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The conjured duplicate can be cast as the Room, its doors working as the original's")
    void conjuredDuplicateIsCastableAsTheRoom() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castRoom(1);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).singleElement()
                .matches(card -> card.isConjured() && card.getName().equals(ROOM_NAME));

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castModalSorcery(player1, 0, 0, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
    }
}
