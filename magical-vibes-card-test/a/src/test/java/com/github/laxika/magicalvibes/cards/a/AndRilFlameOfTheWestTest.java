package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DwarvenWarriors;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AndRilFlameOfTheWest.class, DwarvenWarriors.class, ArwenMortalQueen.class, AjaniGoldmane.class,
        Unsummon.class})
class AndRilFlameOfTheWestTest extends BaseCardTest {

    @Test
    @DisplayName("Equipped creature gets +3/+1")
    void equippedCreatureGetsPlusThreePlusOne() {
        Permanent anduril = addAnduril();
        Permanent creature = addCreatureReady(player1, new DwarvenWarriors());
        anduril.setAttachedTo(creature.getId());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("A nonlegendary attacker creates two tapped flying Spirits that aren't attacking")
    void attackingWithNonlegendaryCreatureCreatesTappedNonattackingSpirits() {
        Permanent anduril = addAnduril();
        Permanent creature = addCreatureReady(player1, new DwarvenWarriors());
        anduril.setAttachedTo(creature.getId());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            resolveAllTriggers();

            List<Permanent> spirits = findPermanents(player1, "Spirit");
            assertThat(spirits).hasSize(2);
            assertThat(spirits).allSatisfy(spirit -> {
                assertThat(spirit.isTapped()).isTrue();
                assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), spirit.getId())).isFalse();
                assertThat(gqs.getEffectivePower(gd, spirit)).isEqualTo(1);
                assertThat(gqs.getEffectiveToughness(gd, spirit)).isEqualTo(1);
                assertThat(gqs.hasKeyword(gd, spirit, Keyword.FLYING)).isTrue();
            });
        });
    }

    @Test
    @DisplayName("A legendary attacker creates two Spirits that are tapped and attacking")
    void attackingWithLegendaryCreatureCreatesTappedAttackingSpirits() {
        Permanent anduril = addAnduril();
        Permanent creature = addCreatureReady(player1, new ArwenMortalQueen());
        anduril.setAttachedTo(creature.getId());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            resolveAllTriggers();

            List<Permanent> spirits = findPermanents(player1, "Spirit");
            assertThat(spirits).hasSize(2);
            assertThat(spirits).allSatisfy(spirit -> {
                assertThat(spirit.isTapped()).isTrue();
                assertThat(spirit.isAttacking()).isTrue();
                assertThat(spirit.getAttackTarget()).isEqualTo(player2.getId());
            });
        });
    }

    @Test
    @DisplayName("Equip {2} moves the bonus to the new creature")
    void equipPaysTwoManaAndMovesTheBonus() {
        Permanent anduril = addAnduril();
        Permanent first = addCreatureReady(player1, new DwarvenWarriors());
        Permanent second = addCreatureReady(player1, new DwarvenWarriors());
        anduril.setAttachedTo(first.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, second.getId());
        harness.passBothPriorities();

        assertThat(anduril.getAttachedTo()).isEqualTo(second.getId());
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, first)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(2);
    }

    @Test
    @DisplayName("An unequipped attacker creates no Spirits")
    void attackingWithAnUnequippedCreatureDoesNotCreateSpirits() {
        addAnduril();
        addCreatureReady(player1, new DwarvenWarriors());

        declareAttackers(List.of(1));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Spirit")).isEmpty();
    }

    @Test
    @DisplayName("A legendary attacker still creates attacking Spirits after Andúril moves to a nonlegendary creature")
    void legendaryAttackerStillCreatesAttackingSpiritsAfterEquipmentMoves() {
        Permanent anduril = addAnduril();
        Permanent attacker = addCreatureReady(player1, new ArwenMortalQueen());
        Permanent other = addCreatureReady(player1, new DwarvenWarriors());
        anduril.setAttachedTo(attacker.getId());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            assertThat(gd.stack).hasSize(1);
            anduril.setAttachedTo(other.getId());
            resolveAllTriggers();

            assertThat(findPermanents(player1, "Spirit")).hasSize(2).allSatisfy(spirit -> {
                assertThat(spirit.isTapped()).isTrue();
                assertThat(spirit.isAttacking()).isTrue();
            });
        });
    }

    @Test
    @DisplayName("A nonlegendary attacker's Spirits don't attack after Andúril moves to a legendary creature")
    void nonlegendaryAttackerDoesNotCreateAttackingSpiritsAfterEquipmentMovesToLegendaryCreature() {
        Permanent anduril = addAnduril();
        Permanent attacker = addCreatureReady(player1, new DwarvenWarriors());
        Permanent other = addCreatureReady(player1, new ArwenMortalQueen());
        anduril.setAttachedTo(attacker.getId());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            assertThat(gd.stack).hasSize(1);
            anduril.setAttachedTo(other.getId());
            resolveAllTriggers();

            assertThat(findPermanents(player1, "Spirit")).hasSize(2).allSatisfy(spirit -> {
                assertThat(spirit.isTapped()).isTrue();
                assertThat(spirit.isAttacking()).isFalse();
            });
        });
    }

    @Test
    @DisplayName("An opponent's legendary attacker gives Andúril's controller tapped Spirits that aren't attacking")
    void opponentsLegendaryAttackerCreatesTappedNonattackingSpiritsForEquipmentController() {
        Permanent anduril = addAnduril();
        Permanent attacker = addCreatureReady(player2, new ArwenMortalQueen());
        anduril.setAttachedTo(attacker.getId());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(player2, List.of(0));
            resolveAllTriggers();

            assertThat(findPermanents(player2, "Spirit")).isEmpty();
            assertThat(findPermanents(player1, "Spirit")).hasSize(2).allSatisfy(spirit -> {
                assertThat(spirit.isTapped()).isTrue();
                assertThat(spirit.isAttacking()).isFalse();
            });
        });
    }

    @Test
    @DisplayName("Each attacking Spirit can attack a different player or planeswalker")
    void attackingSpiritsChooseTheirAttackTargetsSeparately() {
        Permanent anduril = addAnduril();
        Permanent attacker = addCreatureReady(player1, new ArwenMortalQueen());
        anduril.setAttachedTo(attacker.getId());
        Permanent ajani = harness.addToBattlefieldAndReturn(player2, new AjaniGoldmane());
        ajani.setCounterCount(CounterType.LOYALTY, 4);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            resolveAllTriggers();
            harness.handlePermanentChosen(player1, ajani.getId());
            harness.handlePermanentChosen(player1, player2.getId());

            assertThat(findPermanents(player1, "Spirit"))
                    .allSatisfy(spirit -> assertThat(spirit.isAttacking()).isTrue())
                    .extracting(Permanent::getAttackTarget)
                    .containsExactlyInAnyOrder(ajani.getId(), player2.getId());
        });
    }

    @Test
    @DisplayName("A legendary attacker that left the battlefield still creates attacking Spirits")
    void departedLegendaryAttackerStillCreatesAttackingSpirits() {
        Permanent anduril = addAnduril();
        Permanent attacker = addCreatureReady(player1, new ArwenMortalQueen());
        anduril.setAttachedTo(attacker.getId());
        harness.setHand(player1, List.of(new Unsummon()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.castAndResolveInstant(player1, 0, attacker.getId());
            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(attacker);
            resolveAllTriggers();

            assertThat(findPermanents(player1, "Spirit")).hasSize(2).allSatisfy(spirit -> {
                assertThat(spirit.isTapped()).isTrue();
                assertThat(spirit.isAttacking()).isTrue();
            });
        });
    }

    @Test
    @DisplayName("A departed nonlegendary attacker's Spirits don't attack when Andúril moved to a legendary creature")
    void departedNonlegendaryAttackerIgnoresTheNewLegendaryCreature() {
        Permanent anduril = addAnduril();
        Permanent attacker = addCreatureReady(player1, new DwarvenWarriors());
        Permanent other = addCreatureReady(player1, new ArwenMortalQueen());
        anduril.setAttachedTo(attacker.getId());
        harness.setHand(player1, List.of(new Unsummon()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            anduril.setAttachedTo(other.getId());
            harness.addMana(player1, ManaColor.BLUE, 1);
            harness.castAndResolveInstant(player1, 0, attacker.getId());
            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(attacker);
            resolveAllTriggers();

            assertThat(findPermanents(player1, "Spirit")).hasSize(2).allSatisfy(spirit -> {
                assertThat(spirit.isTapped()).isTrue();
                assertThat(spirit.isAttacking()).isFalse();
            });
        });
    }

    private Permanent addAnduril() {
        return harness.addToBattlefieldAndReturn(player1, new AndRilFlameOfTheWest());
    }
}
