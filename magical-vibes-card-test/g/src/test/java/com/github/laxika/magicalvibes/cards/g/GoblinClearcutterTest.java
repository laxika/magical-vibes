package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GoblinClearcutter.class, Forest.class, Mountain.class})
class GoblinClearcutterTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing a Forest adds three mana in the chosen combination of {R} and/or {G}")
    void producesThreeChosenMana() {
        String[][] combos = {{"RED", "RED", "RED"}, {"RED", "RED", "GREEN"}, {"RED", "GREEN", "GREEN"}, {"GREEN", "GREEN", "GREEN"}};
        for (String[] combo : combos) {
            harness = new GameTestHarness();
            player1 = harness.getPlayer1();
            harness.skipMulligan();
            gd = harness.getGameData();

            Permanent clearcutter = addCreatureReady(player1, new GoblinClearcutter());
            harness.addToBattlefield(player1, new Forest());

            harness.activateAbility(player1, 0, 0, null, null);
            harness.handleListChoice(player1, combo[0]);
            harness.handleListChoice(player1, combo[1]);
            harness.handleListChoice(player1, combo[2]);

            long expectedRed = java.util.Arrays.stream(combo).filter("RED"::equals).count();
            assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo((int) expectedRed);
            assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(3 - (int) expectedRed);
            assertThat(gd.stack).isEmpty();
            assertThat(clearcutter.isTapped()).isTrue();
            harness.assertInGraveyard(player1, "Forest");
        }
    }

    @Test
    @DisplayName("Can sacrifice a tapped Forest")
    void canSacrificeTappedForest() {
        addCreatureReady(player1, new GoblinClearcutter());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());
        forest.tap();

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "GREEN");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(3);
        harness.assertInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("Cannot be activated with no Forest to sacrifice")
    void requiresAForest() {
        addCreatureReady(player1, new GoblinClearcutter());
        harness.addToBattlefield(player1, new Mountain());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot use an opponent's Forest to pay the sacrifice cost")
    void requiresControllerControlledForest() {
        Permanent clearcutter = addCreatureReady(player1, new GoblinClearcutter());
        harness.addToBattlefield(player2, new Forest());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(clearcutter.isTapped()).isFalse();
        harness.assertOnBattlefield(player2, "Forest");
    }

    @Test
    @DisplayName("Lets its controller choose which Forest to sacrifice")
    void choosesWhichForestToSacrifice() {
        Permanent clearcutter = addCreatureReady(player1, new GoblinClearcutter());
        Permanent forestToKeep = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent forestToSacrifice = harness.addToBattlefieldAndReturn(player1, new Forest());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handlePermanentChosen(player1, forestToSacrifice.getId());
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "GREEN");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
        assertThat(clearcutter.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(forestToKeep);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(forestToSacrifice);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(forestToSacrifice.getCard());
    }

    @Test
    @DisplayName("Cannot be activated while the Clearcutter is tapped")
    void requiresUntappedClearcutter() {
        Permanent clearcutter = addCreatureReady(player1, new GoblinClearcutter());
        clearcutter.tap();
        harness.addToBattlefield(player1, new Forest());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can sacrifice itself if it is a Forest land")
    void canSacrificeItselfIfItIsAForest() {
        Permanent clearcutter = addCreatureReady(player1, new GoblinClearcutter());
        PermanentGrants.cardType(gd, clearcutter, CardType.LAND);
        PermanentGrants.subtype(gd, clearcutter, CardSubtype.FOREST);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "GREEN");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Goblin Clearcutter");
    }

    @Test
    @DisplayName("Summoning sickness prevents activation without sacrificing the Forest")
    void cannotActivateWhileSummoningSick() {
        Permanent clearcutter = harness.addToBattlefieldAndReturn(player1, new GoblinClearcutter());
        Permanent forest = harness.addToBattlefieldAndReturn(player1, new Forest());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(clearcutter.isTapped()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(clearcutter, forest);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Only red and green may be chosen for each of the three mana")
    void rejectsOtherManaColorsWithoutConsumingAPick() {
        addCreatureReady(player1, new GoblinClearcutter());
        harness.addToBattlefield(player1, new Forest());

        harness.activateAbility(player1, 0, 0, null, null);

        for (String color : new String[]{"WHITE", "BLUE", "BLACK", "COLORLESS"}) {
            assertThatThrownBy(() -> harness.handleListChoice(player1, color))
                    .isInstanceOf(IllegalArgumentException.class);
        }
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();

        harness.handleListChoice(player1, "RED");
        assertThatThrownBy(() -> harness.handleListChoice(player1, "BLUE"))
                .isInstanceOf(IllegalArgumentException.class);
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "RED");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(3);
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Forest");
    }
}
