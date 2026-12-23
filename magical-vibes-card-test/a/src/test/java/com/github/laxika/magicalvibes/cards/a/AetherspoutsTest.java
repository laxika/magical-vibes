package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DourPortMage;
import com.github.laxika.magicalvibes.cards.d.DregscapeZombie;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.n.NetcasterSpider;
import com.github.laxika.magicalvibes.cards.r.RaiseTheAlarm;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Aetherspouts.class, RuneclawBear.class, NetcasterSpider.class, Forest.class, Mountain.class,
        DourPortMage.class, DregscapeZombie.class, RaiseTheAlarm.class})
class AetherspoutsTest extends BaseCardTest {

    @Test
    @DisplayName("Each attacking creature's owner chooses top or bottom")
    void ownersChooseTopOrBottom() {
        Permanent topCreature = addAttacker(player2, new RuneclawBear());
        Permanent bottomCreature = addAttacker(player2, new NetcasterSpider());

        harness.setLibrary(player2, List.of(new Forest(), new Mountain()));

        castAetherspouts();

        PendingInteraction.MultiPermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(firstChoice).isNotNull();
        assertThat(firstChoice.playerId()).isEqualTo(player2.getId());
        assertThat(firstChoice.validIds()).containsExactly(topCreature.getId(), bottomCreature.getId());

        harness.handleMultiplePermanentsChosen(player2, List.of(topCreature.getId()));

        harness.assertNotOnBattlefield(player2, "Runeclaw Bear");
        harness.assertNotOnBattlefield(player2, "Netcaster Spider");
        assertThat(gd.playerDecks.get(player2.getId()).getFirst().getName()).isEqualTo("Runeclaw Bear");
        assertThat(gd.playerDecks.get(player2.getId()).getLast().getName()).isEqualTo("Netcaster Spider");
        harness.assertInGraveyard(player1, "Aetherspouts");
    }

    @Test
    @DisplayName("Does not affect creatures that are not attacking")
    void leavesNonAttackingCreaturesAlone() {
        addAttacker(player2, new RuneclawBear());
        harness.addToBattlefield(player2, new NetcasterSpider());

        castAetherspouts();

        harness.handleMultiplePermanentsChosen(player2, List.of());

        harness.assertNotOnBattlefield(player2, "Runeclaw Bear");
        harness.assertOnBattlefield(player2, "Netcaster Spider");
    }

    @Test
    @DisplayName("Does nothing when there are no attacking creatures")
    void doesNothingWithoutAttackers() {
        harness.addToBattlefield(player2, new RuneclawBear());

        castAetherspouts();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertOnBattlefield(player2, "Runeclaw Bear");
        harness.assertInGraveyard(player1, "Aetherspouts");
    }

    @Test
    @DisplayName("Owner can choose the order of multiple creatures sent to the top")
    void ownerOrdersTopCreatures() {
        Permanent first = addAttacker(player2, new RuneclawBear());
        Permanent second = addAttacker(player2, new NetcasterSpider());
        harness.setLibrary(player2, List.of(new Forest()));

        castAetherspouts();
        harness.handleMultiplePermanentsChosen(player2, List.of(second.getId(), first.getId()));

        assertThat(gd.playerDecks.get(player2.getId()))
                .extracting(com.github.laxika.magicalvibes.model.Card::getName)
                .containsExactly("Netcaster Spider", "Runeclaw Bear", "Forest");
    }

    @Test
    @DisplayName("Owner must be allowed to order multiple creatures sent to the bottom")
    void ownerCanOrderBottomCreatures() {
        addAttacker(player2, new RuneclawBear());
        addAttacker(player2, new NetcasterSpider());
        harness.setLibrary(player2, List.of(new Forest()));

        castAetherspouts();
        harness.handleMultiplePermanentsChosen(player2, List.of());

        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder).isNotNull();
        assertThat(reorder.playerId()).isEqualTo(player2.getId());
        assertThat(reorder.toBottom()).isTrue();
        assertThat(reorder.cards()).extracting(com.github.laxika.magicalvibes.model.Card::getName)
                .containsExactlyInAnyOrder("Runeclaw Bear", "Netcaster Spider");
    }

    @Test
    @DisplayName("The owner chooses and receives an attacker controlled by another player")
    void ownerChoosesForStolenAttacker() {
        RuneclawBear stolen = new RuneclawBear();
        stolen.setOwnerId(player1.getId());
        Permanent attacker = addAttacker(player2, stolen);
        Forest forest = new Forest();
        harness.setLibrary(player1, List.of(forest));
        harness.setLibrary(player2, List.of(new Mountain()));

        castAetherspouts();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(attacker.getId()));

        harness.assertNotOnBattlefield(player2, "Runeclaw Bear");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(stolen, forest);
        assertThat(gd.playerDecks.get(player2.getId())).extracting(com.github.laxika.magicalvibes.model.Card::getName)
                .containsExactly("Mountain");
    }

    @Test
    @DisplayName("Creatures sent to the bottom go there in the order their owner chooses")
    void bottomCreaturesGoInChosenOrder() {
        RuneclawBear bear = new RuneclawBear();
        NetcasterSpider spider = new NetcasterSpider();
        Forest forest = new Forest();
        addAttacker(player2, bear);
        addAttacker(player2, spider);
        harness.setLibrary(player2, List.of(forest));

        castAetherspouts();
        harness.handleMultiplePermanentsChosen(player2, List.of());

        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder).isNotNull();
        gs.handleInteractionAnswer(gd, player2, new InteractionAnswer.CardOrder(
                List.of(reorder.cards().indexOf(spider), reorder.cards().indexOf(bear))));

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(forest, spider, bear);
    }

    @Test
    @DisplayName("The active player chooses before the nonactive owner of a stolen attacker")
    void activePlayerChoosesFirst() {
        RuneclawBear stolen = new RuneclawBear();
        stolen.setOwnerId(player1.getId());
        Permanent stolenAttacker = addAttacker(player2, stolen);
        NetcasterSpider owned = new NetcasterSpider();
        owned.setOwnerId(player2.getId());
        Permanent ownedAttacker = addAttacker(player2, owned);

        castAetherspouts();

        PendingInteraction.MultiPermanentChoice firstChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(firstChoice).isNotNull();
        assertThat(firstChoice.playerId()).isEqualTo(player2.getId());
        assertThat(firstChoice.validIds()).containsExactly(ownedAttacker.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(ownedAttacker.getId()));

        PendingInteraction.MultiPermanentChoice secondChoice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(secondChoice).isNotNull();
        assertThat(secondChoice.playerId()).isEqualTo(player1.getId());
        assertThat(secondChoice.validIds()).containsExactly(stolenAttacker.getId());
    }

    @Test
    @DisplayName("An attacker sees the other attackers leave the battlefield at the same time")
    void attackersLeaveSimultaneously() {
        RuneclawBear bear = new RuneclawBear();
        DourPortMage mage = new DourPortMage();
        Permanent bearAttacker = addAttacker(player2, bear);
        Permanent mageAttacker = addAttacker(player2, mage);
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Forest(), new Mountain()));

        castAetherspouts();
        harness.handleMultiplePermanentsChosen(player2, List.of(bearAttacker.getId(), mageAttacker.getId()));
        resolveAllTriggers();

        // Dour Port-Mage's leave trigger draws the Bear, the new top card.
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(bear);
    }

    @Test
    @CardUsed({Aetherspouts.class, DregscapeZombie.class, RuneclawBear.class, Forest.class})
    @DisplayName("An unearthed attacker sent to the bottom is exiled and isn't ordered with the other cards")
    void unearthedAttackerStaysExiled() {
        DregscapeZombie zombie = new DregscapeZombie();
        RuneclawBear bear = new RuneclawBear();
        Forest forest = new Forest();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setGraveyard(player2, List.of(zombie));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.activateGraveyardAbility(player2, 0);
        harness.passBothPriorities();
        findPermanent(player2, "Dregscape Zombie").setAttacking(true);
        addAttacker(player2, bear);
        harness.setLibrary(player2, List.of(forest));

        castAetherspouts();
        harness.handleMultiplePermanentsChosen(player2, List.of());

        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(zombie);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class)).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(forest, bear);
    }

    @Test
    @DisplayName("The owner orders the bottom cards at once while another spell is still on the stack")
    void bottomOrderDoesNotWaitForTheStack() {
        RuneclawBear bear = new RuneclawBear();
        NetcasterSpider spider = new NetcasterSpider();
        addAttacker(player2, bear);
        addAttacker(player2, spider);
        harness.setHand(player2, List.of(new RaiseTheAlarm()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.setHand(player1, List.of(new Aetherspouts()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.castInstant(player2, 0);
        harness.castAndResolveInstant(player1, 0);

        harness.handleMultiplePermanentsChosen(player2, List.of());

        PendingInteraction.LibraryReorder reorder =
                gd.interaction.activeInteraction(PendingInteraction.LibraryReorder.class);
        assertThat(reorder).isNotNull();
        assertThat(reorder.playerId()).isEqualTo(player2.getId());
        assertThat(reorder.cards()).containsExactlyInAnyOrder(bear, spider);
        // Aetherspouts is still resolving (CR 608.2n), above the spell it was cast in response to.
        assertThat(gd.stack).extracting(entry -> entry.getCard().getName())
                .containsExactly("Raise the Alarm", "Aetherspouts");

        gs.handleInteractionAnswer(gd, player2, new InteractionAnswer.CardOrder(List.of(1, 0)));

        harness.assertInGraveyard(player1, "Aetherspouts");
        assertThat(gd.playerDecks.get(player2.getId())).endsWith(spider, bear);
    }

    private Permanent addAttacker(com.github.laxika.magicalvibes.model.Player player,
                                  com.github.laxika.magicalvibes.model.Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, card);
        permanent.setSummoningSick(false);
        permanent.setAttacking(true);
        return permanent;
    }

    private void castAetherspouts() {
        harness.setHand(player1, List.of(new Aetherspouts()));
        harness.addMana(player1, ManaColor.BLUE, 5);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.castAndResolveInstant(player1, 0);
    }

    @Test
    @DisplayName("Cards waiting for their bottom order are already in the library")
    void bottomCardsAreInTheLibraryWhileTheyAreOrdered() {
        RuneclawBear bear = new RuneclawBear();
        NetcasterSpider spider = new NetcasterSpider();
        Forest forest = new Forest();
        addAttacker(player2, bear);
        addAttacker(player2, spider);
        harness.setLibrary(player2, List.of(forest));

        castAetherspouts();
        harness.handleMultiplePermanentsChosen(player2, List.of());

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(forest, bear, spider);
    }
}
