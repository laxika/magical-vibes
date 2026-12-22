package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.p.Panharmonicon;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AntMansArmy.class, Panharmonicon.class, Unsummon.class})
class AntMansArmyTest extends BaseCardTest {

    private static final String FOOD = "Create a Food token";
    private static final String TREASURE = "Create a Treasure token";

    @Test
    @DisplayName("Choosing Food creates one Food token and no Treasure token")
    void createsFoodTokenWhenChosen() {
        castArmy(player1, FOOD);

        Permanent food = findPermanent(player1, "Food");
        assertThat(food.getCard().getSubtypes()).contains(CardSubtype.FOOD);
        assertThat(countPermanents(player1, "Food")).isEqualTo(1);
        assertThat(countPermanents(player1, "Treasure")).isZero();
    }

    @Test
    @DisplayName("Choosing Treasure creates a Treasure token")
    void createsTreasureTokenWhenChosen() {
        castArmy(player1, TREASURE);

        Permanent treasure = findPermanent(player1, "Treasure");
        assertThat(treasure.getCard().getSubtypes()).contains(CardSubtype.TREASURE);
    }

    @Test
    @DisplayName("The token type is chosen as the enters ability resolves")
    void tokenTypeIsChosenWhenEnterAbilityResolves() {
        harness.castFromHand(player1, new AntMansArmy(), "{2}{G}");
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Food")).isZero();
        assertThat(countPermanents(player1, "Treasure")).isZero();

        harness.passBothPriorities();
        assertThat(countPermanents(player1, "Food")).isZero();
        assertThat(countPermanents(player1, "Treasure")).isZero();
        harness.handleListChoice(player1, TREASURE);

        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
        assertThat(countPermanents(player1, "Food")).isZero();
    }

    @Test
    @DisplayName("The Food token can be sacrificed right away to gain 3 life")
    void foodCanBeSacrificedImmediatelyForThreeLife() {
        castArmy(player1, FOOD);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        int foodIndex = gd.playerBattlefields.get(player1.getId())
                .indexOf(findPermanent(player1, "Food"));

        harness.activateAbility(player1, foodIndex, null, null);

        harness.assertNotOnBattlefield(player1, "Food");
        harness.assertLife(player1, 20);
        harness.passBothPriorities();
        harness.assertLife(player1, 23);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The Treasure token can be sacrificed right away for one mana of a chosen color")
    void treasureCanBeSacrificedImmediatelyForChosenMana() {
        castArmy(player1, TREASURE);
        int treasureIndex = gd.playerBattlefields.get(player1.getId())
                .indexOf(findPermanent(player1, "Treasure"));

        harness.activateAbility(player1, treasureIndex, null, null);
        harness.handleListChoice(player1, ManaColor.BLUE.name());

        harness.assertNotOnBattlefield(player1, "Treasure");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The enters ability still creates a token after Ant-Man's Army leaves the battlefield")
    void createsTokenAfterSourceLeavesBattlefield() {
        harness.castFromHand(player1, new AntMansArmy(), "{2}{G}");
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Ant-Man's Army"));
        harness.assertInHand(player1, "Ant-Man's Army");

        harness.passBothPriorities();
        harness.handleListChoice(player1, FOOD);

        assertThat(countPermanents(player1, "Food")).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("When the enters ability triggers an additional time, each instance chooses its own token")
    void eachAdditionalTriggerChoosesItsOwnToken() {
        harness.addToBattlefield(player1, new Panharmonicon());
        castArmy(player1, FOOD);

        harness.passBothPriorities();
        harness.handleListChoice(player1, TREASURE);

        assertThat(countPermanents(player1, "Food")).isEqualTo(1);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An opponent's Ant-Man's Army makes a token for that opponent only and doesn't trigger yours")
    void opponentsArmyCreatesTokenOnlyForItsController() {
        harness.addToBattlefield(player1, new AntMansArmy());
        harness.forceActivePlayer(player2);
        harness.clearPriorityPassed();

        castArmy(player2, FOOD);

        assertThat(countPermanents(player2, "Food")).isEqualTo(1);
        assertThat(countPermanents(player1, "Food")).isZero();
        assertThat(countPermanents(player1, "Treasure")).isZero();
        assertThat(gd.stack).isEmpty();
    }

    private void castArmy(Player player, String choice) {
        harness.castFromHand(player, new AntMansArmy(), "{2}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleListChoice(player, choice);
    }
}
