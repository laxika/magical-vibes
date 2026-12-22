package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.z.ZanarkandAncientMetropolis;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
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

@CardUsed({AetherfluxConduit.class, Divination.class, GrizzlyBears.class, Ornithopter.class, Forest.class})
class AetherfluxConduitTest extends BaseCardTest {

    @Test
    @DisplayName("Casting a spell gives energy equal to the mana spent on it")
    void gainsEnergyEqualToManaSpentOnEachSpell() {
        harness.addToBattlefield(player1, new AetherfluxConduit());
        harness.setHand(player1, List.of(new Divination()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(3);
    }

    @Test
    @DisplayName("An opponent casting a spell gives no energy")
    void opponentsSpellGivesNoEnergy() {
        harness.addToBattlefield(player1, new AetherfluxConduit());
        harness.setHand(player2, List.of(new Divination()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castSorcery(player2, 0, 0);

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
        assertThat(gd.playerEnergyCounters.getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("A spell cast without paying its mana cost gives no energy, whatever its mana value")
    void freeSpellGivesNoEnergy() {
        harness.addToBattlefield(player1, new AetherfluxConduit());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(),
                new Forest(), new Forest(), new Forest()));
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        gd.playerEnergyCounters.put(player1.getId(), 50);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(bears.getId()));
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
    }

    @Test
    @CardUsed({ZanarkandAncientMetropolis.class})
    @DisplayName("A land card with an Adventure in hand may be cast for free as its Adventure (CR 716.3a)")
    void landWithAdventureMayBeCastAsItsAdventure() {
        harness.addToBattlefield(player1, new AetherfluxConduit());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(),
                new Forest(), new Forest(), new Forest()));
        Card zanarkand = new ZanarkandAncientMetropolis();
        harness.setHand(player1, List.of(zanarkand));
        gd.playerEnergyCounters.put(player1.getId(), 50);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Hero")).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(zanarkand);
    }

    @Test
    @DisplayName("Paying fifty energy draws seven cards and offers the spells in hand for free")
    void paysFiftyEnergyDrawsSevenAndOffersFreeSpellsFromHand() {
        Permanent conduit = harness.addToBattlefieldAndReturn(player1, new AetherfluxConduit());
        harness.setLibrary(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(),
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        Ornithopter ornithopter = new Ornithopter();
        harness.setHand(player1, List.of(ornithopter));
        gd.playerEnergyCounters.put(player1.getId(), 50);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .hasSize(8).contains(ornithopter.getId());
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();

        harness.handleMayAbilityChosen(player1, true);
        for (int i = 0; i < 7; i++) {
            harness.handleMayAbilityChosen(player1, false);
        }
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(
                permanent -> permanent.getCard().getId().equals(ornithopter.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(conduit);
    }

    @Test
    @DisplayName("The free spells are cast in the order the caster chooses: a declined card is offered again")
    void castsTheFreeSpellsInTheChosenOrder() {
        harness.addToBattlefield(player1, new AetherfluxConduit());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(),
                new Forest(), new Forest(), new Forest()));
        Ornithopter ornithopter = new Ornithopter();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(ornithopter, bears));
        gd.playerEnergyCounters.put(player1.getId(), 50);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getId().equals(ornithopter.getId())
                        || entry.getCard().getId().equals(bears.getId()))
                .extracting(entry -> entry.getCard().getId())
                .containsExactly(bears.getId(), ornithopter.getId());
        assertThat(gd.playerHands.get(player1.getId())).noneMatch(card -> !card.getName().equals("Forest"));
    }

    @Test
    @DisplayName("Forty-nine energy isn't enough to activate the ability, and none of it is spent")
    void cannotActivateWithFortyNineEnergy() {
        Permanent conduit = harness.addToBattlefieldAndReturn(player1, new AetherfluxConduit());
        gd.playerEnergyCounters.put(player1.getId(), 49);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(49);
        assertThat(conduit.isTapped()).isFalse();
    }

    @Test
    @DisplayName("The ability can't be activated without energy")
    void cannotActivateWithoutFiftyEnergy() {
        Permanent conduit = harness.addToBattlefieldAndReturn(player1, new AetherfluxConduit());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("fifty energy counters");

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(conduit);
    }
}
