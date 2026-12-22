package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.w.WoodlandDruid;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AboshansDesire.class, Afflict.class,WoodlandDruid.class, Plains.class})
class AboshansDesireTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature has flying")
    void enchantedCreatureHasFlying() {
        Permanent creature = addCreatureReady(player1, new WoodlandDruid());
        attachAura(player1, creature);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Enchanted creature does not have shroud below threshold")
    void noShroudBelowThreshold() {
        Permanent creature = addCreatureReady(player1, new WoodlandDruid());
        attachAura(player1, creature);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.SHROUD)).isFalse();
    }

    @Test
    @DisplayName("Enchanted creature has shroud at threshold")
    void shroudAtThreshold() {
        harness.setGraveyard(player1, graveyardWithSevenCards());
        Permanent creature = addCreatureReady(player1, new WoodlandDruid());
        attachAura(player1, creature);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.SHROUD)).isTrue();
    }

    @Test
    @DisplayName("Opponent graveyard does not enable threshold")
    void opponentGraveyardDoesNotEnableThreshold() {
        harness.setGraveyard(player2, graveyardWithSevenCards());
        Permanent creature = addCreatureReady(player1, new WoodlandDruid());
        attachAura(player1, creature);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.SHROUD)).isFalse();
    }

    @Test
    @DisplayName("Threshold uses the Aura controller's graveyard")
    void thresholdUsesAuraControllerGraveyard() {
        harness.setGraveyard(player1, graveyardWithSevenCards());
        Permanent creature = addCreatureReady(player2, new WoodlandDruid());
        attachAura(player1, creature);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.SHROUD)).isTrue();
    }

    @Test
    @DisplayName("Shroud ends when the Aura controller's graveyard drops below threshold")
    void shroudEndsBelowThreshold() {
        harness.setGraveyard(player1, graveyardWithSevenCards());
        Permanent creature = addCreatureReady(player1, new WoodlandDruid());
        attachAura(player1, creature);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.SHROUD)).isTrue();

        harness.setGraveyard(player1, graveyardWithSevenCards().subList(0, 6));

        assertThat(gqs.hasKeyword(gd, creature, Keyword.SHROUD)).isFalse();
    }

    @Test
    @DisplayName("Aboshan's Desire can target only a creature")
    void cannotTargetNonCreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Plains());
        harness.setHand(player1, List.of(new AboshansDesire()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Shroud begins immediately when the graveyard reaches seven cards")
    void shroudBeginsAtThreshold() {
        harness.setGraveyard(player1, graveyardWithSevenCards().subList(0, 6));
        Permanent creature = addCreatureReady(player1, new WoodlandDruid());
        attachAura(player1, creature);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.SHROUD)).isFalse();
        harness.setGraveyard(player1, graveyardWithSevenCards());

        assertThat(gqs.hasKeyword(gd, creature, Keyword.SHROUD)).isTrue();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Casting at threshold attaches the Aura before granting shroud")
    void castingAtThreshold() {
        harness.setGraveyard(player1, graveyardWithSevenCards());
        Permanent creature = addCreatureReady(player2, new WoodlandDruid());
        harness.setHand(player1, List.of(new AboshansDesire()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Aboshan's Desire").getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.SHROUD)).isTrue();
    }

    @Test
    @DisplayName("Shroud prevents the Aura controller from targeting the enchanted creature")
    void shroudPreventsAnotherAura() {
        harness.setGraveyard(player1, graveyardWithSevenCards());
        Permanent creature = addCreatureReady(player1, new WoodlandDruid());
        attachAura(player1, creature);
        harness.setHand(player1, List.of(new AboshansDesire()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Reaching threshold in response makes an opponent's spell on the stack do nothing")
    void gainingShroudMakesSpellOnStackIllegal() {
        harness.setGraveyard(player1, graveyardWithSevenCards().subList(0, 6));
        Permanent creature = addCreatureReady(player1, new WoodlandDruid());
        attachAura(player1, creature);
        harness.setHand(player2, List.of(new Afflict()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        int toughness = gqs.getEffectiveToughness(gd, creature);

        harness.castInstant(player2, 0, creature.getId());
        harness.setGraveyard(player1, graveyardWithSevenCards());
        harness.passBothPriorities();

        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(toughness);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        harness.assertInGraveyard(player2, "Afflict");
        harness.assertOnBattlefield(player1, "Aboshan's Desire");
    }

    @Test
    @DisplayName("Only the enchanted creature gains flying and shroud, and it loses both when the Aura leaves")
    void keywordsFollowTheAura() {
        harness.setGraveyard(player1, graveyardWithSevenCards());
        Permanent creature = addCreatureReady(player1, new WoodlandDruid());
        Permanent other = addCreatureReady(player1, new WoodlandDruid());
        attachAura(player1, creature);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.SHROUD)).isTrue();
        assertThat(gqs.hasKeyword(gd, other, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, other, Keyword.SHROUD)).isFalse();

        gd.playerBattlefields.get(player1.getId()).remove(findPermanent(player1, "Aboshan's Desire"));

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.SHROUD)).isFalse();
    }

    private void attachAura(Player controller, Permanent creature) {
        Permanent aura = harness.addToBattlefieldAndReturn(controller, new AboshansDesire());
        aura.setAttachedTo(creature.getId());
    }

    private List<Card> graveyardWithSevenCards() {
        return List.of(
                new WoodlandDruid(), new WoodlandDruid(), new WoodlandDruid(), new WoodlandDruid(),
                new WoodlandDruid(), new WoodlandDruid(), new WoodlandDruid());
    }
}
