package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DidntSayPlease;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.y.YouthfulKnight;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArdenvaleTacticianDizzyingSwoop.class, DidntSayPlease.class, Plains.class, YouthfulKnight.class})
class ArdenvaleTacticianDizzyingSwoopTest extends BaseCardTest {

    @Test
    @DisplayName("Dizzying Swoop taps two creatures and exiles itself, and the Tactician can then be cast from exile")
    void adventureTapsUpToTwoCreaturesAndExilesTheCardWithPermissionToCastTheCreatureFace() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new YouthfulKnight());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new YouthfulKnight());
        ArdenvaleTacticianDizzyingSwoop card = new ArdenvaleTacticianDizzyingSwoop();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAdventure(player1, 0, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(first.isTapped()).isTrue();
        assertThat(second.isTapped()).isTrue();
        assertThat(harness.getGameData().findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(harness.getGameData(), card.getId())).isEqualTo(player1.getId());

        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();

        assertThat(harness.getGameData().playerBattlefields.get(player1.getId())).hasSize(3);
        harness.assertOnBattlefield(player1, "Ardenvale Tactician");
        assertThat(harness.getGameData().findExiledCard(card.getId())).isNull();
    }

    @Test
    @DisplayName("Dizzying Swoop can be cast with no targets and still goes on an adventure")
    void adventureCanResolveWithNoTargetsWithoutTappingAnyCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new YouthfulKnight());
        ArdenvaleTacticianDizzyingSwoop card = prepareAdventure();

        harness.castAdventure(player1, 0, List.of());
        harness.passBothPriorities();

        assertThat(creature.isTapped()).isFalse();
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player1.getId());
        harness.assertNotInGraveyard(player1, "Ardenvale Tactician");
    }

    @Test
    @DisplayName("Dizzying Swoop with one target taps only that opposing creature")
    void adventureCanTapOneOpposingCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new YouthfulKnight());
        Permanent other = harness.addToBattlefieldAndReturn(player2, new YouthfulKnight());
        ArdenvaleTacticianDizzyingSwoop card = prepareAdventure();

        harness.castAdventure(player1, 0, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        assertThat(other.isTapped()).isFalse();
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Dizzying Swoop taps the remaining legal target and is exiled when the other target has left")
    void adventureStillResolvesWhenOnlyOneOfTwoTargetsLeavesTheBattlefield() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new YouthfulKnight());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new YouthfulKnight());
        ArdenvaleTacticianDizzyingSwoop card = prepareAdventure();

        harness.castAdventure(player1, 0, List.of(first.getId(), second.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(first);
        harness.passBothPriorities();

        assertThat(second.isTapped()).isTrue();
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Dizzying Swoop goes to the graveyard without a cast permission when all its targets are illegal")
    void adventureGoesToGraveyardWithoutCastPermissionWhenAllTargetsLeave() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new YouthfulKnight());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new YouthfulKnight());
        ArdenvaleTacticianDizzyingSwoop card = prepareAdventure();

        harness.castAdventure(player1, 0, List.of(first.getId(), second.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(first);
        gd.playerBattlefields.get(player2.getId()).remove(second);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Ardenvale Tactician");
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(card.getId());
    }

    @Test
    @DisplayName("Dizzying Swoop can't target three creatures")
    void adventureCannotTargetMoreThanTwoCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new YouthfulKnight());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new YouthfulKnight());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new YouthfulKnight());
        prepareAdventure();

        assertThatThrownBy(() -> harness.castAdventure(player1, 0,
                List.of(first.getId(), second.getId(), third.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Dizzying Swoop can't target the same creature twice")
    void adventureCannotTargetTheSameCreatureTwice() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new YouthfulKnight());
        prepareAdventure();

        assertThatThrownBy(() -> harness.castAdventure(player1, 0,
                List.of(target.getId(), target.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Ardenvale Tactician can be cast from hand without going on an adventure")
    void creatureFaceCanBeCastDirectlyWithoutGoingOnAdventure() {
        harness.setHand(player1, List.of(new ArdenvaleTacticianDizzyingSwoop()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Ardenvale Tactician");
        harness.assertNotInGraveyard(player1, "Ardenvale Tactician");
    }

    @Test
    @DisplayName("Dizzying Swoop can't target a noncreature permanent")
    void adventureCannotTargetALand() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Plains());
        prepareAdventure();

        assertThatThrownBy(() -> harness.castAdventure(player1, 0, List.of(land.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(land.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Dizzying Swoop can be cast on an opponent's turn, but the exiled Tactician can't be cast then")
    void adventureIsInstantSpeedButTheExiledCreatureIsNot() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new YouthfulKnight());
        ArdenvaleTacticianDizzyingSwoop card = prepareAdventure();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        harness.castAdventure(player1, 0, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(target.isTapped()).isTrue();
        assertThat(gd.findExiledCard(card.getId())).isNotNull();

        addCreatureMana();
        assertThatThrownBy(() -> harness.castFromExile(player1, card.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        harness.assertNotOnBattlefield(player1, "Ardenvale Tactician");
    }

    @Test
    @DisplayName("The exiled card can't be cast as Dizzying Swoop again")
    void exilePermissionDoesNotCastTheAdventureAgain() {
        ArdenvaleTacticianDizzyingSwoop card = prepareAdventure();
        harness.castAdventure(player1, 0, List.of());
        harness.passBothPriorities();
        addCreatureMana();

        assertThatThrownBy(() -> harness.castAdventureFromExile(player1, card.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(card.getId())).isNotNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A countered Dizzying Swoop taps nothing and goes to the graveyard without a cast permission")
    void counteredAdventureGoesToGraveyardWithoutCastPermission() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new YouthfulKnight());
        ArdenvaleTacticianDizzyingSwoop card = prepareAdventure();
        harness.setLibrary(player1, List.of(new Plains(), new Plains(), new Plains()));
        harness.setHand(player2, List.of(new DidntSayPlease()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castAdventure(player1, 0, List.of(target.getId()));
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, gd.stack.getFirst().getTargetableId());

        assertThat(gd.stack).isEmpty();
        assertThat(target.isTapped()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.findExiledCard(card.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(card.getId());
    }

    private void addCreatureMana() {
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }

    private ArdenvaleTacticianDizzyingSwoop prepareAdventure() {
        ArdenvaleTacticianDizzyingSwoop card = new ArdenvaleTacticianDizzyingSwoop();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        return card;
    }
}
