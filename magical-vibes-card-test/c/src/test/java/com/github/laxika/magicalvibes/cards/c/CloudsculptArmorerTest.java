package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.f.FieryConfluence;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MistralCharger;
import com.github.laxika.magicalvibes.cards.n.NovijenSages;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Spellbook;
import com.github.laxika.magicalvibes.cards.v.VampireHexmage;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CloudsculptArmorer.class, FieryConfluence.class, GrizzlyBears.class, Plains.class,
        Shock.class, Spellbook.class, VampireHexmage.class, ChandraNalaar.class, NovijenSages.class,
        MistralCharger.class})
class CloudsculptArmorerTest extends BaseCardTest {

    @Test
    @DisplayName("Triggers once when a cost removes two counters from the same creature")
    void triggersOnceWhenACostRemovesTwoCountersFromOneCreature() {
        Permanent sages = addCreatureReady(player1, new NovijenSages());
        sages.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Permanent charger = addCreatureReady(player1, new MistralCharger());
        charger.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.addToBattlefield(player1, new CloudsculptArmorer());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.handlePermanentChosen(player1, sages.getId());
        harness.handlePermanentChosen(player1, sages.getId());

        assertThat(sages.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(charger.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals("Cloudsculpt Armorer"))
                .hasSize(1);
    }

    @Test
    @DisplayName("Entering puts a shield counter on target artifact or creature")
    void entersAndPutsShieldCounterOnTargetArtifactOrCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castArmorer(target);

        assertThat(target.getCounterCount(CounterType.SHIELD)).isEqualTo(1);
    }

    @Test
    @DisplayName("Seeks a nonland card when a counter is removed from a permanent you control")
    void seeksANonlandCardWhenACounterIsRemovedFromYourPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card sought = new GrizzlyBears();
        Card land = new Plains();
        harness.setLibrary(player1, List.of(land, sought));
        castArmorer(target);

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(target.getCounterCount(CounterType.SHIELD)).isZero();
        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.playerHands.get(player1.getId())).contains(sought);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
    }

    @Test
    @DisplayName("Doesn't trigger when counters are removed from an opponent's permanent")
    void doesNotTriggerWhenCountersAreRemovedFromAnOpponentsPermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        target.setCounterCount(CounterType.SHIELD, 1);
        Card sought = new GrizzlyBears();
        harness.setLibrary(player1, List.of(sought));
        Permanent armorer = harness.addToBattlefieldAndReturn(player1, new CloudsculptArmorer());

        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(target.getCounterCount(CounterType.SHIELD)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(sought);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(sought);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(armorer);
    }

    @Test
    @DisplayName("Its enter ability can't target a land")
    void cannotTargetALandWithItsEnterTheBattlefieldAbility() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Plains());
        harness.setHand(player1, List.of(new CloudsculptArmorer()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can put the shield counter on a noncreature artifact")
    void canPutAShieldCounterOnANoncreatureArtifact() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Spellbook());

        castArmorer(target);

        assertThat(target.getCounterCount(CounterType.SHIELD)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can put the shield counter on an opponent's creature")
    void canPutAShieldCounterOnAnOpponentsCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castArmorer(target);

        assertThat(target.getCounterCount(CounterType.SHIELD)).isEqualTo(1);
    }

    @Test
    @DisplayName("Seeks when its own shield counter is removed")
    void seeksWhenItsOwnShieldCounterIsRemoved() {
        Permanent armorer = harness.addToBattlefieldAndReturn(player1, new CloudsculptArmorer());
        armorer.setCounterCount(CounterType.SHIELD, 1);
        Card sought = new GrizzlyBears();
        harness.setLibrary(player1, List.of(sought));
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, armorer.getId());
        resolveAllTriggers();

        assertThat(armorer.getCounterCount(CounterType.SHIELD)).isZero();
        assertThat(armorer.getMarkedDamage()).isZero();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(sought);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Seeking with only lands in the library leaves it unchanged")
    void seekingWithOnlyLandsLeavesTheLibraryUnchanged() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card land = new Plains();
        harness.setLibrary(player1, List.of(land));
        castArmorer(target);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(target.getCounterCount(CounterType.SHIELD)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
    }

    @Test
    @DisplayName("Separate shield removals during one spell each seek a card")
    void separateShieldRemovalsDuringOneSpellEachSeekACard() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        target.setCounterCount(CounterType.SHIELD, 3);
        harness.addToBattlefield(player1, new CloudsculptArmorer());
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        harness.setLibrary(player1, List.of(first, second, third));
        harness.setHand(player1, List.of(new FieryConfluence()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castSorcery(player1, 0,
                ChooseOneEffect.encodeRepeatedModeSelection(3, 0, 0, 0));
        resolveAllTriggers();

        assertThat(target.getCounterCount(CounterType.SHIELD)).isZero();
        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(first, second, third);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("One removal of counters of several kinds seeks once")
    void removalOfSeveralKindsAtOnceSeeksOnce() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        target.setCounterCount(CounterType.SHIELD, 1);
        target.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.addToBattlefield(player1, new CloudsculptArmorer());
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        harness.setLibrary(player1, List.of(first, second));
        harness.setHand(player1, List.of());
        harness.addToBattlefield(player2, new VampireHexmage());

        harness.activateAbility(player2, 0, null, target.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(target.getCounterCount(CounterType.SHIELD)).isZero();
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Paying a loyalty cost seeks, the ability going on the stack above the activated one")
    void loyaltyCostRemovalSeeks() {
        Permanent chandra = harness.addToBattlefieldAndReturn(player1, new ChandraNalaar());
        chandra.setCounterCount(CounterType.LOYALTY, 6);
        chandra.setSummoningSick(false);
        harness.addToBattlefield(player1, new CloudsculptArmorer());
        Card sought = new GrizzlyBears();
        harness.setLibrary(player1, List.of(sought));
        harness.setHand(player1, List.of());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(chandra), 1, 2,
                bears.getId());

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Cloudsculpt Armorer");
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Chandra Nalaar");
        resolveAllTriggers();

        assertThat(chandra.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(sought);
    }

    private void castArmorer(Permanent target) {
        harness.setHand(player1, List.of(new CloudsculptArmorer()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();
    }
}
