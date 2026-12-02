package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.b.BenalishInfantry;
import com.github.laxika.magicalvibes.cards.b.BenalishKnight;
import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GravebaneZombie;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.r.RedwoodTreefolk;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BenalishInfantry.class, BenalishKnight.class, GiantSpider.class, GrizzlyBears.class,
        LlanowarElves.class, Ornithopter.class, RedwoodTreefolk.class, Tariff.class})
class TariffTest extends BaseCardTest {

    @Test
    @DisplayName("Paying the creature's mana cost keeps it")
    void payingKeepsCreature() {
        harness.addToBattlefield(player1, new BenalishInfantry());
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castFromHand(player1, new Tariff(), "{1}{W}");

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        harness.assertOnBattlefield(player1, "Benalish Infantry");
        harness.assertNotInGraveyard(player1, "Benalish Infantry");
    }

    @Test
    @DisplayName("Declining to pay sacrifices the creature")
    void decliningSacrificesCreature() {
        harness.addToBattlefield(player1, new BenalishInfantry());
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castFromHand(player1, new Tariff(), "{1}{W}");

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertNotOnBattlefield(player1, "Benalish Infantry");
        harness.assertInGraveyard(player1, "Benalish Infantry");
    }

    @Test
    @DisplayName("A player who can't pay sacrifices the creature with no prompt")
    void cantPayAutoSacrifices() {
        harness.addToBattlefield(player1, new BenalishInfantry());
        harness.castFromHand(player1, new Tariff(), "{1}{W}");

        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Benalish Infantry");
    }

    @Test
    @DisplayName("The creature with the greatest mana value is sacrificed")
    void sacrificesGreatestManaValueCreature() {
        harness.addToBattlefield(player1, new BenalishInfantry());
        harness.addToBattlefield(player1, new RedwoodTreefolk());
        harness.castFromHand(player1, new Tariff(), "{1}{W}");

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Benalish Infantry");
        harness.assertInGraveyard(player1, "Redwood Treefolk");
    }

    @Test
    @DisplayName("Players with no creatures are unaffected")
    void noCreaturesNeedNoChoice() {
        Tariff tariff = new Tariff();
        harness.castFromHand(player1, tariff, "{1}{W}");

        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(tariff);
    }

    @Test
    @DisplayName("Each player is affected in turn order")
    void eachPlayerAffected() {
        harness.addToBattlefield(player1, new BenalishInfantry());
        harness.addToBattlefield(player2, new BenalishKnight());
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.castFromHand(player1, new Tariff(), "{1}{W}");
        harness.addMana(player2, ManaColor.WHITE, 3);

        harness.passBothPriorities();

        // The active player is prompted first.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);

        // The other player is prompted next.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);

        harness.assertInGraveyard(player1, "Benalish Infantry");
        harness.assertInGraveyard(player2, "Benalish Knight");
    }

    @Test
    @DisplayName("The active player is affected first even when they joined second")
    void activePlayerIsAffectedFirst() {
        harness.forceActivePlayer(player2);
        harness.addToBattlefield(player1, new BenalishInfantry());
        harness.addToBattlefield(player2, new BenalishKnight());
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.addMana(player2, ManaColor.WHITE, 3);
        harness.castFromHand(player2, new Tariff(), "{1}{W}");

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player1, "Benalish Infantry");
        harness.assertInGraveyard(player2, "Benalish Knight");
    }

    @Test
    @DisplayName("With a tie for greatest mana value, the player chooses which creature is at risk")
    void tieBreakChoosesCreature() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new BenalishInfantry());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new BenalishInfantry());
        harness.castFromHand(player1, new Tariff(), "{1}{W}");

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, first.getId());

        // The chosen one is sacrificed; the other survives.
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .extracting(Permanent::getId)
                .containsExactly(second.getId());
        harness.assertInGraveyard(player1, "Benalish Infantry");
    }

    @Test
    @DisplayName("It selects the creature with greatest mana value")
    void selectsGreatestManaValueCreature() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GiantSpider());

        harness.castFromHand(player1, new Tariff(), "{1}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Giant Spider");
        harness.assertInGraveyard(player1, "Giant Spider");
    }

    @Test
    @DisplayName("A player with no creatures is not prompted")
    void noCreaturesNeedsNoChoice() {
        harness.castFromHand(player1, new Tariff(), "{1}{W}");
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Tariff");
    }

    @Test
    @DisplayName("Mana abilities can be used to pay during resolution")
    void availableManaAbilitiesPreventAutomaticSacrifice() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        addCreatureReady(player2, new LlanowarElves());
        addCreatureReady(player2, new LlanowarElves());
        harness.castFromHand(player1, new Tariff(), "{1}{W}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @DisplayName("All sacrifice decisions precede the simultaneous sacrifices")
    void sacrificesWaitForEveryPlayersDecision() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GiantSpider());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player2, ManaColor.GREEN, 4);
        harness.castFromHand(player1, new Tariff(), "{1}{W}");
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");

        harness.handleMayAbilityChosen(player2, false);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Giant Spider");
        harness.assertInGraveyard(player1, "Tariff");
    }

    @Test
    @DisplayName("Having enough mana of the wrong color does not pay the mana cost")
    void wrongColoredManaCannotPay() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.castFromHand(player1, new Tariff(), "{1}{W}");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A tied creature can be chosen and paid for")
    void paysForChosenTiedCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent chosen = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.castFromHand(player1, new Tariff(), "{1}{W}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player2, chosen.getId());
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(2);
        harness.assertNotInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        harness.assertInGraveyard(player1, "Tariff");
    }

    @Test
    @DisplayName("A creature with a zero mana cost can be kept without mana")
    void zeroManaCostCanBePaid() {
        harness.addToBattlefield(player2, new Ornithopter());
        harness.castFromHand(player1, new Tariff(), "{1}{W}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        harness.assertOnBattlefield(player2, "Ornithopter");
        harness.assertNotInGraveyard(player2, "Ornithopter");
    }

    @Test
    @DisplayName("A player may decline to pay even a zero mana cost")
    void zeroManaCostCanBeDeclined() {
        harness.addToBattlefield(player2, new Ornithopter());
        harness.castFromHand(player1, new Tariff(), "{1}{W}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        harness.assertNotOnBattlefield(player2, "Ornithopter");
        harness.assertInGraveyard(player2, "Ornithopter");
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, GravebaneZombie.class, CrawWurm.class, WrathOfGod.class})
    @DisplayName("Without a prompt, the Zombie's death replacement is asked before any creature is sacrificed")
    void asksForTheDeathReplacementBeforeAnyCreatureIsSacrificed() {
        Card filler = new WrathOfGod();
        harness.setLibrary(player2, List.of(filler));
        harness.addToBattlefield(player1, new KalitasTraitorOfGhet());
        harness.addToBattlefield(player1, new CrawWurm());
        Permanent zombie = harness.addToBattlefieldAndReturn(player2, new GravebaneZombie());
        harness.castFromHand(player1, new Tariff(), "{1}{W}");

        harness.passBothPriorities();

        assertDeathReplacementAskedWhileTheZombieStays();
        harness.assertOnBattlefield(player1, "Craw Wurm");

        harness.handleListChoice(player2, LIBRARY);

        assertZombieOnTopOfLibraryWithoutKalitasToken(zombie, filler);
        harness.assertInGraveyard(player1, "Craw Wurm");
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, GravebaneZombie.class, WrathOfGod.class})
    @DisplayName("After paying for Kalitas, the Zombie's death replacement is asked before it is sacrificed and nothing is paid again")
    void paidAnswerAsksForTheDeathReplacementBeforeTheZombieIsSacrificed() {
        Card filler = new WrathOfGod();
        harness.setLibrary(player2, List.of(filler));
        harness.addToBattlefield(player1, new KalitasTraitorOfGhet());
        Permanent zombie = harness.addToBattlefieldAndReturn(player2, new GravebaneZombie());
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castFromHand(player1, new Tariff(), "{1}{W}");
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);

        assertDeathReplacementAskedWhileTheZombieStays();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();

        harness.handleListChoice(player2, LIBRARY);

        assertZombieOnTopOfLibraryWithoutKalitasToken(zombie, filler);
        harness.assertOnBattlefield(player1, "Kalitas, Traitor of Ghet");
    }

    @Test
    @CardUsed({KalitasTraitorOfGhet.class, GravebaneZombie.class, CrawWurm.class, WrathOfGod.class})
    @DisplayName("Choosing the Zombie on a tie asks for its death replacement before any creature is sacrificed")
    void tieBreakAsksForTheDeathReplacementBeforeAnyCreatureIsSacrificed() {
        Card filler = new WrathOfGod();
        harness.setLibrary(player2, List.of(filler));
        harness.addToBattlefield(player1, new KalitasTraitorOfGhet());
        harness.addToBattlefield(player1, new CrawWurm());
        Permanent zombie = harness.addToBattlefieldAndReturn(player2, new GravebaneZombie());
        harness.addToBattlefield(player2, new GiantSpider());
        harness.castFromHand(player1, new Tariff(), "{1}{W}");
        harness.passBothPriorities();

        harness.handlePermanentChosen(player2, zombie.getId());

        assertDeathReplacementAskedWhileTheZombieStays();
        harness.assertOnBattlefield(player1, "Craw Wurm");

        harness.handleListChoice(player2, LIBRARY);

        assertZombieOnTopOfLibraryWithoutKalitasToken(zombie, filler);
        harness.assertInGraveyard(player1, "Craw Wurm");
        harness.assertOnBattlefield(player2, "Giant Spider");
    }

    private static final String LIBRARY = "Put it into its owner's library";

    private void assertDeathReplacementAskedWhileTheZombieStays() {
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(LIBRARY, "Kalitas, Traitor of Ghet");
        harness.assertOnBattlefield(player2, "Gravebane Zombie");
        assertThat(gd.gameLog).filteredOn(entry -> entry.plainText().contains("is sacrificed"))
                .isEmpty();
    }

    private void assertZombieOnTopOfLibraryWithoutKalitasToken(Permanent zombie, Card filler) {
        harness.assertNotOnBattlefield(player2, "Gravebane Zombie");
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(zombie.getCard(), filler);
        assertThat(gd.gameLog).filteredOn(entry -> entry.plainText().contains("Gravebane Zombie is sacrificed"))
                .hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(permanent -> permanent.getCard().getName())
                .doesNotContain("Zombie");
        harness.assertInGraveyard(player1, "Tariff");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
