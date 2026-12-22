package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GetOut;
import com.github.laxika.magicalvibes.cards.u.UnableToScream;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AttackInTheBox.class, GetOut.class, UnableToScream.class})
class AttackInTheBoxTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking offers the optional boost")
    void attackingOffersBoost() {
        Permanent box = addCreatureReady(player1, new AttackInTheBox());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNotNull();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gqs.getEffectivePower(gd, box)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, box)).isEqualTo(4);
    }

    @Test
    @DisplayName("Accepting the boost sacrifices the creature at the next end step")
    void acceptingBoostSacrificesAtNextEndStep() {
        Permanent box = addCreatureReady(player1, new AttackInTheBox());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, this::resolveAllTriggers);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getId().equals(box.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getName().equals("Attack-in-the-Box"));
    }

    @Test
    @DisplayName("Declining the boost leaves the creature alive and unmodified")
    void decliningBoostDoesNothing() {
        Permanent box = addCreatureReady(player1, new AttackInTheBox());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gqs.getEffectivePower(gd, box)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, box)).isEqualTo(4);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, this::resolveAllTriggers);

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getId().equals(box.getId()));
    }

    @Test
    @DisplayName("The boost lasts through combat and sacrifice waits for the end-step trigger to resolve")
    void boostPersistsUntilDelayedSacrificeResolves() {
        Permanent box = addCreatureReady(player1, new AttackInTheBox());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.POSTCOMBAT_MAIN,
                () -> harness.handleMayAbilityChosen(player1, true));
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(box);
        assertThat(gqs.getEffectivePower(gd, box)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, box)).isEqualTo(4);

        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(box);
        assertThat(gqs.getEffectivePower(gd, box)).isEqualTo(6);

        harness.withAutoStop(TurnStep.END_STEP, this::resolveAllTriggers);

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(box);
        harness.assertInGraveyard(player1, "Attack-in-the-Box");
    }

    @Test
    @DisplayName("Only the attacking Box is boosted and scheduled for sacrifice")
    void anotherBoxIsUnaffected() {
        Permanent attacker = addCreatureReady(player1, new AttackInTheBox());
        Permanent otherBox = addCreatureReady(player1, new AttackInTheBox());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.POSTCOMBAT_MAIN,
                () -> harness.handleMayAbilityChosen(player1, true));

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(6);
        assertThat(gqs.getEffectivePower(gd, otherBox)).isEqualTo(2);

        harness.passUntil(TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, this::resolveAllTriggers);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(otherBox).doesNotContain(attacker);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(attacker.getCard());
    }

    @Test
    @DisplayName("An unblocked boosted Box deals 6 combat damage")
    void boostedBoxDealsSixDamage() {
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AttackInTheBox());

        attackAcceptingBoost();

        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("A Box returned to hand and cast again is a new object that isn't sacrificed")
    void recastBoxIsNotSacrificed() {
        Permanent box = addCreatureReady(player1, new AttackInTheBox());
        attackAcceptingBoost();

        harness.setHand(player1, List.of(new GetOut()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.withAutoStop(TurnStep.POSTCOMBAT_MAIN, () -> {
            harness.castModalInstant(player1, 0, 1, List.of(box.getId()));
            harness.passBothPriorities();
            harness.assertInHand(player1, "Attack-in-the-Box");
            harness.addMana(player1, ManaColor.COLORLESS, 3);
            harness.castCreature(player1, 0);
            harness.passBothPriorities();
        });
        harness.assertOnBattlefield(player1, "Attack-in-the-Box");

        harness.passUntil(TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, this::resolveAllTriggers);

        harness.assertOnBattlefield(player1, "Attack-in-the-Box");
    }

    @Test
    @DisplayName("The Box isn't sacrificed if an opponent controls it as the delayed trigger resolves")
    void boxControlledByOpponentIsNotSacrificed() {
        Permanent box = addCreatureReady(player1, new AttackInTheBox());
        attackAcceptingBoost();
        setOwnerAndController(box, player1, player2);

        harness.passUntil(TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, this::resolveAllTriggers);

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(box);
    }

    @Test
    @DisplayName("The Box keeps its boost and is still sacrificed after losing its abilities")
    void losingAbilitiesDoesNotStopBoostOrSacrifice() {
        Permanent box = addCreatureReady(player1, new AttackInTheBox());
        attackAcceptingBoost();

        harness.setHand(player1, List.of(new UnableToScream()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.withAutoStop(TurnStep.POSTCOMBAT_MAIN, () -> {
            harness.castEnchantment(player1, 0, box.getId());
            harness.passBothPriorities();
        });

        assertThat(gqs.getEffectivePower(gd, box)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, box)).isEqualTo(2);

        harness.passUntil(TurnStep.END_STEP);
        harness.withAutoStop(TurnStep.END_STEP, this::resolveAllTriggers);

        harness.assertInGraveyard(player1, "Attack-in-the-Box");
    }

    /** Attacks with player1's first permanent, accepts its boost and moves to the postcombat main phase. */
    private void attackAcceptingBoost() {
        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.withAutoStop(TurnStep.POSTCOMBAT_MAIN,
                () -> harness.handleMayAbilityChosen(player1, true));
        harness.passUntil(TurnStep.POSTCOMBAT_MAIN);
    }
}
