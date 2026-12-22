package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DrudgeSkeletons;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HopefulVigil;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.r.RodOfRuin;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AgathasSoulCauldron.class, ArgothianSprite.class, DrudgeSkeletons.class, GrizzlyBears.class,
        HopefulVigil.class, LlanowarElves.class, RodOfRuin.class})
class AgathasSoulCauldronTest extends BaseCardTest {

    @Test
    void exilesCreatureAndPutsCounterOnTargetCreature() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Card skeletons = new DrudgeSkeletons();
        harness.setGraveyard(player1, new ArrayList<>(List.of(skeletons)));

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(skeletons.getId()));
        harness.passBothPriorities();

        assertThat(gd.getCardsExiledByPermanent(cauldron.getId())).containsExactly(skeletons);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.getCardsExiledByPermanent(cauldron.getId())).containsExactly(skeletons);
    }

    @Test
    void doesNotPutCounterWhenExiledCardIsNotCreature() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Card rod = new RodOfRuin();
        harness.setGraveyard(player1, new ArrayList<>(List.of(rod)));

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(rod.getId()));
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.getCardsExiledByPermanent(cauldron.getId())).containsExactly(rod);
    }

    @Test
    void counteredCreatureGainsActivatedAbilitiesOfExiledCreatureAndCanUseAnyManaColor() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Card skeletons = new DrudgeSkeletons();
        gd.addToExile(player1.getId(), skeletons, cauldron.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(bears.getId())).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void creatureWithoutCounterDoesNotGainExiledCreatureAbilities() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        gd.addToExile(player1.getId(), new DrudgeSkeletons(), cauldron.getId());

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void canExileOpponentsCreatureWithoutControllingAnyCreatures() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Card skeletons = new DrudgeSkeletons();
        harness.setGraveyard(player2, new ArrayList<>(List.of(skeletons)));

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(skeletons.getId()));
        harness.passBothPriorities();

        assertThat(gd.getCardsExiledByPermanent(cauldron.getId())).containsExactly(skeletons);
        assertThat(gd.playerGraveyards.get(player2.getId())).isEmpty();
    }

    @Test
    void nativeCreatureAbilityCanUseAnyColorWithoutCounters() {
        addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent skeletons = addCreatureReady(player1, new DrudgeSkeletons());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(skeletons.getId())).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void opponentsCounteredCreatureDoesNotGainAbilities() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.addToExile(player1.getId(), new DrudgeSkeletons(), cauldron.getId());
        harness.addMana(player2, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void removingLastCounterRemovesGrantedAbility() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.addToExile(player1.getId(), new DrudgeSkeletons(), cauldron.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 0);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The counter can be put only on a creature you control")
    void counterTargetsOnlyCreaturesYouControl() {
        addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent otherBears = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new RodOfRuin());
        addCreatureReady(player2, new GrizzlyBears());
        Card skeletons = new DrudgeSkeletons();
        harness.setGraveyard(player2, new ArrayList<>(List.of(skeletons)));

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(skeletons.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactlyInAnyOrder(bears.getId(), otherBears.getId());
    }

    @Test
    @DisplayName("No counter is put on a creature when the targeted card left the graveyard before resolution")
    void noCounterWhenTargetLeftGraveyard() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Card skeletons = new DrudgeSkeletons();
        harness.setGraveyard(player2, new ArrayList<>(List.of(skeletons)));

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(skeletons.getId()));
        harness.setGraveyard(player2, new ArrayList<>());
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.getCardsExiledByPermanent(cauldron.getId())).isEmpty();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A creature given the counter by the Cauldron can use the exiled card's mana ability")
    void creatureGivenCounterGainsManaAbility() {
        addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Card elves = new LlanowarElves();
        harness.setGraveyard(player2, new ArrayList<>(List.of(elves)));
        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(elves.getId()));
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, bears.getId());
        harness.passBothPriorities();

        harness.activateAbility(player1, 1, 0, null, null);

        assertThat(bears.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A summoning-sick creature can't use a gained ability with {T} in its cost")
    void summoningSickCreatureCannotUseGainedTapAbility() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setSummoningSick(true);
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.addToExile(player1.getId(), new LlanowarElves(), cauldron.getId());

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(bears.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A gained ability that names its own card affects the creature that gained it")
    void gainedAbilityRefersToCreatureThatGainedIt() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent otherBears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        otherBears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.addToExile(player1.getId(), new ArgothianSprite(), cauldron.getId());
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(otherBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("A creature gains the abilities of every creature card exiled with the Cauldron")
    void gainsAbilitiesOfAllExiledCreatureCards() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.addToExile(player1.getId(), new DrudgeSkeletons(), cauldron.getId());
        gd.addToExile(player2.getId(), new LlanowarElves(), cauldron.getId());

        // The Elves' green mana pays for the Skeletons' {B} ability.
        harness.activateAbility(player1, 1, 1, null, null);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(bears.getId())).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Abilities of an exiled noncreature card are not gained")
    void noncreatureCardGrantsNoAbilities() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.addToExile(player1.getId(), new RodOfRuin(), cauldron.getId());

        assertThat(gs.getEffectiveActivatedAbilities(gd, bears)).isEmpty();
    }

    @Test
    @DisplayName("A noncreature permanent with a +1/+1 counter gains no abilities")
    void noncreaturePermanentWithCounterGainsNoAbilities() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        cauldron.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.addToExile(player1.getId(), new DrudgeSkeletons(), cauldron.getId());

        assertThat(gs.getEffectiveActivatedAbilities(gd, cauldron)).hasSize(1);
    }

    @Test
    @DisplayName("Gained abilities and the mana permission end when the Cauldron leaves the battlefield")
    void leavingBattlefieldEndsBothStaticAbilities() {
        Permanent cauldron = addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new DrudgeSkeletons());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        gd.addToExile(player1.getId(), new DrudgeSkeletons(), cauldron.getId());
        assertThat(gs.getEffectiveActivatedAbilities(gd, bears)).hasSize(1);

        gd.playerBattlefields.get(player1.getId()).remove(cauldron);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThat(gs.getEffectiveActivatedAbilities(gd, bears)).isEmpty();
        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The mana permission doesn't cover abilities of noncreature permanents")
    void manaPermissionDoesNotCoverNoncreaturePermanents() {
        addCreatureReady(player1, new AgathasSoulCauldron());
        Permanent vigil = addCreatureReady(player1, new HopefulVigil());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(vigil);
    }

    @Test
    @DisplayName("The mana permission doesn't cover creatures an opponent controls")
    void manaPermissionDoesNotCoverOpponentsCreatures() {
        addCreatureReady(player1, new AgathasSoulCauldron());
        addCreatureReady(player2, new DrudgeSkeletons());
        harness.addMana(player2, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }
}
