package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HolyStrength;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.cards.t.Twiddle;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Disenchant.class, GrizzlyBears.class, HolyStrength.class, Shatter.class, TawnossCoffin.class, Twiddle.class})
class TawnossCoffinTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles a creature and its Auras, then returns the creature tapped with counters restored on untap")
    void returnsCreatureAndAurasOnUntap() {
        Permanent coffin = addReadyCoffin();
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new HolyStrength());
        aura.setAttachedTo(creature.getId());

        activate(coffin, creature);

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getOriginalCard().getId().equals(creature.getCard().getId()));
        assertThat(gd.exiledCards)
                .extracting(entry -> entry.card().getId())
                .contains(creature.getCard().getId(), aura.getCard().getId());

        harness.setHand(player1, List.of(new Twiddle()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, coffin.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        Permanent returnedCreature = findByCardId(player2, creature.getCard().getId());
        Permanent returnedAura = findByCardId(player2, aura.getCard().getId());
        assertThat(returnedCreature.isTapped()).isTrue();
        assertThat(returnedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(returnedAura.getAttachedTo()).isEqualTo(returnedCreature.getId());
    }

    @Test
    @DisplayName("Returns the exiled creature when the Coffin leaves the battlefield")
    void returnsCreatureWhenCoffinLeaves() {
        Permanent coffin = addReadyCoffin();
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        creature.setCounterCount(CounterType.CHARGE, 1);

        activate(coffin, creature);

        harness.setHand(player1, List.of(new Shatter()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, coffin.getId());

        harness.passBothPriorities();

        Permanent returnedCreature = findByCardId(player2, creature.getCard().getId());
        assertThat(returnedCreature.isTapped()).isTrue();
        assertThat(returnedCreature.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can target only a creature")
    void onlyTargetsCreatures() {
        Permanent coffin = addReadyCoffin();
        Permanent nonCreature = harness.addToBattlefieldAndReturn(player2, new HolyStrength());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        int index = gd.playerBattlefields.get(player1.getId()).indexOf(coffin);
        assertThatThrownBy(() -> harness.activateAbility(player1, index, null, nonCreature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    private Permanent addReadyCoffin() {
        Permanent coffin = harness.addToBattlefieldAndReturn(player1, new TawnossCoffin());
        coffin.setSummoningSick(false);
        return coffin;
    }

    private void activate(Permanent coffin, Permanent target) {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        int index = gd.playerBattlefields.get(player1.getId()).indexOf(coffin);
        harness.activateAbility(player1, index, null, target.getId());
        harness.passBothPriorities();
    }

    private Permanent findByCardId(com.github.laxika.magicalvibes.model.Player player, java.util.UUID cardId) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getId().equals(cardId))
                .findFirst()
                .orElseThrow();
    }


    @Test
    @DisplayName("Exiles a creature with its counters and returns it when the Coffin untaps")
    void returnsCreatureWhenCoffinUntaps() {
        Permanent coffin = harness.addToBattlefieldAndReturn(player1, new TawnossCoffin());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        creature.setCounterCount(CounterType.CHARGE, 1);
        UUID creatureCardId = creature.getCard().getId();

        activateCoffin(coffin, creature.getId());

        assertThat(gd.getCardsExiledByPermanent(coffin.getId()))
                .extracting(card -> card.getId())
                .containsExactly(creatureCardId);
        assertThat(findPermanent(player1, creatureCardId)).isNull();

        harness.setHand(player1, List.of(new Twiddle()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, coffin.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        Permanent returnedCreature = findPermanent(player1, creatureCardId);
        assertThat(returnedCreature).isNotNull();
        assertThat(returnedCreature.isTapped()).isTrue();
        assertThat(returnedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(returnedCreature.getCounterCount(CounterType.CHARGE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Returns attached Auras attached to the returned creature when the Coffin leaves")
    void returnsAttachedAurasWhenCoffinLeaves() {
        Permanent coffin = harness.addToBattlefieldAndReturn(player1, new TawnossCoffin());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(creature.getId());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        UUID creatureCardId = creature.getCard().getId();
        UUID auraCardId = aura.getCard().getId();

        activateCoffin(coffin, creature.getId());

        assertThat(gd.getCardsExiledByPermanent(coffin.getId()))
                .extracting(card -> card.getId())
                .containsExactlyInAnyOrder(creatureCardId, auraCardId);

        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, coffin.getId());
        harness.passBothPriorities();

        Permanent returnedCreature = findPermanent(player1, creatureCardId);
        Permanent returnedAura = findPermanent(player1, auraCardId);
        assertThat(returnedCreature).isNotNull();
        assertThat(returnedCreature.isTapped()).isTrue();
        assertThat(returnedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(returnedAura).isNotNull();
        assertThat(returnedAura.getAttachedTo()).isEqualTo(returnedCreature.getId());
    }

    @Test
    @DisplayName("A creature exiled again after leaving exile isn't returned, so its Auras stay exiled")
    void creatureThatLeftExileIsNotReturnedAndItsAurasStay() {
        Permanent coffin = harness.addToBattlefieldAndReturn(player1, new TawnossCoffin());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(creature.getId());
        UUID creatureCardId = creature.getCard().getId();
        UUID auraCardId = aura.getCard().getId();

        activateCoffin(coffin, creature.getId());
        harness.inMutationScope(() -> {
            assertThat(gd.removeFromExile(creatureCardId)).isTrue();
            gd.addCardToHand(player1.getId(), creature.getCard());
            gd.playerHands.get(player1.getId()).remove(creature.getCard());
            gd.addToExile(player1.getId(), creature.getCard());
        });

        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, coffin.getId());
        harness.passBothPriorities();

        assertThat(findPermanent(player1, creatureCardId)).isNull();
        assertThat(findPermanent(player1, auraCardId)).isNull();
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card().getId().equals(creatureCardId));
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card().getId().equals(auraCardId));
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        Permanent coffin = harness.addToBattlefieldAndReturn(player1, new TawnossCoffin());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(coffin), null, coffin.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Leaving the battlefield queues a return trigger that players can respond to")
    void leavingCoffinDoesNotReturnCreatureUntilTriggerResolves() {
        Permanent coffin = addReadyCoffin();
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        UUID creatureCardId = creature.getCard().getId();
        activate(coffin, creature);

        harness.setHand(player1, List.of(new Shatter()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, coffin.getId());

        assertThat(findPermanent(player2, creatureCardId)).isNull();
        assertThat(gd.exiledCards).extracting(entry -> entry.card().getId()).contains(creatureCardId);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        Permanent returned = findPermanent(player2, creatureCardId);
        assertThat(returned).isNotNull();
        assertThat(returned.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Returned Auras enter untapped under their own owners' control")
    void returnsAuraUntappedToItsOwner() {
        Permanent coffin = addReadyCoffin();
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player1, new HolyStrength());
        aura.setAttachedTo(creature.getId());
        aura.tap();
        activate(coffin, creature);

        harness.setHand(player1, List.of(new Twiddle()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, coffin.getId());
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        Permanent returnedCreature = findByCardId(player2, creature.getCard().getId());
        Permanent returnedAura = findByCardId(player1, aura.getCard().getId());
        assertThat(returnedCreature.isTapped()).isTrue();
        assertThat(returnedAura.getAttachedTo()).isEqualTo(returnedCreature.getId());
        assertThat(returnedAura.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Choosing not to untap keeps the creature exiled; choosing to untap later returns it")
    void mayKeepCoffinTappedDuringUntapStep() {
        Permanent coffin = addReadyCoffin();
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        activate(coffin, creature);

        untapStepWithMayPrompt(player1);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(coffin.isTapped()).isTrue();
        assertThat(findPermanent(player2, creature.getCard().getId())).isNull();

        untapStepWithMayPrompt(player1);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(coffin.isTapped()).isFalse();
        assertThat(findByCardId(player2, creature.getCard().getId()).isTapped()).isTrue();
    }

    @Test
    @DisplayName("Removing the Coffin before its activation resolves leaves the creature and Aura exiled")
    void sourceLeavesBeforeActivationResolves() {
        Permanent coffin = addReadyCoffin();
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent aura = harness.addToBattlefieldAndReturn(player2, new HolyStrength());
        aura.setAttachedTo(creature.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, battlefieldIndex(coffin), null, creature.getId());

        harness.setHand(player1, List.of(new Shatter()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, coffin.getId());
        harness.passBothPriorities();

        assertThat(findPermanent(player2, creature.getCard().getId())).isNull();
        assertThat(findPermanent(player2, aura.getCard().getId())).isNull();
        assertThat(gd.exiledCards).extracting(entry -> entry.card().getId())
                .contains(creature.getCard().getId(), aura.getCard().getId());
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Untapping before the activation resolves does not return the subsequently exiled creature")
    void untappingBeforeActivationResolvesWaitsForNextUntap() {
        Permanent coffin = addReadyCoffin();
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, battlefieldIndex(coffin), null, creature.getId());

        harness.setHand(player1, List.of(new Twiddle(), new Twiddle()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, coffin.getId());
        harness.handleMayAbilityChosen(player1, true);
        if (gd.stack.size() > 1) {
            harness.passBothPriorities();
        }
        harness.passBothPriorities();

        assertThat(coffin.isTapped()).isFalse();
        assertThat(findPermanent(player2, creature.getCard().getId())).isNull();
        assertThat(gd.exiledCards).extracting(entry -> entry.card().getId())
                .contains(creature.getCard().getId());

        harness.castAndResolveInstant(player1, 0, coffin.getId());
        harness.handleMayAbilityChosen(player1, true);
        assertThat(coffin.isTapped()).isTrue();
        untapStepWithMayPrompt(player1);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(findByCardId(player2, creature.getCard().getId()).isTapped()).isTrue();
    }

    private void untapStepWithMayPrompt(Player player) {
        harness.performUntapStep(player);
        harness.inMutationScope(() -> harness.getPlayerInputService().processNextMayAbility(gd));
    }

    private void activateCoffin(Permanent coffin, UUID targetId) {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, battlefieldIndex(coffin), null, targetId);
        harness.passBothPriorities();
    }

    private int battlefieldIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }

    private Permanent findPermanent(Player player, UUID cardId) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard().getId().equals(cardId))
                .findFirst()
                .orElse(null);
    }

    @Test
    @DisplayName("Each activation's delayed return is its own ability when the Coffin untaps")
    void eachActivationsReturnIsItsOwnAbility() {
        Permanent coffin = addReadyCoffin();
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.activateAbility(player1, battlefieldIndex(coffin), null, first.getId());
        harness.setHand(player1, List.of(new Twiddle()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, coffin.getId());
        harness.handleMayAbilityChosen(player1, true);
        if (gd.stack.size() > 1) {
            harness.passBothPriorities();
        }
        harness.activateAbility(player1, battlefieldIndex(coffin), null, second.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(findPermanent(player2, first.getCard().getId())).isNull();
        assertThat(findPermanent(player2, second.getCard().getId())).isNull();

        untapStepWithMayPrompt(player1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(1);
        harness.passBothPriorities();
        assertThat(findByCardId(player2, first.getCard().getId()).isTapped()).isTrue();
        assertThat(findByCardId(player2, second.getCard().getId()).isTapped()).isTrue();
    }
}
