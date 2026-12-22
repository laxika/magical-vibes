package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AvenSmokeweaver;
import com.github.laxika.magicalvibes.cards.d.DwarvenGrunt;
import com.github.laxika.magicalvibes.cards.s.SphereOfLaw;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarbarianRing.class, AvenSmokeweaver.class, DwarvenGrunt.class, SphereOfLaw.class})
class BarbarianRingTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping for mana adds {R} and deals 1 damage to its controller")
    void tapAbilityAddsRedManaAndDealsDamageToController() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new BarbarianRing());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
        harness.assertOnBattlefield(player1, "Barbarian Ring");
    }

    @Test
    @DisplayName("Threshold ability sacrifices the land and deals 2 damage to target player")
    void thresholdAbilityDealsTwoDamageAndSacrificesTheLand() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new BarbarianRing());
        harness.setGraveyard(player1, cards(7));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 1, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        harness.assertNotOnBattlefield(player1, "Barbarian Ring");
        harness.assertInGraveyard(player1, "Barbarian Ring");
    }

    @Test
    @DisplayName("Threshold ability can deal its damage to a creature")
    void thresholdAbilityDealsTwoDamageToTargetCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new DwarvenGrunt());
        harness.addToBattlefield(player1, new BarbarianRing());
        harness.setGraveyard(player1, cards(7));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Dwarven Grunt");
        harness.assertInGraveyard(player1, "Barbarian Ring");
    }

    @Test
    @DisplayName("Threshold ability can't be activated with only six cards in the graveyard")
    void thresholdAbilityCannotBeActivatedWithFewerThanSevenCardsInGraveyard() {
        harness.addToBattlefield(player1, new BarbarianRing());
        harness.setGraveyard(player1, cards(6));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cards in your graveyard");
    }

    @Test
    @DisplayName("Mana ability can't be activated while the land is tapped")
    void manaAbilityCannotBeActivatedWhileTheLandIsTapped() {
        harness.addToBattlefield(player1, new BarbarianRing());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
    }

    @Test
    @DisplayName("Threshold ability's mana and sacrifice are paid on activation, before its damage is dealt")
    void thresholdAbilityPaysCostsBeforeResolving() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new BarbarianRing());
        harness.setGraveyard(player1, cards(7));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 1, null, player2.getId());

        harness.assertNotOnBattlefield(player1, "Barbarian Ring");
        harness.assertInGraveyard(player1, "Barbarian Ring");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        harness.assertLife(player2, 20);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Threshold ability still deals damage if the graveyard is emptied before it resolves")
    void thresholdIsNotCheckedAgainOnResolution() {
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new BarbarianRing());
        harness.setGraveyard(player1, cards(7));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 1, null, player2.getId());
        harness.setGraveyard(player1, List.of());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Cards in an opponent's graveyard don't count toward threshold")
    void opponentsGraveyardDoesNotSatisfyThreshold() {
        harness.addToBattlefield(player1, new BarbarianRing());
        harness.setGraveyard(player1, cards(6));
        harness.setGraveyard(player2, cards(7));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cards in your graveyard");

        harness.assertOnBattlefield(player1, "Barbarian Ring");
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(6);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("Threshold ability can't be activated after tapping the same land for mana")
    void thresholdAbilityCannotUseManaFromTheSameTappedRing() {
        harness.addToBattlefield(player1, new BarbarianRing());
        harness.setGraveyard(player1, cards(7));

        harness.activateAbility(player1, 0, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
        harness.assertOnBattlefield(player1, "Barbarian Ring");
    }

    @Test
    @DisplayName("Threshold ability can't target a noncreature land")
    void thresholdAbilityCannotTargetANoncreatureLand() {
        harness.addToBattlefield(player1, new BarbarianRing());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new BarbarianRing());
        harness.setGraveyard(player1, cards(7));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Barbarian Ring");
        harness.assertOnBattlefield(player2, "Barbarian Ring");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Mana ability resolves immediately without using the stack (CR 605.3b)")
    void manaAbilityDoesNotUseTheStack() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new BarbarianRing());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("Threshold ability can't be activated without {R}, and the land isn't sacrificed")
    void thresholdAbilityRequiresRedMana() {
        harness.addToBattlefield(player1, new BarbarianRing());
        harness.setGraveyard(player1, cards(7));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Barbarian Ring");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Threshold ability can target and damage a creature with protection from red, as the land is colorless")
    void thresholdAbilityDamagesCreatureWithProtectionFromRed() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AvenSmokeweaver());
        harness.addToBattlefield(player1, new BarbarianRing());
        harness.setGraveyard(player1, cards(7));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(2);
        harness.assertOnBattlefield(player2, "Aven Smokeweaver");
    }

    @Test
    @DisplayName("Damage from both abilities isn't prevented as damage from a red source")
    void damageIsNotFromARedSource() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new BarbarianRing());
        harness.addToBattlefield(player1, new BarbarianRing());
        harness.addToBattlefield(player1, new SphereOfLaw());
        harness.addToBattlefield(player2, new SphereOfLaw());
        harness.setGraveyard(player1, cards(7));

        harness.activateAbility(player1, 0, 0, null, null);
        harness.assertLife(player1, 19);

        harness.activateAbility(player1, 1, 1, null, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    private List<Card> cards(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new BarbarianRing());
        }
        return cards;
    }
}
