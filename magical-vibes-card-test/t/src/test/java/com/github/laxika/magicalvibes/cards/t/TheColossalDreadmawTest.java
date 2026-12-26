package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.d.DarkRitual;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TheColossalDreadmaw.class, ColossalDreadmaw.class, HillGiant.class, DarkRitual.class, Unsummon.class,
        GrizzlyBears.class, Forest.class})
class TheColossalDreadmawTest extends BaseCardTest {

    @Test
    @DisplayName("Casts a creature card as Colossal Dreadmaw")
    void castsCreatureCardsAsColossalDreadmaw() {
        harness.addToBattlefieldAndReturn(player1, new TheColossalDreadmaw());
        harness.setHand(player1, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent dreadmaw = findPermanent(player1, "Colossal Dreadmaw");
        assertThat(gqs.getEffectivePower(gd, dreadmaw)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, dreadmaw)).isEqualTo(6);
        assertThat(gqs.hasKeyword(gd, dreadmaw, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Leaves noncreature cards in hand unchanged")
    void doesNotChangeNoncreatureCardsInHand() {
        harness.addToBattlefieldAndReturn(player1, new TheColossalDreadmaw());
        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castInstant(player1, 0);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Dark Ritual");
    }

    @Test
    @DisplayName("May cast a creature normally at its own mana cost")
    void mayCastCreatureNormallyAtItsOwnManaCost() {
        harness.addToBattlefieldAndReturn(player1, new TheColossalDreadmaw());
        harness.setHand(player1, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Hill Giant");
        harness.assertNotOnBattlefield(player1, "Colossal Dreadmaw");
    }

    @Test
    @DisplayName("A creature cast as Colossal Dreadmaw is itself again after leaving the battlefield")
    void returnsToOriginalCardAfterLeavingBattlefield() {
        harness.addToBattlefieldAndReturn(player1, new TheColossalDreadmaw());
        harness.setHand(player1, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent dreadmaw = findPermanent(player1, "Colossal Dreadmaw");
        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castInstant(player2, 0, dreadmaw.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Colossal Dreadmaw");
        harness.assertInHand(player1, "Hill Giant");
    }

    @Test
    @DisplayName("Removing the source in response doesn't change the spell cast as Colossal Dreadmaw")
    void removingSourceInResponseDoesNotUndoChosenCharacteristics() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new TheColossalDreadmaw());
        harness.setHand(player1, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.castCreature(player1, 0);

        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castInstant(player2, 0, source.getId());
        resolveAllTriggers();

        harness.assertInHand(player1, "The Colossal Dreadmaw");
        Permanent dreadmaw = findPermanent(player1, "Colossal Dreadmaw");
        assertThat(gqs.getEffectivePower(gd, dreadmaw)).isEqualTo(6);
        assertThat(gqs.hasKeyword(gd, dreadmaw, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("A step-by-step cast with untapped lands may be made as the card itself for its own mana cost")
    void stepwiseCastAsItselfAsksItsOwnCost() {
        harness.addToBattlefield(player1, new TheColossalDreadmaw());
        Permanent first = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        harness.beginCast(player1, PlayCardRequest.forCard(0).build());
        harness.handleListChoice(player1, "Cast Grizzly Bears");
        tapForMana(first);
        tapForMana(second);
        harness.handleListChoice(player1, "Pay");
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Colossal Dreadmaw");
    }

    @Test
    @DisplayName("A creature may be cast as itself even when Colossal Dreadmaw's mana cost could be paid")
    void mayCastAsItselfWithManaForColossalDreadmaw() {
        harness.addToBattlefield(player1, new TheColossalDreadmaw());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 6);

        harness.beginCast(player1, PlayCardRequest.forCard(0).build());
        harness.handleListChoice(player1, "Cast Grizzly Bears");

        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(4);
        assertThat(gd.stack).singleElement()
                .satisfies(spell -> assertThat(spell.getCard().getName()).isEqualTo("Grizzly Bears"));
    }

    @Test
    @DisplayName("A cast announced as Colossal Dreadmaw costs {4}{G}{G} even when only the card's own cost can be paid")
    void castAsColossalDreadmawIsNotTurnedBackIntoTheCard() {
        harness.addToBattlefield(player1, new TheColossalDreadmaw());
        harness.addToBattlefield(player1, new Forest());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.beginCast(player1, PlayCardRequest.forCard(0).build());
        harness.handleListChoice(player1, "Cast Colossal Dreadmaw");

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
        harness.addMana(player1, ManaColor.GREEN, 4);
        harness.handleListChoice(player1, "Pay");
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Colossal Dreadmaw");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("A step-by-step cast of a noncreature card isn't offered as Colossal Dreadmaw")
    void stepwiseNoncreatureCastIsNotAsked() {
        harness.addToBattlefield(player1, new TheColossalDreadmaw());
        harness.setHand(player1, List.of(new DarkRitual()));
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.beginCast(player1, PlayCardRequest.forCard(0).build());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gd.stack).hasSize(1);
    }

    private void tapForMana(Permanent land) {
        gs.tapPermanent(gd, player1, gd.playerBattlefields.get(player1.getId()).indexOf(land));
    }
}
