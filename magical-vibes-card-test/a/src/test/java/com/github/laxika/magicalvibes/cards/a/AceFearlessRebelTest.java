package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.cards.s.SwordsToPlowshares;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AceFearlessRebel.class, GrizzlyBears.class, Ornithopter.class, SolRing.class, SwordsToPlowshares.class})
class AceFearlessRebelTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing an artifact puts a counter on Ace and makes it fight")
    void sacrificingArtifactPutsCounterAndFights() {
        Permanent ace = addCreatureReady(player1, new AceFearlessRebel());
        Permanent artifact = addCreatureReady(player1, new Ornithopter());
        Permanent defender = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);

        harness.handleMultiplePermanentsChosen(player1, List.of(defender.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, ace)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ace)).isEqualTo(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(artifact.getCard());
        assertThat(gd.playerBattlefields.get(player2.getId())).noneMatch(p -> p.getId().equals(defender.getId()));
    }

    @Test
    @DisplayName("Declining Nitro-9 keeps the artifact and Ace unchanged")
    void decliningSacrificeDoesNothing() {
        Permanent ace = addCreatureReady(player1, new AceFearlessRebel());
        Permanent artifact = addCreatureReady(player1, new Ornithopter());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gqs.getEffectivePower(gd, ace)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, ace)).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(artifact);
    }

    @Test
    @DisplayName("Sacrificing an artifact still adds a counter when there is no fight target")
    void sacrificeSucceedsWithoutFightTarget() {
        Permanent ace = addCreatureReady(player1, new AceFearlessRebel());
        Permanent artifact = addCreatureReady(player1, new Ornithopter());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, ace)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ace)).isEqualTo(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(artifact.getCard());
    }

    @Test
    @DisplayName("Ace can receive a counter without fighting an available creature")
    void canDeclineFightWithAvailableTarget() {
        Permanent ace = addCreatureReady(player1, new AceFearlessRebel());
        Permanent artifact = addCreatureReady(player1, new Ornithopter());
        Permanent defender = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, ace)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ace)).isEqualTo(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(artifact.getCard());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(defender);
        assertThat(defender.getMarkedDamage()).isZero();
        assertThat(ace.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Only defending player's creatures can be chosen for the fight")
    void fightCannotTargetControllersCreature() {
        Permanent ace = addCreatureReady(player1, new AceFearlessRebel());
        addCreatureReady(player1, new Ornithopter());
        Permanent ally = addCreatureReady(player1, new GrizzlyBears());
        Permanent defender = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.MultiPermanentChoice choice =
                (PendingInteraction.MultiPermanentChoice) gd.interaction.activeInteraction();
        assertThat(choice.validIds()).containsExactly(defender.getId());
        assertThat(choice.validIds()).doesNotContain(ace.getId(), ally.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(defender.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ally, ace);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(defender.getCard());
    }

    @Test
    @DisplayName("Ace gets no counter when the chosen fight target is gone as the ability resolves")
    void illegalFightTargetMeansNoCounter() {
        Permanent ace = addCreatureReady(player1, new AceFearlessRebel());
        Permanent artifact = addCreatureReady(player1, new Ornithopter());
        Permanent defender = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new SwordsToPlowshares()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultiplePermanentsChosen(player1, List.of(defender.getId()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, defender.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(defender);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(artifact.getCard());
        assertThat(gqs.getEffectivePower(gd, ace)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, ace)).isEqualTo(2);
        assertThat(ace.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("No fight happens when Ace has left the battlefield before the ability resolves")
    void noFightWhenAceLeft() {
        Permanent ace = addCreatureReady(player1, new AceFearlessRebel());
        addCreatureReady(player1, new Ornithopter());
        Permanent defender = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new SwordsToPlowshares()));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultiplePermanentsChosen(player1, List.of(defender.getId()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, ace.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ace);
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(defender);
        assertThat(defender.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("With several artifacts, only the chosen one is sacrificed before the fight target is chosen")
    void choosesWhichArtifactToSacrifice() {
        Permanent ace = addCreatureReady(player1, new AceFearlessRebel());
        Permanent kept = addCreatureReady(player1, new Ornithopter());
        Permanent sacrificed = harness.addToBattlefieldAndReturn(player1, new SolRing());
        Permanent defender = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultiplePermanentsChosen(player1, List.of(sacrificed.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(defender.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(kept, ace).doesNotContain(sacrificed);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sacrificed.getCard());
        assertThat(gqs.getEffectivePower(gd, ace)).isEqualTo(3);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(defender.getCard());
    }

    @Test
    @DisplayName("Without an artifact,Nitro-9's sacrifice isn't offered and nothing happens")
    void noArtifactMeansNoCounterOrFight() {
        Permanent ace = addCreatureReady(player1, new AceFearlessRebel());
        Permanent defender = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, ace)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, ace)).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(defender);
        assertThat(defender.getMarkedDamage()).isZero();
        assertThat(ace.getMarkedDamage()).isZero();
    }
}