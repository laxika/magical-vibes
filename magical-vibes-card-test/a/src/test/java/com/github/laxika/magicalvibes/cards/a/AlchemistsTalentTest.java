package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AlchemistsTalent.class, Blaze.class, Counterspell.class, Shock.class})
class AlchemistsTalentTest extends BaseCardTest {

    @Test
    void entersWithTwoTappedTreasures() {
        harness.setHand(player1, List.of(new AlchemistsTalent()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castEnchantment(player1, 0);
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Treasure")).hasSize(2).allMatch(Permanent::isTapped);
    }

    @Test
    void levelTwoTreasuresProduceTwoMana() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new AlchemistsTalent());
        addTreasureToken(player1);
        levelUpToTwo(talent);

        harness.activateAbility(player1, 1, 1, null, null);
        harness.handleListChoice(player1, "RED");

        assertThat(findPermanents(player1, "Treasure")).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
    }

    @Test
    void levelThreeDealsSpellManaValueDamageWhenTreasureManaWasSpent() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new AlchemistsTalent());
        addTreasureToken(player1);
        levelUpToThree(talent);

        harness.setHand(player1, List.of(new Shock()));
        harness.activateAbility(player1, 1, 1, null, null);
        harness.handleListChoice(player1, "RED");
        assertThat(talent.getClassLevel()).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).getSourceManaTotal(ManaSourceTrait.TREASURE)).isEqualTo(2);
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gd.getLife(player2.getId())).isEqualTo(17);
    }

    @Test
    void levelThreeStillDealsSpellManaValueDamageWhenTheSpellIsCountered() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new AlchemistsTalent());
        addTreasureToken(player1);
        levelUpToThree(talent);
        Shock shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.activateAbility(player1, 1, 1, null, null);
        harness.handleListChoice(player1, "RED");

        harness.castInstant(player1, 0, player2.getId());
        harness.setHand(player2, List.of(new Counterspell()));
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castInstant(player2, 0, shock.getId());
        resolveAllTriggers();

        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shock);
    }

    @Test
    void levelThreeDoesNotTriggerWithoutTreasureMana() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new AlchemistsTalent());
        levelUpToThree(talent);

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Level three damage counts the value chosen for X in the spell's mana value")
    void levelThreeDamageIncludesChosenX() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new AlchemistsTalent());
        addTreasureToken(player1);
        levelUpToThree(talent);
        prepareForSorcery();
        harness.setHand(player1, List.of(new Blaze()));
        harness.activateAbility(player1, 1, 1, null, null);
        harness.handleListChoice(player1, "RED");

        harness.castSorcery(player1, 0, 1, player2.getId());
        resolveAllTriggers();

        // Blaze deals 1 and the Class deals 2, the mana value of {X}{R} with X = 1.
        assertThat(gd.getLife(player2.getId())).isEqualTo(17);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("A level two Class deals no damage when Treasure mana is spent on a spell")
    void levelTwoDoesNotDealDamage() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new AlchemistsTalent());
        addTreasureToken(player1);
        levelUpToTwo(talent);
        harness.setHand(player1, List.of(new Shock()));
        harness.activateAbility(player1, 1, 1, null, null);
        harness.handleListChoice(player1, "RED");

        harness.castInstant(player1, 0, player2.getId());
        resolveAllTriggers();

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("An opponent's spell paid for with Treasure mana does not trigger the level three ability")
    void opponentsTreasureSpellDoesNotTrigger() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new AlchemistsTalent());
        addTreasureToken(player2);
        levelUpToThree(talent);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.activateAbility(player2, 0, 0, null, null);
        harness.handleListChoice(player2, "RED");

        harness.castInstant(player2, 0, player1.getId());
        resolveAllTriggers();

        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Treasures have only their own mana ability while the Class is level one")
    void levelOneDoesNotGrantTheManaAbility() {
        harness.addToBattlefield(player1, new AlchemistsTalent());
        addTreasureToken(player1);
        prepareForSorcery();

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 1, null, null))
                .isInstanceOf(RuntimeException.class);

        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.handleListChoice(player1, "RED");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("Treasures an opponent controls don't gain the two-mana ability")
    void opponentsTreasuresDoNotGainTheManaAbility() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new AlchemistsTalent());
        addTreasureToken(player2);
        levelUpToTwo(talent);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 1, null, null))
                .isInstanceOf(RuntimeException.class);

        assertThat(findPermanents(player2, "Treasure")).hasSize(1);
    }

    @Test
    @DisplayName("The level three ability can't be activated while the Class is level one")
    void cannotSkipLevelTwo() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new AlchemistsTalent());
        prepareForSorcery();
        harness.addMana(player1, ManaColor.RED, 5);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(talent), 1, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(talent.getClassLevel()).isEqualTo(1);
    }

    @Test
    @DisplayName("The level two ability can't be activated again once the Class is level two")
    void cannotRepeatLevelTwo() {
        Permanent talent = harness.addToBattlefieldAndReturn(player1, new AlchemistsTalent());
        levelUpToTwo(talent);
        prepareForSorcery();
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(talent), 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(talent.getClassLevel()).isEqualTo(2);
    }

    private void levelUpToTwo(Permanent talent) {
        prepareForSorcery();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, battlefieldIndex(talent), 0, null, null);
        harness.passBothPriorities();
    }

    private void levelUpToThree(Permanent talent) {
        levelUpToTwo(talent);
        prepareForSorcery();
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, battlefieldIndex(talent), 1, null, null);
        harness.passBothPriorities();
    }

    private void prepareForSorcery() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private int battlefieldIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }

    private void addTreasureToken(Player player) {
        Card treasureCard = new Card();
        treasureCard.setName("Treasure");
        treasureCard.setType(CardType.ARTIFACT);
        treasureCard.setToken(true);
        treasureCard.setSubtypes(List.of(CardSubtype.TREASURE));
        treasureCard.addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new SacrificeSelfCost(), new AwardAnyColorManaEffect()),
                "{T}, Sacrifice this artifact: Add one mana of any color."
        ));
        Permanent treasure = new Permanent(treasureCard);
        treasure.setSummoningSick(false);
        gd.playerBattlefields.get(player.getId()).add(treasure);
    }
}
