package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.c.ChitteringHost;
import com.github.laxika.magicalvibes.cards.m.MidnightScavengers;
import com.github.laxika.magicalvibes.cards.g.GrafRats;
import com.github.laxika.magicalvibes.cards.p.PerniciousDeed;
import com.github.laxika.magicalvibes.cards.u.UrborgElf;
import com.github.laxika.magicalvibes.cards.v.Vindicate;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SqueesEmbrace.class, UrborgElf.class, Vindicate.class, PerniciousDeed.class})
class SqueesEmbraceTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature gets +2/+2")
    void enchantedCreatureGetsBoost() {
        Permanent creature = addCreatureWithAura(player1, player1);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
    }

    @Test
    @DisplayName("When enchanted creature dies, it returns to its owner's hand")
    void creatureReturnsToOwnerHandWhenDestroyed() {
        Permanent creature = addCreatureWithAura(player2, player1);
        Card creatureCard = creature.getCard();

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new Vindicate()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveSorcery(player1, 0, creature.getId());
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player2.getId()))
                .anyMatch(card -> card.getId().equals(creatureCard.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .noneMatch(card -> card.getId().equals(creatureCard.getId()));
    }

    @Test
    @DisplayName("The Aura goes to its owner's graveyard when the enchanted creature dies")
    void auraGoesToOwnerGraveyardWhenCreatureDies() {
        Permanent creature = addCreatureWithAura(player1, player1);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Vindicate()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player2, 0, creature.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Squee's Embrace");
        harness.assertNotOnBattlefield(player1, "Squee's Embrace");
    }

    @Test
    @DisplayName("A different creature dying does not trigger the Aura")
    void differentCreatureDoesNotTriggerAura() {
        Permanent enchantedCreature = addCreatureWithAura(player1, player1);
        Permanent otherCreature = harness.addToBattlefieldAndReturn(player1, new UrborgElf());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Vindicate()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castAndResolveSorcery(player2, 0, otherCreature.getId());
        resolveAllTriggers();

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(otherCreature.getCard().getId()));
        assertThat(gd.playerHands.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(otherCreature.getCard().getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getId().equals(enchantedCreature.getId()));
    }

    @Test
    @DisplayName("Casting the Aura attaches it to an opponent's creature and boosts it")
    void castAuraOnOpponentCreature() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new UrborgElf());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new SqueesEmbrace()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.castEnchantment(player1, 0, creature.getId());
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Squee's Embrace").getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
    }

    @Test
    @DisplayName("Destroying the Aura removes its boost and prevents a later death trigger")
    void destroyedAuraDoesNotReturnCreature() {
        Permanent creature = addCreatureWithAura(player1, player1);
        Permanent aura = findPermanent(player1, "Squee's Embrace");
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new Vindicate(), new Vindicate()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player2, 0, aura.getId());
        resolveAllTriggers();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(1);
        harness.assertNotInHand(player1, "Urborg Elf");

        harness.castAndResolveSorcery(player2, 0, creature.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Urborg Elf");
        harness.assertNotInHand(player1, "Urborg Elf");
    }

    @Test
    @DisplayName("Simultaneous destruction of the Aura and creature still returns the creature")
    void simultaneousDestructionReturnsCreature() {
        Permanent deed = harness.addToBattlefieldAndReturn(player1, new PerniciousDeed());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new SqueesEmbrace());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new UrborgElf());
        aura.setAttachedTo(creature.getId());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(deed), 2, null);
        resolveAllTriggers();

        harness.assertInHand(player1, "Urborg Elf");
        harness.assertNotInGraveyard(player1, "Urborg Elf");
        harness.assertInGraveyard(player1, "Squee's Embrace");
        harness.assertNotOnBattlefield(player1, "Squee's Embrace");
    }
    private Permanent addCreatureWithAura(Player creatureController, Player auraController) {
        Permanent creature = harness.addToBattlefieldAndReturn(creatureController, new UrborgElf());

        Permanent aura = harness.addToBattlefieldAndReturn(auraController, new SqueesEmbrace());
        aura.setAttachedTo(creature.getId());

        return creature;
    }

    @Test
    @DisplayName("Returns both cards of an enchanted melded creature that died")
    @CardUsed({ChitteringHost.class, GrafRats.class, MidnightScavengers.class})
    void returnsBothCardsOfAMeldedCreature() {
        Permanent melded = harness.addToBattlefieldAndReturn(player1, new ChitteringHost());
        melded.getMeldComponentCards().addAll(List.of(new GrafRats(), new MidnightScavengers()));
        harness.addToBattlefieldAndReturn(player1, new SqueesEmbrace()).setAttachedTo(melded.getId());

        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, melded));
        harness.runStateBasedActions();
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).extracting(card -> card.getName())
                .contains("Graf Rats", "Midnight Scavengers");
    }
}
