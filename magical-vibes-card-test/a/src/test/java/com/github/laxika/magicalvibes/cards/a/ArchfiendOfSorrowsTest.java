package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.MassOfGhouls;
import com.github.laxika.magicalvibes.cards.s.SealOfRemoval;
import com.github.laxika.magicalvibes.cards.t.TragicFall;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArchfiendOfSorrows.class, GrizzlyBears.class, MassOfGhouls.class, SealOfRemoval.class,
        TragicFall.class})
class ArchfiendOfSorrowsTest extends BaseCardTest {

    @Test
    @DisplayName("Entering gives only opponents' creatures -2/-2")
    void etbDebuffsOnlyOpponentsCreatures() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new MassOfGhouls());
        harness.setHand(player1, List.of(new ArchfiendOfSorrows()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, ownCreature)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, ownCreature)).isZero();
        assertThat(PermanentGrants.powerBoostOf(gd, opponentCreature)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, opponentCreature)).isEqualTo(-2);
    }

    @Test
    @DisplayName("Unearth returns it with haste and exiles it at the next end step")
    void unearthReturnsWithHasteAndExilesAtNextEndStep() {
        harness.setGraveyard(player1, List.of(new ArchfiendOfSorrows()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent archfiend = findPermanent(player1, "Archfiend of Sorrows");
        assertThat(gqs.hasKeyword(gd, archfiend, Keyword.HASTE)).isTrue();

        harness.passUntil(TurnStep.DECLARE_ATTACKERS);
        gs.declareAttackers(gd, player1, List.of(), null, null);
        harness.passUntil(TurnStep.END_STEP);
        harness.passBothPriorities();
        harness.assertNotOnBattlefield(player1, "Archfiend of Sorrows");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(cardInExile -> cardInExile.getName().equals("Archfiend of Sorrows"));
    }

    @Test
    @DisplayName("Unearthing it triggers the -2/-2, which kills an opponent's creature with toughness 2")
    void unearthTriggersDebuffAndKillsTwoToughnessCreatures() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new ArchfiendOfSorrows()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Archfiend of Sorrows");
    }

    @Test
    @DisplayName("The -2/-2 doesn't affect creatures that enter later and ends at cleanup")
    void debuffDoesNotAffectCreaturesEnteringLaterAndExpiresAtCleanup() {
        Permanent affected = harness.addToBattlefieldAndReturn(player2, new MassOfGhouls());
        harness.setHand(player1, List.of(new ArchfiendOfSorrows()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent laterCreature = harness.enterBattlefieldAndReturn(player2, new GrizzlyBears());
        assertThat(PermanentGrants.toughnessBoostOf(gd, laterCreature)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, affected)).isEqualTo(-2);

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(PermanentGrants.powerBoostOf(gd, affected)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, affected)).isZero();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Once unearthed, it is exiled instead of dying")
    void unearthedCreatureIsExiledInsteadOfDying() {
        harness.setGraveyard(player1, List.of(new ArchfiendOfSorrows()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        Permanent archfiend = findPermanent(player1, "Archfiend of Sorrows");
        harness.setHand(player1, List.of(new TragicFall()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castAndResolveInstant(player1, 0, archfiend.getId());

        harness.assertNotOnBattlefield(player1, "Archfiend of Sorrows");
        harness.assertNotInGraveyard(player1, "Archfiend of Sorrows");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Archfiend of Sorrows"));
    }

    @Test
    @DisplayName("Once unearthed, it is exiled instead of being returned to its owner's hand")
    void unearthedCreatureIsExiledInsteadOfReturningToHand() {
        harness.addToBattlefield(player1, new SealOfRemoval());
        harness.setHand(player1, List.of());
        ArchfiendOfSorrows card = new ArchfiendOfSorrows();
        harness.setGraveyard(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        Permanent archfiend = findPermanent(player1, "Archfiend of Sorrows");

        harness.activateAbility(player1, 0, null, archfiend.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Archfiend of Sorrows");
        harness.assertNotInHand(player1, "Archfiend of Sorrows");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
    }

    @Test
    @DisplayName("The -2/-2 still applies only to opponents' creatures when it leaves before the trigger resolves")
    void debuffResolvesAfterSourceLeft() {
        harness.addToBattlefield(player1, new SealOfRemoval());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new MassOfGhouls());
        harness.setHand(player1, List.of(new ArchfiendOfSorrows()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        Permanent archfiend = findPermanent(player1, "Archfiend of Sorrows");

        harness.activateAbility(player1, 0, null, archfiend.getId());
        harness.passBothPriorities();
        harness.assertInHand(player1, "Archfiend of Sorrows");
        assertThat(PermanentGrants.toughnessBoostOf(gd, opponentCreature)).isZero();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, opponentCreature)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, opponentCreature)).isEqualTo(-2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, ownCreature)).isZero();
    }

    @Test
    @DisplayName("Unearth cannot be activated during an opponent's turn")
    void unearthCannotBeActivatedDuringOpponentsTurn() {
        harness.setGraveyard(player2, List.of(new ArchfiendOfSorrows()));
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        harness.addMana(player2, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player2, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player2, "Archfiend of Sorrows");
        harness.assertNotOnBattlefield(player2, "Archfiend of Sorrows");
    }

    @Test
    @DisplayName("Unearth cannot be activated outside a main phase")
    void unearthCannotBeActivatedOutsideMainPhase() {
        harness.setGraveyard(player1, List.of(new ArchfiendOfSorrows()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInGraveyard(player1, "Archfiend of Sorrows");
        harness.assertNotOnBattlefield(player1, "Archfiend of Sorrows");
    }
}
