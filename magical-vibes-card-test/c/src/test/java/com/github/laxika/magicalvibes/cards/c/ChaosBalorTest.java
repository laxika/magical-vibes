package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.ShivanHellkite;
import com.github.laxika.magicalvibes.cards.v.VexyrIchTekiksHeir;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ChaosBalor.class, Forest.class, GrizzlyBears.class, ShivanHellkite.class})
class ChaosBalorTest extends BaseCardTest {

    private static final String DISCARD_MODE =
            "Target player discards all the cards in their hand, then seeks that many nonland cards.";
    private static final String DAMAGE_AND_TREASURE_MODE =
            "Chaos Balor deals 2 damage to target player and they create two Treasure tokens.";
    private static final String CREATURE_MODE =
            "Chaos Balor deals 2 damage to each creature target player controls. Those creatures perpetually get +2/+0.";

    @Test
    @DisplayName("The discard and damage modes act on their two different target players")
    void discardAndDamageModesTargetDifferentPlayers() {
        Card discarded = new Forest();
        Card sought = new GrizzlyBears();
        harness.setHand(player1, List.of(discarded));
        harness.setLibrary(player1, List.of(new Forest(), sought));

        attackWithBalor();
        chooseModes(DISCARD_MODE, DAMAGE_AND_TREASURE_MODE);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.passUntil(player1, TurnStep.POSTCOMBAT_MAIN);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(gd.playerHands.get(player1.getId())).contains(sought);
        harness.assertLife(player2, 14);
        assertThat(findPermanents(player2, "Treasure")).hasSize(2);
    }

    @Test
    @DisplayName("The creature mode deals damage to those creatures and perpetually boosts them")
    void creatureModeDealsDamageAndPerpetuallyBoostsThoseCreatures() {
        Permanent creature = addCreatureReady(player2, new ShivanHellkite());

        attackWithBalor();
        chooseModes(DISCARD_MODE, CREATURE_MODE);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(creature.getMarkedDamage()).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(5);
    }

    @Test
    @DisplayName("The death trigger offers the same two-mode choice")
    void deathTriggerUsesTheSameTwoModeChoice() {
        ChaosBalor card = new ChaosBalor();
        card.setToughness(1);
        Permanent balor = addCreatureReady(player1, card);
        balor.setMarkedDamage(1);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
    }

    @Test
    @DisplayName("Two modes cannot target the same player")
    void twoModesCannotTargetTheSamePlayer() {
        attackWithBalor();
        chooseModes(DISCARD_MODE, DAMAGE_AND_TREASURE_MODE);
        harness.handlePermanentChosen(player1, player1.getId());

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, player1.getId()))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("The death trigger resolves its damage and creature modes without the source on the battlefield")
    void deathTriggerResolvesDamageAndCreatureModesWithoutTheSourceOnBattlefield() {
        Permanent creature = addCreatureReady(player2, new ShivanHellkite());
        Permanent balor = addCreatureReady(player1, new ChaosBalor());
        balor.setMarkedDamage(5);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        chooseModes(DAMAGE_AND_TREASURE_MODE, CREATURE_MODE);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Chaos Balor");
        harness.assertNotOnBattlefield(player1, "Chaos Balor");
        harness.assertLife(player1, 18);
        assertThat(findPermanents(player1, "Treasure")).hasSize(2);
        assertThat(creature.getMarkedDamage()).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(7);
    }

    @Test
    @DisplayName("The seek takes only the nonland cards there are and leaves the lands in order")
    void seekTakesOnlyAvailableNonlandsAndLeavesLandsInOrder() {
        Card firstDiscarded = new Forest();
        Card secondDiscarded = new Forest();
        Card firstLand = new Forest();
        Card secondLand = new Forest();
        Card sought = new GrizzlyBears();
        harness.setHand(player1, List.of(firstDiscarded, secondDiscarded));
        harness.setLibrary(player1, List.of(firstLand, sought, secondLand));

        attackWithBalor();
        chooseModes(DISCARD_MODE, DAMAGE_AND_TREASURE_MODE);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(sought);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(firstDiscarded, secondDiscarded);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(firstLand, secondLand);
    }

    @Test
    @DisplayName("A lethally damaged creature keeps its perpetual boost in the graveyard and when returned")
    void lethallyDamagedCreatureKeepsPerpetualBoostInGraveyardAndWhenReturned() {
        addCreatureReady(player2, new GrizzlyBears());

        attackWithBalor();
        chooseModes(DISCARD_MODE, CREATURE_MODE);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        Card deadCreature = gd.playerGraveyards.get(player2.getId()).stream()
                .filter(card -> card.getName().equals("Grizzly Bears")).findFirst().orElseThrow();
        gd.playerGraveyards.get(player2.getId()).remove(deadCreature);
        Permanent returned = addCreatureReady(player2, deadCreature);
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, returned)).isEqualTo(2);
    }
    private void chooseModes(String first, String second) {
        harness.handleListChoice(player1, first);
        harness.handleListChoice(player1, second);
    }

    @Test
    @CardUsed({VexyrIchTekiksHeir.class})
    @DisplayName("The discard mode's seek is a seek: it triggers the seeker's \"whenever you seek\" abilities")
    void discardModeSeekTriggersSeekAbilities() {
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        attackWithBalor();
        harness.addToBattlefield(player1, new VexyrIchTekiksHeir());
        chooseModes(DISCARD_MODE, DAMAGE_AND_TREASURE_MODE);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(findPermanents(player1, "Phyrexian Golem")).hasSize(1);
    }

    private void attackWithBalor() {
        addCreatureReady(player1, new ChaosBalor());
        declareAttackers(List.of(0));
    }

    @Test
    @DisplayName("The log doesn't name the sought cards")
    void logNamesNoSoughtCard() {
        harness.setHand(player1, List.of(new Forest()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        attackWithBalor();
        chooseModes(DISCARD_MODE, DAMAGE_AND_TREASURE_MODE);
        harness.handlePermanentChosen(player1, player1.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.gameLog).noneMatch(line -> line.plainText().contains("Grizzly Bears"));
        assertThat(gd.gameLog).anyMatch(line -> line.plainText().equals("Alice seeks 1 card."));
    }
}
