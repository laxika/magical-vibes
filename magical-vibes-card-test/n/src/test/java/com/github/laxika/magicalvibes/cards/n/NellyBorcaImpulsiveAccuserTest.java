package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.cards.c.CaptainsManeuver;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({NellyBorcaImpulsiveAccuser.class, GrizzlyBears.class, Forest.class, CaptainsManeuver.class})
class NellyBorcaImpulsiveAccuserTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking suspects the chosen creature and goads all suspected creatures")
    void attackingSuspectsAndGoadsSuspectedCreatures() {
        Permanent nelly = addCreatureReady(player1, new NellyBorcaImpulsiveAccuser());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        Permanent alreadySuspected = addCreatureReady(player2, new GrizzlyBears());
        alreadySuspected.setSuspected(true);

        declareAttackers(List.of(0));

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactlyInAnyOrder(
                nelly.getId(), target.getId(), alreadySuspected.getId());
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        assertThat(target.isSuspected()).isTrue();
        assertThat(gqs.isGoaded(gd, target)).isTrue();
        assertThat(gqs.isGoaded(gd, alreadySuspected)).isTrue();
    }

    @Test
    @DisplayName("The attack trigger only offers creature targets")
    void attackTriggerOnlyOffersCreatureTargets() {
        Permanent nelly = addCreatureReady(player1, new NellyBorcaImpulsiveAccuser());
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        Permanent otherCreature = addCreatureReady(player2, new GrizzlyBears());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());

        declareAttackers(List.of(0));

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactlyInAnyOrder(
                nelly.getId(), creature.getId(), otherCreature.getId());
        assertThat(choice.validIds()).doesNotContain(land.getId());
    }
    @Test
    @DisplayName("Creatures suspected after the attack ability resolves are not goaded")
    void laterSuspectedCreaturesAreNotGoaded() {
        addCreatureReady(player1, new NellyBorcaImpulsiveAccuser());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        Permanent laterSuspected = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        laterSuspected.setSuspected(true);

        assertThat(gqs.isGoaded(gd, target)).isTrue();
        assertThat(gqs.isGoaded(gd, laterSuspected)).isFalse();
    }

    @Test
    @DisplayName("A creature remains goaded when it is no longer suspected")
    void noLongerSuspectedCreatureRemainsGoaded() {
        addCreatureReady(player1, new NellyBorcaImpulsiveAccuser());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        target.setSuspected(false);

        assertThat(gqs.isGoaded(gd, target)).isTrue();
    }

    @Test
    @DisplayName("Suspected creatures entering after resolution are not goaded")
    void laterEnteringSuspectedCreatureIsNotGoaded() {
        addCreatureReady(player1, new NellyBorcaImpulsiveAccuser());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handlePermanentChosen(player1, target.getId());
        resolveAllTriggers();

        Permanent newcomer = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        newcomer.setSuspected(true);

        assertThat(gqs.isGoaded(gd, newcomer)).isFalse();
    }

    @Test
    @DisplayName("Two of an opponent's creatures dealing an opponent combat damage at once draw one card each, not two")
    void severalCreaturesOfAnOpponentTriggerOnce() {
        addCreatureReady(player1, new NellyBorcaImpulsiveAccuser());
        addCreatureReady(player2, new GrizzlyBears()).setAttacking(true);
        addCreatureReady(player2, new GrizzlyBears()).setAttacking(true);
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new CaptainsManeuver()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        harness.castInstantForX(player2, 0, 4, List.of(player1.getId(), player2.getId()));
        harness.passBothPriorities();
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));

        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> resolveCombat(player2));
        harness.assertLife(player2, 16);
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player2.getId())).hasSize(2);
    }
}
