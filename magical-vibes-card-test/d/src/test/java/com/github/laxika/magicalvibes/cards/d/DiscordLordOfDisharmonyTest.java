package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Stomp;
import com.github.laxika.magicalvibes.cards.a.ActOfTreason;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DiscordLordOfDisharmony.class, GrizzlyBears.class, ActOfTreason.class, TurnToFrog.class,
        BonecrusherGiant.class, Stomp.class, FireIce.class})
class DiscordLordOfDisharmonyTest extends BaseCardTest {

    @Test
    @DisplayName("creates a random nonland copy with temporary any-mana exile permission")
    void createsRandomNonlandCopy() {
        Permanent discord = harness.addToBattlefieldAndReturn(player1, new DiscordLordOfDisharmony());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        Card copy = gd.getPlayerExiledCards(player1.getId()).stream().findFirst().orElseThrow();
        assertThat(copy.hasType(CardType.LAND)).isFalse();
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(copy.getId(), player1.getId());
        assertThat(ExilePlayPermissions.anyManaTypeCardIds(gd)).contains(copy.getId());
        assertThat(gd.discordCopySourcePermanents).containsEntry(copy.getId(), discord.getId());
    }

    @Test
    @DisplayName("casting its tracked copy queues another ability while Discord remains")
    void castingTrackedCopyQueuesAnotherAbility() {
        Permanent discord = harness.addToBattlefieldAndReturn(player1, new DiscordLordOfDisharmony());
        Card copy = new GrizzlyBears();
        gd.addToExile(player1.getId(), copy);
        gd.grantExilePlayPermission(copy.getId(), player1.getId(), Duration.UNTIL_END_OF_YOUR_NEXT_TURN);
        gd.updateExilePlayPermission(copy.getId(), granted -> granted.withAnyManaType(true));
        gd.discordCopySourcePermanents.put(copy.getId(), discord.getId());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castFromExile(player1, copy.getId());

        assertThat(gd.discordCopySourcePermanents).doesNotContainKey(copy.getId());
        assertThat(gd.stack).anyMatch(entry -> entry.getSourcePermanentId() != null
                && entry.getSourcePermanentId().equals(discord.getId())
                && entry.getCard().getName().equals("Discord, Lord of Disharmony"));
        assertThat(gd.stack).anyMatch(StackEntry::isCopy);
    }

    @Test
    void permissionEndsWhenNextEndStepBegins() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.addToBattlefield(player1, new DiscordLordOfDisharmony());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();
        Card copy = gd.getPlayerExiledCards(player1.getId()).getFirst();

        harness.passUntilWithNoAttackers(player2, TurnStep.END_STEP);
        assertThat(ExilePlayPermissions.holders(gd)).containsKey(copy.getId());

        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);

        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(copy.getId());
        assertThat(ExilePlayPermissions.anyManaTypeCardIds(gd)).doesNotContain(copy.getId());
    }

    @Test
    void castingCopyStillQueuesAbilityAfterDiscordLosesAbilities() {
        Permanent discord = harness.addToBattlefieldAndReturn(player1, new DiscordLordOfDisharmony());
        Card copy = prepareTrackedCopy(discord);
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, discord.getId());
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castFromExile(player1, copy.getId());

        assertThat(gd.stack).anyMatch(entry -> discord.getId().equals(entry.getSourcePermanentId())
                && player1.getId().equals(entry.getControllerId()));
    }

    @Test
    void castingCopyStillQueuesAbilityAfterDiscordChangesController() {
        Permanent discord = harness.addToBattlefieldAndReturn(player1, new DiscordLordOfDisharmony());
        Card copy = prepareTrackedCopy(discord);
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new ActOfTreason()));
        harness.addMana(player2, ManaColor.RED, 3);
        harness.castAndResolveSorcery(player2, 0, discord.getId());
        harness.forceActivePlayer(player1);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castFromExile(player1, copy.getId());

        assertThat(gd.stack).anyMatch(entry -> discord.getId().equals(entry.getSourcePermanentId())
                && player1.getId().equals(entry.getControllerId()));
    }

    @Test
    void castCreatureCopyResolvesAsTokenThatWasCast() {
        Permanent discord = harness.addToBattlefieldAndReturn(player1, new DiscordLordOfDisharmony());
        Card copy = prepareTrackedCopy(discord);
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castFromExile(player1, copy.getId());
        resolveAllTriggers();

        Permanent bears = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Grizzly Bears"))
                .findFirst().orElseThrow();
        assertThat(bears.getCard().isToken()).isTrue();
        assertThat(bears.isCast()).isTrue();
    }

    @Test
    void castingCopyWithoutDiscordDoesNotQueueAbility() {
        Permanent discord = harness.addToBattlefieldAndReturn(player1, new DiscordLordOfDisharmony());
        Card copy = prepareTrackedCopy(discord);
        gd.playerBattlefields.get(player1.getId()).remove(discord);
        gd.playerGraveyards.get(player1.getId()).add(discord.getCard());
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castFromExile(player1, copy.getId());

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
    }

    @Test
    void castingCopyStillRequiresPayingItsManaCost() {
        Permanent discord = harness.addToBattlefieldAndReturn(player1, new DiscordLordOfDisharmony());
        Card copy = prepareTrackedCopy(discord);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castFromExile(player1, copy.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(copy);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(copy.getId(), player1.getId());
    }

    @Test
    void castingOrdinarySpellDoesNotQueueAnotherRandomChoice() {
        harness.addToBattlefield(player1, new DiscordLordOfDisharmony());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");

        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A copy named for an Adventure is cast as that Adventure, never as the creature, and ceases to exist")
    void adventureNamedCopyIsCastOnlyAsItsAdventure() {
        Permanent discord = harness.addToBattlefieldAndReturn(player1, new DiscordLordOfDisharmony());
        Card copy = prepareNamedCopy(discord, new BonecrusherGiant(), "Stomp");
        harness.addMana(player1, ManaColor.RED, 3);
        int lifeBefore = gd.getLife(player2.getId());

        assertThatThrownBy(() -> harness.castFromExile(player1, copy.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.castAdventureFromExile(player1, copy.getId(), player2.getId());

        assertThat(gd.stack).filteredOn(entry -> entry.getPhysicalCard().getId().equals(copy.getId())).singleElement()
                .satisfies(entry -> {
                    assertThat(entry.isCopy()).isTrue();
                    assertThat(entry.isCastWithAdventure()).isTrue();
                });
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(lifeBefore - 2);
        assertThat(gd.findExiledCard(copy.getId())).isNull();
        assertThat(ExilePlayPermissions.holders(gd)).doesNotContainKey(copy.getId());
    }

    @Test
    @DisplayName("A copy named for a split card's half can't be cast as its other half")
    void splitHalfNamedCopyCantBeCastAsTheOtherHalf() {
        Permanent discord = harness.addToBattlefieldAndReturn(player1, new DiscordLordOfDisharmony());
        Card copy = prepareNamedCopy(discord, new FireIce(), "Fire");
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1, CastRequest.forCard(copy.getId()).xValue(1).targetId(target.getId()).build()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(target.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A copy named for a split card's half is cast as that half")
    void splitHalfNamedCopyIsCastAsThatHalf() {
        Permanent discord = harness.addToBattlefieldAndReturn(player1, new DiscordLordOfDisharmony());
        Card copy = prepareNamedCopy(discord, new FireIce(), "Ice");
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.RED, 2);

        gs.playCardFromExile(gd, player1, CastRequest.forCard(copy.getId()).xValue(1).targetId(target.getId()).build());

        assertThat(gd.stack).filteredOn(entry -> entry.getPhysicalCard().getId().equals(copy.getId())).singleElement()
                .satisfies(entry -> {
                    assertThat(entry.isCopy()).isTrue();
                    assertThat(entry.getCard().getName()).isEqualTo("Ice");
                });
    }

    @Test
    @DisplayName("A copy named for an Adventure is shown as playable only as that Adventure")
    void adventureNamedCopyIsShownOnlyAsItsAdventure() {
        Permanent discord = harness.addToBattlefieldAndReturn(player1, new DiscordLordOfDisharmony());
        Card copy = prepareNamedCopy(discord, new BonecrusherGiant(), "Stomp");
        harness.addMana(player1, ManaColor.RED, 3);

        assertThat(harness.publishedGameState(player1).playableExileCards())
                .singleElement()
                .satisfies(view -> {
                    assertThat(view.id()).isEqualTo(copy.getId());
                    assertThat(view.castAsAdventure()).isTrue();
                });
    }

    @Test
    @DisplayName("A copy named for a split card's half is shown as playable")
    void splitHalfNamedCopyIsShownAsPlayable() {
        Permanent discord = harness.addToBattlefieldAndReturn(player1, new DiscordLordOfDisharmony());
        Card copy = prepareNamedCopy(discord, new FireIce(), "Ice");
        harness.addMana(player1, ManaColor.RED, 2);

        assertThat(harness.publishedGameState(player1).playableExileCards())
                .singleElement()
                .satisfies(view -> assertThat(view.id()).isEqualTo(copy.getId()));
    }

    /** A Discord copy of {@code original} as the ability exiles one named for part of it: castable only as that. */
    private Card prepareNamedCopy(Permanent discord, Card original, String name) {
        Card copy = new CopySupport().createCardCopyToCast(original);
        gd.addToExile(player1.getId(), copy);
        gd.grantExilePlayPermission(copy.getId(), new ExilePlayPermissionEffect(player1.getId())
                .withSpellFilter(new CardNamedPredicate(name)), null, player1.getId(),
                Duration.UNTIL_YOUR_NEXT_END_STEP);
        gd.grantExileAnyManaType(copy.getId(), player1.getId(), Duration.UNTIL_YOUR_NEXT_END_STEP);
        gd.discordCopySourcePermanents.put(copy.getId(), discord.getId());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return copy;
    }

    private Card prepareTrackedCopy(Permanent discord) {
        Card copy = new GrizzlyBears();
        gd.addToExile(player1.getId(), copy);
        gd.grantExilePlayPermission(copy.getId(), player1.getId(), Duration.UNTIL_END_OF_YOUR_NEXT_TURN);
        gd.updateExilePlayPermission(copy.getId(), granted -> granted.withAnyManaType(true));
        gd.discordCopySourcePermanents.put(copy.getId(), discord.getId());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return copy;
    }
}
