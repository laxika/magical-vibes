package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.m.MindStone;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.b.BasiliskCollar;
import com.github.laxika.magicalvibes.cards.b.BludgeonBrawl;
import com.github.laxika.magicalvibes.cards.d.DarksteelRelic;
import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.h.HolyStrength;
import com.github.laxika.magicalvibes.cards.p.ParallelLives;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.cards.s.SolemnSimulacrum;
import com.github.laxika.magicalvibes.cards.s.SwordsToPlowshares;
import com.github.laxika.magicalvibes.cards.s.SwiftfootBoots;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnimalFriend.class, GrizzlyBears.class, HolyStrength.class, SwiftfootBoots.class})
class AnimalFriendTest extends BaseCardTest {

    @Test
    void createsSquirrelWithOneCounterPerOtherAttachment() {
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        attach(player1, new AnimalFriend(), bear);
        attach(player1, new HolyStrength(), bear);
        attach(player1, new SwiftfootBoots(), bear);

        attackWith(player1, bear);

        Permanent squirrel = findPermanent(player1, "Squirrel");
        assertThat(squirrel.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, squirrel)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, squirrel)).isEqualTo(3);
    }

    @Test
    void doesNotCountAnimalFriendItself() {
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        attach(player1, new AnimalFriend(), bear);

        attackWith(player1, bear);

        Permanent squirrel = findPermanent(player1, "Squirrel");
        assertThat(squirrel.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void tokenIsControlledByTheAttackingCreatureController() {
        Permanent bear = addCreatureReady(player2, new GrizzlyBears());
        attach(player1, new AnimalFriend(), bear);
        attach(player2, new HolyStrength(), bear);

        attackWith(player2, bear);

        assertThat(findPermanents(player2, "Squirrel")).hasSize(1);
        assertThat(findPermanents(player1, "Squirrel")).isEmpty();
        assertThat(findPermanent(player2, "Squirrel")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private void attackWith(Player player, Permanent creature) {
        declareAttackers(player, List.of(gd.playerBattlefields.get(player.getId()).indexOf(creature)));
        resolveAllTriggers();
    }

    @Test
    @CardUsed({AnimalFriend.class, SolemnSimulacrum.class})
    void eachAnimalFriendCountsTheOtherCopyAndTriggersSeparately() {
        Permanent creature = addCreatureReady(player1, new SolemnSimulacrum());
        attach(player1, new AnimalFriend(), creature);
        attach(player1, new AnimalFriend(), creature);

        attackWith(player1, creature);

        assertThat(findPermanents(player1, "Squirrel")).hasSize(2).allSatisfy(token ->
                assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
    }

    @Test
    @CardUsed({AnimalFriend.class, SolemnSimulacrum.class, BasiliskCollar.class, ParallelLives.class})
    void tokenDoublingPutsCountersOnEveryCreatedSquirrel() {
        Permanent creature = addCreatureReady(player1, new SolemnSimulacrum());
        attach(player1, new AnimalFriend(), creature);
        attach(player1, new BasiliskCollar(), creature);
        harness.addToBattlefield(player1, new ParallelLives());

        attackWith(player1, creature);

        assertThat(findPermanents(player1, "Squirrel")).hasSize(2).allSatisfy(token ->
                assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
    }

    @Test
    @CardUsed({AnimalFriend.class, SolemnSimulacrum.class, BasiliskCollar.class, SwordsToPlowshares.class})
    void usesLastKnownAttachmentsWhenAttackerLeavesBeforeResolution() {
        Permanent creature = addCreatureReady(player1, new SolemnSimulacrum());
        attach(player1, new AnimalFriend(), creature);
        attach(player1, new BasiliskCollar(), creature);
        harness.setHand(player2, List.of(new SwordsToPlowshares()));
        harness.addMana(player2, ManaColor.WHITE, 1);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(player1, List.of(0)));
        assertThat(gd.stack).hasSize(1);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, creature.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Solemn Simulacrum");
        assertThat(findPermanents(player1, "Squirrel")).hasSize(1);
        assertThat(findPermanent(player1, "Squirrel")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed({AnimalFriend.class, SolemnSimulacrum.class, BasiliskCollar.class})
    void countsAttachmentsAtResolutionRatherThanWhenAttackTriggers() {
        Permanent creature = addCreatureReady(player1, new SolemnSimulacrum());
        attach(player1, new AnimalFriend(), creature);
        Permanent collar = attach(player1, new BasiliskCollar(), creature);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(player1, List.of(0)));
        assertThat(gd.stack).hasSize(1);
        collar.setAttachedTo(null);
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Squirrel")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @CardUsed({AnimalFriend.class, SolemnSimulacrum.class, BasiliskCollar.class, QueenAllenalOfRuadach.class,
            ParallelLives.class})
    @DisplayName("Squirrels created after their controller orders the token replacements still get the counters")
    void squirrelsCreatedAfterReplacementOrderGetTheCounters() {
        Permanent creature = addCreatureReady(player1, new SolemnSimulacrum());
        attach(player1, new AnimalFriend(), creature);
        attach(player1, new BasiliskCollar(), creature);
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());
        harness.addToBattlefield(player1, new ParallelLives());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(player1, List.of(0)));
        harness.passBothPriorities();
        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        harness.handleListChoice(player1, order.options().stream()
                .filter(option -> option.startsWith("Parallel Lives")).findFirst().orElseThrow());
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Squirrel")).hasSize(2).allSatisfy(token ->
                assertThat(token.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1));
    }

    @Test
    @CardUsed({AnimalFriend.class, SolemnSimulacrum.class, BludgeonBrawl.class, DarksteelRelic.class})
    @DisplayName("Counts an attached artifact that Bludgeon Brawl made an Equipment")
    void countsArtifactThatBecameEquipment() {
        harness.addToBattlefield(player1, new BludgeonBrawl());
        Permanent creature = addCreatureReady(player1, new SolemnSimulacrum());
        attach(player1, new AnimalFriend(), creature);
        Permanent relic = attach(player1, new DarksteelRelic(), creature);

        attackWith(player1, creature);

        assertThat(relic.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(findPermanent(player1, "Squirrel")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed({AnimalFriend.class, SolemnSimulacrum.class, BasiliskCollar.class, Disenchant.class})
    @DisplayName("The trigger still creates a Squirrel with counters after Animal Friend is destroyed in response")
    void triggerResolvesAfterAnimalFriendIsDestroyed() {
        Permanent creature = addCreatureReady(player1, new SolemnSimulacrum());
        Permanent aura = attach(player1, new AnimalFriend(), creature);
        attach(player1, new BasiliskCollar(), creature);
        harness.setHand(player2, List.of(new Disenchant()));
        harness.addMana(player2, ManaColor.WHITE, 2);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(player1, List.of(0)));
        assertThat(gd.stack).hasSize(1);
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, aura.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Animal Friend");
        assertThat(findPermanents(player1, "Squirrel")).hasSize(1);
        assertThat(findPermanent(player1, "Squirrel")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private Permanent attach(Player controller, Card card, Permanent creature) {
        Permanent attachment = harness.addToBattlefieldAndReturn(controller, card);
        attachment.setAttachedTo(creature.getId());
        return attachment;
    }

    @Test
    @CardUsed({AnimalFriend.class, SolemnSimulacrum.class, Murder.class, BludgeonBrawl.class, MindStone.class})
    @DisplayName("Counts an artifact that Bludgeon Brawl made an Equipment after the attacking creature has left the battlefield")
    void countsEquipmentByEffectOfDepartedCreature() {
        harness.addToBattlefield(player1, new BludgeonBrawl());
        Permanent creature = addCreatureReady(player1, new SolemnSimulacrum());
        attach(player1, new AnimalFriend(), creature);
        attach(player1, new MindStone(), creature);
        harness.setHand(player2, List.of(new Murder()));
        harness.addMana(player2, ManaColor.BLACK, 3);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(player1, List.of(gd.playerBattlefields.get(player1.getId()).indexOf(creature))));
        harness.ensurePriority(player2);
        harness.castInstant(player2, 0, creature.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Solemn Simulacrum");
        for (int i = 0; i < 5 && findPermanents(player1, "Squirrel").isEmpty(); i++) {
            if (gd.interaction.isAwaitingInput()) {
                harness.handleMayAbilityChosen(player1, false);
            } else {
                harness.passBothPriorities();
            }
        }

        assertThat(findPermanent(player1, "Squirrel")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }
}
