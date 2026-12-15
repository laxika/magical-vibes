package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.c.CosisTrickster;
import com.github.laxika.magicalvibes.cards.d.DryadArbor;
import com.github.laxika.magicalvibes.cards.e.EscapeTunnel;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.n.NecromancersMagemark;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KrenkosBuzzcrusher.class, EscapeTunnel.class, Forest.class, Island.class,
        CosisTrickster.class, AvenMindcensor.class})
class KrenkosBuzzcrusherTest extends BaseCardTest {

    @Test
    @DisplayName("The controller chooses one nonbasic land per player and destroyed lands are replaced")
    void choosesAndReplacesDestroyedLands() {
        Permanent ownChosen = harness.addToBattlefieldAndReturn(player1, new EscapeTunnel());
        Permanent ownSurvivor = harness.addToBattlefieldAndReturn(player1, new EscapeTunnel());
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new EscapeTunnel());
        setLibrary(player1, new Forest());
        setLibrary(player2, new Island());

        cast();

        harness.handleMultiplePermanentsChosen(player1, List.of(ownChosen.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(opponentLand.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MaySearchLibraryChoice.class).playerId()).isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().playerId())
                .isEqualTo(player1.getId());

        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class).params().playerId())
                .isEqualTo(player2.getId());
        harness.handleCardChosen(player2, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ownSurvivor);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ownChosen);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opponentLand);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Forest") && permanent.isTapped());
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Island") && permanent.isTapped());
    }

    @Test
    @DisplayName("The up-to-one choices can all be declined")
    void canDeclineEveryLandChoice() {
        harness.addToBattlefield(player1, new EscapeTunnel());
        harness.addToBattlefield(player2, new EscapeTunnel());

        cast();

        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handleMultiplePermanentsChosen(player1, List.of());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Escape Tunnel"));
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(permanent -> permanent.getCard().getName().equals("Escape Tunnel"));
    }

    @Test
    void basicLandsAreNotOfferedForDestruction() {
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());

        cast();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(forest);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(island);
    }

    @Test
    @CardUsed(CosisTrickster.class)
    void decliningOptionalSearchDoesNotShuffle() {
        harness.addToBattlefield(player1, new CosisTrickster());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new EscapeTunnel());
        setLibrary(player2, new Island());

        cast();
        harness.handleMultiplePermanentsChosen(player1, List.of(land.getId()));
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(land);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    void playerCanDeclineSearchEvenWithoutBasicLandsInLibrary() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new EscapeTunnel());
        setLibrary(player2, new EscapeTunnel());

        cast();
        harness.handleMultiplePermanentsChosen(player1, List.of(land.getId()));
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MaySearchLibraryChoice.class);
        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
    }

    @Test
    @CardUsed(AvenMindcensor.class)
    void laterPlayersSearchOnlyTopFourCardsWithMindcensor() {
        harness.addToBattlefield(player1, new AvenMindcensor());
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new EscapeTunnel());
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new EscapeTunnel());
        setLibrary(player1, new Forest());
        setLibrary(player2, new EscapeTunnel(), new EscapeTunnel(), new EscapeTunnel(),
                new EscapeTunnel(), new Island());

        cast();
        harness.handleMultiplePermanentsChosen(player1, List.of(ownLand.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(opponentLand.getId()));
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player2, true);

        PendingInteraction.LibrarySearch search =
                gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        if (search != null) {
            assertThat(search.params().cards()).noneMatch(card -> card instanceof Island);
            harness.handleCardChosen(player2, -1);
        }
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getCard() instanceof Island);
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, DryadArbor.class, NecromancersMagemark.class})
    @DisplayName("Asks for an enchanted Dryad Arbor's death replacement before any chosen land is destroyed")
    void asksForTheDeathReplacementBeforeAnyChosenLandIsDestroyed() {
        harness.addToBattlefield(player1, new KalitasTraitorOfGhet());
        Permanent tunnel = harness.addToBattlefieldAndReturn(player1, new EscapeTunnel());
        Permanent arbor = harness.addToBattlefieldAndReturn(player2, new DryadArbor());
        harness.addToBattlefieldAndReturn(player2, new NecromancersMagemark()).setAttachedTo(arbor.getId());
        setLibrary(player1, new Forest());

        cast();
        harness.handleMultiplePermanentsChosen(player1, List.of(tunnel.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(arbor.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactlyInAnyOrder("Return it to its owner's hand (Necromancer's Magemark)",
                        "Kalitas, Traitor of Ghet");
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(tunnel);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(arbor);

        harness.handleListChoice(player2, "Return it to its owner's hand (Necromancer's Magemark)");

        assertThat(gd.playerHands.get(player2.getId())).contains(arbor.getCard());
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(arbor);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(tunnel);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(tunnel.getCard());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(permanent -> permanent.getCard().getName())
                .doesNotContain("Zombie");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MaySearchLibraryChoice.class).playerId())
                .isEqualTo(player1.getId());
    }

    private void cast() {
        harness.castFromHand(player1, new KrenkosBuzzcrusher(), "{2}{R}{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();
    }

    private void setLibrary(Player player, Card... cards) {
        harness.setLibrary(player, List.of(cards));
    }

    @Test
    @CardUsed(AvenMindcensor.class)
    @DisplayName("A player who may search under Aven Mindcensor is asked whatever their library holds")
    void mindcensoredMaySearchDoesNotDependOnTheLibrary() {
        harness.addToBattlefield(player1, new AvenMindcensor());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new EscapeTunnel());
        List<Card> library = List.of(new EscapeTunnel(), new EscapeTunnel(), new EscapeTunnel(),
                new EscapeTunnel(), new Island());
        harness.setLibrary(player2, library);

        cast();
        harness.handleMultiplePermanentsChosen(player1, List.of(land.getId()));

        PendingInteraction.MaySearchLibraryChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MaySearchLibraryChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.search().cards()).isEmpty();
        assertThat(harness.getConn1().getSentMessages()).noneMatch(message -> message.contains("Island"));

        harness.handleMayAbilityChosen(player2, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();

        assertThat(gd.gameLog).noneMatch(entry -> entry.plainText().contains("finds no")
                || entry.plainText().contains("Island"));
        assertThat(LibraryHistory.searched(gd.turnHistory(), player2.getId())).isFalse();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactlyElementsOf(library);
    }

    @Test
    @DisplayName("The lands found enter together after the last search")
    void foundLandsEnterTogether() {
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new EscapeTunnel());
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new EscapeTunnel());
        setLibrary(player1, new Forest());
        setLibrary(player2, new Island());

        cast();
        harness.handleMultiplePermanentsChosen(player1, List.of(ownLand.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(opponentLand.getId()));
        harness.handleMayAbilityChosen(player1, true);
        harness.handleCardChosen(player1, 0);

        harness.assertNotOnBattlefield(player1, "Forest");
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);

        harness.assertOnBattlefield(player1, "Forest");
        harness.assertOnBattlefield(player2, "Island");
    }
}
