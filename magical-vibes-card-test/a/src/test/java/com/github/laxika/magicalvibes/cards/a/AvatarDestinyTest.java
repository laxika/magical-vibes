package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.PlanarCleansing;
import com.github.laxika.magicalvibes.cards.t.TormodTheDesecrator;
import com.github.laxika.magicalvibes.cards.v.VoiceOfAll;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvatarDestiny.class, ActOfTreason.class, ArkOfHunger.class, Forest.class, GrizzlyBears.class,
        RestInPeace.class, Shock.class, Ornithopter.class, PlanarCleansing.class, TormodTheDesecrator.class, VoiceOfAll.class})
class AvatarDestinyTest extends BaseCardTest {

    @Test
    @DisplayName("The enchanted creature gets +1/+1 for each creature card in the Aura controller's graveyard and becomes an Avatar")
    void grantsGraveyardBoostAndAvatarSubtype() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Shock()));
        Permanent aura = addAttachedAura(creature);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
        assertThat(gqs.computeStaticBonus(gd, creature).grantedSubtypes())
                .contains(CardSubtype.AVATAR);
        assertThat(aura.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("When the enchanted creature dies, it mills its power, returns one milled creature, and returns the Aura to hand")
    void millsByLastKnownPowerReturnsOneCreatureAndAura() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        Permanent aura = addAttachedAura(creature);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);

        Card firstMilledCreature = new GrizzlyBears();
        Card nonCreature = new Shock();
        Card secondMilledCreature = new GrizzlyBears();
        Card fourthMilledCard = new Forest();
        harness.setLibrary(player1, List.of(
                firstMilledCreature, nonCreature, secondMilledCreature, fourthMilledCard));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, creature));
        resolveAllTriggers();

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(
                firstMilledCreature.getId(), secondMilledCreature.getId());

        harness.handleMultipleCardsChosen(player1, List.of(firstMilledCreature.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(firstMilledCreature.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId)
                .contains(secondMilledCreature.getId(), nonCreature.getId(), fourthMilledCard.getId());
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getId)
                .contains(aura.getCard().getId());
    }

    @Test
    @DisplayName("Casting the Aura on a creature you control attaches it and makes the creature an Avatar")
    void canEnchantYourCreatureThroughSpellResolution() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AvatarDestiny()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castEnchantment(player1, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Avatar Destiny").getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.computeStaticBonus(gd, creature).grantedSubtypes()).contains(CardSubtype.AVATAR);
    }

    @Test
    @DisplayName("The Aura can't be cast targeting an opponent's creature")
    void cannotEnchantAnOpponentsCreature() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AvatarDestiny()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Avatar Destiny");
    }

    @Test
    @DisplayName("The boost follows the creature cards in your graveyard and ignores an opponent's graveyard")
    void boostUpdatesWithYourGraveyardAndIgnoresOpponentsGraveyard() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        addAttachedAura(creature);
        harness.setGraveyard(player1, List.of(new Shock()));
        harness.setGraveyard(player2, List.of(new GrizzlyBears(), new GrizzlyBears()));

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);

        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new Forest()));
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);

        harness.setGraveyard(player1, List.of());
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Choosing no milled creature still returns the Aura to hand")
    void mayDeclineCreatureReturnWithoutLosingAuraReturn() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addAttachedAura(creature);
        Card milledCreature = new GrizzlyBears();
        Card milledLand = new Forest();
        Card unMilledCard = new Shock();
        harness.setLibrary(player1, List.of(milledCreature, milledLand, unMilledCard));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, creature));
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of());
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                .contains(milledCreature.getId(), milledLand.getId(), creature.getCard().getId())
                .doesNotContain(aura.getCard().getId(), unMilledCard.getId());
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(unMilledCard.getId());
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .contains(aura.getCard().getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The Aura returns to hand without a choice when no creature card was milled")
    void returnsAuraEvenWhenNoCreatureWasMilled() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addAttachedAura(creature);
        Card land = new Forest();
        Card spell = new Shock();
        harness.setLibrary(player1, List.of(land, spell));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, creature));
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).extracting(Card::getId)
                .contains(land.getId(), spell.getId()).doesNotContain(aura.getCard().getId());
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .contains(aura.getCard().getId());
    }

    @Test
    @DisplayName("The death of a creature with 0 power mills nothing and still returns the Aura to hand")
    void zeroPowerDeathReturnsAuraWithoutMilling() {
        Permanent creature = addCreatureReady(player1, new Ornithopter());
        Permanent aura = addAttachedAura(creature);
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, creature));
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId)
                .containsExactly(topCard.getId());
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .contains(aura.getCard().getId());
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The Aura and the milled creature leave the graveyard together and trigger Tormod once")
    void auraAndMilledCreatureLeaveGraveyardSimultaneously() {
        addCreatureReady(player1, new TormodTheDesecrator());
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addAttachedAura(creature);
        Card milledCreature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(milledCreature, new Forest()));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, creature));
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(milledCreature.getId()));
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId)
                .contains(aura.getCard().getId());
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(milledCreature.getId()));
        assertThat(findPermanents(player1, "Zombie")).hasSize(1);
        assertThat(findPermanent(player1, "Zombie").isTapped()).isTrue();
    }

    @Test
    @DisplayName("The Aura and the milled creature leaving the graveyard together trigger Ark of Hunger once")
    void auraAndMilledCreatureLeavingTogetherTriggerArkOfHungerOnce() {
        harness.addToBattlefield(player1, new ArkOfHunger());
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        addAttachedAura(creature);
        Card milledCreature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(milledCreature, new Forest()));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, creature));
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(milledCreature.getId()));

        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals("Ark of Hunger")).hasSize(1);
    }

    @Test
    @DisplayName("The Aura and a milled creature that asks a choice as it enters still leave the graveyard together")
    void auraAndMilledCreatureAskingAsItEntersLeaveGraveyardTogether() {
        addCreatureReady(player1, new TormodTheDesecrator());
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        addAttachedAura(creature);
        Card milledCreature = new VoiceOfAll();
        harness.setLibrary(player1, List.of(milledCreature, new Forest(), new Forest()));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, creature));
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(milledCreature.getId()));
        harness.handleListChoice(player1, "RED");
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(milledCreature.getId()));
        assertThat(findPermanents(player1, "Zombie")).hasSize(1);
    }

    @Test
    @DisplayName("A creature card a replacement exiled instead of milling it into the graveyard can still be put onto the battlefield")
    void milledCreatureExiledByReplacementCanStillBeReturned() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        addAttachedAura(creature);
        Card milledCreature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(milledCreature, new Forest()));

        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, creature));
        harness.addToBattlefield(player1, new RestInPeace());
        resolveAllTriggers();

        assertThat(gd.getPlayerExiledCards(player1.getId())).extracting(Card::getId).contains(milledCreature.getId());
        harness.handleMultipleCardsChosen(player1, List.of(milledCreature.getId()));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(milledCreature.getId()));
    }

    @Test
    @DisplayName("Destroyed together with the enchanted creature, the Aura still mills by its boosted power and returns to hand")
    void triggersWhenDestroyedTogetherWithEnchantedCreature() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addAttachedAura(creature);
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        Card milledCreature = new GrizzlyBears();
        Card fourthCard = new Forest();
        harness.setLibrary(player1, List.of(milledCreature, new Forest(), new Forest(), fourthCard));

        harness.castFromHand(player1, new PlanarCleansing(), "{3}{W}{W}{W}");
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(milledCreature.getId()));
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId).containsExactly(fourthCard.getId());
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getId).contains(aura.getCard().getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(permanent -> permanent.getCard().getId())
                .containsExactly(milledCreature.getId());
    }

    @Test
    @DisplayName("The Aura is put into the graveyard without milling when an opponent gains control of the enchanted creature")
    void fallsOffWhenOpponentGainsControlOfEnchantedCreature() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        addAttachedAura(creature);
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new ActOfTreason()));
        harness.addMana(player2, ManaColor.RED, 3);

        harness.castAndResolveSorcery(player2, 0, creature.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Avatar Destiny");
        harness.assertNotOnBattlefield(player1, "Avatar Destiny");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId).containsExactly(topCard.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
    }

    @Test
    @DisplayName("Exiling the enchanted creature neither mills nor returns the Aura")
    void doesNotTriggerWhenEnchantedCreatureIsExiled() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        addAttachedAura(creature);
        Card topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard));

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToExile(gd, creature));
        harness.runStateBasedActions();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Avatar Destiny");
        harness.assertNotInHand(player1, "Avatar Destiny");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getId).containsExactly(topCard.getId());
    }

    @Test
    @DisplayName("An Aura that left the graveyard and came back stays there, while the milled creature still returns")
    void doesNotReturnANewGraveyardObject() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent aura = addAttachedAura(creature);
        Card milledCreature = new GrizzlyBears();
        harness.setLibrary(player1, List.of(milledCreature, new Forest()));

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, creature));
        harness.runStateBasedActions();
        harness.assertInGraveyard(player1, "Avatar Destiny");
        gd.markGraveyardExit(aura.getCard().getId());
        gd.markGraveyardEntry(aura.getCard());
        resolveAllTriggers();
        harness.handleMultipleCardsChosen(player1, List.of(milledCreature.getId()));
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Avatar Destiny");
        harness.assertNotInHand(player1, "Avatar Destiny");
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(permanent -> permanent.getCard().getId())
                .containsExactly(milledCreature.getId());
    }

    private Permanent addAttachedAura(Permanent creature) {
        Permanent aura = new Permanent(new AvatarDestiny());
        aura.setAttachedTo(creature.getId());
        gd.playerBattlefields.get(player1.getId()).add(aura);
        return aura;
    }
}
