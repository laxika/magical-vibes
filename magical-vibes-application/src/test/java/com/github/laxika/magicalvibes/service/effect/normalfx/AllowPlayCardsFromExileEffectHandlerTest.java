package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AllowPlayCardsFromExileEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIdSetPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AllowPlayCardsFromExileEffectHandlerTest {

    @Mock
    private SubjectResolutionService subjectResolutionService;
    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private AmountEvaluationService amountEvaluationService;

    private AllowPlayCardsFromExileEffectHandler handler;
    private GameData gd;
    private UUID playerId;
    private UUID opponentId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        gd.orderedPlayerIds.addAll(List.of(playerId, opponentId));
        gd.playerIds.addAll(List.of(playerId, opponentId));
        gd.playerGraveyards.put(playerId, new ArrayList<>());
        gd.playerGraveyards.put(opponentId, new ArrayList<>());
        handler = new AllowPlayCardsFromExileEffectHandler(subjectResolutionService, gameQueryService,
                amountEvaluationService);
    }

    @Test
    @DisplayName("A play limit makes the granted permissions share that many plays")
    void playLimitGroupsTheGrantedPermissions() {
        Card first = card("First", CardType.SORCERY);
        Card second = card("Second", CardType.LAND);
        exile(first, second);
        var effect = AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE)).withPlayLimit(1);
        locate(effect, new LocatedCard(first, Zone.EXILE, opponentId), new LocatedCard(second, Zone.EXILE, opponentId));

        handler.resolve(gd, entry(effect), effect);

        UUID group = gd.exilePlayPermission(first.getId()).map(ExilePlayPermissionEffect::groupId).orElseThrow();
        assertThat(gd.exilePlayPermission(second.getId()).map(ExilePlayPermissionEffect::groupId)).contains(group);
        assertThat(gd.consumeExilePlayPermission(second.getId())).isTrue();
        assertThat(gd.hasExilePlayPermissionRemaining(first.getId())).isFalse();
    }

    @Test
    @DisplayName("Without a play limit each card may be played")
    void noPlayLimitLeavesEachPermissionOnItsOwn() {
        Card first = card("First", CardType.SORCERY);
        Card second = card("Second", CardType.SORCERY);
        exile(first, second);
        var effect = AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE));
        locate(effect, new LocatedCard(first, Zone.EXILE, opponentId), new LocatedCard(second, Zone.EXILE, opponentId));

        handler.resolve(gd, entry(effect), effect);

        assertThat(gd.exilePlayPermission(first.getId()).map(ExilePlayPermissionEffect::groupId)).isEmpty();
        assertThat(gd.consumeExilePlayPermission(first.getId())).isTrue();
        assertThat(gd.hasExilePlayPermissionRemaining(second.getId())).isTrue();
    }

    @Test
    @DisplayName("A graveyard card gets a single-use cast permission sharing the one play with the exiled cards")
    void graveyardCardsShareTheOnePlay() {
        Card exiled = card("Exiled", CardType.INSTANT);
        Card inGraveyard = card("Milled", CardType.INSTANT);
        Card land = card("Land", CardType.LAND);
        exile(exiled);
        gd.playerGraveyards.get(playerId).addAll(List.of(inGraveyard, land));
        var effect = AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.MILL))
                .mayOnlyCast().alsoFromGraveyard().withPlayLimit(1);
        locate(effect, new LocatedCard(exiled, Zone.EXILE, opponentId),
                new LocatedCard(inGraveyard, Zone.GRAVEYARD, playerId), new LocatedCard(land, Zone.GRAVEYARD, playerId));

        handler.resolve(gd, entry(effect), effect);

        assertThat(gd.graveyardCastFilterPermissions()).singleElement().satisfies(permission -> {
            assertThat(permission.playerId()).isEqualTo(playerId);
            assertThat(permission.singleUse()).isTrue();
            assertThat(permission.anyGraveyard()).isTrue();
            assertThat(permission.filter()).isEqualTo(new CardIdSetPredicate(Set.of(inGraveyard.getId())));
        });
        assertThat(gd.consumeExilePlayPermission(exiled.getId())).isTrue();
        assertThat(gd.graveyardCastFilterPermissions()).isEmpty();
    }

    @Test
    @DisplayName("Casting the graveyard card uses up the exiled cards' shared play")
    void graveyardCastEndsTheExiledCardsPlay() {
        Card exiled = card("Exiled", CardType.INSTANT);
        Card inGraveyard = card("Milled", CardType.INSTANT);
        exile(exiled);
        gd.playerGraveyards.get(playerId).add(inGraveyard);
        var effect = AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.MILL))
                .mayOnlyCast().alsoFromGraveyard().withPlayLimit(1);
        locate(effect, new LocatedCard(exiled, Zone.EXILE, opponentId),
                new LocatedCard(inGraveyard, Zone.GRAVEYARD, playerId));

        handler.resolve(gd, entry(effect), effect);
        gd.endGraveyardCastFilterPermission(gd.graveyardCastFilterPermissions().getFirst());

        assertThat(gd.hasExilePlayPermissionRemaining(exiled.getId())).isFalse();
    }

    @Test
    @DisplayName("A graveyard card gets no permission unless the effect reaches a graveyard")
    void graveyardCardIgnoredWithoutGraveyardReach() {
        Card inGraveyard = card("Milled", CardType.INSTANT);
        gd.playerGraveyards.get(playerId).add(inGraveyard);
        var effect = AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.MILL)).withPlayLimit(1);
        locate(effect, new LocatedCard(inGraveyard, Zone.GRAVEYARD, playerId));

        handler.resolve(gd, entry(effect), effect);

        assertThat(gd.graveyardCastFilterPermissions()).isEmpty();
        assertThat(gd.exilePlayPermission(inGraveyard.getId())).isEmpty();
    }

    @Test
    @DisplayName("A this-turn play permission lets a milled card, a land too, be played from the graveyard")
    void thisTurnPlayReachesTheGraveyard() {
        Card land = card("Milled Land", CardType.LAND);
        gd.playerGraveyards.get(playerId).add(land);
        var effect = AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.MILL)).alsoFromGraveyard();
        locate(effect, new LocatedCard(land, Zone.GRAVEYARD, playerId));

        handler.resolve(gd, entry(effect), effect);

        assertThat(gd.floatingEffectsOfTypes(GameData.GraveyardCardPlayGrant.class)).singleElement()
                .satisfies(grant -> {
                    assertThat(grant.affectedCardId()).isEqualTo(land.getId());
                    assertThat(grant.effect()).isEqualTo(new GameData.GraveyardCardPlayGrant(playerId, false));
                });
        assertThat(gd.graveyardCastFilterPermissions()).isEmpty();
    }

    @Test
    @DisplayName("Only a plain this-turn permission, to play every card or to cast, may reach a graveyard")
    void graveyardReachNeedsAPlainThisTurnPermission() {
        var cards = Subjects.cardsThisWay(StepKind.MILL);

        assertThatThrownBy(() -> AllowPlayCardsFromExileEffect.thisTurn(cards).withPlayLimit(1).alsoFromGraveyard())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AllowPlayCardsFromExileEffect.untilEndOfYourNextTurn(cards).mayOnlyCast()
                .alsoFromGraveyard()).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AllowPlayCardsFromExileEffect.thisTurn(cards).mayOnlyCast().alsoFromGraveyard()
                .withPlayLimit(2)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> AllowPlayCardsFromExileEffect.thisTurn(cards).withPlayLimit(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A permission while the source remains is granted under another controller and linked to the source")
    void whileSourceRemainsGrantsWhoeverControlsTheSource() {
        Card found = card("Found", CardType.SORCERY);
        exile(found);
        var effect = AllowPlayCardsFromExileEffect.whileSourceRemains(Subjects.cardsThisWay(StepKind.EXILE));
        Card sourceCard = card("Source", CardType.ENCHANTMENT);
        Permanent source = new Permanent(sourceCard);
        StackEntry entry = entry(effect, source.getId());
        when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
        locate(effect, new LocatedCard(found, Zone.EXILE, opponentId));

        handler.resolve(gd, entry, effect);

        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(found.getId(), playerId);
        assertThat(ExilePlayPermissions.duration(gd, found.getId())).isEqualTo(Duration.WHILE_SOURCE_REMAINS);
    }

    @Test
    @DisplayName("A permission while the source remains is not granted once the source has left (CR 611.2b)")
    void whileSourceRemainsGrantsNothingOnceTheSourceLeft() {
        Card found = card("Found", CardType.SORCERY);
        exile(found);
        var effect = AllowPlayCardsFromExileEffect.whileSourceRemains(Subjects.cardsThisWay(StepKind.EXILE));
        StackEntry entry = entry(effect, UUID.randomUUID());

        handler.resolve(gd, entry, effect);

        assertThat(gd.exilePlayPermission(found.getId())).isEmpty();
    }

    @Test
    @DisplayName("A cast-only permission skips a plain land and lets a land card with an Adventure cast only nonland spells")
    void castOnlyPermitsALandCardsAdventureOnly() {
        Card land = card("Land", CardType.LAND);
        Card town = card("Town", CardType.LAND);
        Card adventure = card("Adventure", CardType.INSTANT);
        town.setBackFaceCard(adventure);
        town.addCastingOption(new AdventureCast("{2}{R}"));
        exile(land, town);
        var effect = AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE)).mayOnlyCast();
        locate(effect, new LocatedCard(land, Zone.EXILE, opponentId), new LocatedCard(town, Zone.EXILE, opponentId));

        handler.resolve(gd, entry(effect), effect);

        assertThat(gd.exilePlayPermission(land.getId())).isEmpty();
        assertThat(gd.exilePlayPermission(town.getId()).map(ExilePlayPermissionEffect::spellFilter))
                .contains(new CardNotPredicate(new CardTypePredicate(CardType.LAND)));
    }

    @Test
    @DisplayName("A permission for creature spells lets the card be cast only as one")
    void castOnlyKeepsToTheGivenSpells() {
        Card creature = card("Creature", CardType.CREATURE);
        exile(creature);
        CardTypePredicate creatures = new CardTypePredicate(CardType.CREATURE);
        var effect = AllowPlayCardsFromExileEffect.thisTurn(Subjects.cardsThisWay(StepKind.EXILE))
                .mayOnlyCast(creatures);
        locate(effect, new LocatedCard(creature, Zone.EXILE, opponentId));

        handler.resolve(gd, entry(effect), effect);

        assertThat(gd.exilePlayPermission(creature.getId()).map(ExilePlayPermissionEffect::spellFilter))
                .contains(creatures);
    }

    private void locate(AllowPlayCardsFromExileEffect effect, LocatedCard... cards) {
        when(subjectResolutionService.locatedCards(eq(gd), any(), eq(effect), any())).thenReturn(List.of(cards));
    }

    private void exile(Card... cards) {
        for (Card card : cards) {
            gd.addToExile(opponentId, card);
        }
    }

    private StackEntry entry(AllowPlayCardsFromExileEffect effect) {
        Card source = new Card();
        source.setName("Source");
        return new StackEntry(StackEntryType.INSTANT_SPELL, source, playerId, "Source",
                new ArrayList<>(List.of(effect)), 0);
    }

    private StackEntry entry(AllowPlayCardsFromExileEffect effect, UUID sourcePermanentId) {
        Card source = new Card();
        source.setName("Source");
        return new StackEntry(StackEntryType.ACTIVATED_ABILITY, source, playerId, "Source",
                new ArrayList<>(List.of(effect)), 0, sourcePermanentId);
    }

    private static Card card(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return card;
    }
}
