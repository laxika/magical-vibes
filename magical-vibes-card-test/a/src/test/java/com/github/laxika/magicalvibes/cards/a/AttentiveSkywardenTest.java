package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.EyesOfGitaxias;
import com.github.laxika.magicalvibes.cards.i.InvasionOfInnistrad;
import com.github.laxika.magicalvibes.cards.o.OkoThiefOfCrowns;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.TestCards;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AttentiveSkywarden.class, EyesOfGitaxias.class, InvasionOfInnistrad.class, OkoThiefOfCrowns.class})
class AttentiveSkywardenTest extends BaseCardTest {

    @Test
    @DisplayName("Combat damage to a player transforms a targeted Incubator token you control")
    void combatDamageToPlayerTransformsIncubator() {
        Permanent incubator = addIncubator(player1);
        Permanent otherToken = addToken(player1, "Treasure");
        Permanent attacker = addCreatureReady(player1, new AttentiveSkywarden());
        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());

        resolveCombat();
        harness.passBothPriorities();

        PendingInteraction.MultiPermanentChoice choice = gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(incubator.getId());
        assertThat(choice.validIds()).doesNotContain(otherToken.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(incubator.getId()));
        harness.passBothPriorities();

        assertThat(incubator.isTransformed()).isTrue();
        assertThat(incubator.getCard().getName()).isEqualTo("Phyrexian Token");
    }

    @Test
    @DisplayName("Combat damage to a battle also triggers Attentive Skywarden")
    void combatDamageToBattleTransformsIncubator() {
        Permanent incubator = addIncubator(player1);
        Permanent battle = harness.addToBattlefieldAndReturn(player2, new InvasionOfInnistrad());
        battle.setProtectorPlayerId(player2.getId());
        battle.setCounterCount(CounterType.DEFENSE, 5);
        Permanent attacker = addCreatureReady(player1, new AttentiveSkywarden());
        attacker.setAttacking(true);
        attacker.setAttackTarget(battle.getId());

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)
                .validIds()).containsExactly(incubator.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(incubator.getId()));
        harness.passBothPriorities();

        assertThat(battle.getCounterCount(CounterType.DEFENSE)).isEqualTo(3);
        assertThat(incubator.isTransformed()).isTrue();
    }

    @Test
    @DisplayName("The controller may choose no target even when an Incubator is available")
    void mayChooseNoTarget() {
        Permanent incubator = addIncubator(player1);
        Permanent attacker = addCreatureReady(player1, new AttentiveSkywarden());
        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());

        resolveCombat();
        harness.passBothPriorities();

        PendingInteraction.MultiPermanentChoice choice = gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validPlayerIds()).isEmpty();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(incubator.isTransformed()).isFalse();
    }

    @Test
    @DisplayName("Opposing Incubators and non-token permanents are not legal targets")
    void onlyOwnIncubatorTokensAreTargets() {
        Permanent own = addIncubator(player1);
        Permanent opposing = addIncubator(player2);
        Permanent nonToken = addIncubator(player1);
        TestCards.mutableCard(nonToken).setToken(false);
        Permanent attacker = addCreatureReady(player1, new AttentiveSkywarden());
        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)
                .validIds()).containsExactly(own.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(own.getId()));
        harness.passBothPriorities();

        assertThat(own.isTransformed()).isTrue();
        assertThat(opposing.isTransformed()).isFalse();
        assertThat(nonToken.isTransformed()).isFalse();
        assertThat(own.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("An Incubator token that lost its artifact types to Oko is not a legal target")
    void incubatorTurnedIntoElkIsNotALegalTarget() {
        Permanent elk = addIncubator(player1);
        Permanent incubator = addIncubator(player1);
        Permanent oko = harness.addToBattlefieldAndReturn(player1, new OkoThiefOfCrowns());
        oko.setCounterCount(CounterType.LOYALTY, 4);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(oko), 1, null, elk.getId());
        harness.passBothPriorities();
        assertThat(gqs.isArtifact(gd, elk)).isFalse();

        Permanent attacker = addCreatureReady(player1, new AttentiveSkywarden());
        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());

        resolveCombat();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class)
                .validIds()).containsExactly(incubator.getId());
    }

    @Test
    @DisplayName("An Incubator token transformed in response is no longer a legal target and stays a Phyrexian")
    void incubatorTransformedInResponseIsNotTransformedBack() {
        harness.setHand(player1, List.of(new EyesOfGitaxias()));
        harness.setLibrary(player1, List.of(new AttentiveSkywarden()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, List.of());
        Permanent incubator = gd.playerBattlefields.get(player1.getId()).getFirst();
        Permanent attacker = addCreatureReady(player1, new AttentiveSkywarden());
        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());

        resolveCombat();
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(incubator.getId()));
        assertThat(gd.stack).hasSize(1);

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(incubator.isTransformed()).isTrue();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(incubator.isTransformed()).isTrue();
        assertThat(gqs.getEffectivePower(gd, incubator)).isEqualTo(3);
    }

    private Permanent addIncubator(com.github.laxika.magicalvibes.model.Player player) {
        Card incubator = new Card();
        incubator.setName("Incubator");
        incubator.setType(CardType.ARTIFACT);
        incubator.setSubtypes(List.of(CardSubtype.INCUBATOR));
        incubator.setManaCost("");
        incubator.setToken(true);

        Card phyrexian = new Card();
        phyrexian.setName("Phyrexian Token");
        phyrexian.setType(CardType.CREATURE);
        phyrexian.setManaCost("");
        phyrexian.setAdditionalTypes(Set.of(CardType.ARTIFACT));
        phyrexian.setSubtypes(List.of(CardSubtype.PHYREXIAN));
        phyrexian.setToken(true);
        phyrexian.setPower(0);
        phyrexian.setToughness(0);
        incubator.setBackFaceCard(phyrexian);
        Permanent permanent = harness.addToBattlefieldAndReturn(player, incubator);
        permanent.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        return permanent;
    }

    private Permanent addToken(com.github.laxika.magicalvibes.model.Player player, String name) {
        Card token = new Card();
        token.setName(name);
        token.setType(CardType.ARTIFACT);
        token.setManaCost("");
        token.setToken(true);
        return harness.addToBattlefieldAndReturn(player, token);
    }
}
