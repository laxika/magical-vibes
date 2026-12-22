package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.i.IvoryMask;
import com.github.laxika.magicalvibes.cards.w.WoodlandDruid;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BalshanBeguiler.class, Island.class, Forest.class, WoodlandDruid.class, IvoryMask.class})
class BalshanBeguilerTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage reveals the damaged player's top two cards and lets the controller put one into their graveyard")
    void revealsDamagedPlayersTopCardsAndPutsOneIntoGraveyard() {
        Card ownCard = new Island();
        Card opponentTop = new Forest();
        Card opponentSecond = new WoodlandDruid();
        harness.setLibrary(player1, List.of(ownCard));
        harness.setLibrary(player2, List.of(opponentTop, opponentSecond));
        addAttackingBeguiler();

        resolveCombatAndTrigger();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(log -> log.contains("reveals") && log.contains(opponentTop.getName())
                        && log.contains(opponentSecond.getName()));
        PendingInteraction.LibrarySearch choice =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(choice).isNotNull();
        assertThat(choice.params().playerId()).isEqualTo(player1.getId());
        assertThat(choice.params().targetPlayerId()).isEqualTo(player2.getId());
        assertThat(choice.params().cards()).containsExactly(opponentTop, opponentSecond);

        harness.handleCardChosen(player1, 1);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(opponentSecond);

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentTop);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(ownCard);
    }

    @Test
    @DisplayName("A library with only one card reveals and puts that card into the graveyard")
    void oneCardLibraryIsHandled() {
        Card onlyCard = new Forest();
        harness.setLibrary(player2, List.of(onlyCard));
        addAttackingBeguiler();

        resolveCombatAndTrigger();

        PendingInteraction.LibrarySearch choice =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(choice).isNotNull();
        assertThat(choice.params().cards()).containsExactly(onlyCard);

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(onlyCard);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A blocked Beguiler does not trigger")
    void blockedDoesNotTrigger() {
        addAttackingBeguiler();
        Permanent blocker = harness.addToBattlefieldAndReturn(player2, new WoodlandDruid());
        blocker.setSummoningSick(false);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);
        harness.setLibrary(player2, List.of(new Forest(), new Island()));

        resolveCombatAndTrigger();

        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("An empty damaged player's library produces no choice")
    void emptyLibraryProducesNoChoice() {
        addAttackingBeguiler();
        harness.setLibrary(player2, List.of());

        resolveCombatAndTrigger();

        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    private Permanent addAttackingBeguiler() {
        Permanent beguiler = addCreatureReady(player1, new BalshanBeguiler());
        beguiler.setAttacking(true);
        return beguiler;
    }

    @Test
    @DisplayName("Choosing the first revealed card preserves the remaining library order")
    void choosingFirstCardPreservesRemainingLibraryOrder() {
        Card top = new Forest();
        Card second = new WoodlandDruid();
        Card third = new Island();
        Card fourth = new Forest();
        harness.setLibrary(player2, List.of(top, second, third, fourth));
        addAttackingBeguiler();

        resolveCombatAndTrigger();

        PendingInteraction.LibrarySearch choice =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(choice).isNotNull();
        assertThat(choice.params().cards()).containsExactly(top, second);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(top);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(second, third, fourth);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The combat damage trigger resolves after Beguiler leaves the battlefield")
    void triggerResolvesWithoutBeguilerOnBattlefield() {
        Card top = new Forest();
        Card second = new Island();
        harness.setLibrary(player2, List.of(top, second));
        Permanent beguiler = addAttackingBeguiler();

        harness.resolveCombatDamage();
        assertThat(gd.stack).hasSize(1);
        gd.playerBattlefields.get(player1.getId()).remove(beguiler);
        gd.playerGraveyards.get(player1.getId()).add(beguiler.getCard());
        resolveAllTriggers();

        PendingInteraction.LibrarySearch choice =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(choice).isNotNull();
        assertThat(choice.params().playerId()).isEqualTo(player1.getId());
        assertThat(choice.params().cards()).containsExactly(top, second);
        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(second);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(top);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @CardUsed(IvoryMask.class)
    @DisplayName("The trigger doesn't target, so it still affects a damaged player who has shroud")
    void affectsDamagedPlayerWithShroud() {
        Card top = new Forest();
        Card second = new Island();
        harness.setLibrary(player2, List.of(top, second));
        harness.addToBattlefield(player2, new IvoryMask());
        addAttackingBeguiler();

        resolveCombatAndTrigger();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNotNull();
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(top);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(second);
    }

    @Test
    @DisplayName("Only Beguiler's controller chooses, and they can't decline to choose a card")
    void controllerMustChooseACard() {
        Card top = new Forest();
        Card second = new Island();
        harness.setLibrary(player2, List.of(top, second));
        addAttackingBeguiler();

        resolveCombatAndTrigger();

        assertThatThrownBy(() -> harness.handleCardChosen(player2, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleCardChosen(player1, -1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();

        harness.handleCardChosen(player1, 1);

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(second);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(top);
    }

    private void resolveCombatAndTrigger() {
        resolveCombat();
        harness.passBothPriorities();
    }
}
