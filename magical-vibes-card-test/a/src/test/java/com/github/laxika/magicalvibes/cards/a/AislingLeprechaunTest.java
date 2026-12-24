package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.k.KoboldsOfKherKeep;
import com.github.laxika.magicalvibes.cards.b.Boomerang;
import com.github.laxika.magicalvibes.cards.c.CurtainOfLight;
import com.github.laxika.magicalvibes.cards.h.HighGround;
import com.github.laxika.magicalvibes.cards.l.LadyOrca;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AislingLeprechaun.class, KoboldsOfKherKeep.class, Boomerang.class, LadyOrca.class,
        HighGround.class, Aetherplasm.class, CurtainOfLight.class})
class AislingLeprechaunTest extends BaseCardTest {

    @Test
    @DisplayName("A creature blocked by Aisling Leprechaun becomes green indefinitely")
    void creatureBlockedByLeprechaunBecomesGreenIndefinitely() {
        Permanent attacker = addCreatureReady(player1, new KoboldsOfKherKeep());
        addCreatureReady(player2, new AislingLeprechaun());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveAllTriggers();

        assertThat(gqs.getEffectiveColors(gd, attacker)).containsExactly(CardColor.GREEN);

        gd.rulesEvents.occur(new TurnEvent.Cleanup(gd.activePlayerId));

        assertThat(gqs.getEffectiveColors(gd, attacker)).containsExactly(CardColor.GREEN);
    }

    @Test
    @DisplayName("Aisling Leprechaun's blocker becomes green")
    void leprechaunsBlockerBecomesGreen() {
        addCreatureReady(player1, new AislingLeprechaun());
        Permanent blocker = addCreatureReady(player2, new KoboldsOfKherKeep());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveAllTriggers();

        assertThat(gqs.getEffectiveColors(gd, blocker)).containsExactly(CardColor.GREEN);
    }

    @Test
    @DisplayName("Aisling Leprechaun turns each creature blocking it green")
    void everyBlockerBecomesGreen() {
        addCreatureReady(player1, new AislingLeprechaun());
        Permanent firstBlocker = addCreatureReady(player2, new KoboldsOfKherKeep());
        Permanent secondBlocker = addCreatureReady(player2, new KoboldsOfKherKeep());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)));
        resolveAllTriggers();

        assertThat(gqs.getEffectiveColors(gd, firstBlocker)).containsExactly(CardColor.GREEN);
        assertThat(gqs.getEffectiveColors(gd, secondBlocker)).containsExactly(CardColor.GREEN);
    }

    @Test
    @DisplayName("Aisling Leprechaun turns each creature it blocks green")
    void everyBlockedAttackerBecomesGreen() {
        Permanent firstAttacker = addCreatureReady(player1, new KoboldsOfKherKeep());
        Permanent secondAttacker = addCreatureReady(player1, new LadyOrca());
        addCreatureReady(player2, new AislingLeprechaun());
        harness.addToBattlefield(player2, new HighGround());

        declareAttackersAndPrepareBlockers(List.of(0, 1));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(0, 1)));

        assertThat(gd.stack).hasSize(2);
        resolveAllTriggers();

        assertThat(gqs.getEffectiveColors(gd, firstAttacker)).containsExactly(CardColor.GREEN);
        assertThat(gqs.getEffectiveColors(gd, secondAttacker)).containsExactly(CardColor.GREEN);
    }

    @Test
    @DisplayName("A creature put onto the battlefield blocking Aisling Leprechaun becomes green")
    void creatureEnteringBlockingBecomesGreen() {
        addCreatureReady(player1, new AislingLeprechaun());
        addCreatureReady(player2, new Aetherplasm());
        harness.setHand(player2, List.of(new LadyOrca()));

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);
        resolveAllTriggers();

        Permanent replacement = findPermanent(player2, "Lady Orca");
        assertThat(gqs.getEffectiveColors(gd, replacement)).containsExactly(CardColor.GREEN);
    }

    @Test
    @DisplayName("Becoming blocked by an effect without a blocking creature doesn't trigger Aisling Leprechaun")
    void becomingBlockedWithoutBlockerDoesNotTrigger() {
        Permanent leprechaun = addCreatureReady(player1, new AislingLeprechaun());
        Permanent bystander = addCreatureReady(player2, new KoboldsOfKherKeep());
        harness.setHand(player2, List.of(new CurtainOfLight()));

        declareAttackers(List.of(0));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player2, 0, leprechaun.getId());

        assertThat(CombatHistoryFixtures.madeBlockedByAnEffect(gd, leprechaun)).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectiveColors(gd, bystander)).containsExactly(CardColor.RED);
    }

    @Test
    @DisplayName("The block trigger replaces all colors even after the Leprechaun leaves")
    void blockTriggerResolvesAfterLeprechaunLeaves() {
        Permanent attacker = addCreatureReady(player1, new LadyOrca());
        Permanent leprechaun = addCreatureReady(player2, new AislingLeprechaun());
        harness.setHand(player2, List.of(new Boomerang()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.castAndResolveInstant(player2, 0, leprechaun.getId());
        resolveAllTriggers();

        harness.assertInHand(player2, "Aisling Leprechaun");
        harness.assertNotOnBattlefield(player2, "Aisling Leprechaun");
        assertThat(gqs.getEffectiveColors(gd, attacker)).containsExactly(CardColor.GREEN);
    }

    @Test
    @DisplayName("The becomes-blocked trigger replaces all colors even after the Leprechaun leaves")
    void becomesBlockedTriggerResolvesAfterLeprechaunLeaves() {
        Permanent leprechaun = addCreatureReady(player1, new AislingLeprechaun());
        Permanent blocker = addCreatureReady(player2, new LadyOrca());
        harness.setHand(player1, List.of(new Boomerang()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.castAndResolveInstant(player1, 0, leprechaun.getId());
        resolveAllTriggers();

        harness.assertInHand(player1, "Aisling Leprechaun");
        harness.assertNotOnBattlefield(player1, "Aisling Leprechaun");
        assertThat(gqs.getEffectiveColors(gd, blocker)).containsExactly(CardColor.GREEN);
    }
}
