package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.a.AnimateDead;
import com.github.laxika.magicalvibes.cards.c.CurseOfThePiercedHeart;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.p.PipBoy3000;
import com.github.laxika.magicalvibes.cards.w.WeatheredRunestone;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Vault101BirthdayParty.class, GrizzlyBears.class, PipBoy3000.class, WeatheredRunestone.class, Pacifism.class,
        CurseOfThePiercedHeart.class,
        AnimateDead.class})
class Vault101BirthdayPartyTest extends BaseCardTest {

    @Test
    void chapterICreatesHumanSoldierAndFood() {
        addSagaWithLore(0);

        triggerChapter();
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Human Soldier")).hasSize(1);
        assertThat(findPermanents(player1, "Human Soldier").getFirst().getCard().getSubtypes())
                .containsExactlyInAnyOrder(CardSubtype.HUMAN, CardSubtype.SOLDIER);
        assertThat(findPermanents(player1, "Food")).hasSize(1);
    }

    @Test
    void chapterIIPutsEquipmentFromHandOntoBattlefieldAndMayAttachIt() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        PipBoy3000 equipment = new PipBoy3000();
        harness.setHand(player1, List.of(equipment));
        addSagaWithLore(1);

        triggerChapter();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)
                .cards()).containsExactly(equipment);
        harness.handleMultipleCardsChosen(player1, List.of(equipment.getId()));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);

        Permanent enteredEquipment = findPermanent(player1, "Pip-Boy 3000");
        assertThat(enteredEquipment).isNotNull();
        assertThat(enteredEquipment.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("Attaching the Equipment is part of the chapter ability's resolution, not an ability of its own")
    void equipmentAttachmentIsPartOfTheChapterAbility() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        PipBoy3000 equipment = new PipBoy3000();
        harness.setHand(player1, List.of(equipment));
        addSagaWithLore(1);

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(equipment.getId()));

        // "If an Equipment is put onto the battlefield this way, you may attach it" is asked as the chapter ability
        // goes on resolving: nothing is put on the stack for it. The only stack object is the chapter ability itself,
        // which stays there until it finishes resolving (CR 608.2n).
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Vault 101: Birthday Party"));
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).isEmpty();
        assertThat(findPermanent(player1, "Pip-Boy 3000").getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    void chapterIIIPutsAuraFromGraveyardOntoBattlefieldAttachedToCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent otherCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Pacifism aura = new Pacifism();
        harness.setGraveyard(player1, List.of(aura));
        addSagaWithLore(2);

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(aura.getId()));

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validPermanentIds()).containsExactlyInAnyOrder(creature.getId(), otherCreature.getId());
        harness.handlePermanentChosen(player1, creature.getId());

        Permanent enteredAura = findPermanent(player1, "Pacifism");
        assertThat(enteredAura).isNotNull();
        assertThat(enteredAura.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    void chapterIIMayDeclinePuttingAnyCardOntoBattlefield() {
        PipBoy3000 equipment = new PipBoy3000();
        harness.setHand(player1, List.of(equipment));
        addSagaWithLore(1);

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.playerHands.get(player1.getId())).contains(equipment);
        harness.assertNotOnBattlefield(player1, "Pip-Boy 3000");
    }

    @Test
    void chapterIIIEquipmentMayEnterWithoutBeingAttached() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        PipBoy3000 equipment = new PipBoy3000();
        harness.setGraveyard(player1, List.of(equipment));
        addSagaWithLore(2);

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(equipment.getId()));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(findPermanent(player1, "Pip-Boy 3000").getAttachedTo()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(equipment);
        harness.assertInGraveyard(player1, "Vault 101: Birthday Party");
    }

    @Test
    void auraFromHandStaysInHandWhenNothingCanBeEnchanted() {
        Pacifism aura = new Pacifism();
        harness.setHand(player1, List.of(aura));
        addSagaWithLore(1);

        triggerChapter();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).contains(aura);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(aura);
        harness.assertNotOnBattlefield(player1, "Pacifism");
    }

    @Test
    void auraFromHandCanEnchantAnOpponentsCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Pacifism aura = new Pacifism();
        harness.setHand(player1, List.of(aura));
        addSagaWithLore(1);

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(aura.getId()));

        assertThat(findPermanent(player1, "Pacifism").getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(aura);
    }

    @Test
    @DisplayName("An Aura that enchants players enters attached to the player its controller chooses")
    void auraForPlayersEntersAttachedToAPlayer() {
        CurseOfThePiercedHeart curse = new CurseOfThePiercedHeart();
        harness.setHand(player1, List.of(curse));
        addSagaWithLore(1);

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(curse.getId()));
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(findPermanent(player1, "Curse of the Pierced Heart").getAttachedTo()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Animate Dead isn't offered with no creature card in a graveyard, and returns the only one there is")
    void auraForGraveyardCards() {
        AnimateDead aura = new AnimateDead();
        harness.setHand(player1, List.of(aura));
        addSagaWithLore(1);
        triggerChapter();
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInHand(player1, "Animate Dead");

        harness.setGraveyard(player2, List.of(new GrizzlyBears()));
        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(aura.getId()));
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Animate Dead").getAttachedTo())
                .isEqualTo(findPermanent(player1, "Grizzly Bears").getId());
    }

    @Test
    void weatheredRunestoneDoesNotPreventEquipmentEnteringFromHand() {
        harness.addToBattlefield(player2, new WeatheredRunestone());
        PipBoy3000 equipment = new PipBoy3000();
        harness.setHand(player1, List.of(equipment));
        addSagaWithLore(1);

        triggerChapter();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(equipment.getId()));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Pip-Boy 3000");
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(equipment);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(equipment);
    }

    private void addSagaWithLore(int loreCounters) {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new Vault101BirthdayParty());
        saga.setCounterCount(CounterType.LORE, loreCounters);
    }

    private void triggerChapter() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }
}
