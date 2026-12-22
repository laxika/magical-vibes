package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FatalPush;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.r.RenegadeMap;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AegisAutomaton.class, FatalPush.class, Ornithopter.class, RenegadeMap.class})
class AegisAutomatonTest extends BaseCardTest {

    @Test
    @DisplayName("Activated ability returns another creature you control to its owner's hand")
    void returnsAnotherCreatureYouControl() {
        Permanent automaton = harness.addToBattlefieldAndReturn(player1, new AegisAutomaton());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        addAbilityMana();

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(automaton), 0,
                null, target.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Ornithopter");
        harness.assertInHand(player1, "Ornithopter");
        harness.assertOnBattlefield(player1, "Aegis Automaton");
    }

    @Test
    @DisplayName("Cannot target Aegis Automaton itself")
    void cannotTargetItself() {
        Permanent automaton = harness.addToBattlefieldAndReturn(player1, new AegisAutomaton());
        addAbilityMana();

        assertThatThrownBy(() -> harness.activateAbility(
                player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(automaton),
                0,
                null,
                automaton.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("another creature you control");
    }

    @Test
    @DisplayName("Cannot target an opponent's creature")
    void cannotTargetOpponentsCreature() {
        Permanent automaton = harness.addToBattlefieldAndReturn(player1, new AegisAutomaton());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Ornithopter());
        addAbilityMana();

        assertThatThrownBy(() -> harness.activateAbility(
                player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(automaton),
                0,
                null,
                target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("another creature you control");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreature() {
        Permanent automaton = harness.addToBattlefieldAndReturn(player1, new AegisAutomaton());
        Permanent map = harness.addToBattlefieldAndReturn(player1, new RenegadeMap());
        addAbilityMana();

        assertThatThrownBy(() -> harness.activateAbility(
                player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(automaton),
                0,
                null,
                map.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("another creature you control");
    }

    @Test
    @DisplayName("A tapped, summoning-sick Automaton can activate repeatedly")
    void canActivateRepeatedlyWhileTapped() {
        Permanent automaton = harness.addToBattlefieldAndReturn(player1, new AegisAutomaton());
        automaton.tap();
        automaton.setSummoningSick(true);
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        Permanent otherAutomaton = harness.addToBattlefieldAndReturn(player1, new AegisAutomaton());
        addAbilityMana();
        addAbilityMana();

        harness.activateAbility(player1, 0, null, first.getId());
        harness.activateAbility(player1, 0, null, otherAutomaton.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInHand(player1, "Ornithopter");
        harness.assertInHand(player1, "Aegis Automaton");
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(automaton);
    }

    @Test
    @DisplayName("A borrowed creature returns to its owner's hand")
    void returnsBorrowedCreatureToOwner() {
        harness.addToBattlefield(player1, new AegisAutomaton());
        Ornithopter card = new Ornithopter();
        card.setOwnerId(player2.getId());
        Permanent target = harness.addToBattlefieldAndReturn(player2, card);
        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(CreatureControlService.class)
                .applyControlEffect(gd, player1.getId(), target,
                        new GainControlOfTargetEffect(Duration.PERMANENT), Duration.PERMANENT,
                        null, "Test setup"));
        addAbilityMana();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Ornithopter");
        harness.assertInHand(player2, "Ornithopter");
        harness.assertNotInHand(player1, "Ornithopter");
    }

    @Test
    @DisplayName("A target that changes controllers is illegal at resolution")
    void doesNotReturnTargetNowControlledByOpponent() {
        harness.addToBattlefield(player1, new AegisAutomaton());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        addAbilityMana();
        harness.activateAbility(player1, 0, null, target.getId());

        harness.inMutationScope(() -> GameTestEngineContext.get().getBean(CreatureControlService.class)
                .applyControlEffect(gd, player2.getId(), target,
                        new GainControlOfTargetEffect(Duration.PERMANENT), Duration.PERMANENT,
                        null, "Test setup"));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Ornithopter");
        harness.assertNotInHand(player1, "Ornithopter");
        harness.assertNotInHand(player2, "Ornithopter");
    }

    @Test
    @DisplayName("The ability still returns its target after Aegis Automaton is destroyed in response")
    void resolvesAfterSourceIsDestroyed() {
        Permanent automaton = harness.addToBattlefieldAndReturn(player1, new AegisAutomaton());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        harness.setHand(player2, List.of(new FatalPush()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        addAbilityMana();

        harness.activateAbility(player1, 0, null, target.getId());
        harness.castInstant(player2, 0, automaton.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Aegis Automaton");
        harness.assertOnBattlefield(player1, "Ornithopter");

        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Ornithopter");
        harness.assertInHand(player1, "Ornithopter");
    }

    @Test
    @DisplayName("Five colorless mana cannot pay the white component")
    void requiresWhiteMana() {
        harness.addToBattlefield(player1, new AegisAutomaton());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Ornithopter");
    }

    @Test
    @DisplayName("The generic component requires four mana in addition to white")
    void requiresFullGenericCost() {
        harness.addToBattlefield(player1, new AegisAutomaton());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Ornithopter());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Ornithopter");
    }

    private void addAbilityMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.WHITE, 1);
    }
}
