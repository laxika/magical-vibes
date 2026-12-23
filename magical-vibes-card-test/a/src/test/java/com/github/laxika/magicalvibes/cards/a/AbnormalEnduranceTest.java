package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.cards.c.ChitteringHost;
import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.f.FountainOfRenewal;
import com.github.laxika.magicalvibes.cards.g.GoblinInstigator;
import com.github.laxika.magicalvibes.cards.g.GrafRats;
import com.github.laxika.magicalvibes.cards.g.GreenwoodSentinel;
import com.github.laxika.magicalvibes.cards.m.MidnightScavengers;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbnormalEndurance.class, GreenwoodSentinel.class, Murder.class, Clone.class, ActOfTreason.class,
        GoblinInstigator.class, FountainOfRenewal.class, GrafRats.class, MidnightScavengers.class,
        ChitteringHost.class})
class AbnormalEnduranceTest extends BaseCardTest {

    private void castOn(Permanent target) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new AbnormalEndurance()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    private void murder(com.github.laxika.magicalvibes.model.Player caster, Permanent target) {
        harness.forceActivePlayer(caster);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(caster, List.of(new Murder()));
        harness.addMana(caster, ManaColor.BLACK, 2);
        harness.addMana(caster, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(caster, 0, target.getId());
    }

    @Test
    @DisplayName("Target creature gets +2/+0")
    void boostsTargetCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GreenwoodSentinel());

        castOn(creature);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Creature returns to the battlefield tapped when it dies")
    void returnsTappedOnDeath() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GreenwoodSentinel());
        Card creatureCard = creature.getCard();

        castOn(creature);
        murder(player2, creature);
        harness.passBothPriorities(); // resolve the granted death trigger

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(c -> c.getId().equals(creatureCard.getId()));
        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getId().equals(creatureCard.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(returned.isTapped()).isTrue();
    }

    @Test
    @DisplayName("An opponent's creature returns under its owner's control")
    void returnsUnderOwnersControl() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel());
        Card creatureCard = creature.getCard();

        castOn(creature);
        murder(player1, creature);
        harness.passBothPriorities(); // resolve the granted death trigger

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .anyMatch(p -> p.getCard().getId().equals(creatureCard.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().getId().equals(creatureCard.getId()));
    }

    @Test
    @DisplayName("The granted death trigger wears off at end of turn")
    void wearsOffAtEndOfTurn() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GreenwoodSentinel());
        Card creatureCard = creature.getCard();

        castOn(creature);

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);

        murder(player2, creature);

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(creatureCard.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().getId().equals(creatureCard.getId()));
    }

    @Test
    @DisplayName("Returned creature loses the boost and does not return a second time")
    void returnedCreatureIsANewObject() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GreenwoodSentinel());
        Card creatureCard = creature.getCard();

        castOn(creature);
        murder(player2, creature);
        harness.passBothPriorities();

        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getId().equals(creatureCard.getId()))
                .findFirst().orElseThrow();
        assertThat(returned.getId()).isNotEqualTo(creature.getId());
        assertThat(gqs.getEffectivePower(gd, returned)).isEqualTo(2);

        murder(player2, returned);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(c -> c.getId().equals(creatureCard.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().getId().equals(creatureCard.getId()));
    }

    @Test
    @DisplayName("Boost and granted ability remain during the end step")
    void remainsActiveDuringEndStep() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GreenwoodSentinel());
        Card creatureCard = creature.getCard();

        castOn(creature);
        harness.passUntil(TurnStep.END_STEP);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);

        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(creatureCard.getId()) && p.isTapped());
    }

    @Test
    @DisplayName("A Clone copying a creature returns as its own card and may copy again as it enters")
    void cloneReturnsAsItsOwnCard() {
        harness.addToBattlefield(player2, new GreenwoodSentinel());
        Clone cloneCard = new Clone();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, cloneCard, "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Greenwood Sentinel"));
        Permanent clone = findPermanent(player1, "Greenwood Sentinel");

        castOn(clone);
        murder(player2, clone);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, harness.getPermanentId(player2, "Greenwood Sentinel"));

        Permanent returned = findPermanent(player1, "Greenwood Sentinel");
        assertThat(returned.getOriginalCard().getId()).isEqualTo(cloneCard.getId());
        assertThat(returned.isTapped()).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).noneMatch(c -> c.getId().equals(cloneCard.getId()));
    }

    @Test
    @DisplayName("A stolen creature's death trigger is its controller's, but the creature returns to its owner")
    void stolenCreatureReturnsToItsOwner() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel());
        Card creatureCard = creature.getCard();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new ActOfTreason()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, creature.getId());
        harness.assertOnBattlefield(player1, "Greenwood Sentinel");

        castOn(creature);
        murder(player1, creature);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getControllerId()).isEqualTo(player1.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Greenwood Sentinel");
        Permanent returned = findPermanent(player2, "Greenwood Sentinel");
        assertThat(returned.getCard().getId()).isEqualTo(creatureCard.getId());
        assertThat(returned.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A creature token that dies does not return")
    void tokenDoesNotReturn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new GoblinInstigator(), "{1}{R}");
        resolveAllTriggers();
        Permanent token = findPermanent(player1, "Goblin");

        castOn(token);
        murder(player2, token);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Goblin");
        harness.assertNotInGraveyard(player1, "Goblin");
    }

    @Test
    @DisplayName("A creature killed in response does not return")
    void creatureKilledInResponseDoesNotReturn() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GreenwoodSentinel());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new AbnormalEndurance(), new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstant(player1, 0, creature.getId());
        harness.castAndResolveInstant(player1, 0, creature.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Greenwood Sentinel");
        harness.assertInGraveyard(player1, "Greenwood Sentinel");
        harness.assertInGraveyard(player1, "Abnormal Endurance");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreature() {
        Permanent artifact = harness.addToBattlefieldAndReturn(player1, new FountainOfRenewal());

        assertThatThrownBy(() -> castOn(artifact)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("When a melded creature dies, both cards that represented it return tapped")
    void meldedCreatureReturnsBothCards() {
        harness.addToBattlefield(player1, new GrafRats());
        harness.addToBattlefield(player1, new MidnightScavengers());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.BEGINNING_OF_COMBAT);
        resolveAllTriggers();
        Permanent host = findPermanent(player1, "Chittering Host");

        castOn(host);
        murder(player2, host);
        harness.passBothPriorities(); // resolve the granted death trigger

        assertThat(findPermanents(player1, "Graf Rats")).singleElement().matches(Permanent::isTapped);
        assertThat(findPermanents(player1, "Midnight Scavengers")).singleElement().matches(Permanent::isTapped);
        harness.assertNotInGraveyard(player1, "Graf Rats");
        harness.assertNotInGraveyard(player1, "Midnight Scavengers");
    }

    @Test
    @DisplayName("Logs the returned creature entering the battlefield")
    void logsTheReturn() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GreenwoodSentinel());

        castOn(creature);
        murder(player2, creature);
        harness.passBothPriorities();

        assertThat(gameLogContains("Greenwood Sentinel enters the battlefield.")).isTrue();
    }

    @Test
    @DisplayName("When a mutated creature dies, every card that represented it returns tapped")
    @CardUsed({GrafRats.class})
    void mutatedCreatureReturnsEveryCard() {
        Card sentinel = new GreenwoodSentinel();
        Permanent creature = harness.addToBattlefieldAndReturn(player1, sentinel);
        Card rats = new GrafRats();
        creature.getMutatedComponentCards().addAll(List.of(rats, sentinel));

        castOn(creature);
        murder(player2, creature);
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.LibraryReorder) {
            gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(0, 1)));
        }
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Greenwood Sentinel").isTapped()).isTrue();
        assertThat(findPermanent(player1, "Graf Rats").isTapped()).isTrue();
    }
}
