package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Boltfire;
import com.github.laxika.magicalvibes.cards.o.OtterPenguin;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.cards.t.Twincast;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({
        AangSwiftSavior.class,
        AangAndLaOceansFury.class,
        AvatarAang.class,
        AangMasterOfElements.class,
        Boltfire.class,
        OtterPenguin.class,
        LightningStrike.class,
        Twincast.class
})
class AangSwiftSaviorTest extends BaseCardTest {

    @Test
    @DisplayName("ETB airbends another creature and grants its owner a generic alternative cost")
    void airbendsAnotherCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OtterPenguin());
        harness.setHand(player1, List.of(new AangSwiftSavior()));
        addAangMana();

        harness.castCreature(player1, 0, 0);
        harness.passBothPriorities();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(target.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(target.getOriginalCard().getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, target.getOriginalCard().getId())).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("ETB can airbend a spell on the stack")
    void airbendsSpellOnStack() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new OtterPenguin());
        LightningStrike lightningStrike = new LightningStrike();
        AangSwiftSavior aangCard = new AangSwiftSavior();
        harness.setHand(player1, List.of(lightningStrike, aangCard));
        harness.addMana(player1, ManaColor.RED, 1);
        addAangMana();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castInstant(player1, 0, creature.getId());
        harness.castCreature(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(lightningStrike.getId()));

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(lightningStrike.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(lightningStrike.getId()));
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(lightningStrike.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holder(gd, lightningStrike.getId())).isEqualTo(player1.getId());
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(lightningStrike.getId())
                && entry.getEntryType() == StackEntryType.INSTANT_SPELL);
    }

    @Test
    @DisplayName("Waterbend transforms Aang")
    void waterbendTransformsAang() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AangSwiftSavior());
        for (int i = 0; i < 7; i++) {
            addCreatureReady(player1, new OtterPenguin());
        }

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(aang.isTransformed()).isTrue();
        assertThat(aang.getCard()).isInstanceOf(AangAndLaOceansFury.class);
    }

    @Test
    @DisplayName("Aang and La puts counters on each tapped creature you control when it attacks")
    void attackCountersTappedCreatures() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AangSwiftSavior());
        aang.setCard(aang.getOriginalCard().getBackFaceCard());
        aang.setTransformed(true);
        aang.setSummoningSick(false);
        Permanent tappedCreature = addCreatureReady(player1, new OtterPenguin());
        Permanent untappedCreature = addCreatureReady(player1, new OtterPenguin());
        tappedCreature.tap();

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(tappedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(untappedCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Two pending waterbend activations leave Aang on his back face")
    void pendingWaterbendActivationsDoNotTransformBack() {
        Permanent aang = harness.addToBattlefieldAndReturn(player1, new AangSwiftSavior());
        harness.addMana(player1, ManaColor.COLORLESS, 16);

        harness.activateAbility(player1, 0, null, null);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.activateAbility(player1, 0, null, null);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(aang.isTransformed()).isTrue();
        assertThat(aang.getCard()).isInstanceOf(AangAndLaOceansFury.class);
    }

    @Test
    @DisplayName("Aang can enter without airbending when there are no other creatures or spells")
    void entersWithoutLegalAirbendTarget() {
        harness.setHand(player1, List.of(new AangSwiftSavior()));
        addAangMana();

        harness.castCreature(player1, 0, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Aang, Swift Savior");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @DisplayName("An airbent spell can be recast for two generic mana")
    void recastsAirbentSpellForGenericMana() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OtterPenguin());
        LightningStrike strike = new LightningStrike();
        harness.setHand(player1, List.of(strike, new AangSwiftSavior()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        addAangMana();
        harness.castInstant(player1, 0, target.getId());
        harness.castCreature(player1, 0, 0);
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(strike.getId()));
        harness.passBothPriorities();

        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castFromExile(player1, strike.getId(), target.getId());
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(strike.getId())).isNull();
        harness.assertInGraveyard(player1, "Lightning Strike");
        harness.assertInGraveyard(player2, "Otter-Penguin");
    }

    @Test
    @DisplayName("The attack trigger checks tapped creatures and their controller at resolution")
    void attackCountersUseTappedStateAtResolution() {
        Permanent aang = addCreatureReady(player1, new AangSwiftSavior());
        harness.addMana(player1, ManaColor.COLORLESS, 8);
        harness.activateAbility(player1, 0, null, null);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();
        Permanent untappedBeforeResolution = addCreatureReady(player1, new OtterPenguin());
        Permanent tappedBeforeResolution = addCreatureReady(player1, new OtterPenguin());
        Permanent opponent = addCreatureReady(player2, new OtterPenguin());
        untappedBeforeResolution.tap();
        opponent.tap();

        declareAttackers(player1, List.of(0));
        untappedBeforeResolution.untap();
        tappedBeforeResolution.tap();
        resolveAllTriggers();

        assertThat(aang.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(untappedBeforeResolution.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(tappedBeforeResolution.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(opponent.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Aang cannot target himself and may decline to airbend another creature")
    void mayDeclineAirbendWithLegalTarget() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OtterPenguin());
        harness.setHand(player1, List.of(new AangSwiftSavior()));
        addAangMana();
        harness.castCreature(player1, 0, 0);
        harness.passBothPriorities();

        Permanent aang = findPermanent(player1, "Aang, Swift Savior");
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(target.getId()).doesNotContain(aang.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Aang, Swift Savior");
        harness.assertOnBattlefield(player2, "Otter-Penguin");
        assertThat(gd.exiledCards).isEmpty();
    }

    @Test
    @DisplayName("The owner of an airbent creature can recast it for two generic mana")
    void ownerRecastsAirbentCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new OtterPenguin());
        harness.setHand(player1, List.of(new AangSwiftSavior()));
        addAangMana();
        harness.castCreature(player1, 0, 0);
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player2, "Otter-Penguin");

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castFromExile(player2, target.getOriginalCard().getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Otter-Penguin");
        assertThat(gd.findExiledCard(target.getOriginalCard().getId())).isNull();
    }

    @Test
    @DisplayName("Airbending a copy of a spell counts as airbending")
    void airbendingSpellCopyTriggersAirbendAbilities() {
        harness.addToBattlefield(player1, new AvatarAang());
        LightningStrike strike = new LightningStrike();
        harness.setLibrary(player1, List.of(new OtterPenguin(), new OtterPenguin()));
        harness.setHand(player1, List.of(strike, new Twincast(), new AangSwiftSavior()));
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, player2.getId());
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, strike.getId());
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.stack.getLast().isCopy()).isTrue();
        UUID copyId = gd.stack.getLast().getTargetableId();

        addAangMana();
        harness.castCreature(player1, 0, 0);
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(copyId));
        resolveAllTriggers();

        harness.assertLife(player2, 17);
        assertThat(gd.findExiledCard(copyId)).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("An airbent flashforward spell goes to the bottom of its owner's library instead of exile")
    void airbentFlashforwardSpellGoesToLibraryBottom() {
        Boltfire bolt = new Boltfire();
        OtterPenguin top = new OtterPenguin();
        harness.setLibrary(player1, List.of(top));
        harness.setExile(player1, List.of(bolt));
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castFromExileWithFlashforward(player1, bolt.getId(), player2.getId());
        harness.setHand(player2, List.of(new AangSwiftSavior()));
        addAangMana(player2);

        harness.passPriority(player1);
        harness.castCreature(player2, 0, 0);
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player2, List.of(bolt.getId()));
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        assertThat(gd.findExiledCard(bolt.getId())).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top, bolt);
    }

    private void addAangMana() {
        addAangMana(player1);
    }

    private void addAangMana(Player player) {
        harness.addMana(player, ManaColor.WHITE, 1);
        harness.addMana(player, ManaColor.BLUE, 1);
        harness.addMana(player, ManaColor.COLORLESS, 1);
    }

}
