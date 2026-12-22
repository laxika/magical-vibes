package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DisdainfulStroke;
import com.github.laxika.magicalvibes.cards.s.SelesnyaGuildgate;
import com.github.laxika.magicalvibes.cards.v.VernadiShieldmate;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AssureAssemble.class, VernadiShieldmate.class, SelesnyaGuildgate.class, DisdainfulStroke.class})
class AssureAssembleTest extends BaseCardTest {

    private static final int ASSURE = 0;
    private static final int ASSEMBLE = 1;
    private static final int FUSE = 2;

    @Test
    @DisplayName("Assure puts a counter on a creature and grants indestructible")
    void assureCountersAndProtectsCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new VernadiShieldmate());
        harness.setHand(player1, List.of(new AssureAssemble()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castModalInstant(player1, 0, ASSURE, List.of(bears.getId()));
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Assemble creates three vigilant Elf Knight tokens")
    void assembleCreatesElfKnightTokens() {
        harness.setHand(player1, List.of(new AssureAssemble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castModalInstant(player1, 0, ASSEMBLE, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .hasSize(3)
                .allSatisfy(token -> {
                    assertThat(token.getCard().getSubtypes())
                            .containsExactlyInAnyOrder(CardSubtype.ELF, CardSubtype.KNIGHT);
                    assertThat(gqs.hasKeyword(gd, token, Keyword.VIGILANCE)).isTrue();
                    assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
                    assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
                });
    }

    @Test
    @DisplayName("Both halves cannot be cast together because the card has no fuse")
    void cannotFuseBothHalves() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new VernadiShieldmate());
        harness.setHand(player1, List.of(new AssureAssemble()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.castModalInstant(player1, 0, FUSE, List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }
    @Test
    @DisplayName("Assure's indestructible grant wears off at end of turn")
    void indestructibleWearsOff() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new VernadiShieldmate());
        harness.setHand(player1, List.of(new AssureAssemble()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castModalInstant(player1, 0, ASSURE, List.of(bears.getId()));
        harness.passBothPriorities();
        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Assure cannot target a noncreature permanent")
    void assureCannotTargetNoncreature() {
        harness.addToBattlefield(player1, new SelesnyaGuildgate());
        harness.setHand(player1, List.of(new AssureAssemble()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castModalInstant(
                player1, 0, ASSURE, List.of(harness.getPermanentId(player1, "Selesnya Guildgate"))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Assemble's tokens are both green and white")
    void assembleTokensAreGreenAndWhite() {
        harness.setHand(player1, List.of(new AssureAssemble()));
        addAssembleMana();

        harness.castModalInstant(player1, 0, ASSEMBLE, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .hasSize(3)
                .allSatisfy(token -> assertThat(gqs.getEffectiveColors(gd, token))
                        .containsExactlyInAnyOrder(CardColor.GREEN, CardColor.WHITE));
    }

    @Test
    @DisplayName("Assemble cannot be cast for Assure's mana cost")
    void assembleCannotBeCastForAssureCost() {
        harness.setHand(player1, List.of(new AssureAssemble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castModalInstant(player1, 0, ASSEMBLE, List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Assure cannot be cast with mana that is neither green nor white")
    void assureCannotBeCastWithOffColorMana() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new VernadiShieldmate());
        harness.setHand(player1, List.of(new AssureAssemble()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castModalInstant(player1, 0, ASSURE, List.of(creature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({AssureAssemble.class, VernadiShieldmate.class, DisdainfulStroke.class})
    @DisplayName("Assure on the stack has only its own mana value, so Disdainful Stroke cannot target it")
    void assureOnStackIgnoresAssembleManaValue() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new VernadiShieldmate());
        AssureAssemble spell = new AssureAssemble();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player2, List.of(new DisdainfulStroke()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castModalInstant(player1, 0, ASSURE, List.of(creature.getId()));
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, spell.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @CardUsed({AssureAssemble.class, DisdainfulStroke.class})
    @DisplayName("A countered Assemble makes no tokens and is the whole split card in the graveyard")
    void counteredAssembleIsWholeCardInGraveyard() {
        AssureAssemble spell = new AssureAssemble();
        harness.setHand(player1, List.of(spell));
        addAssembleMana();
        harness.setHand(player2, List.of(new DisdainfulStroke()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castModalInstant(player1, 0, ASSEMBLE, List.of());
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, spell.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Assure // Assemble");
    }

    private void addAssembleMana() {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }

    @Test
    @DisplayName("Assure can target an opponent's creature and be paid with only white mana")
    void assureCanTargetOpponentsCreatureUsingWhiteMana() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new VernadiShieldmate());
        harness.setHand(player1, List.of(new AssureAssemble()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castModalInstant(player1, 0, ASSURE, List.of(creature.getId()));
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Assure does nothing and goes to the graveyard when its target has left the battlefield")
    void assureDoesNotResolveWhenTargetLeavesBattlefield() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new VernadiShieldmate());
        AssureAssemble spell = new AssureAssemble();
        harness.setHand(player1, List.of(spell));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castModalInstant(player1, 0, ASSURE, List.of(creature.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(creature);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(com.github.laxika.magicalvibes.model.Card::getId)
                .contains(spell.getId());
    }
}
