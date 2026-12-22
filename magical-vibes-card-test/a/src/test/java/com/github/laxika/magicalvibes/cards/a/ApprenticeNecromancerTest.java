package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Flicker;
import com.github.laxika.magicalvibes.cards.p.PlatedSpider;
import com.github.laxika.magicalvibes.cards.s.Stifle;
import com.github.laxika.magicalvibes.cards.y.YavimayaHollow;
import com.github.laxika.magicalvibes.cards.t.Treachery;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ApprenticeNecromancer.class, PlatedSpider.class, YavimayaHollow.class, Treachery.class, Flicker.class,
        Stifle.class})
class ApprenticeNecromancerTest extends BaseCardTest {

    @Test
    @DisplayName("Reanimates a creature with haste and sacrifices it at the next end step")
    void reanimatesWithHasteAndSacrificesAtNextEndStep() {
        addCreatureReady(player1, new ApprenticeNecromancer());
        Card creature = new PlatedSpider();
        harness.setGraveyard(player1, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, 0, null, creature.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();

        Permanent reanimated = findPermanent(player1, "Plated Spider");
        assertThat(gqs.hasKeyword(gd, reanimated, Keyword.HASTE)).isTrue();
        harness.assertNotInGraveyard(player1, "Plated Spider");
        harness.assertNotOnBattlefield(player1, "Apprentice Necromancer");

        declareAttackers(List.of());
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Plated Spider");
        harness.assertInGraveyard(player1, "Plated Spider");
    }

    @Test
    @DisplayName("Requires a creature card as the graveyard target")
    void rejectsNonCreatureGraveyardTarget() {
        addCreatureReady(player1, new ApprenticeNecromancer());
        Card land = new YavimayaHollow();
        harness.setGraveyard(player1, List.of(land));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, land.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Apprentice Necromancer");
        harness.assertInGraveyard(player1, "Yavimaya Hollow");
    }

    @Test
    @DisplayName("Cannot target a creature card in an opponent's graveyard")
    void rejectsOpponentsGraveyardTarget() {
        addCreatureReady(player1, new ApprenticeNecromancer());
        Card creature = new PlatedSpider();
        harness.setGraveyard(player2, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(
                player1, 0, 0, null, creature.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Apprentice Necromancer");
        harness.assertInGraveyard(player2, "Plated Spider");
    }

    @Test
    @DisplayName("Cannot activate while the Necromancer has summoning sickness")
    void rejectsSummoningSickSource() {
        harness.addToBattlefield(player1, new ApprenticeNecromancer());
        Card creature = new PlatedSpider();
        harness.setGraveyard(player1, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(
                player1, 0, 0, null, creature.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Apprentice Necromancer");
        harness.assertInGraveyard(player1, "Plated Spider");
    }

    @Test
    @DisplayName("Cannot activate without the black mana in its cost")
    void rejectsActivationWithoutBlackMana() {
        addCreatureReady(player1, new ApprenticeNecromancer());
        Card creature = new PlatedSpider();
        harness.setGraveyard(player1, List.of(creature));

        assertThatThrownBy(() -> harness.activateAbility(
                player1, 0, 0, null, creature.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Apprentice Necromancer");
        harness.assertInGraveyard(player1, "Plated Spider");
    }

    @Test
    @DisplayName("Cannot activate while the Necromancer is tapped")
    void rejectsTappedSource() {
        Permanent necromancer = addCreatureReady(player1, new ApprenticeNecromancer());
        necromancer.tap();
        Card creature = new PlatedSpider();
        harness.setGraveyard(player1, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(
                player1, 0, 0, null, creature.getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Apprentice Necromancer");
        harness.assertInGraveyard(player1, "Plated Spider");
    }

    @Test
    @DisplayName("Fizzles if the targeted creature leaves the graveyard before resolution")
    void fizzlesIfTargetLeavesGraveyard() {
        addCreatureReady(player1, new ApprenticeNecromancer());
        Card creature = new PlatedSpider();
        harness.setGraveyard(player1, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, 0, null, creature.getId(), Zone.GRAVEYARD);
        gd.playerGraveyards.get(player1.getId()).remove(creature);
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Plated Spider");
        harness.assertNotOnBattlefield(player1, "Apprentice Necromancer");
        harness.assertInGraveyard(player1, "Apprentice Necromancer");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The delayed sacrifice uses the stack and allows responses")
    void delayedSacrificeAllowsResponses() {
        addCreatureReady(player1, new ApprenticeNecromancer());
        Card creature = new PlatedSpider();
        harness.setGraveyard(player1, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, 0, null, creature.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        declareAttackers(List.of());
        harness.passUntil(TurnStep.END_STEP);

        harness.assertOnBattlefield(player1, "Plated Spider");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Plated Spider");
        harness.assertInGraveyard(player1, "Plated Spider");
    }

    @Test
    @DisplayName("The reanimating player cannot sacrifice a creature now controlled by an opponent")
    void doesNotSacrificeCreatureControlledByOpponent() {
        addCreatureReady(player1, new ApprenticeNecromancer());
        Card creature = new PlatedSpider();
        harness.setGraveyard(player1, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, 0, null, creature.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        Permanent reanimated = findPermanent(player1, "Plated Spider");

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Treachery()));
        harness.addMana(player2, ManaColor.BLUE, 5);
        harness.castEnchantment(player2, 0, reanimated.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Plated Spider");

        declareAttackers(player2, List.of());
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Plated Spider");
        harness.assertNotInGraveyard(player1, "Plated Spider");
    }

    @Test
    @DisplayName("Activating during the end step waits for the following turn's end step")
    void activationDuringEndStepWaitsForNextEndStep() {
        addCreatureReady(player1, new ApprenticeNecromancer());
        Card creature = new PlatedSpider();
        harness.setGraveyard(player1, List.of(creature));
        declareAttackers(List.of());
        harness.passUntil(player1, TurnStep.END_STEP);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, 0, null, creature.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Plated Spider");
        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.assertOnBattlefield(player1, "Plated Spider");
        harness.passUntil(player2, TurnStep.END_STEP);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Plated Spider");
        harness.assertInGraveyard(player1, "Plated Spider");
    }

    @Test
    @DisplayName("The returned creature can attack the turn it returns")
    void returnedCreatureCanAttackThisTurn() {
        reanimatePlatedSpider();

        declareAttackers(List.of(0));
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);

        harness.assertLife(player2, 16);
        harness.assertOnBattlefield(player1, "Plated Spider");
    }

    @Test
    @DisplayName("A creature that left and returned is a new object without haste and is not sacrificed")
    void flickeredCreatureIsNotSacrificed() {
        Permanent reanimated = reanimatePlatedSpider();
        harness.setHand(player1, List.of(new Flicker()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveSorcery(player1, 0, reanimated.getId());

        Permanent flickered = findPermanent(player1, "Plated Spider");
        assertThat(flickered.getId()).isNotEqualTo(reanimated.getId());
        assertThat(gqs.hasKeyword(gd, flickered, Keyword.HASTE)).isFalse();

        declareAttackers(List.of());
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Plated Spider");
        harness.assertNotInGraveyard(player1, "Plated Spider");
    }

    @Test
    @DisplayName("If the delayed sacrifice is countered, the creature stays and keeps haste on later turns")
    void keepsHasteWhenSacrificeIsCountered() {
        Permanent reanimated = reanimatePlatedSpider();
        harness.setHand(player1, List.of(new Stifle()));
        declareAttackers(List.of());
        harness.passUntil(TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, gd.stack.getLast().getTargetableId());
        assertThat(gd.stack).isEmpty();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(reanimated);
        assertThat(gqs.hasKeyword(gd, reanimated, Keyword.HASTE)).isTrue();
    }

    private Permanent reanimatePlatedSpider() {
        addCreatureReady(player1, new ApprenticeNecromancer());
        Card creature = new PlatedSpider();
        harness.setGraveyard(player1, List.of(creature));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, 0, null, creature.getId(), Zone.GRAVEYARD);
        harness.passBothPriorities();
        return findPermanent(player1, "Plated Spider");
    }

    @Test
    @DisplayName("Cannot target itself because targets are chosen before paying the sacrifice cost")
    void cannotTargetItselfBeforeSacrificing() {
        Permanent necromancer = addCreatureReady(player1, new ApprenticeNecromancer());
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(
                player1, 0, 0, null, necromancer.getCard().getId(), Zone.GRAVEYARD))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Apprentice Necromancer");
        harness.assertNotInGraveyard(player1, "Apprentice Necromancer");
        assertThat(necromancer.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }
}
