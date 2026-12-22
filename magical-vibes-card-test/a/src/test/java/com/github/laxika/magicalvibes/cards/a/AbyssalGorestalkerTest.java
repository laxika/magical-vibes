package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbyssalGorestalker.class, GrizzlyBears.class, Swamp.class})
class AbyssalGorestalkerTest extends BaseCardTest {

    @Test
    @DisplayName("Its enter-the-battlefield ability makes each player sacrifice up to two creatures")
    void eachPlayerSacrificesTwoCreatures() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        castGorestalker();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Abyssal Gorestalker");
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(creatureCount(player2)).isZero();
    }

    @Test
    @DisplayName("A player with more than two creatures chooses which creatures to sacrifice")
    void playerChoosesTwoCreatures() {
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new GrizzlyBears());
        }
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());

        castGorestalker();

        GameData gameData = harness.getGameData();
        PendingInteraction.MultiPermanentChoice choice =
                gameData.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.maxCount()).isEqualTo(2);
        assertThat(((MultiPermanentChoiceContext.ForcedSacrifice) choice.context()).accumulatedSacrificeIds())
                .hasSize(2);

        List<UUID> chosenIds = creatureIds(player1).stream().limit(2).toList();
        harness.handleMultiplePermanentsChosen(player1, chosenIds);

        assertThat(creatureCount(player1)).isEqualTo(2);
        assertThat(creatureCount(player2)).isZero();
    }

    @Test
    @DisplayName("Players with only one creature sacrifice it without needing a second creature")
    void playersWithOneCreatureSacrificeIt() {
        harness.addToBattlefield(player2, new AbyssalGorestalker());

        castGorestalker();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(creatureCount(player1)).isZero();
        assertThat(creatureCount(player2)).isZero();
        harness.assertInGraveyard(player1, "Abyssal Gorestalker");
        harness.assertInGraveyard(player2, "Abyssal Gorestalker");
    }

    @Test
    @DisplayName("An opponent with no creatures does not prevent the controller's sacrifice")
    void opponentWithNoCreaturesDoesNotPreventSacrifice() {
        castGorestalker();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Abyssal Gorestalker");
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Both players choose before any creatures are sacrificed")
    void bothPlayersChooseBeforeSacrifices() {
        for (int i = 0; i < 2; i++) {
            harness.addToBattlefield(player1, new AbyssalGorestalker());
        }
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player2, new AbyssalGorestalker());
        }

        castGorestalker();

        PendingInteraction.MultiPermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(firstChoice).isNotNull();
        assertThat(firstChoice.playerId()).isEqualTo(player1.getId());
        List<UUID> firstIds = creatureIds(player1).stream().limit(2).toList();
        List<UUID> secondIds = creatureIds(player2).stream().limit(2).toList();
        harness.handleMultiplePermanentsChosen(player1, firstIds);

        PendingInteraction.MultiPermanentChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(secondChoice).isNotNull();
        assertThat(secondChoice.playerId()).isEqualTo(player2.getId());
        assertThat(creatureCount(player1)).isEqualTo(3);
        assertThat(creatureCount(player2)).isEqualTo(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();

        harness.handleMultiplePermanentsChosen(player2, secondIds);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(creatureIds(player1)).doesNotContainAnyElementsOf(firstIds).hasSize(1);
        assertThat(creatureIds(player2)).doesNotContainAnyElementsOf(secondIds).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("A player with more than two creatures can't choose fewer than two and may keep the Gorestalker")
    void mustChooseExactlyTwoAndMayKeepSource() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castGorestalker();

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(first.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(creatureCount(player1)).isEqualTo(3);

        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Abyssal Gorestalker");
        assertThat(creatureCount(player1)).isEqualTo(1);
    }

    @Test
    @DisplayName("Noncreature permanents are not sacrificed to make up for missing creatures")
    void noncreaturePermanentsAreNotSacrificed() {
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player2, new Swamp());
        harness.addToBattlefield(player2, new GrizzlyBears());

        castGorestalker();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Abyssal Gorestalker");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Swamp");
        harness.assertOnBattlefield(player2, "Swamp");
    }

    @Test
    @DisplayName("The active player chooses first even when an opponent controls the ability")
    void activePlayerChoosesFirstForOpponentsAbility() {
        harness.forceActivePlayer(player1);
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new GrizzlyBears());
            harness.addToBattlefield(player2, new GrizzlyBears());
        }

        harness.enterBattlefieldAndReturn(player2, new AbyssalGorestalker());
        harness.passBothPriorities();

        PendingInteraction.MultiPermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(firstChoice).isNotNull();
        assertThat(firstChoice.playerId()).isEqualTo(player1.getId());
        harness.handleMultiplePermanentsChosen(player1, creatureIds(player1).subList(0, 2));

        PendingInteraction.MultiPermanentChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(secondChoice).isNotNull();
        assertThat(secondChoice.playerId()).isEqualTo(player2.getId());
        harness.handleMultiplePermanentsChosen(player2, creatureIds(player2).subList(0, 2));

        assertThat(creatureCount(player1)).isEqualTo(1);
        assertThat(creatureCount(player2)).isEqualTo(2);
    }

    private void castGorestalker() {
        harness.castFromHand(player1, new AbyssalGorestalker(), "{4}{B}{B}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private List<UUID> creatureIds(com.github.laxika.magicalvibes.model.Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.CREATURE))
                .map(Permanent::getId)
                .toList();
    }

    private long creatureCount(com.github.laxika.magicalvibes.model.Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(p -> p.getCard().hasType(CardType.CREATURE))
                .count();
    }
}
