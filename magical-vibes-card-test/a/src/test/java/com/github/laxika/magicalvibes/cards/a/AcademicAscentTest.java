package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AcademicAscent.class, GrizzlyBears.class, JaceBeleren.class, Forest.class, ParallelLives.class})
class AcademicAscentTest extends BaseCardTest {

    @Test
    @DisplayName("Target creature gets +2/+2 and flying, and a Jace token is created with 2 loyalty")
    void boostsAndCreatesJaceToken() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castAscent(bears);

        assertThat(PermanentGrants.powerBoostOf(gd, bears)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, bears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isTrue();
        List<Permanent> jaces = jaceTokens();
        assertThat(jaces).hasSize(1);
        Permanent jace = jaces.getFirst();
        assertThat(jace.getCard().hasType(CardType.PLANESWALKER)).isTrue();
        assertThat(jace.getCard().getSubtypes()).contains(CardSubtype.JACE);
        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("Boost and flying wear off at end of turn")
    void boostWearsOff() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castAscent(bears);

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Puts loyalty counters on an existing Jace token instead of creating another")
    void empowersExistingJaceToken() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castAscent(bears);
        castAscent(bears);

        List<Permanent> jaces = jaceTokens();
        assertThat(jaces).hasSize(1);
        assertThat(jaces.getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("A nontoken Jace doesn't get the counters; a Jace token is created")
    void ignoresNontokenJace() {
        Permanent beleren = harness.addToBattlefieldAndReturn(player1, new JaceBeleren());
        beleren.setCounterCount(CounterType.LOYALTY, 3);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castAscent(bears);

        assertThat(beleren.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("The Jace token's -3 ability draws a card")
    void jaceTokenMinusThreeDraws() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castAscent(bears);
        castAscent(bears);
        Permanent jace = jaceTokens().getFirst();
        harness.setLibrary(player1, List.of(new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        int index = gd.playerBattlefields.get(player1.getId()).indexOf(jace);
        harness.activateAbility(player1, index, 1, null, null);
        harness.passBothPriorities();

        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Doesn't empower Jace if the target becomes illegal")
    void fizzlesWithoutEmpowering() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AcademicAscent()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, bears.getId());
        gd.playerBattlefields.get(player1.getId()).remove(bears);
        harness.passBothPriorities();

        assertThat(jaceTokens()).isEmpty();
    }

    @Test
    @DisplayName("The Jace token's -1 ability surveils 1")
    void jaceTokenMinusOneSurveils() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castAscent(bears);
        Permanent jace = jaceTokens().getFirst();
        Forest top = new Forest();
        harness.setLibrary(player1, List.of(top));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        int index = gd.playerBattlefields.get(player1.getId()).indexOf(jace);
        harness.activateAbility(player1, index, 0, null, null);
        harness.passBothPriorities();

        PendingInteraction.Scry surveil = gd.interaction.activeInteraction(PendingInteraction.Scry.class);
        assertThat(surveil).isNotNull();
        assertThat(surveil.cards()).containsExactly(top);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(), List.of(0)));

        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        harness.assertInGraveyard(player1, "Forest");
    }

    @Test
    @DisplayName("An opponent's Jace token doesn't get the counters, and an opponent's creature can be the target")
    void ignoresOpponentsJaceToken() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castAscent(player2, bears);

        castAscent(player1, bears);

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(6);
        assertThat(jaceTokens(player2)).singleElement()
                .satisfies(jace -> assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(2));
        assertThat(jaceTokens(player1)).singleElement()
                .satisfies(jace -> assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(2));
    }

    @Test
    @CardUsed({AcademicAscent.class, GrizzlyBears.class, ParallelLives.class})
    @DisplayName("With two new Jace tokens you choose one for the counters, and the one left with 0 loyalty dies")
    void choosesOneOfTwoJaceTokens() {
        harness.addToBattlefield(player1, new ParallelLives());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castAscent(bears);

        List<Permanent> created = jaceTokens();
        assertThat(created).hasSize(2);
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validPermanentIds())
                .containsExactlyInAnyOrder(created.get(0).getId(), created.get(1).getId());
        Permanent chosen = created.get(1);
        harness.handlePermanentChosen(player1, chosen.getId());

        assertThat(jaceTokens()).containsExactly(chosen);
        assertThat(chosen.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    private void castAscent(Permanent target) {
        castAscent(player1, target);
    }

    private void castAscent(Player caster, Permanent target) {
        harness.setHand(caster, List.of(new AcademicAscent()));
        harness.addMana(caster, ManaColor.WHITE, 1);
        harness.addMana(caster, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(caster, 0, target.getId());
    }

    private List<Permanent> jaceTokens() {
        return jaceTokens(player1);
    }

    private List<Permanent> jaceTokens(Player controller) {
        return gd.playerBattlefields.get(controller.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
