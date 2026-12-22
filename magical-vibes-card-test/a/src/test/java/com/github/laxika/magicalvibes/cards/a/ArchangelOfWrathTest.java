package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CleavingSkyrider;
import com.github.laxika.magicalvibes.cards.d.DoubleMajor;
import com.github.laxika.magicalvibes.cards.e.ErtaisTrickery;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArchangelOfWrath.class, CleavingSkyrider.class, DoubleMajor.class, ErtaisTrickery.class})
class ArchangelOfWrathTest extends BaseCardTest {

    @Test
    @DisplayName("Without either kicker, it deals no damage")
    void noKicker() {
        harness.setHand(player1, List.of(new ArchangelOfWrath()));
        addMana();

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Black kicker deals 2 damage")
    void blackKickerDealsDamage() {
        harness.setHand(player1, List.of(new ArchangelOfWrath()));
        addMana(ManaColor.BLACK);

        harness.castKickedCreature(player1, 0, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Red kicker deals 2 damage")
    void redKickerDealsDamage() {
        harness.setHand(player1, List.of(new ArchangelOfWrath()));
        addMana(ManaColor.RED);

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{R}"));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Both kicker costs deal 2 damage each")
    void bothKickersDealFourDamage() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new CleavingSkyrider());
        harness.setHand(player1, List.of(new ArchangelOfWrath()));
        addMana(ManaColor.BLACK, ManaColor.RED);

        castWithAdditionalCosts(List.of("{R}"));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player1, creature.getId());
        resolveAllTriggers();

        harness.assertLife(player2, 18);
        harness.assertNotOnBattlefield(player2, "Cleaving Skyrider");
        harness.assertInGraveyard(player2, "Cleaving Skyrider");
    }

    @Test
    @DisplayName("Damage from the black kicker ability gains life through lifelink")
    void blackKickerDamageGainsLife() {
        harness.setHand(player1, List.of(new ArchangelOfWrath()));
        addMana(ManaColor.BLACK);

        harness.castKickedCreature(player1, 0, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Damage from the red kicker ability gains life through lifelink")
    void redKickerDamageGainsLife() {
        harness.setHand(player1, List.of(new ArchangelOfWrath()));
        addMana(ManaColor.RED);

        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{R}"));
        resolveAllTriggers();
        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Kicked twice, two separate abilities trigger and resolve one at a time")
    void bothKickersCreateSeparateTriggeredAbilities() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new CleavingSkyrider());
        harness.setHand(player1, List.of(new ArchangelOfWrath()));
        addMana(ManaColor.BLACK, ManaColor.RED);

        castWithAdditionalCosts(List.of("{R}"));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, creature.getId());
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
        harness.assertLife(player1, 22);
        resolveAllTriggers();

        harness.assertLife(player1, 24);
        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player2, "Cleaving Skyrider");
    }

    @Test
    @DisplayName("Kicked twice, both abilities can target the same player")
    void bothKickersCanTargetTheSamePlayer() {
        harness.setHand(player1, List.of(new ArchangelOfWrath()));
        addMana(ManaColor.BLACK, ManaColor.RED);

        castWithAdditionalCosts(List.of("{R}"));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 24);
        harness.assertLife(player2, 16);
    }

    @Test
    @DisplayName("The second ability gains no life if its creature target has already died")
    void secondTriggerDoesNotGainLifeIfItsCreatureTargetHasAlreadyDied() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new CleavingSkyrider());
        harness.setHand(player1, List.of(new ArchangelOfWrath()));
        addMana(ManaColor.BLACK, ManaColor.RED);

        castWithAdditionalCosts(List.of("{R}"));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, creature.getId());
        harness.handlePermanentChosen(player1, creature.getId());
        resolveAllTriggers();

        harness.assertLife(player1, 22);
        harness.assertInGraveyard(player2, "Cleaving Skyrider");
    }

    @Test
    @DisplayName("The target is chosen as the ability triggers and can be the Archangel itself")
    void blackKickerTargetCanBeChosenAfterTheAngelEnters() {
        harness.setHand(player1, List.of(new ArchangelOfWrath()));
        addMana(ManaColor.BLACK);

        harness.castKickedCreature(player1, 0);
        harness.passBothPriorities();
        UUID angelId = harness.getPermanentId(player1, "Archangel of Wrath");
        harness.handlePermanentChosen(player1, angelId);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()).getFirst().getMarkedDamage()).isEqualTo(2);
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("The red kicker cost cannot be paid twice")
    void redKickerCannotBePaidTwice() {
        harness.setHand(player1, List.of(new ArchangelOfWrath()));
        addMana(ManaColor.RED, ManaColor.RED);

        assertThatThrownBy(() -> harness.castCreatureWithRepeatedCosts(
                player1, 0, List.of("{R}", "{R}")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Paying only the red kicker makes it a kicked spell that Ertai's Trickery counters")
    void redKickerAloneCountsAsKickedSpell() {
        ArchangelOfWrath angel = new ArchangelOfWrath();
        harness.setHand(player1, List.of(angel));
        addMana(ManaColor.RED);
        harness.castCreatureWithRepeatedCosts(player1, 0, List.of("{R}"));
        harness.passPriority(player1);

        harness.setHand(player2, List.of(new ErtaisTrickery()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player2, 0, angel.getId());

        harness.assertInGraveyard(player1, "Archangel of Wrath");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A token from a copy of the twice-kicked spell is also kicked twice")
    void copyOfTwiceKickedSpellIsKickedTwice() {
        ArchangelOfWrath angel = new ArchangelOfWrath();
        harness.setHand(player1, List.of(angel, new DoubleMajor()));
        addMana(ManaColor.BLACK, ManaColor.RED);
        castWithAdditionalCosts(List.of("{R}"));

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, angel.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 24);
        harness.assertLife(player2, 16);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Entering without being cast triggers neither ability")
    void enteringWithoutBeingCastDealsNoDamage() {
        harness.enterBattlefieldAndReturn(player1, new ArchangelOfWrath());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player2, 20);
    }

    private void addMana(ManaColor... additionalCosts) {
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 2);
        for (ManaColor color : additionalCosts) {
            harness.addMana(player1, color, 1);
        }
    }

    private void castWithAdditionalCosts(List<String> payments) {
        harness.castKickedCreatureWithRepeatedCosts(player1, 0, null, payments);
    }
}
