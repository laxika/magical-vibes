package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.Dungeon;
import com.github.laxika.magicalvibes.model.DungeonProgress;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AdditionalDungeonRoomTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CompleteDungeonEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LibrarySelectionFollowUp;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GoadTargetCreatureUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.VentureIntoDungeonEffect;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.rules.KeywordActionHistory;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Moves the controller's venture marker (CR 309.5): into the first room of a dungeon they choose
 * when they have none, otherwise along the arrows to the next room, asking which one where the
 * dungeon branches, and puts that room's ability on the stack. Venturing from a bottom room
 * completes that dungeon and starts a new one. A room's effect keeps the duration printed on the
 * room (Fungi Cavern's -4/-0 lasts until its controller's next turn).
 */
@Component
@RequiredArgsConstructor
public class VentureIntoDungeonEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    private final com.github.laxika.magicalvibes.service.trigger.TriggerTargetCollector triggerTargetCollector;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return VentureIntoDungeonEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        VentureIntoDungeonEffect venture = (VentureIntoDungeonEffect) effect;
        var playerId = entry.getControllerId();
        if (KeywordActionHistory.ventured(gameData.turnHistory(), playerId)
                && gameQueryService.playerHasDungeonVentureRestriction(gameData, playerId)) {
            return;
        }
        ActionEvents.ventured(gameData, playerId);
        DungeonProgress progress = gameData.playerDungeonProgress.get(playerId);
        if (progress == null) {
            startDungeon(gameData, entry, playerId, venture.dungeon());
        } else if (progress.isBottomRoom()) {
            gameData.recordCompletedDungeon(playerId, progress.dungeon());
            gameData.playerDungeonProgress.remove(playerId);
            ActionEvents.dungeonCompleted(gameData, playerId);
            startDungeon(gameData, entry, playerId, venture.dungeon());
        } else {
            List<Integer> rooms = progress.dungeon().nextRooms(progress.roomIndex());
            if (rooms.size() > 1) {
                java.util.Map<String, Integer> choices = new java.util.LinkedHashMap<>();
                for (int room : rooms) choices.put(roomName(progress.dungeon(), room), room);
                interactionHandlerRegistry.begin(gameData, new com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice(
                        playerId, null, null,
                        new com.github.laxika.magicalvibes.model.ChoiceContext.VentureChoice(entry, progress.dungeon(), choices),
                        List.copyOf(choices.keySet()), "Choose the next dungeon room."));
            } else {
                DungeonProgress advanced = progress.advance();
                gameData.playerDungeonProgress.put(playerId, advanced);
                queueRoomAbility(gameData, entry, advanced);
            }
        }
    }

    /**
     * Puts {@code playerId} into the first room of {@code dungeon}, or asks which one when the instruction names none
     * (CR 701.49a). The Undercity isn't offered: it can be entered only by an instruction to venture into it.
     */
    private void startDungeon(GameData gameData, StackEntry entry, java.util.UUID playerId, Dungeon dungeon) {
        if (dungeon == null) {
            interactionHandlerRegistry.begin(gameData, new com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice(
                    playerId, null, null,
                    new com.github.laxika.magicalvibes.model.ChoiceContext.VentureChoice(entry, null, java.util.Map.of()),
                    List.of("Lost Mine of Phandelver", "Tomb of Annihilation", "Dungeon of the Mad Mage"),
                    "Choose a dungeon."));
            return;
        }
        DungeonProgress progress = new DungeonProgress(dungeon, 0);
        gameData.playerDungeonProgress.put(playerId, progress);
        queueRoomAbility(gameData, entry, progress);
    }

    /**
     * Continues venture after the controller has chosen a dungeon or one of its outgoing rooms, the prompt already
     * cleared.
     */
    public void completeChoice(GameData gameData, com.github.laxika.magicalvibes.model.ChoiceContext.VentureChoice choice,
                                String selected) {
        if (choice.dungeon() == null) {
            Dungeon dungeon = switch (selected) {
                case "Lost Mine of Phandelver" -> Dungeon.LOST_MINE_OF_PHANDELVER;
                case "Tomb of Annihilation" -> Dungeon.TOMB_OF_ANNIHILATION;
                case "Dungeon of the Mad Mage" -> Dungeon.DUNGEON_OF_THE_MAD_MAGE;
                default -> throw new IllegalArgumentException("Invalid dungeon");
            };
            startDungeon(gameData, choice.sourceEntry(), choice.sourceEntry().getControllerId(), dungeon);
        } else {
            Integer room = choice.rooms().get(selected);
            if (room == null) throw new IllegalArgumentException("Invalid dungeon room");
            DungeonProgress progress = new DungeonProgress(choice.dungeon(), room);
            gameData.playerDungeonProgress.put(choice.sourceEntry().getControllerId(), progress);
            queueRoomAbility(gameData, choice.sourceEntry(), progress);
        }
    }

    private String roomName(Dungeon dungeon, int room) {
        return switch (dungeon) {
            case LOST_MINE_OF_PHANDELVER -> List.of("Cave Entrance", "Goblin Lair", "Mine Tunnels",
                    "Storeroom", "Dark Pool", "Fungi Cavern", "Temple of Dumathoin").get(room);
            case TOMB_OF_ANNIHILATION -> List.of("Trapped Entry", "Veils of Fear", "Sandfall Cell",
                    "Oubliette", "Cradle of the Death God").get(room);
            case DUNGEON_OF_THE_MAD_MAGE -> List.of("Yawning Portal", "Dungeon Level", "Goblin Bazaar",
                    "Twisted Caverns", "Lost Level", "Runestone Caverns", "Muiral's Graveyard",
                    "Deep Mines", "Mad Wizard's Lair").get(room);
            case UNDERCITY -> List.of("Secret Entrance", "Forge", "Lost Well", "Trap!", "Arena",
                    "Stash", "Archives", "Catacombs", "Throne of the Dead Three").get(room);
        };
    }

    private void queueRoomAbility(GameData gameData, StackEntry entry, DungeonProgress progress) {
        Card sourceCard = new Card();
        sourceCard.setName(switch (progress.dungeon()) {
            case LOST_MINE_OF_PHANDELVER -> "Lost Mine of Phandelver";
            case TOMB_OF_ANNIHILATION -> "Tomb of Annihilation";
            case DUNGEON_OF_THE_MAD_MAGE -> "Dungeon of the Mad Mage";
            case UNDERCITY -> "Undercity";
        });
        sourceCard.setOwnerId(entry.getControllerId());
        // "When you move your venture marker into this room, [effect]" (CR 309.4c): its targets are chosen as it goes
        // on the stack, once for each time the room's ability triggers.
        StackEntry roomAbility = TriggeredAbilityStackService.madeAbility(sourceCard, entry.getControllerId(),
                roomName(progress.dungeon(), progress.roomIndex()) + " room ability", roomEffects(progress));
        triggeredAbilityStackService.putMade(gameData, roomAbility,
                1 + countAdditionalDungeonRoomTriggers(gameData, entry.getControllerId()));
    }

    private int countAdditionalDungeonRoomTriggers(GameData gameData, java.util.UUID controllerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) {
            return 0;
        }
        int count = 0;
        for (Permanent permanent : battlefield) {
            if (gameQueryService.hasLostAllAbilities(gameData, permanent)) {
                continue;
            }
            count += (int) permanent.getCard().getStaticEffects().stream()
                    .filter(AdditionalDungeonRoomTriggerEffect.class::isInstance)
                    .count();
        }
        return count;
    }

    private List<CardEffect> roomEffects(DungeonProgress progress) {
        if (progress.dungeon() == Dungeon.LOST_MINE_OF_PHANDELVER) {
            return switch (progress.roomIndex()) {
                case 0 -> List.of(new ScryEffect(1));
                case 1 -> List.of(creatureToken("Goblin", 1, 1, 1,
                        com.github.laxika.magicalvibes.model.CardColor.RED, List.of(CardSubtype.GOBLIN), java.util.Set.of(), false));
                case 2 -> List.of(CreateTokenEffect.ofTreasureToken(1));
                case 3 -> List.of(PutCountersEffect.withTargetRestriction(
                        CounterType.PLUS_ONE_PLUS_ONE, 1, new PermanentIsCreaturePredicate()));
                case 4 -> List.of(
                        new LoseLifeEffect(1, Subjects.eachOpponent()),
                        new GainLifeEffect(1));
                case 5 -> List.of(com.github.laxika.magicalvibes.model.effect.BoostEffect.target(-4, 0,
                        com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_YOUR_NEXT_TURN));
                case 6 -> List.of(new DrawCardEffect(1), new CompleteDungeonEffect(progress.dungeon()));
                default -> throw new IllegalStateException("Room index is outside Lost Mine of Phandelver");
            };
        }
        if (progress.dungeon() == Dungeon.TOMB_OF_ANNIHILATION) {
            var eligibleSacrifice = new com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate(List.of(
                    new com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate(),
                    new PermanentIsCreaturePredicate(),
                    new com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate()));
            return switch (progress.roomIndex()) {
                case 0 -> List.of(new LoseLifeEffect(1, Subjects.eachPlayer()));
                case 1 -> List.of(com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect.eachUnless(
                        Subjects.eachPlayer(),
                        new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(null, null),
                        players -> new LoseLifeEffect(2, players)).payingTogether());
                case 2 -> List.of(com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect.eachUnless(
                        Subjects.eachPlayer(),
                        new com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost(
                                eligibleSacrifice, "artifact, creature, or land", false),
                        players -> new LoseLifeEffect(2, players)).payingTogether());
                case 3 -> List.of(new com.github.laxika.magicalvibes.model.effect.DiscardEffect(1,
                        Subjects.you()),
                        new com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect(1,
                                new com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate(),
                                com.github.laxika.magicalvibes.model.effect.Subjects.you()),
                        new com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect(1,
                                new PermanentIsCreaturePredicate(), com.github.laxika.magicalvibes.model.effect.Subjects.you()),
                        new com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect(1,
                                new com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate(),
                                com.github.laxika.magicalvibes.model.effect.Subjects.you()));
                case 4 -> List.of(creatureToken("The Atropal", 1, 4, 4,
                        com.github.laxika.magicalvibes.model.CardColor.BLACK, List.of(CardSubtype.GOD, CardSubtype.HORROR),
                        java.util.Set.of(Keyword.DEATHTOUCH), true), new CompleteDungeonEffect(progress.dungeon()));
                default -> throw new IllegalStateException("Room index is outside Tomb of Annihilation");
            };
        }
        if (progress.dungeon() == Dungeon.DUNGEON_OF_THE_MAD_MAGE) {
            return switch (progress.roomIndex()) {
                case 0 -> List.of(new GainLifeEffect(1));
                case 1 -> List.of(new ScryEffect(1));
                case 2 -> List.of(CreateTokenEffect.ofTreasureToken(1));
                case 3 -> List.of(new com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect(
                        new com.github.laxika.magicalvibes.model.effect.CantAttackEffect(),
                        com.github.laxika.magicalvibes.model.effect.Subjects.target(),
                        com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_YOUR_NEXT_TURN));
                case 4 -> List.of(new ScryEffect(2));
                case 5 -> List.of(
                        com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect.of(
                                Subjects.you(), 2),
                        CastCardEffect.play(Subjects.cardsThisWay(StepKind.EXILE)).offeringEach());
                case 6 -> List.of(creatureToken("Skeleton", 2, 1, 1,
                        com.github.laxika.magicalvibes.model.CardColor.BLACK, List.of(CardSubtype.SKELETON), java.util.Set.of(), false));
                case 7 -> List.of(new ScryEffect(3));
                case 8 -> List.of(new DrawCardEffect(3),
                        new com.github.laxika.magicalvibes.model.effect.MayCastAnySpellFromHandWithoutPayingManaCostEffect(
                                null, null, null, true, true), new CompleteDungeonEffect(progress.dungeon()));
                default -> throw new IllegalStateException("Room index is outside Dungeon of the Mad Mage");
            };
        }
        if (progress.dungeon() == Dungeon.UNDERCITY) {
            return switch (progress.roomIndex()) {
                case 0 -> List.of(new SearchLibraryEffect(CardPredicateUtils.basicLand(),
                        LibrarySearchDestination.HAND));
                case 1 -> List.of(PutCountersEffect.withTargetRestriction(
                        CounterType.PLUS_ONE_PLUS_ONE, 2, new PermanentIsCreaturePredicate()));
                case 2 -> List.of(new ScryEffect(2));
                case 3 -> List.of(new LoseLifeEffect(5, Subjects.targetPlayer()));
                case 4 -> List.of(new GoadTargetCreatureUntilNextTurnEffect());
                case 5 -> List.of(CreateTokenEffect.ofTreasureToken(1));
                case 6 -> List.of(new DrawCardEffect(1));
                case 7 -> List.of(new CreateTokenEffect(
                        CardType.CREATURE, 1, "Skeleton", 4, 1, com.github.laxika.magicalvibes.model.CardColor.BLACK,
                        null, List.of(CardSubtype.SKELETON), java.util.Set.of(Keyword.MENACE), java.util.Set.of(), false, false,
                        java.util.List.of(), java.util.List.of(), false, false, false, 0, java.util.Set.of()));
                case 8 -> List.of(throneOfTheDeadThree(), new CompleteDungeonEffect(progress.dungeon()));
                default -> List.of();
            };
        }
        return List.of();
    }

    /**
     * "Reveal the top ten cards of your library. Put a creature card from among them onto the battlefield with three
     * +1/+1 counters on it. It gains hexproof until your next turn. Then shuffle."
     */
    private static CardEffect throneOfTheDeadThree() {
        LibrarySelectionFollowUp gainsHexproof = LibrarySelectionFollowUp.inResolution(
                new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.picked(), Duration.UNTIL_YOUR_NEXT_TURN));
        return new LookAtTopCardsEffect(new Fixed(10), new Fixed(1), new CardTypePredicate(CardType.CREATURE),
                LookDestination.SHUFFLE_INTO_LIBRARY, true, LibrarySearchDestination.BATTLEFIELD, false, false,
                null, false, 0, true)
                .withFollowUp(gainsHexproof)
                .withEntryReplacement(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(3)));
    }

    private CreateTokenEffect creatureToken(String name, int count, int power, int toughness,
                                             com.github.laxika.magicalvibes.model.CardColor color,
                                             List<CardSubtype> subtypes, java.util.Set<Keyword> keywords, boolean legendary) {
        return new CreateTokenEffect(CardType.CREATURE, count, name, power, toughness, color, null,
                subtypes, keywords, java.util.Set.of(), false, false, List.of(), List.of(),
                false, false, legendary, 0, java.util.Set.of());
    }
}
