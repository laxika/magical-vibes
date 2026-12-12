package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.s.SteadfastGuard;
import com.github.laxika.magicalvibes.cards.v.Vendetta;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({FerocityOfTheHunt.class, SteadfastGuard.class, Vendetta.class})
class FerocityOfTheHuntTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature gets +1/+0 and has deathtouch")
    void boostsAndGrantsDeathtouch() {
        Permanent creature = addCreatureReady(player1, new SteadfastGuard());
        int basePower = gqs.getEffectivePower(gd, creature);
        int baseToughness = gqs.getEffectiveToughness(gd, creature);

        castFerocity(player1, creature);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(basePower + 1);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(baseToughness);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.DEATHTOUCH)).isTrue();
    }

    @Test
    @DisplayName("When an opponent's enchanted creature dies, it returns tapped under its owner's control")
    void returnsTappedUnderOwnersControl() {
        Permanent creature = addCreatureReady(player2, new SteadfastGuard());
        Card creatureCard = creature.getCard();

        castFerocity(player1, creature);
        killCreature(player1, creature);

        Permanent returned = findPermanent(player2, "Steadfast Guard");
        assertThat(returned.getCard().getId()).isEqualTo(creatureCard.getId());
        assertThat(returned.isTapped()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().getId().equals(creatureCard.getId()));
        assertThat(gd.stolenCreatures).doesNotContainKey(returned.getId());
        harness.assertInGraveyard(player1, "Ferocity of the Hunt");
    }

    @Test
    @DisplayName("When your own enchanted creature dies, it returns tapped under your control")
    void returnsOwnCreatureTapped() {
        Permanent creature = addCreatureReady(player1, new SteadfastGuard());

        castFerocity(player1, creature);
        killCreature(player1, creature);

        Permanent returned = findPermanent(player1, "Steadfast Guard");
        assertThat(returned.getId()).isNotEqualTo(creature.getId());
        assertThat(returned.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Cannot enchant a non-creature permanent")
    void cannotEnchantNonCreature() {
        Permanent nonCreature = new Permanent(new FerocityOfTheHunt());
        gd.playerBattlefields.get(player2.getId()).add(nonCreature);

        harness.setHand(player1, List.of(new FerocityOfTheHunt()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, nonCreature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castFerocity(Player controller, Permanent target) {
        harness.setHand(controller, List.of(new FerocityOfTheHunt()));
        harness.addMana(controller, ManaColor.BLACK, 2);
        harness.castEnchantment(controller, 0, target.getId());
        harness.passBothPriorities();
    }

    private void killCreature(Player caster, Permanent creature) {
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(caster, List.of(new Vendetta()));
        harness.addMana(caster, ManaColor.BLACK, 1);
        harness.castInstant(caster, 0, creature.getId());
        resolveAllTriggers();
    }
}
