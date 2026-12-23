package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.f.FireElemental;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.Shock;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ClashOfElements.class, CentaurCourser.class, FireElemental.class, Forest.class, Shock.class})
class ClashOfElementsTest extends BaseCardTest {

    @Test
    @DisplayName("If the owner puts the permanent on top, Clash of Elements deals 2 damage to them")
    void topDealsTwoDamageToOwner() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new FireElemental());
        harness.setLibrary(player2, List.of(new Shock()));
        castAt(target);
        harness.passBothPriorities();

        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        harness.handleListChoice(player2, "Put it on top");

        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getName)
                .containsExactly("Fire Elemental", "Shock");
        harness.assertNotOnBattlefield(player2, "Fire Elemental");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        harness.assertInGraveyard(player1, "Clash of Elements");
    }

    @Test
    @DisplayName("If the owner declines the top, the permanent goes on the bottom and no damage is dealt")
    void bottomDealsNoDamage() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new CentaurCourser());
        harness.setLibrary(player2, List.of(new Shock()));
        castAt(target);
        harness.passBothPriorities();
        harness.handleListChoice(player2, "Put it on the bottom");

        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getName)
                .containsExactly("Shock", "Centaur Courser");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("The damage goes to the permanent's owner, not its controller")
    void damagesOwnerNotController() {
        FireElemental elemental = new FireElemental();
        elemental.setOwnerId(player2.getId());
        Permanent target = harness.addToBattlefieldAndReturn(player1, elemental);
        harness.setLibrary(player2, List.of(new Shock()));
        castAt(target);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(player2.getId());
        harness.handleListChoice(player2, "Put it on top");

        assertThat(gd.playerDecks.get(player2.getId()).getFirst().getName()).isEqualTo("Fire Elemental");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Cannot target a land")
    void rejectsLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        prepareCast();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castAt(Permanent target) {
        prepareCast();
        harness.castInstant(player1, 0, target.getId());
    }

    private void prepareCast() {
        harness.setHand(player1, List.of(new ClashOfElements()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
    }

    @Test
    @DisplayName("Can't target a spell, only a nonland permanent")
    void cannotTargetASpell() {
        FireElemental creatureSpell = new FireElemental();
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(creatureSpell));
        harness.addMana(player2, ManaColor.RED, 5);
        harness.castCreature(player2, 0);
        harness.passPriority(player2);
        prepareCast();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, creatureSpell.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
