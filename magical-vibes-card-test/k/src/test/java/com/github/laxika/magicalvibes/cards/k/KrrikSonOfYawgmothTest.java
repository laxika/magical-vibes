package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PlayersCantLoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.cards.g.GrinningDemon;
import com.github.laxika.magicalvibes.cards.a.AngelOfJubilation;
import com.github.laxika.magicalvibes.cards.s.Shriekmaw;
import com.github.laxika.magicalvibes.cards.b.BarrenMoor;
import com.github.laxika.magicalvibes.cards.b.Bloodtracker;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.d.Derelor;
import com.github.laxika.magicalvibes.cards.d.DiregrafGhoul;
import com.github.laxika.magicalvibes.cards.b.BeseechTheQueen;
import com.github.laxika.magicalvibes.cards.b.BlindObedience;
import com.github.laxika.magicalvibes.cards.n.NihilSpellbomb;
import com.github.laxika.magicalvibes.cards.s.ScreechingBat;
import com.github.laxika.magicalvibes.cards.s.SolRing;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.z.ZofShade;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.cast.CastStart;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({KrrikSonOfYawgmoth.class, DarkRitual.class, ZofShade.class,
        BeseechTheQueen.class, BlindObedience.class, SolRing.class, NihilSpellbomb.class})
class KrrikSonOfYawgmothTest extends BaseCardTest {

    private Permanent addKrrik() {
        Permanent krrik = harness.addToBattlefieldAndReturn(player1, new KrrikSonOfYawgmoth());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        return krrik;
    }

    @Test
    void mayPayTwoLifeForEachBlackManaInAspellCost() {
        Permanent krrik = addKrrik();
        harness.setHand(player1, List.of(new DarkRitual()));

        harness.castInstant(player1, 0);

        harness.assertLife(player1, 18);
        resolveAllTriggers();

        assertThat(krrik.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void blackManaIsUsedBeforePayingLife() {
        Permanent krrik = addKrrik();
        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);

        harness.assertLife(player1, 20);
        resolveAllTriggers();

        assertThat(krrik.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    void mayPayLifeForBlackActivatedAbilityCosts() {
        addKrrik();
        Permanent shade = harness.addToBattlefieldAndReturn(player1, new ZofShade());
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 1, null, null);

        harness.assertLife(player1, 18);
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, shade)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, shade)).isEqualTo(2);
    }

    @Test
    void counterTriggerResolvesBeforeBlackSpell() {
        Permanent krrik = addKrrik();
        harness.setHand(player1, List.of(new DarkRitual()));

        harness.castInstant(player1, 0);

        assertThat(krrik.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.passBothPriorities();

        assertThat(krrik.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
        harness.assertNotInGraveyard(player1, "Dark Ritual");
        resolveAllTriggers();
        harness.assertInGraveyard(player1, "Dark Ritual");
    }

    @Test
    void opponentsBlackSpellDoesNotTriggerKrrik() {
        Permanent krrik = addKrrik();
        harness.setHand(player2, List.of(new DarkRitual()));
        harness.addMana(player2, ManaColor.BLACK, 1);

        harness.castInstant(player2, 0);
        resolveAllTriggers();

        assertThat(krrik.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    void colorlessSpellDoesNotTriggerKrrikEvenWhenPaidWithBlackMana() {
        Permanent krrik = addKrrik();
        harness.setHand(player1, List.of(new SolRing()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castArtifact(player1, 0);
        resolveAllTriggers();

        assertThat(krrik.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertLife(player1, 20);
        harness.assertOnBattlefield(player1, "Sol Ring");
    }

    @Test
    void cannotPayLifeForGenericMana() {
        addKrrik();
        harness.setHand(player1, List.of(new SolRing()));

        assertThatThrownBy(() -> harness.castArtifact(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.assertLife(player1, 20);
        harness.assertInHand(player1, "Sol Ring");
    }

    @Test
    void cannotPayMoreLifeThanAvailableForBlackSpellCost() {
        addKrrik();
        harness.setLife(player1, 1);
        harness.setHand(player1, List.of(new DarkRitual()));

        assertThatThrownBy(() -> harness.castInstant(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.assertLife(player1, 1);
        harness.assertInHand(player1, "Dark Ritual");
    }

    @Test
    void cannotPayMoreLifeThanAvailableForBlackActivationCost() {
        addKrrik();
        harness.addToBattlefield(player1, new ZofShade());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.setLife(player1, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertLife(player1, 1);
    }

    @Test
    void mayPayLifeForMonocoloredHybridBlackSymbols() {
        Permanent krrik = addKrrik();
        harness.setHand(player1, List.of(new BeseechTheQueen()));

        harness.castSorcery(player1, 0);

        harness.assertLife(player1, 14);
        harness.passBothPriorities();
        assertThat(krrik.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    void mayPayLifeForExtortWhileItsTriggerResolves() {
        addKrrik();
        harness.addToBattlefield(player1, new BlindObedience());
        harness.setHand(player1, List.of(new SolRing()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        harness.assertLife(player1, 19);
        harness.assertLife(player2, 19);
        harness.assertOnBattlefield(player1, "Sol Ring");
    }

    @Test
    void activatedAbilityDoesNotTriggerBlackSpellCounter() {
        Permanent krrik = addKrrik();
        harness.addToBattlefield(player1, new ZofShade());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 1, null, null);
        resolveAllTriggers();

        harness.assertLife(player1, 18);
        assertThat(krrik.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    void lifelinkGainsLifeFromCombatDamage() {
        Permanent krrik = addKrrik();
        krrik.setSummoningSick(false);
        harness.setLife(player1, 10);

        declareAttackers(List.of(0));
        resolveCombat();

        harness.assertLife(player1, 12);
        harness.assertLife(player2, 18);
    }

    @Test
    void castingKrrikDoesNotTriggerItsOwnAbility() {
        harness.setHand(player1, List.of(new KrrikSonOfYawgmoth()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.assertLife(player1, 14);
        assertThat(findPermanent(player1, "K'rrik, Son of Yawgmoth")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A spellbomb's \"you may pay {B}\" is paid with 2 life when no black mana is floating")
    void paysASpellbombsBlackManaWithLife() {
        addKrrik();
        harness.addToBattlefield(player1, new NihilSpellbomb());
        int handBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 1, null, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.assertLife(player1, 18);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @CardUsed({ScreechingBat.class, Swamp.class})
    @DisplayName("A {2}{B}{B} \"you may pay\" payable only with untapped Swamps and 2 life is asked, and paid that way")
    void asksARansomPayableOnlyWithManaNotYetMadeAndLife() {
        harness.addToBattlefield(player1, new KrrikSonOfYawgmoth());
        Permanent bat = harness.addToBattlefieldAndReturn(player1, new ScreechingBat());
        for (int i = 0; i < 3; i++) {
            harness.addToBattlefield(player1, new Swamp());
        }
        harness.setLife(player1, 3);

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(bat.isTransformed()).isTrue();
        harness.assertLife(player1, 1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The black mana of an ability's cost may be paid with 2 life while black mana is available")
    void choosesLifeForAnAbilityWhileBlackManaIsAvailable() {
        addKrrik();
        harness.addToBattlefield(player1, new ZofShade());
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.activateAbility(player1, 1, null, null);
        harness.assertLife(player1, 20);
        assertThat(gd.stack).isEmpty();
        harness.handleXValueChosen(player1, 1);

        harness.assertLife(player1, 18);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed(BarrenMoor.class)
    @DisplayName("Cycling for {B} asks between the mana and 2 life, and pays what is chosen")
    void choosesLifeForCycling() {
        addKrrik();
        harness.setHand(player1, List.of(new BarrenMoor()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateHandAbility(player1, 0, null);
        harness.assertInHand(player1, "Barren Moor");
        harness.handleXValueChosen(player1, 1);

        harness.assertLife(player1, 18);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        harness.assertInGraveyard(player1, "Barren Moor");
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @CardUsed(BarrenMoor.class)
    @DisplayName("Cycling for {B} with no mana and 1 life can't be paid")
    void cannotCycleWithoutManaOrLife() {
        addKrrik();
        harness.setHand(player1, List.of(new BarrenMoor()));
        harness.setLife(player1, 1);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertLife(player1, 1);
        harness.assertInHand(player1, "Barren Moor");
    }

    @Test
    @CardUsed(Bloodtracker.class)
    @DisplayName("Life another cost takes can't also pay for the black mana")
    void lifeOfAnotherCostIsNotPaidTwice() {
        addKrrik();
        Permanent tracker = harness.addToBattlefieldAndReturn(player1, new Bloodtracker());
        harness.setLife(player1, 4);
        assertThat(canActivate(tracker)).isTrue();
        harness.setLife(player1, 3);

        assertThat(canActivate(tracker)).isFalse();
        assertThatThrownBy(() -> harness.activateAbility(player1, 1, null, null))
                .isInstanceOf(IllegalStateException.class);
        harness.assertLife(player1, 3);

        harness.addMana(player1, ManaColor.BLACK, 1);
        assertThat(canActivate(tracker)).isTrue();
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        harness.assertLife(player1, 1);
        assertThat(tracker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @CardUsed(Shriekmaw.class)
    @DisplayName("The black mana of an alternative cost can be paid with life")
    void alternativeCostPaidWithLife() {
        addKrrik();
        harness.setHand(player1, List.of(new Shriekmaw()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThat(harness.publishedGameState(player1).playableCardIndices()).contains(0);

        harness.castCreatureWithAlternateCost(player1, 0, List.of());

        harness.assertLife(player1, 18);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({GrinningDemon.class, AngelOfJubilation.class})
    @DisplayName("The black mana of a morph cost can be paid with life, a special action no Angel of Jubilation stops")
    void morphCostPaidWithLife() {
        harness.addToBattlefield(player2, new AngelOfJubilation());
        Permanent demon = faceDownDemon();

        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(demon));

        assertThat(demon.isFaceDown()).isFalse();
        harness.assertLife(player1, 16);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed(GrinningDemon.class)
    @DisplayName("A morph cost isn't paid with more life than the player has, and the refused turn-up costs nothing")
    void morphCostTakesNoMoreLifeThanThePlayerHas() {
        Permanent demon = faceDownDemon();
        harness.setLife(player1, 3);

        assertThatThrownBy(() -> harness.turnFaceUp(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(demon)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(demon.isFaceDown()).isTrue();
        harness.assertLife(player1, 3);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @CardUsed(GrinningDemon.class)
    @DisplayName("A player who can't lose life can't pay life for a morph cost's black mana")
    void morphCostNotPaidWithLifeByPlayerWhoCannotLoseLife() {
        Permanent demon = faceDownDemon();
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null, player1.getId(),
                new PlayersCantLoseLifeEffect(Subjects.you()), player1.getId(), Duration.UNTIL_END_OF_TURN));

        assertThatThrownBy(() -> harness.turnFaceUp(player1,
                gd.playerBattlefields.get(player1.getId()).indexOf(demon)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(demon.isFaceDown()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @CardUsed({Derelor.class, DiregrafGhoul.class})
    @DisplayName("The black mana a cost increase adds can be paid with life like that of the mana cost")
    void coloredCostIncreasePaidWithLife() {
        addKrrik();
        harness.addToBattlefield(player1, new Derelor());
        DiregrafGhoul ghoul = new DiregrafGhoul();
        harness.setHand(player1, List.of(ghoul));

        harness.beginCast(player1, CastStart.fromHand(0));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue()).isEqualTo(2);
        harness.handleXValueChosen(player1, 2);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == ghoul);
        harness.assertLife(player1, 16);
    }

    @Test
    @CardUsed({Derelor.class, DiregrafGhoul.class})
    @DisplayName("One black mana of an increased cost can be paid with life and the other with mana")
    void coloredCostIncreasePaidWithLifeAndMana() {
        addKrrik();
        harness.addToBattlefield(player1, new Derelor());
        DiregrafGhoul ghoul = new DiregrafGhoul();
        harness.setHand(player1, List.of(ghoul));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.beginCast(player1, CastStart.fromHand(0));
        harness.handleXValueChosen(player1, 1);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == ghoul);
        harness.assertLife(player1, 18);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    private boolean canActivate(Permanent permanent) {
        return gs.canActivateAbility(gd, player1.getId(), permanent, 0, gd.playerManaPools.get(player1.getId()));
    }

    private Permanent faceDownDemon() {
        addKrrik();
        harness.setHand(player1, List.of(new GrinningDemon()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        resolveAllTriggers();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        return findPermanent(player1, "Grinning Demon");
    }
}
