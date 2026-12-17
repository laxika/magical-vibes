package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.a.AshcoatBear;
import com.github.laxika.magicalvibes.cards.r.RavensCrime;
import com.github.laxika.magicalvibes.cards.s.Smallpox;
import com.github.laxika.magicalvibes.cards.s.SphereOfResistance;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.model.Card;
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

@CardUsed({CallToTheNetherworld.class, CorpulentCorpse.class, AshcoatBear.class, Smallpox.class, RavensCrime.class,
        SphereOfResistance.class, Swamp.class, ThaliaGuardianOfThraben.class})
class CallToTheNetherworldTest extends BaseCardTest {

    @Test
    @DisplayName("Returns a target black creature card from your graveyard to your hand")
    void returnsTargetBlackCreatureToHand() {
        Card creature = new CorpulentCorpse();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new CallToTheNetherworld()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveSorcery(player1, 0, creature.getId());

        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(creature.getId()));
        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(creature.getId()));
    }

    @Test
    @DisplayName("Cannot target a nonblack creature card")
    void cannotTargetNonblackCreature() {
        Card creature = new AshcoatBear();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(new CallToTheNetherworld()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a noncreature black card")
    void cannotTargetNoncreatureCard() {
        Card card = new Smallpox();
        harness.setGraveyard(player1, List.of(card));
        harness.setHand(player1, List.of(new CallToTheNetherworld()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, card.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a black creature card in an opponent's graveyard")
    void cannotTargetOpponentGraveyard() {
        Card creature = new CorpulentCorpse();
        harness.setGraveyard(player2, List.of(creature));
        harness.setHand(player1, List.of(new CallToTheNetherworld()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can cast for zero madness after being discarded")
    void castsForZeroMadness() {
        Card creature = new CorpulentCorpse();
        CallToTheNetherworld call = new CallToTheNetherworld();
        harness.setGraveyard(player1, List.of(creature));
        harness.setHand(player1, List.of(call));
        harness.setHand(player2, List.of(new Smallpox()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player2);

        harness.castAndResolveSorcery(player2, 0, 0);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(creature.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(call.getId()));
    }

    @Test
    @DisplayName("Putting it into the graveyard declines the madness cast")
    void declinesMadnessCast() {
        CallToTheNetherworld call = new CallToTheNetherworld();
        harness.setHand(player1, List.of(call));
        harness.setHand(player2, List.of(new Smallpox()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player2);

        harness.castAndResolveSorcery(player2, 0, 0);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(call.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(call.getId()));
    }

    @Test
    @DisplayName("Does not return another card when its target leaves the graveyard")
    void doesNotRetargetWhenTargetLeavesGraveyard() {
        Card target = new CorpulentCorpse();
        Card other = new CorpulentCorpse();
        CallToTheNetherworld call = new CallToTheNetherworld();
        harness.setGraveyard(player1, List.of(target, other));
        harness.setHand(player1, List.of(call));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castSorcery(player1, 0, target.getId());
        harness.setGraveyard(player1, List.of(other));
        harness.setExile(player1, List.of(target));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId).containsExactlyInAnyOrder(other.getId(), call.getId());
        assertThat(gd.findExiledCard(target.getId())).isNotNull();
    }

    @Test
    @DisplayName("Madness puts the card into the graveyard when no legal target exists")
    void madnessCannotCastWithoutLegalTarget() {
        CallToTheNetherworld call = new CallToTheNetherworld();
        harness.setHand(player1, List.of(call));
        harness.setHand(player2, List.of(new Smallpox()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.forceActivePlayer(player2);

        harness.castAndResolveSorcery(player2, 0, 0);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.findExiledCard(call.getId())).isNotNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.findExiledCard(call.getId())).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId).containsExactly(call.getId());
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    /** Player2 makes player1 discard Call to the Netherworld with Raven's Crime and the madness trigger resolves. */
    private CallToTheNetherworld discardForMadness(Card creatureInGraveyard) {
        CallToTheNetherworld call = new CallToTheNetherworld();
        harness.setGraveyard(player1, List.of(creatureInGraveyard));
        harness.setHand(player1, List.of(call));
        harness.setHand(player2, List.of(new RavensCrime()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        return call;
    }

    @Test
    @DisplayName("A madness cast under Sphere of Resistance costs {1}, paid with a land tapped while the cast is offered")
    void madnessCastUnderSpherePaysCostIncrease() {
        Card creature = new CorpulentCorpse();
        harness.addToBattlefield(player2, new SphereOfResistance());
        harness.addToBattlefield(player1, new Swamp());
        CallToTheNetherworld call = discardForMadness(creature);

        harness.tapPermanent(player1, 0);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getId).containsExactly(creature.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId).containsExactly(call.getId());
    }

    @Test
    @DisplayName("A madness cast under Sphere of Resistance can't be made without mana and the card goes to the graveyard")
    void madnessCastUnderSphereWithoutManaGoesToGraveyard() {
        Card creature = new CorpulentCorpse();
        harness.addToBattlefield(player2, new SphereOfResistance());
        CallToTheNetherworld call = discardForMadness(creature);

        harness.handleMayAbilityChosen(player1, true);
        // Its target is chosen before its cost is paid (CR 601.2c, 601.2h); the unpayable cast is then undone.
        harness.handlePermanentChosen(player1, gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)
                .validPermanentIds().getFirst());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.findExiledCard(call.getId())).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId).containsExactlyInAnyOrder(creature.getId(), call.getId());
    }

    @Test
    @DisplayName("A madness cast pays Thalia, Guardian of Thraben's noncreature spell tax")
    void madnessCastPaysThaliaTax() {
        Card creature = new CorpulentCorpse();
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        CallToTheNetherworld call = discardForMadness(creature);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.playerHands.get(player1.getId()))
                .extracting(Card::getId).containsExactly(creature.getId());
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .extracting(Card::getId).containsExactly(call.getId());
    }
}
