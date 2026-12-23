package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.d.DourPortMage;
import com.github.laxika.magicalvibes.cards.g.GrafdiggersCage;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PsychogenicProbe;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CollisionOfRealms.class, Forest.class, GrizzlyBears.class, PsychogenicProbe.class, GrafdiggersCage.class,
        DourPortMage.class})
class CollisionOfRealmsTest extends BaseCardTest {

    @Test
    @DisplayName("Creatures shuffled in together leave together, so a watcher among them sees the others leave")
    void shuffledWatcherSeesTheOthersLeave() {
        harness.addToBattlefield(player1, new DourPortMage());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of());

        cast();

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Dour Port-Mage"));
    }

    @Test
    @DisplayName("Each player shuffles their creature in and reveals until a creature card, putting it onto the battlefield")
    void shufflesOwnedCreaturesAndEachEligiblePlayerRevealsOneCreature() {
        GrizzlyBears player1Creature = new GrizzlyBears();
        GrizzlyBears player2Creature = new GrizzlyBears();
        addCreatureReady(player1, player1Creature);
        addCreatureReady(player2, player2Creature);
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));

        cast();

        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getCard)
                .containsExactly(player1Creature);
        assertThat(gd.playerBattlefields.get(player2.getId())).extracting(Permanent::getCard)
                .containsExactly(player2Creature);
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Forest");
        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getName)
                .containsExactly("Forest");
    }

    @Test
    @DisplayName("A player who shuffled only a token reveals nothing, and the token ceases to exist")
    void tokenOnlyPlayerDoesNotRevealAndTokenLeavesTheGame() {
        Card token = new Card();
        token.setName("Soldier Token");
        token.setType(CardType.CREATURE);
        token.setColor(CardColor.WHITE);
        token.setPower(1);
        token.setToughness(1);
        token.setToken(true);
        harness.addToBattlefield(player1, token);
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new Forest()));

        cast();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactlyInAnyOrder("Forest", "Grizzly Bears");
    }

    @Test
    @DisplayName("A player who shuffled several creatures puts only one creature card onto the battlefield")
    void multipleShuffledCreaturesReturnOnlyOneCreature() {
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears second = new GrizzlyBears();
        harness.addToBattlefield(player1, first);
        harness.addToBattlefield(player1, second);
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setLibrary(player2, List.of());

        cast();

        assertThat(gd.playerBattlefields.get(player1.getId())).hasSize(1);
        Card returned = gd.playerBattlefields.get(player1.getId()).getFirst().getCard();
        assertThat(returned).isIn(first, second);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId())).contains(first == returned ? second : first);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(first, second);
    }

    @Test
    @DisplayName("A creature an opponent controls goes into its owner's library, and only its owner reveals")
    void creatureControlledByOpponentReturnsUnderItsOwnersControl() {
        GrizzlyBears stolen = new GrizzlyBears();
        stolen.setOwnerId(player1.getId());
        Permanent permanent = harness.addToBattlefieldAndReturn(player2, stolen);
        gd.stolenCreatures.put(permanent.getId(), player1.getId());
        harness.setLibrary(player1, List.of(new Forest()));
        GrizzlyBears opponentLibraryCreature = new GrizzlyBears();
        harness.setLibrary(player2, List.of(opponentLibraryCreature));

        cast();

        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getCard)
                .containsExactly(stolen);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opponentLibraryCreature);
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Forest");
    }

    @Test
    @DisplayName("Players who owned no creature reveal nothing")
    void playersWithoutCreaturesDoNotPutLibraryCreaturesOntoBattlefield() {
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears second = new GrizzlyBears();
        Forest land = new Forest();
        harness.addToBattlefield(player1, land);
        harness.setLibrary(player1, List.of(first));
        harness.setLibrary(player2, List.of(second));

        cast();

        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getCard)
                .containsExactly(land);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(first);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(second);
    }

    @Test
    @DisplayName("Every player shuffles their library, even one who owned no creature")
    void everyPlayerShuffles() {
        harness.addToBattlefield(player1, new PsychogenicProbe());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));

        cast();
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("A creature exiled instead of going into the library makes its owner reveal nothing")
    void creatureExiledInsteadDoesNotCount() {
        GrizzlyBears exiled = new GrizzlyBears();
        harness.addToBattlefieldAndReturn(player1, exiled).setExileIfLeavesBattlefield(true);
        GrizzlyBears libraryCreature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(libraryCreature));
        harness.setLibrary(player2, List.of());

        cast();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCreature);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(exiled);
    }

    private void cast() {
        harness.setHand(player1, List.of(new CollisionOfRealms()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.castAndResolveSorcery(player1, 0, 0);
    }

    @Test
    @DisplayName("With Grafdigger's Cage on the battlefield, the revealed creature card stays on top and the rest go to the bottom")
    void creatureThatCantEnterStaysOnTop() {
        harness.addToBattlefield(player2, new GrafdiggersCage());
        addCreatureReady(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

        cast();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isInstanceOf(GrizzlyBears.class);
    }
}
