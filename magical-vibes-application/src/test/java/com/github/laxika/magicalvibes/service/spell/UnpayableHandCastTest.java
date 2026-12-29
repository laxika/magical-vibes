package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.cards.u.UrnOfGodfire;
import com.github.laxika.magicalvibes.cards.a.AngelOfJubilation;
import com.github.laxika.magicalvibes.cards.a.AbhorrentOculus;
import com.github.laxika.magicalvibes.cards.b.BenevolentRiverSpirit;
import com.github.laxika.magicalvibes.cards.b.BiteDownOnCrime;
import com.github.laxika.magicalvibes.cards.b.BoneSplinters;
import com.github.laxika.magicalvibes.cards.d.DargoTheShipwrecker;
import com.github.laxika.magicalvibes.cards.d.DeepAnalysis;
import com.github.laxika.magicalvibes.cards.e.AwakenTheBloodAvatar;
import com.github.laxika.magicalvibes.cards.e.ElderDeepFiend;
import com.github.laxika.magicalvibes.cards.h.HierophantBioTitan;
import com.github.laxika.magicalvibes.cards.h.HogaakArisenNecropolis;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LiesaShroudOfDusk;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.t.TormentingVoice;
import com.github.laxika.magicalvibes.cards.t.TreasureCruise;
import com.github.laxika.magicalvibes.cards.t.TurtleDuck;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.f.ForceOfWill;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * A cast from the hand whose total cost can't be paid never leaves the game stuck: the cast is refused and reversed,
 * with nothing paid and the card back in the hand (CR 734.1), or, when its caster still has mana abilities to activate,
 * it stops at its payment step, which its caster may answer by not casting it (CR 601.2g, 601.2h). The hand cast has
 * no availability gate before it, so the cast's own cost checks decide this.
 */
class UnpayableHandCastTest extends BaseCardTest {

    @BeforeEach
    void setUpMainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("A hand spell its mana can't pay for is refused, with the card still in hand and nothing paid")
    void unaffordableHandSpellIsRefused() {
        Card bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0)).isInstanceOf(IllegalStateException.class);

        assertNothingHappened(bears);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("A kicked hand spell whose kicker its mana can't pay for is refused, with the card still in hand")
    void unaffordableKickedSpellIsRefused() {
        Card burst = new BurstLightning();
        harness.setHand(player1, List.of(burst));
        harness.addMana(player1, ManaColor.RED, 2);
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

        assertThatThrownBy(() -> harness.castKickedInstant(player1, 0, giant.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertNothingHappened(burst);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(2);
        harness.assertOnBattlefield(player2, "Hill Giant");
    }

    @Test
    @DisplayName("An alternative cost whose life payment is prohibited is refused, with no card exiled and no life paid")
    void alternativeCostWithUnpayableExtraCostIsRefused() {
        harness.addToBattlefield(player2, new AngelOfJubilation());
        Card forceOfWill = new ForceOfWill();
        Card counterspell = new Counterspell();
        harness.setHand(player1, List.of(forceOfWill, counterspell));
        Card bears = new GrizzlyBears();
        harness.setHand(player2, List.of(bears));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.forceActivePlayer(player2);
        harness.castCreature(player2, 0);
        harness.passPriority(player2);
        int lifeBefore = gd.getLife(player1.getId());

        assertThatThrownBy(() -> harness.castInstantWithAlternateExileFromHand(player1, 0, bears.getId(), 1))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forceOfWill, counterspell);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A hand spell whose payment step is asked stops there, and not casting it leaves the card in hand")
    void unaffordableCastAskingForPaymentCanBeGivenUp() {
        Card bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addToBattlefield(player1, new Forest());

        gs.playCard(gd, player1, CastRequest.forCard(0).openSteps(EnumSet.of(CastStep.PAYMENT)).build());

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertNothingHappened(bears);
    }

    @Test
    @DisplayName("A spell with a sacrifice additional cost its mana can't pay for sacrifices nothing")
    void unaffordableSacrificeAdditionalCostSacrificesNothing() {
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        Card splinters = new BoneSplinters();
        harness.setHand(player1, List.of(splinters));

        assertThatThrownBy(() -> harness.castSorceryWithSacrifice(player1, 0, target.getId(), fodder.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertNothingHappened(splinters);
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A sorcery whose sacrifice cost reduction leaves mana it can't pay for sacrifices nothing")
    void unaffordableSorceryAfterSacrificeReductionSacrificesNothing() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card avatar = new AwakenTheBloodAvatar();
        harness.setHand(player1, List.of(avatar));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castCreatureWithCounterCostReduction(player1, 0,
                List.of(first.getId(), second.getId()))).isInstanceOf(IllegalStateException.class);

        assertNothingHappened(avatar);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(first, second);
        assertPool(ManaColor.BLACK, 1);
        assertPool(ManaColor.RED, 1);
    }

    @Test
    @DisplayName("A creature whose sacrifice cost reduction leaves mana it can't pay for sacrifices nothing")
    void unaffordableCreatureAfterSacrificeReductionSacrificesNothing() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card dargo = new DargoTheShipwrecker();
        harness.setHand(player1, List.of(dargo));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castCreatureWithSacrificeForReduction(player1, 0, null,
                List.of(first.getId(), second.getId()))).isInstanceOf(IllegalStateException.class);

        assertNothingHappened(dargo);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(first, second);
        assertPool(ManaColor.COLORLESS, 1);
    }

    @Test
    @DisplayName("A spell whose counter-removal cost reduction leaves mana it can't pay for removes no counters")
    void unaffordableSpellAfterCounterReductionRemovesNoCounters() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        creature.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        Card titan = new HierophantBioTitan();
        harness.setHand(player1, List.of(titan));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castCreatureWithCounterCostReduction(player1, 0,
                List.of(creature.getId(), creature.getId()))).isInstanceOf(IllegalStateException.class);

        assertNothingHappened(titan);
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertPool(ManaColor.GREEN, 1);
    }

    @Test
    @DisplayName("A spell whose waterbend leaves mana it can't pay for taps nothing")
    void unaffordableSpellAfterWaterbendTapsNothing() {
        List<Permanent> ducks = addDucks(5);
        Card spirit = new BenevolentRiverSpirit();
        harness.setHand(player1, List.of(spirit));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castCreatureTappingPermanents(player1, 0,
                ducks.stream().map(Permanent::getId).toList())).isInstanceOf(IllegalStateException.class);

        assertNothingHappened(spirit);
        assertThat(ducks).noneMatch(Permanent::isTapped);
        assertPool(ManaColor.BLUE, 1);
    }

    @Test
    @DisplayName("A waterbending spell that stops at its payment step has tapped nothing, and not casting it keeps it so")
    void waterbendingSpellAskingForPaymentTapsNothing() {
        List<Permanent> ducks = addDucks(5);
        harness.addToBattlefield(player1, new Island());
        Card spirit = new BenevolentRiverSpirit();
        harness.setHand(player1, List.of(spirit));

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .pay(CostPayment.permanents(CostKey.additional(0), ducks.stream().map(Permanent::getId).toList()))
                .waterbendPaid(false).openSteps(EnumSet.of(CastStep.PAYMENT)).build());

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(ducks).noneMatch(Permanent::isTapped);
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertNothingHappened(spirit);
        assertThat(ducks).noneMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("A sacrificing spell that stops at its payment step has sacrificed nothing")
    void sacrificingSpellAskingForPaymentSacrificesNothing() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new Swamp());
        Card avatar = new AwakenTheBloodAvatar();
        harness.setHand(player1, List.of(avatar));

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .pay(CostPayment.permanents(CostKey.additional(0), List.of(first.getId(), second.getId())))
                .openSteps(EnumSet.of(CastStep.PAYMENT)).build());

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(first, second);
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertNothingHappened(avatar);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(first, second);
    }

    @Test
    @DisplayName("A spell with a discard additional cost its mana can't pay for discards nothing")
    void unaffordableDiscardAdditionalCostDiscardsNothing() {
        Card voice = new TormentingVoice();
        Card kept = new Forest();
        harness.setHand(player1, List.of(voice, kept));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castSorceryWithDiscard(player1, 0, 1))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(voice, kept);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertNoCast();
        assertPool(ManaColor.RED, 1);
    }

    @Test
    @DisplayName("A spell with a graveyard exile additional cost its mana can't pay for exiles nothing")
    void unaffordableGraveyardExileCostExilesNothing() {
        List<Card> graveyard = graveyardOf(6);
        harness.setGraveyard(player1, graveyard);
        Card oculus = new AbhorrentOculus();
        harness.setHand(player1, List.of(oculus));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castCreatureWithMultipleGraveyardExile(player1, 0,
                List.of(0, 1, 2, 3, 4, 5))).isInstanceOf(IllegalStateException.class);

        assertNothingHappened(oculus);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(graveyard);
        assertPool(ManaColor.BLUE, 1);
    }

    @Test
    @DisplayName("A delve spell whose delve leaves mana it can't pay for exiles nothing")
    void unaffordableDelveSpellExilesNothing() {
        List<Card> graveyard = graveyardOf(5);
        harness.setGraveyard(player1, graveyard);
        Card cruise = new TreasureCruise();
        harness.setHand(player1, List.of(cruise));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castInstantWithMultipleGraveyardExile(player1, 0, null,
                List.of(0, 1, 2, 3, 4))).isInstanceOf(IllegalStateException.class);

        assertNothingHappened(cruise);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(graveyard);
        assertPool(ManaColor.BLUE, 1);
    }

    @Test
    @DisplayName("A spell whose collected evidence leaves mana it can't pay for collects nothing")
    void unaffordableCollectEvidenceSpellExilesNothing() {
        List<Card> graveyard = graveyardOf(3);
        harness.setGraveyard(player1, graveyard);
        Permanent attacker = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        Card bite = new BiteDownOnCrime();
        harness.setHand(player1, List.of(bite));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .targetIds(List.of(attacker.getId(), victim.getId()))
                .pay(CostPayment.graveyardCards(CostKey.additional(0), List.of(0, 1, 2))).build()))
                .isInstanceOf(IllegalStateException.class);

        assertNothingHappened(bite);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(graveyard);
        assertPool(ManaColor.GREEN, 1);
    }

    @Test
    @DisplayName("An emerge cast its mana can't pay for sacrifices nothing")
    void unaffordableEmergeCastSacrificesNothing() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card fiend = new ElderDeepFiend();
        harness.setHand(player1, List.of(fiend));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castCreatureWithAlternateCost(player1, 0, List.of(bears.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertNothingHappened(fiend);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(bears);
        assertPool(ManaColor.BLUE, 1);
    }

    @Test
    @DisplayName("A free alternative cost whose cost increase its mana can't pay for exiles no card and pays no life")
    void unaffordableCostIncreaseOnFreeAlternativeCostPaysNothing() {
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Card forceOfWill = new ForceOfWill();
        Card counterspell = new Counterspell();
        harness.setHand(player1, List.of(forceOfWill, counterspell));
        Card bears = new GrizzlyBears();
        harness.setHand(player2, List.of(bears));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.forceActivePlayer(player2);
        harness.castCreature(player2, 0);
        harness.passPriority(player2);
        int lifeBefore = gd.getLife(player1.getId());

        assertThatThrownBy(() -> harness.castInstantWithAlternateExileFromHand(player1, 0, bears.getId(), 1))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forceOfWill, counterspell);
        assertThat(gd.exiledCards).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Hogaak whose convoke and delve fall short taps no creature and exiles nothing")
    void hogaakShortOfConvokeAndDelvePaysNothing() {
        List<Card> graveyard = graveyardOf(5);
        harness.setGraveyard(player1, graveyard);
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card hogaak = new HogaakArisenNecropolis();
        harness.setHand(player1, List.of(hogaak));

        assertThatThrownBy(() -> gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(List.of(creature.getId()))
                .pay(CostPayment.graveyardCards(CostKey.additional(0), List.of(0, 1, 2, 3, 4))).build()))
                .isInstanceOf(IllegalStateException.class);

        assertNothingHappened(hogaak);
        assertThat(creature.isTapped()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactlyElementsOf(graveyard);
    }

    @Test
    @DisplayName("A commander whose tax is paid with life pays no life when its mana can't be paid")
    void commanderTaxLifeIsNotPaidWhenManaFallsShort() {
        LiesaShroudOfDusk commander = new LiesaShroudOfDusk();
        gd.format = DeckFormat.COMMANDER;
        gd.makeCommander(player1.getId(), commander);
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(commander)));
        gd.commanderTaxByCardId.put(commander.getId(), 2);
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.WHITE, 1);
        int lifeBefore = gd.getLife(player1.getId());

        assertThatThrownBy(() -> gs.castCommander(gd, player1, commander.getId(),
                () -> gs.playCard(gd, player1, CastRequest.forCard(0).build()))).isInstanceOf(IllegalStateException.class);

        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore);
        assertThat(gd.playerCommandZones.get(player1.getId())).containsExactly(commander);
        assertNoCast();
        assertPool(ManaColor.WHITE, 1);
    }

    @Test
    @DisplayName("A flashback whose mana can't be paid pays none of its life")
    void flashbackLifeIsNotPaidWhenManaFallsShort() {
        Card analysis = new DeepAnalysis();
        harness.setGraveyard(player1, List.of(analysis));
        harness.setLife(player1, 10);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.getLife(player1.getId())).isEqualTo(10);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(analysis);
        assertNoCast();
        assertPool(ManaColor.BLUE, 1);
    }

    private List<Permanent> addDucks(int count) {
        List<Permanent> ducks = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ducks.add(harness.addToBattlefieldAndReturn(player1, new TurtleDuck()));
        }
        return ducks;
    }

    private static List<Card> graveyardOf(int count) {
        List<Card> cards = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            cards.add(new GrizzlyBears());
        }
        return cards;
    }

    private void assertPool(ManaColor color, int amount) {
        assertThat(gd.playerManaPools.get(player1.getId()).get(color)).isEqualTo(amount);
    }

    private void assertNoCast() {
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    private void assertNothingHappened(Card card) {
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(card);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A cast stops at its payment step for an ability that only turns the mana its caster has into another color")
    void castPaidByConvertingFloatingManaAsksForPayment() {
        harness.addToBattlefield(player1, new UrnOfGodfire());
        Card bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.RED, 3);

        gs.playCard(gd, player1, CastRequest.forCard(0).openSteps(EnumSet.of(CastStep.PAYMENT)).build());

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.activateAbility(player1, 0, null, null);
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getCard()).isSameAs(bears));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A cast is refused when its caster hasn't the mana to activate their only mana ability")
    void castWithUnpayableManaConversionIsRefused() {
        harness.addToBattlefield(player1, new UrnOfGodfire());
        Card bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> gs.playCard(gd, player1,
                CastRequest.forCard(0).openSteps(EnumSet.of(CastStep.PAYMENT)).build()))
                .isInstanceOf(IllegalStateException.class);

        assertNothingHappened(bears);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }
}
