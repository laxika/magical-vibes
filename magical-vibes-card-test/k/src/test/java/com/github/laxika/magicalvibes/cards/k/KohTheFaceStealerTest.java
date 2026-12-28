package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.d.DayOfJudgment;
import com.github.laxika.magicalvibes.cards.d.DiamondKnight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PentarchPaladin;
import com.github.laxika.magicalvibes.cards.p.PhenomenonInvestigators;
import com.github.laxika.magicalvibes.cards.p.ProdigalSorcerer;
import com.github.laxika.magicalvibes.cards.r.Riftsweeper;
import com.github.laxika.magicalvibes.cards.s.ShelobDreadWeaver;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.SistersOfStoneDeath;
import com.github.laxika.magicalvibes.cards.s.SoulWarden;
import com.github.laxika.magicalvibes.cards.t.TalionTheKindlyLord;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({KohTheFaceStealer.class, GrizzlyBears.class, ProdigalSorcerer.class,
        Shock.class, SoulWarden.class, DayOfJudgment.class, Riftsweeper.class,
        SistersOfStoneDeath.class, TalionTheKindlyLord.class, DiamondKnight.class,
        PhenomenonInvestigators.class, PentarchPaladin.class, ShelobDreadWeaver.class})
class KohTheFaceStealerTest extends BaseCardTest {

    @Test
    @DisplayName("Enters and exiles another target creature")
    void entersAndExilesAnotherTargetCreature() {
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new KohTheFaceStealer()));
        addKohMana();

        harness.castCreature(player1, 0, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(findPermanents(player2, "Grizzly Bears")).isEmpty();
        assertThat(gd.getCardsExiledByPermanent(findPermanent(player1, "Koh, the Face Stealer").getId()))
                .extracting(Card::getName)
                .containsExactly("Grizzly Bears");
    }

    @Test
    @DisplayName("Chooses an exiled creature and copies its activated ability")
    void choosesAnExiledCreatureAndCopiesItsActivatedAbility() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        Card bears = new GrizzlyBears();
        Card sorcerer = new ProdigalSorcerer();
        gd.addToExile(player1.getId(), bears, koh.getId());
        gd.addToExile(player1.getId(), sorcerer, koh.getId());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.CardPick.class);
        harness.handleMultipleCardsChosen(player1, List.of(sorcerer.getId()));

        harness.activateAbility(player1, 0, 1, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        assertThat(koh.isTapped()).isTrue();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Copies triggered abilities of the chosen creature")
    void copiesTriggeredAbilitiesOfTheChosenCreature() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        Card soulWarden = new SoulWarden();
        gd.addToExile(player1.getId(), soulWarden, koh.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("May exile another nontoken creature that dies")
    void mayExileAnotherNontokenCreatureThatDies() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        Card shock = new Shock();
        harness.setHand(player1, List.of(shock));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.getCardsExiledByPermanent(koh.getId()))
                .extracting(Card::getId)
                .containsExactly(target.getCard().getId());
    }

    @Test
    @DisplayName("Can enter without exiling a creature")
    void canEnterWithoutExilingACreature() {
        addCreatureReady(player2, new GrizzlyBears());
        harness.castFromHand(player1, new KohTheFaceStealer(), "{4}{B}{B}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Koh, the Face Stealer");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.getCardsExiledByPermanent(findPermanent(player1, "Koh, the Face Stealer").getId()))
                .isEmpty();
    }

    @Test
    @DisplayName("Can pay life with no creature cards exiled")
    void canPayLifeWithNoCreatureCardsExiled() {
        addCreatureReady(player1, new KohTheFaceStealer());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.assertLife(player1, 19);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can decline exiling a dying creature")
    void canDeclineExilingADyingCreature() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getCardsExiledByPermanent(koh.getId())).isEmpty();
    }

    @Test
    @DisplayName("Choosing another card replaces previously gained abilities")
    void choosingAnotherCardReplacesPreviouslyGainedAbilities() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        Card sorcerer = new ProdigalSorcerer();
        Card bears = new GrizzlyBears();
        gd.addToExile(player1.getId(), sorcerer, koh.getId());
        gd.addToExile(player1.getId(), bears, koh.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(sorcerer.getId()));
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
        assertThat(koh.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Loses gained abilities when the chosen card leaves exile")
    void losesGainedAbilitiesWhenTheChosenCardLeavesExile() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        Card sorcerer = new ProdigalSorcerer();
        gd.addToExile(player1.getId(), sorcerer, koh.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.castFromHand(player1, new Riftsweeper(), "{1}{G}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, sorcerer.getId());
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(sorcerer.getId())).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).contains(sorcerer);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertLife(player2, 20);
        assertThat(koh.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Sees other creatures die simultaneously with it")
    void seesOtherCreaturesDieSimultaneouslyWithIt() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        harness.castFromHand(player1, new DayOfJudgment(), "{2}{W}{W}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.getCardsExiledByPermanent(koh.getId()))
                .extracting(Card::getId).containsExactly(bears.getCard().getId());
        harness.assertInGraveyard(player1, "Koh, the Face Stealer");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A copied linked return ability cannot return cards exiled by Koh's own abilities")
    void copiedLinkedReturnAbilityCannotReturnCardsExiledByKohsOwnAbilities() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        Card sisters = new SistersOfStoneDeath();
        gd.addToExile(player2.getId(), sisters, koh.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, 3, null, null);
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(sisters.getId())).isNotNull();
        harness.assertNotOnBattlefield(player1, "Sisters of Stone Death");
        harness.assertNotOnBattlefield(player2, "Sisters of Stone Death");
    }

    @Test
    @DisplayName("A copied linked return ability can't target a card exiled by Koh's own abilities")
    void copiedTargetedReturnAbilityCannotTargetCardsExiledByKohsOwnAbilities() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        Card shelob = new ShelobDreadWeaver();
        gd.addToExile(player2.getId(), shelob, koh.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 7);

        int manaValue = shelob.getManaValue();
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, manaValue, shelob.getId(), Zone.EXILE))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(shelob.getId())).isNotNull();
    }

    @Test
    @DisplayName("A copied linked return ability returns a creature the exile ability copied with it exiled")
    void copiedTargetedReturnAbilityReturnsCardsExiledByTheAbilityCopiedWithIt() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        gd.addToExile(player2.getId(), new ShelobDreadWeaver(), koh.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castInstant(player1, 0, bears.getId());
        harness.passBothPriorities();
        while (gd.interaction.activeInteraction() != null || !gd.stack.isEmpty()) {
            if (gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) != null) {
                harness.handleMayAbilityChosen(player1, false);
            } else {
                harness.passBothPriorities();
            }
        }
        assertThat(gd.findExiledCard(bears.getCard().getId())).isNotNull();
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.activateAbility(player1, 0, 2, 2, bears.getCard().getId(), Zone.EXILE);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Grizzly Bears").isTapped()).isTrue();
    }

    @Test
    @DisplayName("A gained chosen-number cast trigger doesn't trigger: its number wasn't chosen for it")
    void gainedChosenNumberCastTriggerReadsNoNumber() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        koh.setChosenNumber(2);
        gd.addToExile(player1.getId(), new TalionTheKindlyLord(), koh.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0);

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertLife(player2, 20);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("A gained chosen-color cast trigger doesn't trigger: its color wasn't chosen for it")
    void gainedChosenColorCastTriggerReadsNoColor() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        koh.setChosenColor(CardColor.RED);
        gd.addToExile(player1.getId(), new DiamondKnight(), koh.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(koh.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A gained trigger whose event condition reads the chosen mode doesn't trigger: no mode was chosen for it")
    void gainedChosenModeTriggerReadsNoMode() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        koh.addAsEntersModes(List.of("Believe"));
        gd.addToExile(player1.getId(), new PhenomenonInvestigators(), koh.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, bears.getId());

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        assertThat(findPermanents(player1, "Horror")).isEmpty();
    }

    @Test
    @DisplayName("A gained \"target permanent of the chosen color\" ability can't target by Koh's own chosen color")
    void gainedChosenColorTargetFilterReadsNoColor() {
        Permanent koh = addCreatureReady(player1, new KohTheFaceStealer());
        koh.setChosenColor(CardColor.GREEN);
        gd.addToExile(player1.getId(), new PentarchPaladin(), koh.getId());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(koh.isTapped()).isFalse();
    }

    private void addKohMana() {
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }
}
