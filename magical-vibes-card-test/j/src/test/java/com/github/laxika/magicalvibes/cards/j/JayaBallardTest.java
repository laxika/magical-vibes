package com.github.laxika.magicalvibes.cards.j;

import java.util.Set;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.s.ShivanFire;
import com.github.laxika.magicalvibes.cards.w.WarlordsFury;
import com.github.laxika.magicalvibes.cards.r.Remand;
import com.github.laxika.magicalvibes.cards.k.KeldonRaider;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.cards.y.YixlidJailer;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.model.CastPermissionView;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import com.github.laxika.magicalvibes.model.CounterType;

@CardUsed({JayaBallard.class, KeldonRaider.class, ShivanFire.class, WarlordsFury.class, ThinkTwice.class})
class JayaBallardTest extends BaseCardTest {

    @Test
    @DisplayName("+1 mana ability adds 3 restricted red mana")
    void plusOneManaAbilityAddsRestrictedMana() {
        Permanent jaya = addReadyJaya(player1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(jaya.getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isEqualTo(3);
    }


    @Test
    @DisplayName("+1 rummage: discard 2, draw 2")
    void plusOneRummageDiscardTwoDraw() {
        Permanent jaya = addReadyJaya(player1);
        Card cardA = new KeldonRaider();
        Card cardB = new KeldonRaider();
        Card cardC = new ShivanFire();
        harness.setHand(player1, List.of(cardA, cardB, cardC));

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        // Should be awaiting X value choice for how many to discard
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class) != null).isTrue();

        // Choose to discard 2
        harness.handleXValueChosen(player1, 2);

        // Should be awaiting discard choice
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class) != null).isTrue();

        // Discard first card
        harness.handleCardChosen(player1, 0);

        // Should be awaiting second discard
        assertThat(gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class) != null).isTrue();

        // Discard second card
        harness.handleCardChosen(player1, 0);

        // Hand should have 1 original card + 2 drawn cards = 3 cards
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        // Graveyard should have 2 discarded cards
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        // Loyalty should be 5 + 1 = 6
        assertThat(jaya.getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
    }

    @Test
    @DisplayName("+1 rummage: choose 0, no discard or draw")
    void plusOneRummageChooseZero() {
        addReadyJaya(player1);
        Card cardA = new KeldonRaider();
        harness.setHand(player1, List.of(cardA));

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class) != null).isTrue();

        // Choose to discard 0
        harness.handleXValueChosen(player1, 0);

        // Hand should be unchanged (1 card)
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        // Graveyard should be empty
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("+1 rummage: empty hand does nothing")
    void plusOneRummageEmptyHand() {
        addReadyJaya(player1);
        harness.setHand(player1, List.of());

        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        // Should NOT be awaiting any input — effect should resolve immediately
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }


    @Test
    @DisplayName("The emblem lets a sorcery be cast from the graveyard after Jaya is gone, and exiles it as it resolves")
    void emblemCastsSorceryAndExilesItAfterJayaLeaves() {
        createEmblem();
        WarlordsFury spell = new WarlordsFury();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new KeldonRaider()));
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castFromGraveyard(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(spell);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @DisplayName("The emblem lets an instant be cast from the graveyard and exiles it as it resolves")
    void emblemCastsInstantAndExilesItAfterResolution() {
        createEmblem();
        ShivanFire spell = new ShivanFire();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new KeldonRaider());
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castFromGraveyardTargeting(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @CardUsed({YixlidJailer.class})
    @DisplayName("The emblem still lets an instant be cast from the graveyard while graveyard cards have lost all abilities")
    void emblemCastsWhileGraveyardCardsHaveNoAbilities() {
        createEmblem();
        harness.addToBattlefield(player2, new YixlidJailer());
        ShivanFire spell = new ShivanFire();
        Permanent target = harness.addToBattlefieldAndReturn(player2, new KeldonRaider());
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castFromGraveyardTargeting(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(2);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @CardUsed({Cancel.class})
    @DisplayName("A spell cast through the emblem that is countered is exiled instead of put into the graveyard")
    void emblemSpellCounteredIsExiled() {
        createEmblem();
        WarlordsFury spell = new WarlordsFury();
        harness.setHand(player1, List.of(new Cancel()));
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castFromGraveyard(player1, 0);
        harness.castInstant(player1, 0, spell.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(spell);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @DisplayName("The emblem doesn't let a sorcery be cast from the graveyard at instant speed")
    void emblemKeepsSorceryTiming() {
        createEmblem();
        WarlordsFury spell = new WarlordsFury();
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0)).isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(spell);
    }

    @Test
    @DisplayName("A spell cast through the emblem and returned to hand by Remand goes to the hand, not exile")
    @CardUsed({Remand.class})
    void emblemSpellCounteredByRemandReturnsToHand() {
        createEmblem();
        WarlordsFury spell = new WarlordsFury();
        harness.setHand(player1, List.of(new Remand()));
        harness.setLibrary(player1, List.of(new KeldonRaider()));
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castFromGraveyard(player1, 0);
        harness.castInstant(player1, 0, spell.getId());
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(spell);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(spell);
    }

    @Test
    @DisplayName("Jaya's restricted mana pays for a sorcery cast through the emblem")
    void jayaManaPaysForSorceryCastUsingEmblem() {
        createEmblem();
        addReadyJaya(player1);
        WarlordsFury spell = new WarlordsFury();
        harness.setLibrary(player1, List.of(new KeldonRaider()));
        harness.setGraveyard(player1, List.of(spell));
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.castFromGraveyard(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isEqualTo(2);
    }

    @Test
    @DisplayName("Jaya's mana pays for a sorcery from hand but not a creature")
    void manaCanPayForSorceryFromHandButNotCreature() {
        addReadyJaya(player1);
        harness.setHand(player1, List.of(new KeldonRaider(), new WarlordsFury()));
        harness.setLibrary(player1, List.of(new KeldonRaider()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.activateAbility(player1, 0, 0, null, null);
        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isZero();
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.castCreature(player1, 0)).isInstanceOf(IllegalStateException.class);
        harness.castSorcery(player1, 1);
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getRestrictedMana(new ManaRestriction.SpellTypes(Set.of(CardType.INSTANT, CardType.SORCERY))::equals, ManaColor.RED)).isEqualTo(2);
    }

    @Test
    @DisplayName("The rummage discards at most three and draws only after every discard")
    void rummageDiscardsAtMostThreeAndDrawsOnlyAfterAllDiscards() {
        addReadyJaya(player1);
        Card first = new KeldonRaider();
        Card second = new KeldonRaider();
        Card third = new ShivanFire();
        Card kept = new WarlordsFury();
        Card drawn = new KeldonRaider();
        harness.setHand(player1, List.of(first, second, third, kept));
        harness.setLibrary(player1, List.of(drawn, new KeldonRaider(), new ShivanFire()));
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.handleXValueChosen(player1, 4)).isInstanceOf(IllegalArgumentException.class);
        harness.handleXValueChosen(player1, 3);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(drawn);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(drawn);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(first, second, third);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(4).contains(kept, drawn);
    }

    private void createEmblem() {
        Permanent jaya = addReadyJaya(player1);
        jaya.setCounterCount(CounterType.LOYALTY, 8);
        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(jaya);
        assertThat(gd.emblems).hasSize(1);
        assertThat(gd.emblems.getFirst().controllerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Cannot activate -8 with only 5 loyalty")
    void cannotActivateUltimateWithInsufficientLoyalty() {
        addReadyJaya(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough loyalty");
    }


    private Permanent addReadyJaya(Player player) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, new JayaBallard());
        perm.setCounterCount(CounterType.LOYALTY, 5);
        perm.setSummoningSick(false);
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return perm;
    }

    @Test
    @DisplayName("The emblem casts a spell for its mana cost, not with flashback, even a card with its own flashback")
    void emblemCastsForTheManaCostNotWithFlashback() {
        createEmblem();
        ThinkTwice spell = new ThinkTwice();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new KeldonRaider(), new KeldonRaider()));
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castFromGraveyardThrough("filtered-permission:emblem-0",
                () -> harness.castFromGraveyard(player1, 0));

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.isCastWithFlashback()).isFalse());
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @DisplayName("The caster may cast through the emblem for the mana cost even when the printed flashback cost can be paid")
    void casterMayChooseTheEmblemOverAPayableFlashbackCost() {
        createEmblem();
        ThinkTwice spell = new ThinkTwice();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new KeldonRaider(), new KeldonRaider()));
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castFromGraveyardThrough(player1, 0, "filtered-permission:emblem-0");

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.isCastWithFlashback()).isFalse());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(1);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(spell);
    }

    @Test
    @DisplayName("The caster may cast with the printed flashback cost even with the emblem")
    void casterMayChooseThePrintedFlashbackOverTheEmblem() {
        createEmblem();
        ThinkTwice spell = new ThinkTwice();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new KeldonRaider(), new KeldonRaider()));
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castFromGraveyardThrough(player1, 0, "flashback");

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.isCastWithFlashback()).isTrue());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A named permission that doesn't let the card be cast is refused and nothing is paid")
    void permissionThatDoesNotApplyIsRefused() {
        createEmblem();
        ThinkTwice spell = new ThinkTwice();
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castFromGraveyardThrough(player1, 0, "retrace"))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.castFromGraveyardThrough(player1, 0, "no-such-permission"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Unknown graveyard cast permission");

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(spell);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        assertThat(gd.announcedCastPermissionId).isNull();
    }

    @Test
    @DisplayName("A cast can't announce a second graveyard cast permission while one is announced")
    void secondAnnouncementIsRefused() {
        createEmblem();
        harness.setGraveyard(player1, List.of(new ThinkTwice()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castFromGraveyardThrough("filtered-permission:emblem-0",
                () -> harness.castFromGraveyardThrough(player1, 0, "flashback")))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.announcedCastPermissionId).isNull();
    }

    @Test
    @DisplayName("The graveyard view offers the printed flashback and the emblem with what each pays")
    void graveyardViewOffersFlashbackAndEmblem() {
        createEmblem();
        harness.setGraveyard(player1, List.of(new ThinkTwice(), new WarlordsFury()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        var graveyard = harness.publishedGameState(player1).graveyards()
                .get(gd.orderedPlayerIds.indexOf(player1.getId()));

        assertThat(graveyard.get(0).castPermissions())
                .extracting(CastPermissionView::id, CastPermissionView::manaCost)
                .containsExactly(tuple("flashback", "{2}{U}"), tuple("filtered-permission:emblem-0", "{1}{U}"));
        assertThat(graveyard.get(1).castPermissions()).isEmpty();
    }

    @Test
    @DisplayName("The graveyard view offers only the permission its mana can pay for, for the cast to name")
    void graveyardViewOffersOnlyTheAffordablePermission() {
        createEmblem();
        harness.setGraveyard(player1, List.of(new ThinkTwice()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        var graveyard = harness.publishedGameState(player1).graveyards()
                .get(gd.orderedPlayerIds.indexOf(player1.getId()));

        assertThat(graveyard.getFirst().castPermissions())
                .extracting(CastPermissionView::id)
                .containsExactly("filtered-permission:emblem-0");
    }

    @Test
    @DisplayName("The graveyard view offers no permission when none can be paid for")
    void graveyardViewOffersNoUnaffordablePermission() {
        createEmblem();
        harness.setGraveyard(player1, List.of(new ThinkTwice()));

        var graveyard = harness.publishedGameState(player1).graveyards()
                .get(gd.orderedPlayerIds.indexOf(player1.getId()));

        assertThat(graveyard.getFirst().castPermissions()).isEmpty();
    }

    @Test
    @DisplayName("The opponent's view of the graveyard offers no cast permissions")
    void opponentsGraveyardViewOffersNoPermissions() {
        createEmblem();
        harness.setGraveyard(player1, List.of(new ThinkTwice()));

        var graveyard = harness.publishedGameState(player2).graveyards()
                .get(gd.orderedPlayerIds.indexOf(player1.getId()));

        assertThat(graveyard.getFirst().castPermissions()).isEmpty();
    }
}
