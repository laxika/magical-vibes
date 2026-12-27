package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.b.BloodScrivener;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.ThoughtReflection;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Dungeon;
import com.github.laxika.magicalvibes.model.DungeonProgress;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.event.GameEventEnvelope;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VeteranDungeoneer.class, Forest.class, GrizzlyBears.class, BloodScrivener.class, ThoughtReflection.class})
class VeteranDungeoneerTest extends BaseCardTest {

    @Test
    @DisplayName("Entering the battlefield makes its controller venture into a dungeon")
    void entersDungeon() {
        harness.castFromHand(player1, new VeteranDungeoneer(), "{3}{W}");
        resolveAllTriggers();
        harness.handleListChoice(player1, "Lost Mine of Phandelver");
        resolveAllTriggers();

        assertThat(gd.playerDungeonProgress.get(player1.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 0));
        assertThat(gd.playerDungeonProgress).doesNotContainKey(player2.getId());
    }

    @Test
    @DisplayName("The Undercity isn't offered: only an effect that ventures into Undercity enters it")
    void undercityIsNotOffered() {
        harness.castFromHand(player1, new VeteranDungeoneer(), "{3}{W}");
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Lost Mine of Phandelver", "Tomb of Annihilation", "Dungeon of the Mad Mage");
    }

    @Test
    @DisplayName("Its controller can choose Tomb of Annihilation and resolve the first room")
    void choosesTombOfAnnihilation() {
        harness.castFromHand(player1, new VeteranDungeoneer(), "{3}{W}");
        resolveAllTriggers();
        harness.handleListChoice(player1, "Tomb of Annihilation");
        resolveAllTriggers();

        assertThat(gd.playerDungeonProgress.get(player1.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.TOMB_OF_ANNIHILATION, 0));
        harness.assertLife(player1, 19);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("An opposing controller chooses their own dungeon and receives its room benefit")
    void opposingControllerChoosesDungeon() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player2, new VeteranDungeoneer(), "{3}{W}");
        resolveAllTriggers();
        harness.handleListChoice(player2, "Dungeon of the Mad Mage");
        resolveAllTriggers();

        assertThat(gd.playerDungeonProgress.get(player2.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.DUNGEON_OF_THE_MAD_MAGE, 0));
        assertThat(gd.playerDungeonProgress).doesNotContainKey(player1.getId());
        harness.assertLife(player2, 21);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Entering advances an existing dungeon along the chosen arrow")
    void advancesExistingDungeon() {
        gd.playerDungeonProgress.put(player1.getId(),
                new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 1));

        harness.castFromHand(player1, new VeteranDungeoneer(), "{3}{W}");
        resolveAllTriggers();
        harness.handleListChoice(player1, "Dark Pool");
        resolveAllTriggers();

        assertThat(gd.playerDungeonProgress.get(player1.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.LOST_MINE_OF_PHANDELVER, 4));
        harness.assertLife(player1, 21);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Veils of Fear: every player answers first, then the discards happen together and the others lose 2 life")
    void veilsOfFearAsksEachPlayerToDiscardOrLoseLife() {
        gd.playerDungeonProgress.put(player1.getId(),
                new DungeonProgress(Dungeon.TOMB_OF_ANNIHILATION, 0));
        Forest kept = new Forest();
        Forest discarded = new Forest();
        Forest other = new Forest();
        harness.setHand(player2, List.of(discarded, other));

        harness.castFromHand(player1, new VeteranDungeoneer(), "{3}{W}");
        harness.setHand(player1, List.of(kept));
        resolveAllTriggers();
        harness.handleListChoice(player1, "Veils of Fear");
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player2, true);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(discarded, other);
        harness.handleCardChosen(player2, 0);
        resolveAllTriggers();

        assertThat(gd.playerDungeonProgress.get(player1.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.TOMB_OF_ANNIHILATION, 1));
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(other);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(discarded);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Veils of Fear: a player's only card is still in hand while the next player answers")
    void veilsOfFearDiscardsNothingBeforeEveryPlayerAnswered() {
        gd.playerDungeonProgress.put(player1.getId(),
                new DungeonProgress(Dungeon.TOMB_OF_ANNIHILATION, 0));
        Forest first = new Forest();
        Forest second = new Forest();
        harness.setHand(player2, List.of(second));

        harness.castFromHand(player1, new VeteranDungeoneer(), "{3}{W}");
        harness.setHand(player1, List.of(first));
        resolveAllTriggers();
        harness.handleListChoice(player1, "Veils of Fear");
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(first);

        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(first);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(second);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Sandfall Cell: each player loses 2 life unless they sacrifice an artifact, creature, or land")
    void sandfallCellAsksEachPlayerToSacrificeOrLoseLife() {
        gd.playerDungeonProgress.put(player1.getId(),
                new DungeonProgress(Dungeon.TOMB_OF_ANNIHILATION, 1));
        harness.addToBattlefield(player2, new Forest());

        harness.castFromHand(player1, new VeteranDungeoneer(), "{3}{W}");
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player2, false);
        resolveAllTriggers();

        assertThat(gd.playerDungeonProgress.get(player1.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.TOMB_OF_ANNIHILATION, 2));
        harness.assertInGraveyard(player1, "Veteran Dungeoneer");
        harness.assertLife(player1, 20);
        harness.assertOnBattlefield(player2, "Forest");
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Mad Wizard's Lair reveals and offers only the cards drawn without a replacement")
    void madWizardsLairOffersOnlyUnreplacedDraws() throws Exception {
        gd.playerDungeonProgress.put(player1.getId(),
                new DungeonProgress(Dungeon.DUNGEON_OF_THE_MAD_MAGE, 7));
        harness.addToBattlefield(player1, new BloodScrivener());
        Card replacedFirst = new GrizzlyBears();
        Card replacedSecond = new GrizzlyBears();
        Card unreplacedFirst = new GrizzlyBears();
        Card unreplacedSecond = new GrizzlyBears();
        harness.setLibrary(player1, List.of(replacedFirst, replacedSecond, unreplacedFirst, unreplacedSecond));
        List<GameEventEnvelope> events = new ArrayList<>();

        harness.castFromHand(player1, new VeteranDungeoneer(), "{3}{W}");
        harness.setHand(player1, List.of());
        try (AutoCloseable ignored = harness.subscribeToGameEvents(batch -> events.addAll(batch.events()))) {
            resolveAllTriggers();
        }

        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactly(replacedFirst, replacedSecond, unreplacedFirst, unreplacedSecond);
        assertThat(gd.pendingMayAbilities).extracting(PendingMayAbility::sourceCard)
                .containsExactlyInAnyOrder(unreplacedFirst, unreplacedSecond);
        assertThat(events)
                .filteredOn(event -> event.fact() instanceof GameEventFact.PrivateReveal reveal
                        && reveal.zone() == GameEventFact.RevealZone.HAND
                        && reveal.subjectPlayerId().equals(player1.getId()))
                .singleElement()
                .satisfies(event -> assertThat(((GameEventFact.PrivateReveal) event.fact()).cards())
                        .extracting(GameEventFact.CardSnapshot::cardId)
                        .containsExactlyInAnyOrder(unreplacedFirst.getId(), unreplacedSecond.getId()));
    }

    @Test
    @DisplayName("Mad Wizard's Lair offers no spell when a replacement doubles every draw, and the dungeon is completed")
    void madWizardsLairOffersNothingWhenEveryDrawIsReplaced() {
        gd.playerDungeonProgress.put(player1.getId(),
                new DungeonProgress(Dungeon.DUNGEON_OF_THE_MAD_MAGE, 7));
        harness.addToBattlefield(player1, new ThoughtReflection());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        harness.castFromHand(player1, new VeteranDungeoneer(), "{3}{W}");
        harness.setHand(player1, List.of());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(6);
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDungeonProgress).doesNotContainKey(player1.getId());
        assertThat(gd.completedDungeonsByPlayer.get(player1.getId())).contains(Dungeon.DUNGEON_OF_THE_MAD_MAGE);
    }

    @Test
    @DisplayName("Venture waits for the enters ability to resolve after the creature spell")
    void ventureWaitsForTriggerResolution() {
        harness.castFromHand(player1, new VeteranDungeoneer(), "{3}{W}");
        assertThat(gd.playerDungeonProgress).isEmpty();

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Veteran Dungeoneer");
        assertThat(gd.playerDungeonProgress).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();
        harness.handleListChoice(player1, "Dungeon of the Mad Mage");
        resolveAllTriggers();

        assertThat(gd.playerDungeonProgress.get(player1.getId()))
                .isEqualTo(new DungeonProgress(Dungeon.DUNGEON_OF_THE_MAD_MAGE, 0));
    }
}
