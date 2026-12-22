package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CeruleanWisps;
import com.github.laxika.magicalvibes.cards.c.ChandraPyromaster;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.cards.m.Megrim;
import com.github.laxika.magicalvibes.cards.m.MindRot;
import com.github.laxika.magicalvibes.cards.m.MoggFanatic;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvacynGuardianAngel.class, RuneclawBear.class, LightningStrike.class, ChandraPyromaster.class,
        Megrim.class, MindRot.class, CeruleanWisps.class, ProdigalPyromancer.class, MoggFanatic.class})
class AvacynGuardianAngelTest extends BaseCardTest {

    @Test
    @DisplayName("First ability prevents damage from a source of the chosen color to another creature")
    void firstAbilityPreventsDamageFromChosenColorToAnotherCreature() {
        Permanent avacyn = addAvacyn();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new RuneclawBear());
        addManaForFirstAbility();

        harness.activateAbility(player1, battlefieldIndex(avacyn), 0, null, target.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, "RED");

        harness.setHand(player2, List.of(new LightningStrike()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, target.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("First ability doesn't prevent damage from a source of another color")
    void firstAbilityDoesNotPreventDamageFromOtherColors() {
        Permanent avacyn = addAvacyn();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new RuneclawBear());
        addManaForFirstAbility();

        harness.activateAbility(player1, battlefieldIndex(avacyn), 0, null, target.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "GREEN");

        harness.setHand(player2, List.of(new LightningStrike()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, target.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
    }

    @Test
    @DisplayName("Second ability prevents damage from a source of the chosen color to a planeswalker")
    void secondAbilityPreventsDamageToAPlaneswalker() {
        Permanent avacyn = addAvacyn();
        Permanent chandra = harness.addToBattlefieldAndReturn(player1, new ChandraPyromaster());
        chandra.setCounterCount(CounterType.LOYALTY, 5);
        addManaForSecondAbility();

        harness.activateAbility(player1, battlefieldIndex(avacyn), 1, null, chandra.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        harness.setHand(player2, List.of(new LightningStrike()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, chandra.getId());

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
    }

    @Test
    @DisplayName("Second ability prevents damage from triggered abilities of a permanent of the chosen color")
    void secondAbilityPreventsDamageFromDiscardTriggersOfChosenColor() {
        Permanent avacyn = addAvacyn();
        harness.addToBattlefield(player1, new Megrim());
        harness.setLife(player2, 20);
        addManaForSecondAbility();
        harness.activateAbility(player1, battlefieldIndex(avacyn), 1, null, player2.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLACK");

        harness.setHand(player2, List.of(new RuneclawBear(), new RuneclawBear()));
        harness.setHand(player1, List.of(new MindRot()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
        harness.handleCardChosen(player2, 0);
        harness.handleCardChosen(player2, 0);

        harness.assertLife(player2, 20);
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Second ability prevents every damage event to the targeted opponent but none to the other player")
    void secondAbilityProtectsOpponentFromMultipleDamageEventsButNotOtherPlayer() {
        Permanent avacyn = addAvacyn();
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addManaForSecondAbility();

        harness.activateAbility(player1, battlefieldIndex(avacyn), 1, null, player2.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        harness.setHand(player1, List.of(new LightningStrike(), new LightningStrike(), new LightningStrike()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.assertLife(player2, 20);
        harness.castAndResolveInstant(player1, 0, player1.getId());
        harness.assertLife(player1, 17);
    }

    @Test
    @DisplayName("Second ability doesn't prevent damage to the player from a source of another color")
    void secondAbilityDoesNotPreventPlayerDamageFromOtherColors() {
        Permanent avacyn = addAvacyn();
        harness.setLife(player1, 20);
        addManaForSecondAbility();
        harness.activateAbility(player1, battlefieldIndex(avacyn), 1, null, player1.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "GREEN");

        harness.setHand(player2, List.of(new LightningStrike()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, player1.getId());
        harness.assertLife(player1, 17);
    }

    @Test
    @DisplayName("First ability can't target Avacyn herself")
    void firstAbilityCannotTargetAvacynItself() {
        Permanent avacyn = addAvacyn();
        addManaForFirstAbility();
        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(avacyn), 0, null, avacyn.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("First ability can't target a player")
    void firstAbilityCannotTargetPlayer() {
        Permanent avacyn = addAvacyn();
        addManaForFirstAbility();
        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(avacyn), 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Second ability can't target a creature that isn't a planeswalker")
    void secondAbilityCannotTargetOrdinaryCreature() {
        Permanent avacyn = addAvacyn();
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new RuneclawBear());
        addManaForSecondAbility();
        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(avacyn), 1, null, bear.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The prevention for a creature ends at end of turn")
    void creatureProtectionExpiresAtEndOfTurn() {
        Permanent avacyn = addAvacyn();
        Permanent bear = harness.addToBattlefieldAndReturn(player2, new RuneclawBear());
        addManaForFirstAbility();
        harness.activateAbility(player1, battlefieldIndex(avacyn), 0, null, bear.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.setHand(player2, List.of(new LightningStrike()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player2, 0, bear.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bear);
    }

    @Test
    @DisplayName("Only the five colors can be chosen as the ability resolves")
    void onlyTheFiveColorsAreOffered() {
        Permanent avacyn = addAvacyn();
        addManaForSecondAbility();

        harness.activateAbility(player1, battlefieldIndex(avacyn), 1, null, player1.getId());
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();

        PendingInteraction.ColorChoice choice = (PendingInteraction.ColorChoice) gd.interaction.activeInteraction();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.keys()).containsExactlyInAnyOrder("WHITE", "BLUE", "BLACK", "RED", "GREEN");
    }

    @Test
    @DisplayName("Second ability prevents combat damage from creatures of the chosen color only")
    void secondAbilityPreventsCombatDamageFromChosenColorOnly() {
        Permanent avacyn = addAvacyn();
        Permanent bear = addCreatureReady(player1, new RuneclawBear());
        harness.setLife(player2, 20);
        addManaForSecondAbility();
        harness.activateAbility(player1, battlefieldIndex(avacyn), 1, null, player2.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "WHITE");

        declareAttackers(List.of(battlefieldIndex(avacyn), battlefieldIndex(bear)));
        resolveCombat();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Prevents damage to a player from a permanent that became the chosen color after the ability resolved")
    void preventsPlayerDamageFromSourceThatBecameChosenColor() {
        Permanent avacyn = addAvacyn();
        Permanent pyromancer = addCreatureReady(player2, new ProdigalPyromancer());
        harness.setLife(player1, 20);
        addManaForSecondAbility();
        harness.activateAbility(player1, battlefieldIndex(avacyn), 1, null, player1.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");
        makeBlue(pyromancer);

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        assertThat(pyromancer.isTapped()).isTrue();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Prevents damage to a creature from a permanent that became the chosen color after the ability resolved")
    void preventsCreatureDamageFromSourceThatBecameChosenColor() {
        Permanent avacyn = addAvacyn();
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new RuneclawBear());
        Permanent pyromancer = addCreatureReady(player2, new ProdigalPyromancer());
        addManaForFirstAbility();
        harness.activateAbility(player1, battlefieldIndex(avacyn), 0, null, bear.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");
        makeBlue(pyromancer);

        harness.activateAbility(player2, 0, null, bear.getId());
        harness.passBothPriorities();

        assertThat(pyromancer.isTapped()).isTrue();
        assertThat(bear.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Prevents damage to a player from a sacrificed source that was the chosen color as it last existed")
    void preventsPlayerDamageFromSacrificedSourceThatWasChosenColor() {
        Permanent avacyn = addAvacyn();
        Permanent fanatic = addCreatureReady(player2, new MoggFanatic());
        harness.setLife(player1, 20);
        addManaForSecondAbility();
        harness.activateAbility(player1, battlefieldIndex(avacyn), 1, null, player1.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "BLUE");
        makeBlue(fanatic);

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Mogg Fanatic");
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
    }

    private void makeBlue(Permanent creature) {
        harness.setHand(player2, List.of(new CeruleanWisps()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player2, 0, creature.getId());
    }

    private Permanent addAvacyn() {
        Permanent avacyn = harness.addToBattlefieldAndReturn(player1, new AvacynGuardianAngel());
        avacyn.setSummoningSick(false);
        harness.forceActivePlayer(player1);
        harness.forceStep(com.github.laxika.magicalvibes.model.TurnStep.PRECOMBAT_MAIN);
        return avacyn;
    }

    private int battlefieldIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }

    private void addManaForFirstAbility() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
    }

    private void addManaForSecondAbility() {
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.WHITE, 2);
    }

}
