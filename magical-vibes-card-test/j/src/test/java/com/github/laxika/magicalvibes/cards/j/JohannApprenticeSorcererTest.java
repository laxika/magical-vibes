package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.cards.q.QuestingDruid;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({JohannApprenticeSorcerer.class, Shock.class, Pyroclasm.class, GrizzlyBears.class,
        QuestingDruid.class, BonecrusherGiant.class})
class JohannApprenticeSorcererTest extends BaseCardTest {

    @Test
    @DisplayName("Casts an instant from the top of the library for its normal cost")
    void castsInstantFromTopForNormalCost() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);
        prepareMainPhase();

        harness.castAndResolveFromLibraryTop(player1, player2.getId());

        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player1, "Shock");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Casts a sorcery from the top of the library")
    void castsSorceryFromTop() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        harness.addToBattlefield(player2, new GrizzlyBears());
        Card pyroclasm = new Pyroclasm();
        harness.setLibrary(player1, List.of(pyroclasm));
        harness.addMana(player1, ManaColor.RED, 2);
        prepareMainPhase();

        harness.castAndResolveFromLibraryTop(player1);

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Pyroclasm");
    }

    @Test
    @DisplayName("Does not cast a non-instant or non-sorcery card from the top")
    void rejectsNonInstantOrSorceryFromTop() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);
        prepareMainPhase();

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(bears);
    }

    @Test
    @DisplayName("Allows only one top-library instant or sorcery cast each turn")
    void allowsOnlyOneTopLibraryCastEachTurn() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        Shock firstShock = new Shock();
        Shock secondShock = new Shock();
        harness.setLibrary(player1, List.of(firstShock, secondShock));
        harness.addMana(player1, ManaColor.RED, 2);
        prepareMainPhase();

        harness.castAndResolveFromLibraryTop(player1, player2.getId());

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(secondShock);
    }

    @Test
    void topCardRemainsPrivateAndVisibleAfterCastingPermissionIsUsed() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        harness.setLibrary(player1, List.of(new Shock(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 1);
        prepareMainPhase();
        harness.castAndResolveFromLibraryTop(player1, player2.getId());
        harness.forceActivePlayer(player2);
        harness.ensurePriority(player2);
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\":[[{")
                        && message.contains("Grizzly Bears"));
        assertThat(harness.getConn2().getSentMessages())
                .anyMatch(message -> message.contains("\"revealedLibraryTopCards\":[[],[]]"));
    }

    @Test
    void castsInstantDuringOpponentsTurn() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        harness.setLibrary(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveFromLibraryTop(player1, player2.getId());

        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player1, "Shock");
    }

    @Test
    void rejectsSorceryDuringOpponentsTurn() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        Pyroclasm pyroclasm = new Pyroclasm();
        harness.setLibrary(player1, List.of(pyroclasm));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(pyroclasm);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    void failedManaPaymentDoesNotConsumeCastingPermission() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        prepareMainPhase();

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock);

        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveFromLibraryTop(player1, player2.getId());

        harness.assertLife(player2, 18);
    }

    @Test
    void newJohannGrantsANewPermissionInTheSameTurn() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        harness.setLibrary(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 2);
        prepareMainPhase();
        harness.castAndResolveFromLibraryTop(player1, player2.getId());
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());

        harness.castAndResolveFromLibraryTop(player1, player2.getId());

        harness.assertLife(player2, 16);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    void castingPermissionResetsOnTheNextPlayersTurn() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        harness.setLibrary(player1, List.of(new Shock(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        prepareMainPhase();
        harness.castAndResolveFromLibraryTop(player1, player2.getId());
        harness.forceStep(TurnStep.END_STEP);

        harness.passUntil(player2, TurnStep.UPKEEP);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveFromLibraryTop(player1, player2.getId());

        harness.assertLife(player2, 16);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    void adventureOnTopIsOfferedAsPlayableUsingItsInstantCharacteristics() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        harness.setLibrary(player1, List.of(new QuestingDruid()));
        harness.addMana(player1, ManaColor.RED, 2);
        prepareMainPhase();
        harness.ensurePriority(player1);
        harness.clearMessages();

        harness.publishState();

        assertThat(harness.getConn1().getSentMessages())
                .anyMatch(message -> message.contains("\"playableLibraryTopCards\":[{"));
    }

    @Test
    void castsAdventureFromTopAndExilesTheCardWithPermissionToCastTheCreature() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        QuestingDruid druid = new QuestingDruid();
        Card firstBears = new GrizzlyBears();
        Card secondBears = new GrizzlyBears();
        Card thirdBears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(druid, firstBears, secondBears, thirdBears));
        harness.addMana(player1, ManaColor.RED, 2);
        prepareMainPhase();

        harness.castAndResolveAdventureFromLibraryTop(player1);

        assertThat(gd.findExiledCard(druid.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(druid.getId(), player1.getId());
        assertThat(gd.findExiledCard(firstBears.getId())).isNotNull();
        assertThat(gd.findExiledCard(secondBears.getId())).isNotNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(thirdBears);
        harness.assertNotInGraveyard(player1, "Questing Druid");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void adventureCastFromTopUsesTheOncePerTurnPermission() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        Shock shock = new Shock();
        harness.setLibrary(player1, List.of(new QuestingDruid(), new GrizzlyBears(), new GrizzlyBears(), shock));
        harness.addMana(player1, ManaColor.RED, 3);
        prepareMainPhase();

        harness.castAndResolveAdventureFromLibraryTop(player1);

        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(shock);
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void adventurerCreatureFaceIsNotCastableFromTop() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        QuestingDruid druid = new QuestingDruid();
        harness.setLibrary(player1, List.of(druid));
        harness.addMana(player1, ManaColor.GREEN, 1);
        prepareMainPhase();

        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(druid);
    }

    @Test
    void castsTargetedInstantAdventureFromTopDuringOpponentsTurn() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        BonecrusherGiant giant = new BonecrusherGiant();
        harness.setLibrary(player1, List.of(giant));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveAdventureFromLibraryTop(player1, player2.getId());

        harness.assertLife(player2, 18);
        assertThat(gd.findExiledCard(giant.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(giant.getId(), player1.getId());
    }

    @Test
    void adventureCastFromTopRequiresPayingTheAdventureCost() {
        harness.addToBattlefield(player1, new JohannApprenticeSorcerer());
        QuestingDruid druid = new QuestingDruid();
        harness.setLibrary(player1, List.of(druid));
        harness.addMana(player1, ManaColor.RED, 1);
        prepareMainPhase();

        assertThatThrownBy(() -> harness.castAdventureFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(druid);
    }

    private void prepareMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
