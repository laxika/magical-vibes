package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.g.GrayOgre;
import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.cards.c.ClawsOfGix;
import com.github.laxika.magicalvibes.cards.c.CutRibbons;
import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.d.DiscoveryDispersal;
import com.github.laxika.magicalvibes.cards.d.DriftingMeadow;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.f.Firebolt;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GoblinRaider;
import com.github.laxika.magicalvibes.cards.h.HeatRay;
import com.github.laxika.magicalvibes.cards.l.LunarchVeteran;
import com.github.laxika.magicalvibes.cards.m.MeddlingMage;
import com.github.laxika.magicalvibes.cards.w.Whetstone;
import com.github.laxika.magicalvibes.cards.r.RaiseDead;
import com.github.laxika.magicalvibes.cards.d.DeathsDuet;
import com.github.laxika.magicalvibes.cards.m.MorbidPlunder;
import com.github.laxika.magicalvibes.cards.m.Memnite;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.a.AgadeemsAwakening;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.d.DefiantStand;
import com.github.laxika.magicalvibes.cards.t.TalarasBattalion;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({YawgmothsWill.class, Forest.class, DarkRitual.class, GoblinRaider.class, HeatRay.class,
        ClawsOfGix.class, Firebolt.class, LunarchVeteran.class, DriftingMeadow.class, Whetstone.class})
class YawgmothsWillTest extends BaseCardTest {

    @Test
    @DisplayName("Plays a land and casts a spell from the graveyard this turn")
    void playsLandAndCastsSpellFromGraveyard() {
        YawgmothsWill will = new YawgmothsWill();
        Forest forest = new Forest();
        DarkRitual ritual = new DarkRitual();
        harness.setHand(player1, List.of(will));
        harness.setGraveyard(player1, List.of(forest, ritual));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player1, 0, List.of());

        harness.playGraveyardLand(player1, 0);
        harness.castFromGraveyard(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(will, ritual);
    }

    @Test
    @DisplayName("Exiles own cards that would enter the graveyard this turn")
    void exilesOwnCardsInsteadOfGraveyard() {
        YawgmothsWill will = new YawgmothsWill();
        GoblinRaider raider = new GoblinRaider();
        HeatRay heatRay = new HeatRay();
        harness.setHand(player1, List.of(will, heatRay));
        harness.addToBattlefield(player1, raider);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.RED, 3);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.castInstant(player1, 0, 2, harness.getPermanentId(player1, "Goblin Raider"));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(will, heatRay, raider);
    }

    @Test
    @DisplayName("The graveyard replacement expires at the end of the turn")
    void replacementExpiresAtEndOfTurn() {
        YawgmothsWill will = new YawgmothsWill();
        GoblinRaider raider = new GoblinRaider();
        HeatRay heatRay = new HeatRay();
        harness.setHand(player1, List.of(will, heatRay));
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, raider);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.RED, 3);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player1, 0, List.of());

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.RED, 3);

        harness.castInstant(player1, 0, 2, harness.getPermanentId(player1, "Goblin Raider"));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Heat Ray");
        harness.assertInGraveyard(player1, "Goblin Raider");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(will).doesNotContain(heatRay, raider);
    }

    @Test
    @DisplayName("Exiles a permanent sacrificed as an ability cost")
    void exilesPermanentSacrificedAsAbilityCost() {
        YawgmothsWill will = new YawgmothsWill();
        ClawsOfGix claws = new ClawsOfGix();
        Forest forest = new Forest();
        harness.setHand(player1, List.of(will));
        harness.addToBattlefield(player1, claws);
        Permanent forestPermanent = harness.addToBattlefieldAndReturn(player1, forest);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setLife(player1, 20);

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, forestPermanent.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
        harness.assertOnBattlefield(player1, "Claws of Gix");
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(will, forest);
    }

    @Test
    @DisplayName("Can cast a card with flashback for its normal mana cost")
    void castsFlashbackCardForNormalManaCost() {
        YawgmothsWill will = new YawgmothsWill();
        Firebolt firebolt = new Firebolt();
        harness.setHand(player1, List.of(will));
        harness.setGraveyard(player1, List.of(firebolt));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.castFromGraveyardThrough("play-permission",
                () -> harness.castFromGraveyardTargeting(player1, 0, player2.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(will, firebolt);
    }

    @Test
    @DisplayName("The caster may cast a card with flashback with its flashback cost instead")
    void casterMayChooseFlashbackOverTheNormalCost() {
        Firebolt firebolt = new Firebolt();
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.setGraveyard(player1, List.of(firebolt));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.addMana(player1, ManaColor.RED, 5);
        harness.castFromGraveyardThrough("flashback",
                () -> harness.castFromGraveyardTargeting(player1, 0, player2.getId()));

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.isCastWithFlashback()).isTrue());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        harness.passBothPriorities();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(firebolt);
    }

    @Test
    @DisplayName("A cast naming no permission while flashback and the play permission both apply is refused before paying")
    void castNamingNoPermissionAmongSeveralIsRefused() {
        Firebolt firebolt = new Firebolt();
        resolveWillWithGraveyard(firebolt);
        harness.addMana(player1, ManaColor.RED, 5);

        assertThatThrownBy(() -> harness.castFromGraveyardTargeting(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Name the permission");

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(firebolt);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(5);
    }

    @Test
    @DisplayName("Naming flashback pays the flashback cost, refusing the cast rather than paying the cheaper mana cost")
    void namedCostlierPermissionIsNotSwappedForTheCheaperOne() {
        Firebolt firebolt = new Firebolt();
        resolveWillWithGraveyard(firebolt);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castFromGraveyardThrough("flashback",
                () -> harness.castFromGraveyardTargeting(player1, 0, player2.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(firebolt);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("The caster may cast a disturb card for its mana cost even when the disturb cost can be paid")
    void casterMayChooseTheNormalCostOverAPayableDisturbCost() {
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.setGraveyard(player1, List.of(new LunarchVeteran()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castFromGraveyardThrough(player1, 0, "play-permission");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Lunarch Veteran");
        harness.assertNotOnBattlefield(player1, "Luminous Phantom");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
    }

    @Test
    @DisplayName("Casts a creature from the graveyard for its normal cost")
    void castsCreatureForNormalCost() {
        GoblinRaider raider = new GoblinRaider();
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.setGraveyard(player1, List.of(raider));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.castFromGraveyard(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Goblin Raider");
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(raider);
    }

    @Test
    @DisplayName("Can cast a disturb card untransformed for its normal cost")
    void castsDisturbCardForNormalCost() {
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.setGraveyard(player1, List.of(new LunarchVeteran()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castFromGraveyardThrough("play-permission",
                () -> harness.castFromGraveyard(player1, 0));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Lunarch Veteran");
        harness.assertNotOnBattlefield(player1, "Luminous Phantom");
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Does not allow a second land play this turn")
    void respectsLandPlayLimit() {
        Forest first = new Forest();
        Forest second = new Forest();
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.setGraveyard(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.playGraveyardLand(player1, 0);

        assertThatThrownBy(() -> harness.playGraveyardLand(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(second);
        harness.assertOnBattlefield(player1, "Forest");
    }

    @Test
    @DisplayName("Does not waive mana costs for graveyard spells")
    void requiresManaForGraveyardSpells() {
        DarkRitual ritual = new DarkRitual();
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.setGraveyard(player1, List.of(ritual));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player1, 0, List.of());

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(ritual);
    }

    @Test
    @DisplayName("Does not grant instant timing to creature spells")
    void respectsCreatureSpellTiming() {
        GoblinRaider raider = new GoblinRaider();
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.setGraveyard(player1, List.of(raider));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(raider);
    }

    @Test
    @DisplayName("Does not exile an opponent's cards")
    void doesNotExileOpponentsCards() {
        GoblinRaider raider = new GoblinRaider();
        harness.setHand(player1, List.of(new YawgmothsWill(), new HeatRay()));
        harness.addToBattlefield(player2, raider);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.RED, 3);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.castInstant(player1, 0, 2, harness.getPermanentId(player2, "Goblin Raider"));
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(raider);
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(raider);
        harness.assertNotOnBattlefield(player2, "Goblin Raider");
    }

    @Test
    @DisplayName("Graveyard spell and land permissions expire at end of turn")
    void playPermissionsExpireAtEndOfTurn() {
        DarkRitual ritual = new DarkRitual();
        Forest forest = new Forest();
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.setHand(player2, List.of());
        harness.setGraveyard(player1, List.of(ritual, forest));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.playGraveyardLand(player1, 1))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(ritual, forest);
    }

    @Test
    @DisplayName("Exiles cards discarded for cycling without preventing the draw")
    void exilesDiscardedCard() {
        YawgmothsWill will = new YawgmothsWill();
        DriftingMeadow meadow = new DriftingMeadow();
        Forest drawnCard = new Forest();
        harness.setHand(player1, List.of(will, meadow));
        harness.setLibrary(player1, List.of(drawnCard));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(will, meadow);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnCard);
    }

    @Test
    @DisplayName("Exiles milled cards only for the player who resolved Will")
    void exilesMilledCards() {
        YawgmothsWill will = new YawgmothsWill();
        Forest ownLand = new Forest();
        DarkRitual ownSpell = new DarkRitual();
        Forest opposingLand = new Forest();
        DarkRitual opposingSpell = new DarkRitual();
        harness.setHand(player1, List.of(will));
        harness.setLibrary(player1, List.of(ownLand, ownSpell));
        harness.setLibrary(player2, List.of(opposingLand, opposingSpell));
        harness.addToBattlefield(player1, new Whetstone());
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(will, ownLand, ownSpell);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opposingLand, opposingSpell);
        assertThat(gd.getPlayerExiledCards(player2.getId())).doesNotContain(opposingLand, opposingSpell);
    }

    @Test
    @CardUsed({RaiseDead.class, GrizzlyBears.class})
    @DisplayName("A single graveyard-target spell cast from the graveyard returns the target announced with the cast")
    void graveyardSingleGraveyardTargetSpellReturnsItsTarget() {
        Card creature = new GrizzlyBears();
        resolveWillWithGraveyard(new RaiseDead(), creature);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castFromGraveyardTargeting(player1, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(creature);
    }

    @Test
    @CardUsed({MorbidPlunder.class, GrizzlyBears.class, LlanowarElves.class})
    @DisplayName("A multi graveyard-target spell cast from the graveyard asks for its graveyard targets as it is cast")
    void graveyardMultiGraveyardTargetSpellChoosesItsTargets() {
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        resolveWillWithGraveyard(new MorbidPlunder(), bears, elves);
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castFromGraveyard(player1, 0);

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(2);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(bears.getId(), elves.getId());

        harness.handleMultipleCardsChosen(player1, List.of(bears.getId(), elves.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(bears, elves);
        assertThat(gd.getPlayerExiledCards(player1.getId())).anyMatch(card -> card.getName().equals("Morbid Plunder"));
    }

    @Test
    @CardUsed({AgadeemsAwakening.class, Memnite.class, LlanowarElves.class, GrizzlyBears.class})
    @DisplayName("Agadeem's Awakening cast from the graveyard asks for its graveyard targets, each of mana value X or less")
    void graveyardAgadeemsAwakeningChoosesItsTargets() {
        Card memnite = new Memnite();
        Card elves = new LlanowarElves();
        Card bears = new GrizzlyBears();
        resolveWillWithGraveyard(new AgadeemsAwakening(), memnite, elves, bears);
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castModalFromGraveyardForX(player1, 0, 0, 0, null, List.of());

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(1);
        assertThat(choice.validCardIds()).containsExactly(memnite.getId());

        harness.handleMultipleCardsChosen(player1, List.of(memnite.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Memnite");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(elves, bears);
    }

    @Test
    @CardUsed({FireIce.class, GrizzlyBears.class})
    @DisplayName("A split card in the graveyard is playable when only one half is affordable, and is cast as that half")
    void graveyardSplitCardIsPlayableAndCastWhenOnlyOneHalfIsAffordable() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card fireIce = new FireIce();
        resolveWillWithGraveyard(fireIce);
        // Ice costs {1}{U}; Fire's {1}{R} can't be paid (CR 709.3a).
        harness.addMana(player1, ManaColor.BLUE, 2);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableFlashbackIndices(gd, player1.getId())).containsExactly(0);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).xValue(1).targetId(bears.getId()).build());
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getId()).isEqualTo(fireIce.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @CardUsed({FireIce.class, GrizzlyBears.class})
    @DisplayName("A split card cast from the graveyard as one half pays that half's mana cost, not the other half's")
    void graveyardSplitHalfPaysItsOwnManaCost() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card fireIce = new FireIce();
        resolveWillWithGraveyard(fireIce);
        // {R}{R} pays Fire's {1}{R}, not Ice's {1}{U} (CR 709.3b).
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).xValue(1).targetId(bears.getId()).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(bears.isTapped()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(fireIce);
    }

    @Test
    @CardUsed({FireIce.class, GrizzlyBears.class})
    @DisplayName("A split card cast from the graveyard as one half has only that half's name, colour and mana value on the stack, and is the whole card once it leaves")
    void graveyardSplitHalfHasOnlyItsOwnCharacteristicsOnTheStack() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        resolveWillWithGraveyard(new FireIce());
        harness.addMana(player1, ManaColor.BLUE, 2);

        gs.playFlashbackSpell(gd, player1, CastRequest.forCard(0).xValue(1).targetId(bears.getId()).build());

        // Only Ice's characteristics exist on the stack (CR 709.3b).
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getName()).isEqualTo("Ice");
            assertThat(gd.colorsOf(entry.getCard())).containsExactly(CardColor.BLUE);
            assertThat(gd.manaValueOf(entry.getCard())).isEqualTo(2);
        });
        harness.passBothPriorities();

        // It is the whole card again once it leaves the stack (CR 709.4).
        assertThat(gd.getPlayerExiledCards(player1.getId())).anyMatch(card -> card.getName().equals("Fire // Ice"));
    }

    @Test
    @CardUsed({CutRibbons.class, GrizzlyBears.class})
    @DisplayName("An aftermath card's first half can be cast from the graveyard and is exiled")
    void graveyardAftermathFirstHalfCanBeCast() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Card cutRibbons = new CutRibbons();
        resolveWillWithGraveyard(cutRibbons);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castFromGraveyardThrough("play-permission",
                () -> harness.castFromGraveyardTargeting(player1, 0, bears.getId()));

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Cut"));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(cutRibbons);
    }

    @Test
    @CardUsed(CutRibbons.class)
    @DisplayName("An aftermath card's aftermath half can still be cast from the graveyard")
    void graveyardAftermathHalfCanBeCast() {
        resolveWillWithGraveyard(new CutRibbons());
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.setLife(player2, 20);

        harness.castFromGraveyardThrough("flashback",
                () -> harness.castFlashback(player1, 0, 2, (java.util.UUID) null));
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @CardUsed(DiscoveryDispersal.class)
    @DisplayName("On an opponent's turn a split card in the graveyard can be cast as its instant half but not as its sorcery half")
    void graveyardSplitCardIsTimedByTheHalfCast() {
        Card discoveryDispersal = new DiscoveryDispersal();
        resolveWillWithGraveyard(discoveryDispersal);
        harness.setHand(player2, List.of(new Forest()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.END_STEP);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        // Only the chosen half is evaluated to see if it can be cast (CR 709.3a): Discovery is a sorcery.
        assertThatThrownBy(() -> harness.castModalFromGraveyardForX(player1, 0, 0, 0, null, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discoveryDispersal);

        harness.castModalFromGraveyardForX(player1, 0, 1, 0, null, List.of());

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Dispersal"));
    }

    @Test
    @CardUsed({DiscoveryDispersal.class, MeddlingMage.class})
    @DisplayName("A spell name chosen for Meddling Mage stops only the split half of that name from being cast from the graveyard")
    void graveyardSplitCardNamedHalfIsForbiddenOnlyAsThatHalf() {
        Permanent mage = harness.addToBattlefieldAndReturn(player2, new MeddlingMage());
        mage.setChosenName("Discovery");
        Card discoveryDispersal = new DiscoveryDispersal();
        resolveWillWithGraveyard(discoveryDispersal);
        harness.setHand(player2, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThatThrownBy(() -> harness.castModalFromGraveyardForX(player1, 0, 0, 0, null, List.of()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();

        harness.castModalFromGraveyardForX(player1, 0, 1, 0, null, List.of());

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Dispersal"));
    }

    @Test
    @CardUsed(FireIce.class)
    @DisplayName("A split card in the graveyard is not playable when neither half is affordable")
    void graveyardSplitCardIsNotPlayableWhenNeitherHalfIsAffordable() {
        resolveWillWithGraveyard(new FireIce());
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableFlashbackIndices(gd, player1.getId())).isEmpty();
    }

    @Test
    @CardUsed({AgadeemsAwakening.class, Memnite.class, LlanowarElves.class, RuneclawBear.class, GrayOgre.class,
            HillGiant.class})
    @DisplayName("Agadeem's Awakening cast from the graveyard with X 3 offers creature cards of mana value 3 or less and returns the chosen ones")
    void graveyardAgadeemsAwakeningChoosesItsTargetsWithXThree() {
        Card memnite = new Memnite();
        Card elves = new LlanowarElves();
        Card bears = new GrizzlyBears();
        Card runeclaw = new RuneclawBear();
        Card ogre = new GrayOgre();
        Card giant = new HillGiant();
        resolveWillWithGraveyard(new AgadeemsAwakening(), memnite, elves, bears, runeclaw, ogre, giant);
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castModalFromGraveyardForX(player1, 0, 0, 3, null, List.of());

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice.maxCount()).isEqualTo(4);
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(memnite.getId(), elves.getId(), bears.getId(),
                runeclaw.getId(), ogre.getId());
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(bears.getId(), runeclaw.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("different mana values");

        harness.handleMultipleCardsChosen(player1, List.of(memnite.getId(), elves.getId(), bears.getId(), ogre.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Memnite");
        harness.assertOnBattlefield(player1, "Llanowar Elves");
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Gray Ogre");
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(runeclaw, giant);
    }

    @Test
    @CardUsed({DeathsDuet.class, GrizzlyBears.class})
    @DisplayName("A spell cast from the graveyard needing more graveyard targets than there are is refused before it is paid")
    void graveyardSpellWithTooFewGraveyardTargetsIsRefused() {
        Card duet = new DeathsDuet();
        Card bears = new GrizzlyBears();
        resolveWillWithGraveyard(duet, bears);
        harness.addMana(player1, ManaColor.BLACK, 3);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(duet, bears);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(3);
    }

    @Test
    @CardUsed({DefiantStand.class, GrizzlyBears.class})
    @DisplayName("A spell whose own timing restriction doesn't allow it now isn't offered from the graveyard, and can't be cast")
    void graveyardSpellOutsideItsTimingRestrictionIsNotPlayable() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        resolveWillWithGraveyard(new DefiantStand(), new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);

        // Defiant Stand may be cast only during the declare attackers step; the Bears may be cast now.
        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableFlashbackIndices(gd, player1.getId())).containsExactly(1);
        assertThatThrownBy(() -> harness.castFromGraveyardTargeting(player1, 0,
                harness.getPermanentId(player1, "Grizzly Bears")))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @CardUsed({TalarasBattalion.class, LlanowarElves.class})
    @DisplayName("A spell whose cast condition isn't met isn't offered from the graveyard, and is once it is met")
    void graveyardSpellIsOfferedOnlyOnceItsCastConditionIsMet() {
        resolveWillWithGraveyard(new TalarasBattalion());
        harness.setHand(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        // "Cast this spell only if you've cast another green spell this turn."
        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableFlashbackIndices(gd, player1.getId())).isEmpty();
        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0)).isInstanceOf(IllegalStateException.class);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableFlashbackIndices(gd, player1.getId())).containsExactly(0);
        harness.castFromGraveyard(player1, 0);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Talara's Battalion"));
    }

    private void resolveWillWithGraveyard(Card spell, Card... others) {
        List<Card> graveyard = new java.util.ArrayList<>();
        graveyard.add(spell);
        graveyard.addAll(List.of(others));
        harness.setHand(player1, List.of(new YawgmothsWill()));
        harness.setGraveyard(player1, graveyard);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player1, 0, List.of());
    }
}
