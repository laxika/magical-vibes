package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.AbilityResolutionHistory;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LastKnownCardStats;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.rules.CounterHistory;
import com.github.laxika.magicalvibes.model.rules.CrewHistory;
import com.github.laxika.magicalvibes.model.rules.DepartureHistory;
import com.github.laxika.magicalvibes.model.rules.EntryHistory;
import com.github.laxika.magicalvibes.model.rules.KeywordActionHistory;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.model.rules.LifeHistory;
import com.github.laxika.magicalvibes.model.rules.SacrificeHistory;
import com.github.laxika.magicalvibes.model.rules.TurnHistory;
import com.github.laxika.magicalvibes.model.rules.ZoneMoveHistory;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.effect.PartyAlwaysFullEffect;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.DepartureResult;
import com.github.laxika.magicalvibes.model.ResolutionResults;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.ScopedChoices;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.BushidoEffect;
import com.github.laxika.magicalvibes.service.trigger.WatchedAbilities;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.amount.PlayerCount;
import com.github.laxika.magicalvibes.model.amount.PermanentSubjectCount;
import com.github.laxika.magicalvibes.model.amount.AllCountersOnSource;
import com.github.laxika.magicalvibes.model.amount.ArtifactsPutIntoGraveyardFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.AttachedPermanentColorCount;
import com.github.laxika.magicalvibes.model.amount.AttachmentsOnSource;
import com.github.laxika.magicalvibes.model.amount.BasicLandTypesAmongControlledLands;
import com.github.laxika.magicalvibes.model.amount.BeheldPower;
import com.github.laxika.magicalvibes.model.amount.CardTypesAmongCardsDiscardedThisWay;
import com.github.laxika.magicalvibes.model.amount.CardTypesAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CardTypesAmongTriggeringCards;
import com.github.laxika.magicalvibes.model.amount.TriggeringCardManaValue;
import com.github.laxika.magicalvibes.model.amount.TriggeringPermanentManaValue;
import com.github.laxika.magicalvibes.model.amount.TriggeringSpellModeCount;
import com.github.laxika.magicalvibes.model.amount.CardTypesAmongPermanentsSacrificedThisTurn;
import com.github.laxika.magicalvibes.model.amount.CardTypesAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.amount.CardTypesAmongSpellsCastThisTurn;
import com.github.laxika.magicalvibes.model.amount.CardsDelved;
import com.github.laxika.magicalvibes.model.amount.CardsDiscardedByTargetPlayerThisTurn;
import com.github.laxika.magicalvibes.model.amount.CardsDiscardedOrCycledThisTurn;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.NthChosenPower;
import com.github.laxika.magicalvibes.model.amount.VotesFor;
import com.github.laxika.magicalvibes.model.amount.VotesReceived;
import com.github.laxika.magicalvibes.model.amount.CardsDrawnThisResolution;
import com.github.laxika.magicalvibes.model.amount.CardsDrawnThisTurn;
import com.github.laxika.magicalvibes.model.amount.CardsExiledWithSource;
import com.github.laxika.magicalvibes.model.amount.CardsInExile;
import com.github.laxika.magicalvibes.model.amount.SuspendedCards;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.CardsLookedAtWhileScrying;
import com.github.laxika.magicalvibes.model.amount.CardsPutIntoGraveyardByTargetPlayerThisTurn;
import com.github.laxika.magicalvibes.model.amount.CardsPutIntoGraveyardFromHandOrLibraryThisTurn;
import com.github.laxika.magicalvibes.model.amount.CardsPutIntoGraveyardFromLibraryByTargetPlayerThisTurn;
import com.github.laxika.magicalvibes.model.amount.ArtifactManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.CaveManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.DesertManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.ChosenCreatureOrRevealedCardPower;
import com.github.laxika.magicalvibes.model.amount.ChosenCreatureOrWarpedCardPower;
import com.github.laxika.magicalvibes.model.amount.ChosenNumberOnSource;
import com.github.laxika.magicalvibes.model.amount.ChosenPermanentPower;
import com.github.laxika.magicalvibes.model.amount.ColorManaPairsSpentToCast;
import com.github.laxika.magicalvibes.model.amount.ColorManaSymbolsAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.amount.DevotionToChosenColor;
import com.github.laxika.magicalvibes.model.amount.DevotionToColor;
import com.github.laxika.magicalvibes.model.amount.ColorsSpentToActivate;
import com.github.laxika.magicalvibes.model.amount.ColorsSpentToCast;
import com.github.laxika.magicalvibes.model.amount.ColorsAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.amount.ColorsAmongControlledPermanentsAndSpellsCastThisTurn;
import com.github.laxika.magicalvibes.model.amount.ColorManaSymbolsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.ColorManaSymbolsInRevealedCards;
import com.github.laxika.magicalvibes.model.amount.ColorsAmongCardsExiledWithSource;
import com.github.laxika.magicalvibes.model.amount.CommanderCastsFromCommandZoneThisGame;
import com.github.laxika.magicalvibes.model.amount.CompletedDungeonsCount;
import com.github.laxika.magicalvibes.model.amount.ControllerExperienceCounters;
import com.github.laxika.magicalvibes.model.amount.ControllerEnergyCounters;
import com.github.laxika.magicalvibes.model.amount.EnergyCountersPaidOrLostThisTurn;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.ControllerRadCounters;
import com.github.laxika.magicalvibes.model.amount.ControllerSpeed;
import com.github.laxika.magicalvibes.model.amount.ConvokeCreatureCount;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CountersOnGrantingPermanent;
import com.github.laxika.magicalvibes.model.amount.CountersOnLinkedPermanent;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.CountersOnStackEntryCard;
import com.github.laxika.magicalvibes.model.amount.CountersOnTargetPermanent;
import com.github.laxika.magicalvibes.model.amount.CreatureCardsExiledWithSource;
import com.github.laxika.magicalvibes.model.amount.CreatureCardsInGraveyardFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.TimesSourceRegeneratedThisTurn;
import com.github.laxika.magicalvibes.model.amount.TimesSourceAttacked;
import com.github.laxika.magicalvibes.model.amount.TimesSourceMutated;
import com.github.laxika.magicalvibes.model.amount.TimesSourceAbilityResolvedThisTurn;
import com.github.laxika.magicalvibes.model.amount.TokensCreatedThisTurn;
import com.github.laxika.magicalvibes.model.amount.TurnsTakenByController;
import com.github.laxika.magicalvibes.model.amount.TurnsBegunSinceForetell;
import com.github.laxika.magicalvibes.model.amount.CreatureDeathsThisTurn;
import com.github.laxika.magicalvibes.model.amount.CreatureSubtypeDeathPowerThisTurn;
import com.github.laxika.magicalvibes.model.amount.CreatureSubtypeDeathsThisTurn;
import com.github.laxika.magicalvibes.model.amount.CreatureTypesAmongControlledCreatures;
import com.github.laxika.magicalvibes.model.amount.PlaneswalkerTypesAmongControlledPlaneswalkers;
import com.github.laxika.magicalvibes.model.amount.CreaturesAttackedThisTurn;
import com.github.laxika.magicalvibes.model.amount.CreaturesBlockedBySource;
import com.github.laxika.magicalvibes.model.amount.CreaturesBlockingSource;
import com.github.laxika.magicalvibes.model.amount.CreaturesDevoured;
import com.github.laxika.magicalvibes.model.amount.CreaturesEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.CreaturesExiledThisTurn;
import com.github.laxika.magicalvibes.model.amount.CreaturesLeftBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.CreaturesPutIntoOwnGraveyardThisTurn;
import com.github.laxika.magicalvibes.model.amount.CreaturesThatCrewedSourceThisTurn;
import com.github.laxika.magicalvibes.model.amount.DamageDealtByTargetPlayerSorceryThisTurn;
import com.github.laxika.magicalvibes.model.amount.DamageDealtToControllerByArtifactsThisTurn;
import com.github.laxika.magicalvibes.model.amount.DamageDealtToControllerThisTurn;
import com.github.laxika.magicalvibes.model.amount.DamageDealtToOpponentsThisTurn;
import com.github.laxika.magicalvibes.model.amount.DamageDealtToSourcePermanentBySourceNameThisTurn;
import com.github.laxika.magicalvibes.model.amount.DamageDealtToSourceByControllerThisTurn;
import com.github.laxika.magicalvibes.model.amount.DamageDealtToSourceThisTurn;
import com.github.laxika.magicalvibes.model.amount.DamageDealtToTargetPermanentThisTurn;
import com.github.laxika.magicalvibes.model.amount.DamageDealtToTargetPlayerThisTurn;
import com.github.laxika.magicalvibes.model.amount.DescentsThisTurn;
import com.github.laxika.magicalvibes.model.amount.DevouredCreaturesOfSubtype;
import com.github.laxika.magicalvibes.model.amount.DistinctColorPairsAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.amount.DistinctCountersOnSource;
import com.github.laxika.magicalvibes.model.amount.DistinctCounterKindsAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.amount.DistinctKeywordAbilitiesAmongControlledCreatures;
import com.github.laxika.magicalvibes.model.amount.DistinctManaCostsAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.DistinctManaValuesAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.DistinctManaValuesAmongControlledPermanents;
import com.github.laxika.magicalvibes.model.amount.DistinctManaValuesAmongStudyCounterCardsInExile;
import com.github.laxika.magicalvibes.model.amount.DistinctPermanentNamesAmongControlled;
import com.github.laxika.magicalvibes.model.amount.DistinctPermanentNamesCount;
import com.github.laxika.magicalvibes.model.amount.DistinctPowersAmongControlledCreatures;
import com.github.laxika.magicalvibes.model.amount.Divided;
import com.github.laxika.magicalvibes.model.amount.DuringControllerTurn;
import com.github.laxika.magicalvibes.model.amount.DyingPermanentManaValue;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.EnchantedPermanentManaValue;
import com.github.laxika.magicalvibes.model.amount.EnchantedPermanentPower;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.StartingLifeTotal;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.amount.FixedIfAllTargetsControlledByController;
import com.github.laxika.magicalvibes.model.amount.FixedIfControlMoreCreaturesThanEachOtherPlayer;
import com.github.laxika.magicalvibes.model.amount.FixedIfControlledCreaturesTotalToughnessAtLeast;
import com.github.laxika.magicalvibes.model.amount.FixedIfControlsAllNamed;
import com.github.laxika.magicalvibes.model.amount.FixedIfTargetMatches;
import com.github.laxika.magicalvibes.model.amount.FixedIfTargetPlayerControlsMoreLands;
import com.github.laxika.magicalvibes.model.amount.ForetoldCardsInExile;
import com.github.laxika.magicalvibes.model.amount.GraveyardsAtLeast;
import com.github.laxika.magicalvibes.model.amount.GreatestCreatureCountAmongPlayers;
import com.github.laxika.magicalvibes.model.amount.GreatestCreatureTypeCountAmongControlled;
import com.github.laxika.magicalvibes.model.amount.GreatestDamageDealtBySourceThisTurn;
import com.github.laxika.magicalvibes.model.amount.GreatestDiscardedCardManaValue;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueAmongCardsExiledWithSource;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueAmongControlled;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueAmongAttachedEquipment;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueAmongOwnedCommanders;
import com.github.laxika.magicalvibes.model.amount.ColorsInCommandersColorIdentity;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueAmongOwnedCommandersInPlay;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueAmongSpellsCastThisTurn;
import com.github.laxika.magicalvibes.model.amount.GreatestManaValueNotedForSourceThisTurn;
import com.github.laxika.magicalvibes.model.amount.GreatestOpponentCardsDrawnThisTurn;
import com.github.laxika.magicalvibes.model.amount.GreatestOpponentHandSize;
import com.github.laxika.magicalvibes.model.amount.GreatestPermanentCountAmongOpponents;
import com.github.laxika.magicalvibes.model.amount.GreatestPowerAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.DeterminedOnce;
import com.github.laxika.magicalvibes.model.amount.GreatestPowerAmongControlled;
import com.github.laxika.magicalvibes.model.amount.GreatestStackSourceCountThisTurn;
import com.github.laxika.magicalvibes.model.amount.GreatestToughnessAmongControlled;
import com.github.laxika.magicalvibes.model.amount.HalvedRoundedUp;
import com.github.laxika.magicalvibes.model.amount.LeastAmongPlayers;
import com.github.laxika.magicalvibes.model.amount.HighestLifeTotalAmongPlayers;
import com.github.laxika.magicalvibes.model.amount.HighestOpponentLifeTotal;
import com.github.laxika.magicalvibes.model.amount.IfSourceAttacking;
import com.github.laxika.magicalvibes.model.amount.ImprintedCardManaValue;
import com.github.laxika.magicalvibes.model.amount.ImprintedCreaturePower;
import com.github.laxika.magicalvibes.model.amount.TotalPowerOfCardsExiledWithSource;
import com.github.laxika.magicalvibes.model.amount.TotalPowerOfControlledCreatures;
import com.github.laxika.magicalvibes.model.amount.TotalToughnessOfCardsExiledWithSource;
import com.github.laxika.magicalvibes.model.amount.TotalToughnessOfControlledCreatures;
import com.github.laxika.magicalvibes.model.amount.TriggeringSpellXValue;
import com.github.laxika.magicalvibes.model.amount.UnspentMana;
import com.github.laxika.magicalvibes.model.amount.ImprintedCreatureToughness;
import com.github.laxika.magicalvibes.model.amount.LandsEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.LandsMatchingImprintedName;
import com.github.laxika.magicalvibes.model.amount.LastDiscardedCardManaValue;
import com.github.laxika.magicalvibes.model.amount.LifeGainedThisTurn;
import com.github.laxika.magicalvibes.model.amount.LifeLostThisTurn;
import com.github.laxika.magicalvibes.model.amount.LowestLifeTotalAmongPlayers;
import com.github.laxika.magicalvibes.model.amount.ManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.MatchingCardsInHand;
import com.github.laxika.magicalvibes.model.amount.MatchingCardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.Max;
import com.github.laxika.magicalvibes.model.amount.Min;
import com.github.laxika.magicalvibes.model.amount.NoncombatDamageDealtToOpponentsThisTurn;
import com.github.laxika.magicalvibes.model.amount.NontokenCreatureDeathsThisTurn;
import com.github.laxika.magicalvibes.model.amount.NontokenCreaturesPutIntoOwnGraveyardThisTurn;
import com.github.laxika.magicalvibes.model.amount.NonCreatureSubtypesAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.PoisonCounters;
import com.github.laxika.magicalvibes.model.amount.SourceCharacteristicCount;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithCreaturePowerAtLeast;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithAtLeastCardsDrawnThisTurn;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithAtLeastLandsEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.OpponentsControllingReturnedPermanents;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithAtLeastPoisonCounters;
import com.github.laxika.magicalvibes.model.amount.OpponentsControllingPermanentMatching;
import com.github.laxika.magicalvibes.model.amount.OpponentsAttackedThisTurn;
import com.github.laxika.magicalvibes.model.amount.OpponentsDealtCombatDamageBySourceNameOrSubtypeThisTurn;
import com.github.laxika.magicalvibes.model.amount.CreaturesControllerControlledThatDealtCombatDamageToPlayerThisTurn;
import com.github.laxika.magicalvibes.model.amount.OpponentsDealtCombatDamageThisTurn;
import com.github.laxika.magicalvibes.model.amount.PlayersDealtCombatDamageThisTurn;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithFewerCreaturesThanController;
import com.github.laxika.magicalvibes.model.amount.OpponentsWhoLostLifeThisTurn;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithAtLeastTwoMoreLandsThanController;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithLifeAtMost;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithLessLifeThanController;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithMoreCardsInHandThanController;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithMoreCreaturesThanController;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithMoreLandsThanController;
import com.github.laxika.magicalvibes.model.amount.OtherControlledCreaturesSharingCreatureTypeWithTarget;
import com.github.laxika.magicalvibes.model.amount.OtherAttackersSharingCreatureTypeWithTarget;
import com.github.laxika.magicalvibes.model.amount.PartySize;
import com.github.laxika.magicalvibes.model.amount.PlayersWhoLostLifeThisTurn;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.PermanentCounterSum;
import com.github.laxika.magicalvibes.model.amount.PermanentManaValueSum;
import com.github.laxika.magicalvibes.model.amount.PermanentsEnteredBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.PermanentsSacrificedThisTurn;
import com.github.laxika.magicalvibes.model.amount.PermanentTypesAmongCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.PileGroupingOrGuessCountThisTurn;
import com.github.laxika.magicalvibes.model.amount.PlayersInGame;
import com.github.laxika.magicalvibes.model.amount.PlayersWhoLostGame;
import com.github.laxika.magicalvibes.model.amount.PlayersWhoDiscardedThisTurn;
import com.github.laxika.magicalvibes.model.amount.PlayersWithCardsInHandAtLeast;
import com.github.laxika.magicalvibes.model.amount.PlayersWithCardsInHandAtMost;
import com.github.laxika.magicalvibes.model.amount.PlusOnePlusOneCountersPutOnControlledCreaturesThisTurn;
import com.github.laxika.magicalvibes.model.amount.RepeatedAdditionalCostCount;
import com.github.laxika.magicalvibes.model.amount.SacrificedPermanentPower;
import com.github.laxika.magicalvibes.model.amount.SacrificedPermanentToughness;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.SnowManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.SourceCardPower;
import com.github.laxika.magicalvibes.model.amount.SourceCardManaValue;
import com.github.laxika.magicalvibes.model.amount.SourceIntensity;
import com.github.laxika.magicalvibes.model.amount.SourceManaValueMinusOne;
import com.github.laxika.magicalvibes.model.amount.SourcePermanentManaValue;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.amount.SourceToughness;
import com.github.laxika.magicalvibes.model.amount.SpellsCastBeforeTriggeringSpellThisTurn;
import com.github.laxika.magicalvibes.model.amount.PermanentsPutIntoGraveyardFromBattlefieldThisTurn;
import com.github.laxika.magicalvibes.model.amount.DistinctManaValuesAmongOtherSpellsAndLandsPlayedThisTurn;
import com.github.laxika.magicalvibes.model.amount.SpellsCastThisTurn;
import com.github.laxika.magicalvibes.model.amount.SpellsCastSinceBeginningOfLastTurn;
import com.github.laxika.magicalvibes.model.amount.SpellsCastFromOutsideHandThisTurn;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.TargetCardsManaValueSum;
import com.github.laxika.magicalvibes.model.amount.OfTargetGroup;
import com.github.laxika.magicalvibes.model.amount.TargetGroupCount;
import com.github.laxika.magicalvibes.model.amount.TargetManaValue;
import com.github.laxika.magicalvibes.model.amount.TargetPermanentColorCount;
import com.github.laxika.magicalvibes.model.amount.TargetPlayerLifeTotal;
import com.github.laxika.magicalvibes.model.amount.TargetPower;
import com.github.laxika.magicalvibes.model.amount.TargetPowerPlusToughness;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaSpent;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.amount.TargetSpellPower;
import com.github.laxika.magicalvibes.model.amount.TargetToughness;
import com.github.laxika.magicalvibes.model.amount.TotalPowerOfTargetGroup;
import com.github.laxika.magicalvibes.model.amount.TopCardOfLibraryManaValue;
import com.github.laxika.magicalvibes.model.amount.TotalCountersOnSource;
import com.github.laxika.magicalvibes.model.amount.TotalManaValueOfCardsExiledWithSource;
import com.github.laxika.magicalvibes.model.amount.TotalManaValueOfCardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.TotalManaValueOfCardsOwnedInExile;
import com.github.laxika.magicalvibes.model.amount.TotalManaValueOfOtherSpellsCastThisTurn;
import com.github.laxika.magicalvibes.model.amount.TotalCountersAmongPlayersAndPermanents;
import com.github.laxika.magicalvibes.model.amount.TotalRadCountersAmongPlayers;
import com.github.laxika.magicalvibes.model.amount.TreasureManaSpentToActivate;
import com.github.laxika.magicalvibes.model.amount.TreasureManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.TreasuresCreatedThisTurn;
import com.github.laxika.magicalvibes.model.amount.TriggeringSpellColorCount;
import com.github.laxika.magicalvibes.model.amount.TriggeringSpellColorsSpentToCast;
import com.github.laxika.magicalvibes.model.amount.TriggeringSpellChosenColorCount;
import com.github.laxika.magicalvibes.model.amount.TriggeringSpellColorManaSymbols;
import com.github.laxika.magicalvibes.model.amount.TriggeringSpellTargetCount;
import com.github.laxika.magicalvibes.model.amount.TriggeringPermanentPower;
import com.github.laxika.magicalvibes.model.amount.TriggeringPermanentToughness;
import com.github.laxika.magicalvibes.model.amount.CountersOnTriggeringPermanent;
import com.github.laxika.magicalvibes.model.amount.AurasAttachedToTriggeringPermanent;
import com.github.laxika.magicalvibes.model.amount.LifeLostWhenTriggeringPermanentEntered;
import com.github.laxika.magicalvibes.model.amount.UnlockedRoomDoorsCount;
import com.github.laxika.magicalvibes.model.amount.UntappedLandsAtTurnStart;
import com.github.laxika.magicalvibes.model.amount.WebSlingingReturnedCreatureManaValue;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CountAsNamedCardForSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CrewAndSaddlePowerModifierEffect;
import com.github.laxika.magicalvibes.model.effect.UseToughnessForStationEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsTriggeringCardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIdSetPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * The single evaluation point for every {@link DynamicAmount} in the engine (the numeric
 * sibling of {@link ConditionEvaluationService}).
 *
 * <p>The switch in {@link #evaluate} is exhaustive over the sealed {@link DynamicAmount}
 * hierarchy — adding an amount without an evaluation is a compile error, never a silent 0.
 * All evaluation contexts (stack resolution, static bonus computation, AI estimation) call
 * this service with an {@link AmountContext} describing where the values (source permanent,
 * controller, x value, …) come from at that site.</p>
 */
@Service
public class AmountEvaluationService {

    private final PredicateEvaluationService predicateEvaluationService;
    private final GameQueryService gameQueryService;
    private final ConditionEvaluationService conditionEvaluationService;
    /**
     * Resolves the players a {@link PlayerCount} and the permanents a {@link PermanentSubjectCount} counts; absent where
     * this service is built by hand.
     */
    @Autowired(required = false)
    @org.springframework.context.annotation.Lazy
    private SubjectResolutionService subjectResolutionService;

    private static final List<CardSubtype> PARTY_ROLES = List.of(
            CardSubtype.CLERIC, CardSubtype.ROGUE, CardSubtype.WARRIOR, CardSubtype.WIZARD);

    @Autowired
    public AmountEvaluationService(PredicateEvaluationService predicateEvaluationService,
            GameQueryService gameQueryService, ConditionEvaluationService conditionEvaluationService) {
        this.predicateEvaluationService = predicateEvaluationService;
        this.gameQueryService = gameQueryService;
        this.conditionEvaluationService = conditionEvaluationService;
    }

    /**
     * Hand-wires the condition evaluator from the same two collaborators, for the non-Spring call
     * sites (AI evaluators, the headless simulator, handler unit tests) that build this service
     * directly. {@link ConditionEvaluationService} is stateless, so a private instance behaves
     * exactly like the Spring-managed one.
     */
    public AmountEvaluationService(PredicateEvaluationService predicateEvaluationService,
            GameQueryService gameQueryService) {
        this(predicateEvaluationService, gameQueryService,
                new ConditionEvaluationService(gameQueryService, predicateEvaluationService));
    }

    private int determinedOnce(GameData gameData, DeterminedOnce amount, AmountContext ctx) {
        if (ctx.stackEntry() == null) {
            return evaluate(gameData, amount.amount(), ctx);
        }
        Integer known = ctx.stackEntry().getAmountsDeterminedOnce().get(amount);
        if (known != null) {
            return known;
        }
        int value = evaluate(gameData, amount.amount(), ctx);
        ctx.stackEntry().getAmountsDeterminedOnce().put(amount, value);
        shareDeterminedOnceWithSiblingTriggers(gameData, ctx.stackEntry(), amount, value);
        return value;
    }

    /**
     * One triggered ability the engine splits into one stack entry per effect (e.g. Niv-Mizzet,
     * Guildpact's damage, draw and life gain) still has a single "where X is ..." definition, so the
     * value is determined once for all of its parts (CR 608.2h). The entries still on the stack for
     * the same source permanent inherit the value instead of recounting after an earlier part
     * changed the game state.
     */
    private void shareDeterminedOnceWithSiblingTriggers(GameData gameData, StackEntry resolving,
                                                         DeterminedOnce amount, int value) {
        UUID sourcePermanentId = resolving.getSourcePermanentId();
        if (sourcePermanentId == null || resolving.getEntryType() != StackEntryType.TRIGGERED_ABILITY) {
            return;
        }
        for (StackEntry sibling : gameData.stack) {
            if (sibling != resolving
                    && sibling.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                    && sourcePermanentId.equals(sibling.getSourcePermanentId())) {
                sibling.getAmountsDeterminedOnce().putIfAbsent(amount, value);
            }
        }
    }

    /**
     * The amount a cost asks of its payer ("pay 1 life for each card in your hand", "pay X {E}"), read as the total
     * cost is determined (CR 601.2f, 602.2b): against the payer, the source permanent (null for a card outside the
     * battlefield) and the X announced with the spell or ability (CR 107.3a).
     */
    public int evaluateCost(GameData gameData, DynamicAmount amount, UUID payerId, Permanent source, int xValue) {
        return evaluate(gameData, amount, new AmountContext(payerId, source, null, xValue, 0));
    }

    /**
     * Whether a cost of this amount can't be paid at all: one that counts the colors in a commander's color identity,
     * for a payer who has no commander (CR 903.4f).
     */
    public boolean isUnpayableCost(GameData gameData, DynamicAmount amount, UUID payerId) {
        return switch (amount) {
            case ColorsInCommandersColorIdentity ignored ->
                    gameData.playerCommanders.getOrDefault(payerId, List.of()).isEmpty();
            case Scaled scaled -> isUnpayableCost(gameData, scaled.amount(), payerId);
            default -> false;
        };
    }

    /**
     * Evaluates the current value of the given amount.
     */
    public int evaluate(GameData gameData, DynamicAmount amount, AmountContext ctx) {
        return switch (amount) {
            case ArtifactsPutIntoGraveyardFromBattlefieldThisTurn ignored ->
                    (int) DepartureHistory.deaths(gameData.turnHistory())
                            .filter(death -> DepartureHistory.lastKnownCard(death).hasType(CardType.ARTIFACT)).count();
            case PermanentsPutIntoGraveyardFromBattlefieldThisTurn ignored ->
                    (int) DepartureHistory.deaths(gameData.turnHistory()).count();
            case DistinctManaValuesAmongOtherSpellsAndLandsPlayedThisTurn ignored ->
                    countDistinctManaValuesAmongOtherSpellsAndLandsPlayed(gameData, ctx);
            case Fixed f ->
                    f.value();
            case StartingLifeTotal ignored ->
                    gameData.startingLife();
            case DeterminedOnce d ->
                    determinedOnce(gameData, d, ctx);
            case FixedIfCondition a ->
                    conditionEvaluationService.isMet(gameData, a.condition(), conditionContext(gameData, ctx))
                            ? a.amount() : a.otherwise();
            case FixedIfControlMoreCreaturesThanEachOtherPlayer a ->
                    controlsMoreCreaturesThanEachOtherPlayer(gameData, ctx) ? a.amount() : a.otherwise();
            case FixedIfControlledCreaturesTotalToughnessAtLeast a ->
                    totalToughnessOfControlledCreatures(gameData, ctx) >= a.minTotalToughness() ? a.amount() : 0;
            case FixedIfControlsAllNamed a ->
                    controlsAllNamed(gameData, a, ctx) ? a.amount() : a.otherwise();
            case FixedIfAllTargetsControlledByController a ->
                    allTargetsControlledByController(gameData, a, ctx) ? a.amount() : a.otherwise();
            case FixedIfTargetMatches a ->
                    targetMatches(gameData, a, ctx) ? a.amount() : a.otherwise();
            case FixedIfTargetPlayerControlsMoreLands a ->
                    targetPlayerControlsMoreLands(gameData, ctx) ? a.amount() : a.otherwise();
            case XValue ignored ->
                    ctx.xValue();
            case TriggeringSpellXValue ignored ->
                    ctx.xValue();
            case WebSlingingReturnedCreatureManaValue ignored ->
                    ctx.sourcePermanent() == null || ctx.sourcePermanent().getWebSlingingReturnedCreatureManaValue() == null
                            ? 0 : ctx.sourcePermanent().getWebSlingingReturnedCreatureManaValue();
            // A cast trigger's "the amount of mana spent to cast that spell" is what the triggering spell recorded as it
            // became cast, read from the entry's snapshot of it as the ability resolves (the same once the spell has left
            // the stack, CR 608.2h), independently of the mana spent on the permanent that owns the ability. Another
            // triggered ability about a card (a self-cast trigger) still reads its X.
            case ManaSpentToCast ignored ->
                    ctx.stackEntry() != null && ctx.stackEntry().getEntryType() == StackEntryType.TRIGGERED_ABILITY
                            && ctx.stackEntry().getTriggeringSpellSnapshot() != null
                            ? ctx.stackEntry().getTriggeringSpellSnapshot().manaSpentToCastThisSpell()
                            : ctx.stackEntry() != null && ctx.stackEntry().getTriggeringCardId() != null
                            ? ctx.xValue()
                            : ctx.sourcePermanent() != null
                            ? ctx.sourcePermanent().getManaSpentToCast()
                            : ctx.stackEntry() != null && ctx.stackEntry().getEntryType() != StackEntryType.TRIGGERED_ABILITY
                            ? ctx.stackEntry().getManaSpentToCast()
                            : ctx.xValue();
            case SnowManaSpentToCast ignored ->
                    ctx.sourceCard() == null || ctx.stackEntry() != null && ctx.stackEntry().isCopy() ? 0
                            : gameData.getSpellCastSnowManaSpent(spellPaymentCardId(ctx));
            case TreasureManaSpentToCast ignored ->
                    ctx.sourceCard() == null ? 0 : gameData.getSpellCastTreasureManaSpent(spellPaymentCardId(ctx));
            case TreasureManaSpentToActivate ignored ->
                    ctx.stackEntry() == null ? 0 : ctx.stackEntry().getActivationTreasureManaSpent();
            case ColorsSpentToActivate ignored -> ctx.stackEntry() == null ? 0
                    : (int) ctx.stackEntry().getActivationManaSpent().entrySet().stream()
                            .filter(spent -> spent.getKey() != ManaColor.COLORLESS && spent.getValue() > 0)
                            .count();
            case ArtifactManaSpentToCast ignored ->
                    ctx.sourceCard() == null ? 0 : gameData.getSpellCastArtifactManaSpent(spellPaymentCardId(ctx));
            case CaveManaSpentToCast ignored ->
                    ctx.sourceCard() == null ? 0 : gameData.getSpellCastCaveManaSpent(spellPaymentCardId(ctx));
            case DesertManaSpentToCast ignored ->
                    ctx.sourceCard() == null ? 0 : gameData.getSpellCastDesertManaSpent(spellPaymentCardId(ctx));
            case EventValue ignored ->
                    ctx.eventValue();
            case CardsLookedAtWhileScrying ignored ->
                    ctx.stackEntry() == null ? 0 : ctx.stackEntry().getCardsLookedAtWhileScrying();
            case ConvokeCreatureCount ignored ->
                    ctx.convokeCreatureCount();
            case RepeatedAdditionalCostCount a ->
                    (int) ctx.repeatedAdditionalCosts().stream().filter(a.manaCost()::equals).count();
            case Scaled s ->
                    s.factor() * evaluate(gameData, s.amount(), ctx);
            case SacrificedPermanentPower ignored ->
                    Math.max(0, ctx.sacrificedPower());
            case SacrificedPermanentToughness ignored ->
                    Math.max(0, ctx.sacrificedToughness());
            case Divided d ->
                    evaluate(gameData, d.amount(), ctx) / d.divisor();
            case Sum s ->
                    s.amounts().stream().mapToInt(a -> evaluate(gameData, a, ctx)).sum();
            case Min m ->
                    m.amounts().stream().mapToInt(a -> evaluate(gameData, a, ctx)).min().orElse(0);
            case Max m ->
                    m.amounts().stream().mapToInt(a -> evaluate(gameData, a, ctx)).max().orElse(0);
            case DuringControllerTurn d ->
                    ctx.controllerId() != null && ctx.controllerId().equals(gameData.activePlayerId)
                            ? evaluate(gameData, d.amount(), ctx) : 0;
            case OfTargetGroup ofGroup ->
                    evaluate(gameData, ofGroup.amount(), ctx.withTargetPermanentId(ctx.stackEntry() == null ? null
                            : ctx.stackEntry().targetsForGroup(ofGroup.group()).stream().findFirst().orElse(null)));
            case CompletedDungeonsCount ignored ->
                    gameData.completedDungeonsByPlayer.getOrDefault(ctx.controllerId(), Set.of()).size();
            case CommanderCastsFromCommandZoneThisGame c ->
                    countCommanderCastsFromCommandZoneThisGame(gameData, c, ctx);
            case PermanentCount c ->
                    countPermanents(gameData, c, ctx);
            // "You created" is the spell or ability's controller (CR 109.5), even when another player acts on the
            // amount ("target opponent creates X Treasure tokens").
            case TreasuresCreatedThisTurn ignored -> gameData.getTreasureTokensCreatedThisTurn(
                    ctx.stackEntry() != null ? ctx.stackEntry().getControllerId() : ctx.controllerId());
            case PileGroupingOrGuessCountThisTurn ignored ->
                    KeywordActionHistory.pileGroupingOrGuessCount(gameData.turnHistory());
            case UnlockedRoomDoorsCount c ->
                    countUnlockedRoomDoors(gameData, c, ctx);
            case PermanentCounterSum s ->
                    sumPermanentCounters(gameData, s, ctx);
            case PlusOnePlusOneCountersPutOnControlledCreaturesThisTurn ignored ->
                    CounterHistory.plusOneCountersPutOnOwnCreatures(gameData.turnHistory(), ctx.controllerId());
            case DistinctPermanentNamesCount c ->
                    countDistinctPermanentNames(gameData, c, ctx);
            case PermanentManaValueSum s ->
                    sumPermanentManaValues(gameData, s, ctx);
            case PlayersWithCardsInHandAtMost a ->
                    countPlayersWithCardsInHandAtMost(gameData, a, ctx);
            case PlayersWithCardsInHandAtLeast a ->
                    countPlayersWithCardsInHandAtLeast(gameData, a, ctx);
            case PlayersInGame ignored ->
                    gameData.orderedPlayerIds.size();
            case PlayerCount count -> ctx.stackEntry() == null || subjectResolutionService == null ? 0
                    : subjectResolutionService.players(gameData, ctx.stackEntry(), null, count.players()).size();
            case PermanentSubjectCount count -> ctx.stackEntry() == null || subjectResolutionService == null ? 0
                    : subjectResolutionService.permanents(gameData, ctx.stackEntry(), null, count.permanents()).size();
            case PlayersWhoLostGame ignored ->
                    gameData.playersWhoLostGameThisMatch.size();
            case TotalCountersAmongPlayersAndPermanents ignored ->
                    totalCountersAmongPlayersAndPermanents(gameData);
            case TotalRadCountersAmongPlayers ignored ->
                    gameData.orderedPlayerIds.stream()
                            .mapToInt(playerId -> gameData.playerRadCounters.getOrDefault(playerId, 0))
                            .sum();
            case PlayersWhoDiscardedThisTurn ignored ->
                    (int) gameData.orderedPlayerIds.stream()
                            .filter(playerId -> LibraryHistory.countDiscarded(gameData.turnHistory(), playerId) > 0)
                            .count();
            case PlayersWhoLostLifeThisTurn ignored ->
                    (int) gameData.orderedPlayerIds.stream()
                            .filter(playerId -> LifeHistory.lifeLost(gameData.turnHistory(), playerId) > 0)
                            .count();
            case AttachedPermanentColorCount ignored ->
                    attachedPermanentColorCount(gameData, ctx);
            case ColorsAmongCardsExiledWithSource ignored ->
                    colorsAmongCardsExiledWithSource(gameData, ctx);
            case TargetPermanentColorCount ignored ->
                    targetPermanentColorCount(gameData, ctx);
            case BasicLandTypesAmongControlledLands domainAmount ->
                    countBasicLandTypesAmongControlledLands(gameData, domainAmount, ctx);
            case CardTypesAmongCardsInGraveyard c ->
                    countCardTypesAmongCardsInGraveyard(gameData, c, ctx);
            case CardTypesAmongPermanentsSacrificedThisTurn ignored ->
                    countCardTypesAmongPermanentsSacrificedThisTurn(gameData, ctx);
            case PermanentTypesAmongCardsInGraveyard ignored ->
                    countPermanentTypesAmongCardsInGraveyard(gameData, ctx);
            case NonCreatureSubtypesAmongCardsInGraveyard c ->
                    countNonCreatureSubtypesAmongCardsInGraveyard(gameData, c, ctx);
            case CardTypesAmongControlledPermanents c ->
                    countCardTypesAmongControlledPermanents(gameData, c, ctx);
            case CardTypesAmongSpellsCastThisTurn ignored ->
                    countCardTypesAmongSpellsCastThisTurn(gameData, ctx);
            case CreatureTypesAmongControlledCreatures ignored ->
                    countCreatureTypesAmongControlledCreatures(gameData, ctx);
            case PlaneswalkerTypesAmongControlledPlaneswalkers ignored ->
                    countPlaneswalkerTypesAmongControlledPlaneswalkers(gameData, ctx);
            case CardTypesAmongCardsDiscardedThisWay ignored ->
                    ctx.stackEntry() == null ? 0 : cardTypesAmongCardsDiscardedThisWay(gameData, ctx.stackEntry());
            case CardsDrawnThisResolution ignored ->
                    ctx.stackEntry() == null ? 0 : ctx.stackEntry().getDrawnCardIdsThisResolution().size();
            case AmountThisWay thisWay ->
                    ctx.stackEntry() == null ? 0 : amountThisWay(gameData, ctx, thisWay);
            case NthChosenPower nth -> ctx.stackEntry() == null ? 0 : nthChosenPower(gameData, ctx, nth.position());
            case VotesFor votes -> ctx.stackEntry() == null ? 0
                    : ctx.stackEntry().getResolutionResults().outcome(StepKind.VOTE).votesFor(votes.option());
            case VotesReceived received -> ctx.stackEntry() == null ? 0
                    : ctx.stackEntry().getResolutionResults().outcome(StepKind.VOTE).votesReceived(
                            received.of() == VotesReceived.Of.PLAYER ? ctx.controllerId()
                                    : ctx.sourcePermanent() == null ? null : ctx.sourcePermanent().getId());
            case CardsDrawnThisTurn c ->
                    countCardsDrawnThisTurn(gameData, c, ctx);
            case OpponentsWithAtLeastCardsDrawnThisTurn c ->
                    opponentsWithAtLeastCardsDrawnThisTurn(gameData, c, ctx);
            case OpponentsControllingReturnedPermanents ignored ->
                    opponentsControllingReturnedPermanents(gameData, ctx);
            case DistinctManaCostsAmongCardsInGraveyard c ->
                    countDistinctManaCostsAmongCardsInGraveyard(gameData, c, ctx);
            case DistinctPermanentNamesAmongControlled c ->
                    countDistinctPermanentNamesAmongControlled(gameData, c, ctx);
            case DistinctManaValuesAmongCardsInGraveyard c ->
                    countDistinctManaValuesAmongCardsInGraveyard(gameData, c, ctx);
            case DistinctColorPairsAmongControlledPermanents ignored ->
                    countDistinctColorPairsAmongControlledPermanents(gameData, ctx);
            case DistinctCounterKindsAmongControlledPermanents ignored ->
                    countDistinctCounterKindsAmongControlledPermanents(gameData, ctx);
            case DistinctManaValuesAmongControlledPermanents ignored ->
                    countDistinctManaValuesAmongControlledPermanents(gameData, ctx);
            case DistinctManaValuesAmongStudyCounterCardsInExile ignored ->
                    (int) gameData.exiledCards.stream()
                            .filter(entry -> ctx.controllerId() != null
                                    && ctx.controllerId().equals(entry.ownerId()))
                            .map(entry -> entry.card())
                            .filter(card -> gameData.exiledCardHasCounter(card.getId(), CounterType.STUDY))
                            .filter(card -> !card.hasType(CardType.LAND))
                            .map(gameData::manaValueOf)
                            .distinct()
                            .count();
            case DistinctKeywordAbilitiesAmongControlledCreatures a ->
                    countDistinctKeywordAbilitiesAmongControlledCreatures(gameData, a, ctx);
            case DistinctPowersAmongControlledCreatures ignored ->
                    (int) gameData.playerBattlefields.getOrDefault(ctx.controllerId(), List.of()).stream()
                            .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                            .map(permanent -> gameQueryService.getEffectivePower(gameData, permanent))
                            .distinct()
                            .count();
            case DyingPermanentManaValue ignored ->
                    ctx.stackEntry() == null || ctx.stackEntry().getDyingPermanentManaValue() == null
                            ? 0 : ctx.stackEntry().getDyingPermanentManaValue();
            case LandsEnteredBattlefieldThisTurn ignored ->
                    (int) EntryHistory.cardsEnteredUnder(gameData.turnHistory(), ctx.controllerId()).stream()
                            .filter(card -> card.hasType(CardType.LAND))
                            .count();
            case OpponentsWithAtLeastLandsEnteredBattlefieldThisTurn c ->
                    opponentsWithAtLeastLandsEnteredBattlefieldThisTurn(gameData, c, ctx);
            case CardsInExile c ->
                    countExileCards(gameData, c, ctx);
            case SuspendedCards c ->
                    countSuspendedCards(gameData, c, ctx);
            case CardsExiledWithSource c ->
                    countCardsExiledWithSource(gameData, c, ctx);
            case CardsDelved delved ->
                    countDelvedCards(gameData, delved, ctx);
            case GreatestManaValueAmongCardsExiledWithSource ignored ->
                    greatestManaValueAmongCardsExiledWithSource(gameData, ctx);
            case ForetoldCardsInExile c ->
                    countForetoldCardsInExile(gameData, c, ctx);
            case CardsInGraveyard c ->
                    countGraveyardCards(gameData, c, ctx);
            case GraveyardsAtLeast c ->
                    countGraveyardsAtLeast(gameData, c);
            case CardsInHand c ->
                    countHandCards(gameData, c, ctx);
            case MatchingCardsInHand c ->
                    countMatchingHandCards(gameData, c, ctx);
            case CardsInLibrary c ->
                    countLibraryCards(gameData, c, ctx);
            case MatchingCardsInLibrary c ->
                    countMatchingLibraryCards(gameData, c, ctx);
            case ColorManaSymbolsAmongControlledPermanents c ->
                    countColorManaSymbolsAmongControlledPermanents(gameData, c, ctx);
            case DevotionToColor c ->
                    gameQueryService.getDevotionToColor(gameData, ctx.controllerId(), c.color());
            case DevotionToChosenColor ignored ->
                    gameData.chosenSpellColor == null ? 0 : gameQueryService.getDevotionToColor(
                            gameData, ctx.controllerId(),
                            ManaColor.valueOf(gameData.chosenSpellColor.name()));
            case ColorManaPairsSpentToCast c ->
                    colorManaPairsSpentToCast(gameData, c, ctx);
            // A cast trigger's "for each color of mana spent to cast that spell" (Magmablood Archaic) reads the colors
            // the triggering spell recorded as it was cast: from the spell on the stack, else as it last existed there.
            case ColorsSpentToCast ignored ->
                    ctx.stackEntry() != null && ctx.stackEntry().getEntryType() == StackEntryType.TRIGGERED_ABILITY
                            && ctx.stackEntry().getTriggeringCardId() != null
                            ? triggeringSpellColorsSpent(gameData, ctx.stackEntry())
                            : ctx.sourceCard() == null ? 0
                            : gameData.getSpellCastColorsSpent(spellPaymentCardId(ctx)).size();
            case ColorsAmongControlledPermanents count ->
                    countColorsAmongControlledPermanents(gameData, count, ctx);
            case ColorsAmongControlledPermanentsAndSpellsCastThisTurn ignored ->
                    countColorsAmongControlledPermanentsAndSpellsCastThisTurn(gameData, ctx);
            case ColorManaSymbolsInGraveyard c ->
                    countColorManaSymbolsInGraveyard(gameData, c, ctx);
            case ColorManaSymbolsInRevealedCards c ->
                    countColorManaSymbolsInRevealedCards(gameData, c, ctx);
            case CountersOnSource c ->
                    countersOnSource(gameData, c, ctx);
            case AllCountersOnSource ignored ->
                    ctx.sourcePermanent() == null ? 0 : ctx.sourcePermanent().getTotalCounterCount();
            case DistinctCountersOnSource ignored ->
                    distinctCountersOnSource(ctx);
            case TotalCountersOnSource ignored ->
                    ctx.sourcePermanent() == null ? 0
                            : ctx.sourcePermanent().getCounters().values().stream().mapToInt(Integer::intValue).sum();
            case CountersOnTargetPermanent c ->
                    countCountersOnTargetPermanent(gameData, c, ctx);
            case CountersOnStackEntryCard c ->
                    countCountersOnStackEntryCard(gameData, c, ctx);
            case CountersOnTriggeringPermanent c ->
                    ctx.stackEntry() == null ? 0 : ctx.stackEntry().triggeringPermanentCounterCount(c.counterType());
            case CardTypesAmongTriggeringCards ignored ->
                    ctx.stackEntry() == null ? 0 : countCardTypesAmongCards(ctx.stackEntry().getTriggeringCards());
            case TriggeringCardManaValue ignored -> triggeringCardManaValue(gameData, ctx.stackEntry());
            case TriggeringPermanentManaValue ignored -> triggeringPermanentManaValue(gameData, ctx.stackEntry());
            // "The number of times you chose a mode for that spell": the triggering spell on the stack, else as it last
            // existed there (CR 608.2h).
            case TriggeringSpellModeCount ignored -> {
                StackEntry spell = ctx.stackEntry() == null || ctx.stackEntry().getTriggeringCardId() == null ? null
                        : triggeringSpell(gameData, ctx.stackEntry());
                yield spell == null || spell.getModalModeCount() == null ? 0 : spell.getModalModeCount();
            }
            case AurasAttachedToTriggeringPermanent auras -> {
                var attachments = ctx.stackEntry() == null ? null : ctx.stackEntry().getTriggeringAttachments();
                yield attachments == null ? 0 : auras.controlledByYou()
                        ? attachments.auraCountControlledBy(ctx.controllerId()) : attachments.auraCardIds().size();
            }
            case LifeLostWhenTriggeringPermanentEntered ignored -> {
                Permanent entered = ctx.stackEntry() == null ? null : ctx.stackEntry().getTriggeringPermanentSnapshot();
                yield entered != null && ctx.controllerId() != null
                        && ctx.controllerId().equals(entered.getLifeLostWhenEnteredControllerId())
                        ? entered.getLifeLostWhenEntered() : 0;
            }
            case TimesSourceRegeneratedThisTurn ignored ->
                    ctx.sourcePermanent() == null ? 0 : ctx.sourcePermanent().getTimesRegeneratedThisTurn();
            case TimesSourceAttacked attacked -> ctx.sourcePermanent() == null ? 0
                    : attacked.wholeGame() ? ctx.sourcePermanent().getAttacksThisGame()
                    : ctx.sourcePermanent().getAttacksThisTurn();
            case TokensCreatedThisTurn ignored ->
                    EntryHistory.countTokensCreatedBy(gameData.turnHistory(), ctx.controllerId());
            case TimesSourceMutated ignored -> {
                Permanent source = ctx.sourcePermanent();
                if (source == null && ctx.stackEntry() != null) {
                    source = ctx.stackEntry().getSourcePermanentSnapshot();
                }
                yield source == null ? 0 : source.getTimesMutated();
            }
            case TimesSourceAbilityResolvedThisTurn ignored -> {
                UUID sourceId = ctx.stackEntry() != null
                        ? ctx.stackEntry().getSourcePermanentId()
                        : ctx.sourcePermanent() == null ? null : ctx.sourcePermanent().getId();
                if (sourceId == null && ctx.stackEntry() != null
                        && ctx.stackEntry().getSourcePermanentSnapshot() != null) {
                    sourceId = ctx.stackEntry().getSourcePermanentSnapshot().getId();
                }
                yield AbilityResolutionHistory.countedResolutions(gameData.turnHistory(), sourceId);
            }
            case CreaturesDevoured ignored ->
                    ctx.sourcePermanent() == null ? 0 : ctx.sourcePermanent().getDevouredCreatures().size();
            case DevouredCreaturesOfSubtype d ->
                    countDevouredCreaturesOfSubtype(ctx, d.subtype());
            case CountersOnLinkedPermanent c ->
                    countCountersOnLinkedPermanent(gameData, c);
            case CountersOnGrantingPermanent c -> {
                Permanent granting = c.grantingPermanentId() == null ? null
                        : gameQueryService.findPermanentById(gameData, c.grantingPermanentId());
                yield granting != null ? granting.getCounterCount(c.counterType())
                        : ctx.stackEntry() == null ? 0 : ctx.stackEntry().getLastKnownPermanentCounters()
                        .getOrDefault(c.grantingPermanentId(), java.util.Map.of())
                        .getOrDefault(c.counterType(), 0);
            }
            case ControllerLifeTotal ignored ->
                    // Null controller happens transiently while the source is still entering the
                    // battlefield (e.g. a CDA evaluated from an entry-time query); playerLifeTotals
                    // is a ConcurrentHashMap, which rejects null keys.
                    ctx.controllerId() == null ? 0 : gameData.playerLifeTotals.getOrDefault(ctx.controllerId(), 0);
            case TurnsTakenByController ignored ->
                    ctx.controllerId() == null ? 0 : gameData.turnsTakenByPlayer.getOrDefault(ctx.controllerId(), 0);
            case TurnsBegunSinceForetell ignored -> {
                StackEntry entry = ctx.stackEntry();
                if (entry == null || !entry.isCastForForetell()
                        || entry.getForetellControllerTurnsAtExile() < 0
                        || ctx.controllerId() == null) {
                    yield 0;
                }
                int turnsTaken = gameData.turnsTakenByPlayer.getOrDefault(ctx.controllerId(), 0);
                var turnsTakenAtExile = entry.getForetellTurnsTakenAtExile();
                yield Math.max(0, turnsTaken - (turnsTakenAtExile.isEmpty()
                        ? entry.getForetellControllerTurnsAtExile()
                        : turnsTakenAtExile.getOrDefault(ctx.controllerId(), 0)));
            }
            case ControllerSpeed ignored ->
                    ctx.controllerId() == null ? 0 : gameData.playerSpeeds.getOrDefault(ctx.controllerId(), 0);
            case HighestLifeTotalAmongPlayers ignored ->
                    gameData.orderedPlayerIds.stream().mapToInt(gameData::getLife).max().orElse(0);
            case LowestLifeTotalAmongPlayers ignored ->
                    gameData.orderedPlayerIds.stream().mapToInt(gameData::getLife).min().orElse(0);
            case LeastAmongPlayers least ->
                    gameData.orderedPlayerIds.stream()
                            .mapToInt(playerId -> evaluate(gameData, least.amount(), ctx.withControllerId(playerId)))
                            .min().orElse(0);
            case HighestOpponentLifeTotal ignored ->
                    highestOpponentLifeTotal(gameData, ctx);
            case GreatestOpponentHandSize ignored ->
                    greatestOpponentHandSize(gameData, ctx);
            case GreatestOpponentCardsDrawnThisTurn ignored ->
                    greatestOpponentCardsDrawnThisTurn(gameData, ctx);
            case OpponentsWithAtLeastTwoMoreLandsThanController ignored ->
                    opponentsWithAtLeastTwoMoreLandsThanController(gameData, ctx);
            case OpponentsWithLifeAtMost thresholdAmount ->
                    opponentsWithLifeAtMost(gameData, thresholdAmount, ctx);
            case OpponentsWithCreaturePowerAtLeast thresholdAmount ->
                    opponentsWithCreaturePowerAtLeast(gameData, thresholdAmount, ctx);
            case OpponentsWithFewerCreaturesThanController ignored ->
                    opponentsWithFewerCreaturesThanController(gameData, ctx);
            case OpponentsWithMoreCreaturesThanController ignored ->
                    opponentsWithMoreCreaturesThanController(gameData, ctx);
            case OpponentsWithLessLifeThanController ignored ->
                    opponentsWithLessLifeThanController(gameData, ctx);
            case OpponentsWithMoreLandsThanController ignored ->
                    opponentsWithMoreLandsThanController(gameData, ctx);
            case OpponentsWithMoreCardsInHandThanController ignored ->
                    opponentsWithMoreCardsInHandThanController(gameData, ctx);
            case OpponentsAttackedThisTurn ignored ->
                    opponentsAttackedThisTurn(gameData, ctx);
            case CreaturesControllerControlledThatDealtCombatDamageToPlayerThisTurn ignored ->
                    ctx.controllerId() == null ? 0 : DamageHistory.sources(gameData.turnHistory(), DamageHistory.combat()
                            .and(DamageHistory.toAnyPlayer()).and(DamageHistory.byController(ctx.controllerId()))
                            .and(DamageHistory.byCreature())).size();
            case OpponentsDealtCombatDamageThisTurn ignored ->
                    opponentsDealtCombatDamageThisTurn(gameData, ctx);
            case PlayersDealtCombatDamageThisTurn ignored ->
                    (int) DamageHistory.playersDealtDamage(gameData.turnHistory(), DamageHistory.combat()).stream()
                            .filter(gameData.playerIds::contains)
                            .count();
            case OpponentsDealtCombatDamageBySourceNameOrSubtypeThisTurn sourceAmount ->
                    opponentsDealtCombatDamageBySourceNameOrSubtypeThisTurn(gameData, sourceAmount, ctx);
            case OpponentsWhoLostLifeThisTurn ignored ->
                    opponentsWhoLostLifeThisTurn(gameData, ctx);
            case TargetPlayerLifeTotal ignored ->
                    ctx.targetPermanentId() == null ? 0
                            : gameData.playerLifeTotals.getOrDefault(ctx.targetPermanentId(), 0);
            case HalvedRoundedUp h ->
                    Math.floorDiv(evaluate(gameData, h.amount(), ctx) + 1, 2);
            case IfSourceAttacking a ->
                    ctx.sourcePermanent() != null && ctx.sourcePermanent().isAttacking()
                            ? evaluate(gameData, a.whileAttacking(), ctx)
                            : evaluate(gameData, a.otherwise(), ctx);
            case GreatestPowerAmongControlled a ->
                    greatestPowerAmongControlled(gameData, a, ctx);
            case GreatestPowerAmongCardsInGraveyard a ->
                    greatestPowerAmongCardsInGraveyard(gameData, a, ctx);
            case GreatestManaValueAmongCardsInGraveyard a ->
                    greatestManaValueAmongCardsInGraveyard(gameData, a, ctx);
            case GreatestManaValueAmongControlled a ->
                    greatestManaValueAmongControlled(gameData, a, ctx);
            case GreatestManaValueAmongAttachedEquipment ignored ->
                    greatestManaValueAmongAttachedEquipment(gameData, ctx);
            case GreatestManaValueAmongOwnedCommanders ignored ->
                    greatestManaValueAmongOwnedCommanders(gameData, ctx, true);
            case ColorsInCommandersColorIdentity ignored ->
                    ctx.controllerId() == null ? 0
                            : ManaProductionSupport.commanderColorIdentity(gameData, ctx.controllerId()).size();
            case GreatestManaValueAmongOwnedCommandersInPlay ignored ->
                    greatestManaValueAmongOwnedCommanders(gameData, ctx, false);
            case GreatestManaValueAmongSpellsCastThisTurn a ->
                    greatestManaValueAmongSpellsCastThisTurn(gameData, a, ctx);
            case GreatestManaValueNotedForSourceThisTurn ignored ->
                    ctx.sourcePermanent() == null ? 0
                            : gameData.getGreatestManaValueNotedForPermanentThisTurn(
                                    ctx.sourcePermanent().getId());
            case GreatestStackSourceCountThisTurn ignored ->
                    gameData.getGreatestStackSourceCountThisTurn();
            case GreatestCreatureCountAmongPlayers ignored ->
                    greatestCreatureCountAmongPlayers(gameData);
            case GreatestPermanentCountAmongOpponents a ->
                    greatestPermanentCountAmongOpponents(gameData, a, ctx);
            case GreatestCreatureTypeCountAmongControlled ignored ->
                    greatestCreatureTypeCountAmongControlled(gameData, ctx);
            case GreatestToughnessAmongControlled a ->
                    greatestToughnessAmongControlled(gameData, a, ctx);
            case AttachmentsOnSource a ->
                    countAttachmentsOnSource(gameData, a, ctx);
            case CreaturesBlockedBySource ignored ->
                    countCreaturesBlockedBySource(gameData, ctx);
            case CreaturesBlockingSource count ->
                    countCreaturesBlockingSource(gameData, ctx, count.useTarget());
            case PoisonCounters c ->
                    countPoisonCounters(gameData, c, ctx);
            case SourceCharacteristicCount c ->
                    sourceCharacteristicCount(gameData, c, ctx);
            case OpponentsWithAtLeastPoisonCounters c ->
                    opponentsWithAtLeastPoisonCounters(gameData, c, ctx);
            case OpponentsControllingPermanentMatching c ->
                    opponentsControllingPermanentMatching(gameData, c, ctx);
            case OtherAttackersSharingCreatureTypeWithTarget ignored ->
                    countOtherAttackersSharingCreatureTypeWithTarget(gameData, ctx);
            case OtherControlledCreaturesSharingCreatureTypeWithTarget ignored ->
                    countOtherControlledCreaturesSharingCreatureTypeWithTarget(gameData, ctx);
            case PartySize ignored ->
                    partySize(gameData, ctx);
            case CreatureDeathsThisTurn c ->
                    countCreatureDeathsThisTurn(gameData, c, ctx);
            case CreaturesPutIntoOwnGraveyardThisTurn ignored ->
                    countCreaturesPutIntoOwnGraveyardThisTurn(gameData, ctx, false);
            case CreatureCardsInGraveyardFromBattlefieldThisTurn ignored ->
                    countCreatureCardsInGraveyardFromBattlefieldThisTurn(gameData, ctx);
            case NontokenCreaturesPutIntoOwnGraveyardThisTurn ignored ->
                    countCreaturesPutIntoOwnGraveyardThisTurn(gameData, ctx, true);
            case CreatureCardsExiledWithSource ignored ->
                    countCreatureCardsExiledWithSource(gameData, ctx);
            case CreaturesAttackedThisTurn c ->
                    countCreaturesAttackedThisTurn(gameData, c, ctx);
            case NontokenCreatureDeathsThisTurn c ->
                    countNontokenCreatureDeathsThisTurn(gameData, c, ctx);
            case CreatureSubtypeDeathsThisTurn c ->
                    countCreatureSubtypeDeathsThisTurn(gameData, c, ctx);
            case CreatureSubtypeDeathPowerThisTurn c ->
                    sumCreatureSubtypeDeathPowerThisTurn(gameData, c, ctx);
            case CreaturesExiledThisTurn c ->
                    countCreaturesExiledThisTurn(gameData, c, ctx);
            case CreaturesEnteredBattlefieldThisTurn c ->
                    countCreaturesEnteredBattlefieldThisTurn(gameData, c, ctx);
            case CreaturesLeftBattlefieldThisTurn c ->
                    countCreaturesLeftBattlefieldThisTurn(gameData, c, ctx);
            case CreaturesThatCrewedSourceThisTurn ignored ->
                    countCreaturesThatCrewedSourceThisTurn(gameData, ctx);
            case PermanentsEnteredBattlefieldThisTurn c ->
                    countPermanentsEnteredBattlefieldThisTurn(gameData, c, ctx);
            case PermanentsSacrificedThisTurn c ->
                    countPermanentsSacrificedThisTurn(gameData, c, ctx);
            case LifeGainedThisTurn c ->
                    countLifeGainedThisTurn(gameData, c, ctx);
            case LifeLostThisTurn c ->
                    countLifeLostThisTurn(gameData, c, ctx);
            case SpellsCastThisTurn c ->
                    countSpellsCastThisTurn(gameData, c, ctx);
            case SpellsCastBeforeTriggeringSpellThisTurn c ->
                    countSpellsCastBeforeTriggeringSpell(gameData, c, ctx);
            case SpellsCastSinceBeginningOfLastTurn c ->
                    countSpellsCastSinceBeginningOfLastTurn(gameData, c, ctx);
            case SpellsCastFromOutsideHandThisTurn c ->
                    countSpellsCastFromOutsideHandThisTurn(gameData, c, ctx);
            case ControllerEnergyCounters ignored ->
                    ctx.controllerId() == null ? 0
                            : gameData.playerEnergyCounters.getOrDefault(ctx.controllerId(), 0);
            case EnergyCountersPaidOrLostThisTurn ignored ->
                    ctx.controllerId() == null ? 0
                            : CounterHistory.energyPaidOrLost(gameData.turnHistory(), ctx.controllerId());
            case ControllerExperienceCounters ignored ->
                    ctx.controllerId() == null ? 0
                            : gameData.playerExperienceCounters.getOrDefault(ctx.controllerId(), 0);
            case ControllerRadCounters ignored ->
                    ctx.controllerId() == null ? 0
                            : gameData.playerRadCounters.getOrDefault(ctx.controllerId(), 0);
            case DamageDealtToTargetPlayerThisTurn ignored ->
                    ctx.targetPermanentId() == null ? 0
                            : DamageHistory.sum(gameData.turnHistory(), DamageHistory.toPlayer(ctx.targetPermanentId()));
            case DamageDealtByTargetPlayerSorceryThisTurn ignored ->
                    damageDealtByTargetPlayerSorceryThisTurn(gameData, ctx);
            case UntappedLandsAtTurnStart ignored ->
                    ctx.targetPermanentId() == null ? 0
                            : gameData.untappedLandsAtTurnStart.getOrDefault(ctx.targetPermanentId(), 0);
            case CardsDiscardedByTargetPlayerThisTurn ignored ->
                    ctx.targetPermanentId() == null ? 0
                            : LibraryHistory.countDiscarded(gameData.turnHistory(), ctx.targetPermanentId());
            case CardsDiscardedOrCycledThisTurn ignored ->
                    ctx.controllerId() == null ? 0
                            : LibraryHistory.countDiscarded(gameData.turnHistory(), ctx.controllerId());
            case CardsPutIntoGraveyardByTargetPlayerThisTurn ignored ->
                    ctx.targetPermanentId() == null ? 0
                            : ZoneMoveHistory.countArrivals(gameData.turnHistory(), ctx.targetPermanentId(),
                                    Zone.GRAVEYARD, move -> true);
            case CardsPutIntoGraveyardFromLibraryByTargetPlayerThisTurn ignored ->
                    ctx.targetPermanentId() == null ? 0
                            : ZoneMoveHistory.countArrivals(gameData.turnHistory(), ctx.targetPermanentId(),
                                    Zone.GRAVEYARD, move -> move.from() == Zone.LIBRARY);
            case CardsPutIntoGraveyardFromHandOrLibraryThisTurn ignored -> {
                if (ctx.controllerId() == null) {
                    yield 0;
                }
                yield ZoneMoveHistory.countArrivals(gameData.turnHistory(), ctx.controllerId(), Zone.GRAVEYARD,
                        move -> move.from() == Zone.HAND || move.from() == Zone.LIBRARY);
            }
            case DescentsThisTurn ignored ->
                    ctx.controllerId() == null ? 0 : ZoneMoveHistory.countArrivals(gameData.turnHistory(),
                            ctx.controllerId(), Zone.GRAVEYARD, ZoneMoveHistory.CardMove::isPermanentCard);
            case DamageDealtToControllerThisTurn ignored ->
                    ctx.controllerId() == null ? 0
                            : DamageHistory.sum(gameData.turnHistory(), DamageHistory.toPlayer(ctx.controllerId()));
            case DamageDealtToControllerByArtifactsThisTurn ignored ->
                    ctx.controllerId() == null ? 0
                            : DamageHistory.sum(gameData.turnHistory(), DamageHistory.toPlayer(ctx.controllerId())
                                    .and(damage -> damage.source().card() != null
                                            && damage.source().card().hasType(CardType.ARTIFACT)));
            case DamageDealtToOpponentsThisTurn ignored ->
                    damageDealtToOpponentsThisTurn(gameData, ctx);
            case NoncombatDamageDealtToOpponentsThisTurn ignored ->
                    noncombatDamageDealtToOpponentsThisTurn(gameData, ctx);
            case DamageDealtToSourceThisTurn ignored ->
                    ctx.sourcePermanent() == null ? 0
                            : DamageHistory.sum(gameData.turnHistory(),
                                    DamageHistory.toPermanent(ctx.sourcePermanent().getId()));
            case DamageDealtToSourceByControllerThisTurn ignored ->
                    ctx.sourcePermanent() == null || ctx.controllerId() == null ? 0
                            : DamageHistory.sum(gameData.turnHistory(),
                                    DamageHistory.toPermanent(ctx.sourcePermanent().getId())
                                            .and(DamageHistory.byController(ctx.controllerId())));
            case DamageDealtToTargetPermanentThisTurn ignored ->
                    ctx.targetPermanentId() == null ? 0
                            : DamageHistory.sum(gameData.turnHistory(),
                                    DamageHistory.toPermanent(ctx.targetPermanentId()));
            case GreatestDamageDealtBySourceThisTurn ignored ->
                    greatestDamageDealtBySourceThisTurn(gameData, ctx.controllerId());
            case DamageDealtToSourcePermanentBySourceNameThisTurn sourceDamage ->
                    damageDealtToSourcePermanentBySourceNameThisTurn(gameData, ctx, sourceDamage.sourceName());
            case TotalManaValueOfCardsExiledWithSource ignored ->
                    totalManaValueOfCardsExiledWithSource(gameData, ctx);
            case TotalManaValueOfCardsInGraveyard a ->
                    totalManaValueOfCardsInGraveyard(gameData, a, ctx);
            case TotalManaValueOfCardsOwnedInExile ignored ->
                    totalManaValueOfCardsOwnedInExile(gameData, ctx);
            case TotalManaValueOfOtherSpellsCastThisTurn ignored ->
                    totalManaValueOfOtherSpellsCastThisTurn(gameData, ctx);
            case TotalPowerOfCardsExiledWithSource ignored ->
                    totalPTOfCardsExiledWithSource(gameData, ctx, true);
            case TotalPowerOfControlledCreatures a ->
                    totalPowerOfControlledCreatures(gameData, a, ctx);
            case TotalToughnessOfCardsExiledWithSource ignored ->
                    totalPTOfCardsExiledWithSource(gameData, ctx, false);
            case TotalToughnessOfControlledCreatures ignored ->
                    totalToughnessOfControlledCreatures(gameData, ctx);
            case UnspentMana a ->
                    ctx.controllerId() == null || gameData.playerManaPools.get(ctx.controllerId()) == null
                            ? 0
                            : gameData.playerManaPools.get(ctx.controllerId())
                                    .getColoredManaTotals().getOrDefault(a.color(), 0);
            case LastDiscardedCardManaValue ignored ->
                    ctx.stackEntry() != null && ctx.stackEntry().getDiscardedCardSnapshot() != null
                            ? gameData.manaValueOf(ctx.stackEntry().getDiscardedCardSnapshot())
                            : gameData.lastDiscardedCardManaValue;
            case GreatestDiscardedCardManaValue ignored ->
                    gameData.greatestDiscardedCardManaValue;
            case ImprintedCardManaValue ignored ->
                    imprintedCardManaValue(gameData, ctx);
            case ImprintedCreaturePower ignored ->
                    imprintedCreaturePT(gameData, ctx, true);
            case ImprintedCreatureToughness ignored ->
                    imprintedCreaturePT(gameData, ctx, false);
            case LandsMatchingImprintedName ignored ->
                    countLandsMatchingImprintedName(gameData, ctx);
            case SourceCardPower cardPower -> {
                if (!cardPower.exiledCostCard()) yield sourceCardPower(gameData, ctx);
                StackEntry entry = ctx.stackEntry();
                if (entry == null || entry.getExiledCostCardSnapshot() == null) yield 0;
                var exiled = gameData.findExiledCard(entry.getExiledCostCardId());
                Integer power = gameQueryService.getEffectiveCardPower(gameData,
                        exiled == null ? entry.getExiledCostCardSnapshot() : exiled.card());
                yield power == null ? 0 : Math.max(0, power);
            }
            case SourceCardManaValue ignored ->
                    ctx.sourceCard() == null ? 0 : gameData.manaValueOf(ctx.sourceCard());
            case SourceIntensity ignored -> {
                Permanent source = ctx.sourcePermanent();
                if (source == null && ctx.stackEntry() != null) {
                    source = ctx.stackEntry().getSourcePermanentSnapshot();
                }
                if (source != null) {
                    yield gameData.getCardIntensity(source.getCard());
                }
                yield gameData.getCardIntensity(ctx.sourceCard() != null
                        ? ctx.sourceCard()
                        : ctx.stackEntry() == null ? null : ctx.stackEntry().getCard());
            }
            case SourcePermanentManaValue ignored -> {
                Permanent source = ctx.sourcePermanent();
                if (source == null && ctx.stackEntry() != null) {
                    source = ctx.stackEntry().getSourcePermanentSnapshot();
                }
                yield source == null ? 0 : gameQueryService.getPermanentManaValue(gameData, source);
            }
            case SourceManaValueMinusOne ignored ->
                    ctx.sourcePermanent() == null ? -1
                            : gameQueryService.getPermanentManaValue(gameData, ctx.sourcePermanent()) - 1;
            case SourcePower power -> {
                Permanent source = ctx.sourcePermanent();
                if (source == null && ctx.stackEntry() != null) {
                    source = ctx.stackEntry().getSourcePermanentSnapshot();
                }
                if (source == null) yield 0;
                if (power.baseOnly()) {
                    var bonus = gameQueryService.computeStaticBonus(gameData, source);
                    int base = bonus.basePTOverridden() ? bonus.basePowerOverride() : source.getBasePower();
                    yield power.allowNegative() ? base : Math.max(0, base);
                }
                // A noncreature permanent has no power (CR 208.3), even with a printed power.
                if (gameQueryService.findPermanentById(gameData, source.getId()) != null
                        && !gameQueryService.isCreature(gameData, source)) {
                    yield 0;
                }
                int value = gameQueryService.findPermanentById(gameData, source.getId()) == null
                        && source.getLastKnownPower() != null
                        ? source.getLastKnownPower()
                        : gameQueryService.getEffectivePower(gameData, source);
                yield power.allowNegative() ? value : Math.max(0, value);
            }
            case SourceToughness toughness -> sourceToughness(gameData, ctx, toughness.allowNegative());
            case TargetToughness toughness ->
                    targetEffectiveToughness(gameData, ctx, toughness.allowNegative());
            case TriggeringPermanentToughness toughness ->
                    triggeringPermanentToughness(gameData, ctx, toughness.allowNegative());
            case TriggeringPermanentPower power ->
                    triggeringPermanentPower(gameData, ctx, power.allowNegative());
            case TargetPower power ->
                    targetEffectivePower(gameData, ctx, power.allowNegative());
            case TargetPowerPlusToughness ignored ->
                    targetEffectivePowerPlusToughness(gameData, ctx);
            case TotalPowerOfTargetGroup targetGroup ->
                    totalPowerOfTargetGroup(gameData, targetGroup, ctx);
            case TargetManaValue ignored ->
                    targetManaValue(gameData, ctx);
            case TargetCardsManaValueSum sum ->
                    targetCardsManaValueSum(gameData, ctx, sum.graveyardOnly());
            case TargetGroupCount count ->
                    targetGroupCount(count, ctx);
            case TopCardOfLibraryManaValue ignored ->
                    topCardOfLibraryManaValue(gameData, ctx);
            case EnchantedPermanentManaValue ignored ->
                    enchantedPermanentManaValue(gameData, ctx);
            case EnchantedPermanentPower power ->
                    enchantedPermanentPower(gameData, ctx, power.allowNegative());
            case TargetSpellManaValue ignored ->
                    targetSpellManaValue(gameData, ctx);
            case TargetSpellManaSpent ignored ->
                    targetSpellManaSpent(gameData, ctx);
            case TargetSpellPower ignored ->
                    targetSpellPower(gameData, ctx);
            case TriggeringSpellColorCount ignored ->
                    triggeringSpellColorCount(gameData, ctx);
            case TriggeringSpellColorsSpentToCast ignored ->
                    ctx.stackEntry() == null || ctx.stackEntry().getTriggeringCardId() == null
                            ? 0 : gameData.getSpellCastColorsSpent(ctx.stackEntry().getTriggeringCardId()).size();
            case TriggeringSpellChosenColorCount ignored ->
                    triggeringSpellChosenColorCount(gameData, ctx);
            case TriggeringSpellColorManaSymbols symbolAmount ->
                    triggeringSpellColorManaSymbols(gameData, ctx, symbolAmount);
            case TriggeringSpellTargetCount targetAmount ->
                    triggeringSpellTargetCount(gameData, ctx, targetAmount);
            case ChosenPermanentPower ignored ->
                    chosenPermanentEffectivePower(gameData, ctx);
            case ChosenCreatureOrRevealedCardPower ignored ->
                    ctx.chosenPermanentId() == null
                            ? revealedCostCardPower(gameData, ctx)
                            : chosenPermanentEffectivePower(gameData, ctx);
            case BeheldPower ignored ->
                    beheldPower(gameData, ctx);
            case ChosenCreatureOrWarpedCardPower ignored ->
                    chosenCreatureOrWarpedCardPower(gameData, ctx);
            case ChosenNumberOnSource ignored ->
                    chosenNumberOnSource(ctx);
        };
    }

    /**
     * {@link AmountThisWay}: the step's amount, or the total of a last-known stat over what the most recent sacrifice,
     * destroy or exile step removed (CR 608.2h); a negative power counts in the total, which is at least 0 unless the
     * amount keeps a negative one for an effect that sets a power or toughness to it (CR 107.1b). A count of only those
     * that died, match a filter or were the amount's controller's reads the removal step's departures, judging each
     * permanent as it last existed on the battlefield and by the controller it had as it left. One that includes what a
     * destroy step didn't destroy reads every departure of that step, a permanent still on the battlefield as it is
     * now; it reads nothing unless the departures are that step's (the permanents among them that were destroyed are
     * its outcome's). A count of exiled cards matching a card filter judges each card as it is now; a mill step's mana value
     * and filtered count read the cards it recorded, found in the public zone they went to (CR 701.17c), and its
     * {@code IN_GRAVEYARD} count only those of them now in a graveyard. A step counted per player (a
     * payment, a shuffle, a discard) reads the amount's controller's part, or the greatest part any player has; a
     * discard step's power, toughness and mana value total the discarded cards as each is now, wherever it went. A choice step's times chosen is
     * how many of its choices were of the permanent the amount is evaluated against. A choice, search or put-into-library
     * step's stat reads each card it recorded, as the step recorded it (a card put from a graveyard into a library) or as
     * it is now. A {@code GREATEST} amount reads the greatest of the values a total would add up.
     */
    private int amountThisWay(GameData gameData, AmountContext ctx, AmountThisWay thisWay) {
        StackEntry entry = ctx.stackEntry();
        ResolutionResults results = entry.getResolutionResults();
        if (thisWay.kind() == StepKind.REVEAL && (thisWay.cardFilter() != null
                || thisWay.stat() != AmountThisWay.Stat.AMOUNT)) {
            return revealedStat(gameData, entry, results.outcome(StepKind.REVEAL), thisWay, ctx.controllerId());
        }
        boolean greatest = thisWay.aggregate() == AmountThisWay.Aggregate.GREATEST;
        boolean objectStat = thisWay.stat() == AmountThisWay.Stat.POWER || thisWay.stat() == AmountThisWay.Stat.TOUGHNESS
                || thisWay.stat() == AmountThisWay.Stat.MANA_VALUE;
        if (thisWay.cardFilter() != null || thisWay.stat() == AmountThisWay.Stat.IN_GRAVEYARD
                || thisWay.kind() == StepKind.MILL && objectStat) {
            UUID sourceCardId = entry.getCard() == null ? null : entry.getCard().getId();
            boolean inGraveyard = thisWay.stat() == AmountThisWay.Stat.IN_GRAVEYARD;
            int total = 0;
            for (UUID id : results.outcome(thisWay.kind()).objectIds()) {
                Card card = inGraveyard ? gameQueryService.findCardInGraveyardById(gameData, id)
                        : gameQueryService.findCardById(gameData, id);
                if (card == null || thisWay.cardFilter() != null && !predicateEvaluationService.matchesCardPredicate(
                        card, thisWay.cardFilter(), sourceCardId, gameData, gameData.ownerOf(card))) {
                    continue;
                }
                total = combine(greatest, total, objectStat ? cardStat(gameData, card, thisWay.stat()) : 1);
            }
            return Math.max(0, total);
        }
        if (thisWay.stat() == AmountThisWay.Stat.STILL_EXILED) {
            return stillExiled(gameData, results.outcome(StepKind.EXILE));
        }
        if (thisWay.stat() == AmountThisWay.Stat.FROM_HAND) {
            return results.outcome(StepKind.EXILE).fromHand();
        }
        if (thisWay.stat() == AmountThisWay.Stat.NOT_PAID_FOR) {
            return ctx.controllerId() == null ? 0
                    : results.outcome(StepKind.CHOOSE).amountByPlayer().getOrDefault(ctx.controllerId(), 0);
        }
        if (thisWay.stat() == AmountThisWay.Stat.MOST_BY_A_PLAYER) {
            return results.outcome(thisWay.kind()).amountByPlayer().values().stream()
                    .mapToInt(Integer::intValue).max().orElse(0);
        }
        if (!thisWay.manaColors().isEmpty()) {
            return results.outcome(StepKind.PAY_MANA).manaOf(thisWay.manaColors());
        }
        if (thisWay.kind() == StepKind.DISCARD && objectStat) {
            StepOutcome discarded = results.outcome(StepKind.DISCARD);
            return Math.max(0, exiledStat(gameData, entry, discarded, thisWay.stat(), discarded.objectIds(),
                    greatest));
        }
        if (thisWay.stat() == AmountThisWay.Stat.AMOUNT && thisWay.filter() == null && !thisWay.yours()
                && !thisWay.includesUnremoved()) {
            return results.outcome(thisWay.kind()).amount();
        }
        if (thisWay.kind() == StepKind.DEAL_DAMAGE) {
            return permanentsDealtDamage(gameData, ctx, entry, results.outcome(StepKind.DEAL_DAMAGE), thisWay.filter());
        }
        if (thisWay.kind() == StepKind.PAY_MANA || thisWay.kind() == StepKind.PAY_ENERGY
                || thisWay.kind() == StepKind.PAY_LIFE || thisWay.kind() == StepKind.SHUFFLE_INTO_LIBRARY
                || thisWay.kind() == StepKind.DISCARD) {
            return ctx.controllerId() == null ? 0
                    : results.outcome(thisWay.kind()).amountByPlayer().getOrDefault(ctx.controllerId(), 0);
        }
        if (thisWay.kind() == StepKind.REVEAL) {
            return revealedStat(gameData, entry, results.outcome(StepKind.REVEAL), thisWay, ctx.controllerId());
        }
        if (thisWay.kind() == StepKind.EXILE && thisWay.filter() != null) {
            // "For each nontoken creature exiled this way": each permanent as it last existed on the battlefield.
            FilterContext filterContext = FilterContext.of(gameData)
                    .withSourceControllerId(ctx.controllerId())
                    .withSourceCardId(entry.getCard() == null ? null : entry.getCard().getId());
            return (int) results.outcome(StepKind.EXILE).objectIds().stream()
                    .map(id -> ConditionEvaluationService.lastKnownPermanent(gameData, id))
                    .filter(lastKnown -> lastKnown != null && predicateEvaluationService.matchesPermanentPredicate(
                            lastKnown, thisWay.filter(), filterContext))
                    .count();
        }
        if (thisWay.kind() == StepKind.EXILE) {
            StepOutcome exiled = results.outcome(StepKind.EXILE);
            int total = exiledStat(gameData, entry, exiled, thisWay.stat(),
                    thisWay.yours() ? controlledBy(gameData, exiled, ctx.controllerId()) : exiled.objectIds(),
                    greatest);
            return thisWay.negativeKept() ? total : Math.max(0, total);
        }
        if (thisWay.kind() == StepKind.CHOOSE || thisWay.kind() == StepKind.CHOOSE_APART
                || thisWay.kind() == StepKind.SEARCH || thisWay.kind() == StepKind.PUT_INTO_LIBRARY) {
            StepOutcome chosen = results.outcome(thisWay.kind());
            // A chosen permanent as it is on the battlefield now ("the total power of those creatures"); a chosen card
            // as it is wherever it went.
            boolean choice = thisWay.kind() == StepKind.CHOOSE || thisWay.kind() == StepKind.CHOOSE_APART;
            int total = 0;
            List<UUID> cards = new ArrayList<>();
            for (UUID id : chosen.objectIds()) {
                Permanent permanent = choice ? gameQueryService.findPermanentById(gameData, id) : null;
                if (permanent != null) {
                    total = combine(greatest, total, enteredStat(gameData, permanent, thisWay.stat()));
                } else {
                    cards.add(id);
                }
            }
            total = combine(greatest, total, exiledStat(gameData, entry, chosen, thisWay.stat(), cards, greatest));
            return thisWay.negativeKept() ? total : Math.max(0, total);
        }
        if (thisWay.kind() == StepKind.RETURN) {
            StepOutcome returned = results.outcome(StepKind.RETURN);
            if (thisWay.yours()) {
                // "For each card returned to your hand this way": the cards the step put into that player's hand.
                return ctx.controllerId() == null ? 0 : (int) returned.movedCards().stream()
                        .filter(moved -> moved.zone() == Zone.HAND && ctx.controllerId().equals(moved.ownerId()))
                        .count();
            }
            int total = 0;
            List<UUID> recorded = new ArrayList<>();
            for (UUID id : returned.objectIds()) {
                Permanent entered = thisWay.stat() == AmountThisWay.Stat.AMOUNT
                        || returned.lastKnownPermanent(id).isPresent() || returned.lastKnownCard(id).isPresent()
                        ? null : gameQueryService.findPermanentById(gameData, id);
                if (entered == null) {
                    recorded.add(id);
                } else {
                    total = combine(greatest, total, enteredStat(gameData, entered, thisWay.stat()));
                }
            }
            total = combine(greatest, total, exiledStat(gameData, entry, returned, thisWay.stat(), recorded, greatest));
            return thisWay.negativeKept() ? total : Math.max(0, total);
        }
        boolean sacrifice = thisWay.kind() == StepKind.SACRIFICE;
        Set<UUID> recorded = new HashSet<>(results.outcome(thisWay.kind()).objectIds());
        // A destroy or sacrifice step's own departures, whatever removal step of the other kind followed it.
        List<DepartureResult> departures = sacrifice || thisWay.kind() == StepKind.DESTROY
                ? results.departures(thisWay.kind()) : results.departures();
        if (thisWay.includesUnremoved() && !recorded.equals(departures.stream()
                .filter(DepartureResult::destroyed).map(DepartureResult::permanentId).collect(Collectors.toSet()))) {
            return 0;
        }
        FilterContext filterContext = thisWay.filter() == null ? null : FilterContext.of(gameData)
                .withSourceControllerId(ctx.controllerId())
                .withSourceCardId(entry.getCard() == null ? null : entry.getCard().getId());
        int total = 0;
        for (DepartureResult result : departures) {
            boolean counted = thisWay.includesUnremoved()
                    ? !result.sacrificed()
                    : (sacrifice ? result.sacrificed() : result.destroyed()) && recorded.contains(result.permanentId());
            if (!counted) {
                continue;
            }
            if (thisWay.yours() && (ctx.controllerId() == null
                    || !ctx.controllerId().equals(result.lastKnownControllerId()))) {
                continue;
            }
            Permanent lastKnown = thisWay.filter() != null || thisWay.stat() == AmountThisWay.Stat.DIED
                    || thisWay.stat() == AmountThisWay.Stat.COLORS
                    ? lastKnownOrLive(gameData, result) : null;
            if (thisWay.filter() != null && (lastKnown == null
                    || !predicateEvaluationService.matchesPermanentPredicate(lastKnown, thisWay.filter(), filterContext))) {
                continue;
            }
            Integer value = switch (thisWay.stat()) {
                case AMOUNT -> 1;
                case DIED -> result.died(lastKnown != null && lastKnown.getCard().isToken()) ? 1 : 0;
                case POWER -> result.lastKnownPower();
                case TOUGHNESS -> result.lastKnownToughness();
                case MANA_VALUE -> result.lastKnownManaValue();
                case COLORS -> lastKnownColorCount(lastKnown);
                case STILL_EXILED, FROM_HAND, IN_GRAVEYARD, MOST_BY_A_PLAYER, NOT_PAID_FOR -> 0;
            };
            total = combine(greatest, total, value == null ? 0 : value);
        }
        return thisWay.negativeKept() ? total : Math.max(0, total);
    }

    /**
     * "For each creature dealt damage this way": the permanents a damage step dealt damage to, each once, that are still
     * on the battlefield and match {@code filter} as they are now.
     */
    private int permanentsDealtDamage(GameData gameData, AmountContext ctx, StackEntry entry, StepOutcome dealt,
                                      PermanentPredicate filter) {
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceControllerId(ctx.controllerId())
                .withSourceCardId(entry.getCard() == null ? null : entry.getCard().getId());
        int count = 0;
        for (UUID id : new LinkedHashSet<>(dealt.objectIds())) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent != null && predicateEvaluationService.matchesPermanentPredicate(permanent, filter,
                    filterContext)) {
                count++;
            }
        }
        return count;
    }

    /** {@code value} added to a running total, or the greater of the two for a {@code GREATEST} amount. */
    private static int combine(boolean greatest, int total, int value) {
        return greatest ? Math.max(total, value) : SaturatingMath.add(total, value);
    }

    /** A card's power, toughness or mana value as it is now; a card with no power or toughness has 0. */
    private int cardStat(GameData gameData, Card card, AmountThisWay.Stat stat) {
        Integer value = switch (stat) {
            case POWER -> gameQueryService.getEffectiveCardPower(gameData, card);
            case TOUGHNESS -> gameQueryService.getEffectiveCardToughness(gameData, card);
            case MANA_VALUE -> gameData.manaValueOf(card);
            case AMOUNT, DIED, COLORS, STILL_EXILED, FROM_HAND, IN_GRAVEYARD, MOST_BY_A_PLAYER,
                 NOT_PAID_FOR -> 0;
        };
        return value == null ? 0 : value;
    }

    /**
     * How many of the cards an exile step exiled are still exiled: in the stay the reading ability is bound to, when it
     * is (CR 603.7c, 400.7). A token it exiled is no card.
     */
    private static int stillExiled(GameData gameData, StepOutcome exiled) {
        Set<UUID> remaining = new HashSet<>();
        Set<UUID> movedObjects = new HashSet<>();
        for (MovedCard moved : exiled.movedCards()) {
            movedObjects.add(moved.objectId());
            if (gameData.isInStay(moved) && gameData.findExiledCard(moved.cardId()) != null) {
                remaining.add(moved.cardId());
            }
        }
        for (UUID id : exiled.objectIds()) {
            if (!movedObjects.contains(id) && gameData.findExiledCard(id) != null) {
                remaining.add(id);
            }
        }
        return remaining.size();
    }

    /**
     * How many colors a removed permanent had as it last existed on the battlefield (CR 608.2h): its last-known card
     * holds the colors the layered pass gave it as it left ({@code PermanentRemovalService.snapshotEffectivePermanentCard}).
     */
    private static int lastKnownColorCount(Permanent lastKnown) {
        if (lastKnown == null || lastKnown.getCard().getColors() == null) {
            return 0;
        }
        return lastKnown.getCard().getColors().size();
    }

    /** A departed permanent as it last existed on the battlefield, or one that stayed there as it is now. */
    private Permanent lastKnownOrLive(GameData gameData, DepartureResult result) {
        Permanent lastKnown = ConditionEvaluationService.lastKnownPermanent(gameData, result.permanentId());
        if (lastKnown == null && !result.left()) {
            return gameQueryService.findPermanentById(gameData, result.permanentId());
        }
        return lastKnown;
    }

    /**
     * The total of {@code stat} over what an exile step exiled, a negative one included, each as it last existed in the
     * zone it was exiled from (CR 608.2h): a permanent as the entry recorded it as it left the battlefield, a card from
     * a graveyard as the step recorded it there, a card exiled from a hidden zone as it is now in exile.
     */
    /**
     * Over a reveal step: how many cards, or their total mana value as they are now; with {@code yours} only those
     * revealed from {@code playerId}'s library.
     */
    private int revealedStat(GameData gameData, StackEntry entry, StepOutcome revealed, AmountThisWay thisWay,
                             UUID playerId) {
        int total = 0;
        for (MovedCard shown : revealed.movedCards()) {
            if (thisWay.yours() && !Objects.equals(shown.ownerId(), playerId)) {
                continue;
            }
            if (thisWay.stat() == AmountThisWay.Stat.AMOUNT && thisWay.cardFilter() == null) {
                total = SaturatingMath.add(total, 1);
                continue;
            }
            Card card = gameQueryService.findCardById(gameData, shown.cardId());
            if (card == null || thisWay.cardFilter() != null && !predicateEvaluationService.matchesCardPredicate(card,
                    thisWay.cardFilter(), entry.getCard() == null ? null : entry.getCard().getId(), gameData,
                    shown.ownerId(), entry.getSourcePermanentId(), null, entry.getXValue(),
                    entry.getSourcePermanentSnapshot())) {
                continue;
            }
            Integer value = switch (thisWay.stat()) {
                case POWER -> gameQueryService.getEffectiveCardPower(gameData, card);
                case TOUGHNESS -> gameQueryService.getEffectiveCardToughness(gameData, card);
                case MANA_VALUE -> gameData.manaValueOf(card);
                case AMOUNT -> 1;
                case DIED, COLORS, STILL_EXILED, FROM_HAND, IN_GRAVEYARD, MOST_BY_A_PLAYER, NOT_PAID_FOR -> 0;
            };
            total = combine(thisWay.aggregate() == AmountThisWay.Aggregate.GREATEST, total,
                    value == null ? 0 : value);
        }
        return thisWay.negativeKept() ? total : Math.max(0, total);
    }

    /**
     * {@link CardTypesAmongCardsDiscardedThisWay}: the distinct card types among the cards the most recent discard
     * step discarded, each card as it is now wherever it went (one a replacement put elsewhere was still discarded).
     */
    private int cardTypesAmongCardsDiscardedThisWay(GameData gameData, StackEntry entry) {
        EnumSet<CardType> types = EnumSet.noneOf(CardType.class);
        for (UUID id : entry.getResolutionResults().outcome(StepKind.DISCARD).objectIds()) {
            Card card = gameQueryService.findCardById(gameData, id);
            if (card == null) {
                continue;
            }
            if (card.getType() != null) {
                types.add(card.getType());
            }
            types.addAll(card.getAdditionalTypes());
        }
        return types.size();
    }

    private int exiledStat(GameData gameData, StackEntry entry, StepOutcome exiled, AmountThisWay.Stat stat,
                           List<UUID> counted, boolean greatest) {
        if (stat == AmountThisWay.Stat.AMOUNT) {
            return counted.size();
        }
        int total = 0;
        for (UUID id : counted) {
            Integer value;
            LastKnownCardStats recorded = exiled.lastKnownCard(id).or(() -> exiled.lastKnownPermanent(id))
                    .orElse(null);
            if (recorded != null) {
                value = switch (stat) {
                    case POWER -> recorded.power();
                    case TOUGHNESS -> recorded.toughness();
                    case MANA_VALUE -> recorded.manaValue();
                    case AMOUNT, DIED, COLORS, STILL_EXILED, FROM_HAND, IN_GRAVEYARD, MOST_BY_A_PLAYER, NOT_PAID_FOR -> 0;
                };
            } else if (entry.getLastKnownPermanentPowers().containsKey(id)) {
                Card lastKnown = entry.lastKnownPermanentCard(id);
                value = switch (stat) {
                    case POWER -> entry.getLastKnownPermanentPowers().get(id);
                    case TOUGHNESS -> entry.getLastKnownPermanentToughnesses().get(id);
                    case MANA_VALUE -> lastKnown == null ? null : gameData.manaValueOf(lastKnown);
                    case AMOUNT, DIED, COLORS, STILL_EXILED, FROM_HAND, IN_GRAVEYARD, MOST_BY_A_PLAYER, NOT_PAID_FOR -> 0;
                };
            } else {
                Card card = gameQueryService.findCardById(gameData, id);
                value = card == null ? null : switch (stat) {
                    case POWER -> gameQueryService.getEffectiveCardPower(gameData, card);
                    case TOUGHNESS -> gameQueryService.getEffectiveCardToughness(gameData, card);
                    case MANA_VALUE -> gameData.manaValueOf(card);
                    case AMOUNT, DIED, COLORS, STILL_EXILED, FROM_HAND, IN_GRAVEYARD, MOST_BY_A_PLAYER, NOT_PAID_FOR -> 0;
                };
            }
            total = combine(greatest, total, value == null ? 0 : value);
        }
        return total;
    }

    /**
     * The {@code stat} of a permanent a put step put onto the battlefield, as it is there now: "discard cards equal to
     * that creature's toughness" after it returns. One that isn't a creature has no power or toughness (0).
     */
    private int enteredStat(GameData gameData, Permanent permanent, AmountThisWay.Stat stat) {
        return switch (stat) {
            case POWER -> gameQueryService.isCreature(gameData, permanent)
                    ? gameQueryService.getEffectivePower(gameData, permanent) : 0;
            case TOUGHNESS -> gameQueryService.isCreature(gameData, permanent)
                    ? gameQueryService.getEffectiveToughness(gameData, permanent) : 0;
            case MANA_VALUE -> gameQueryService.getPermanentManaValue(gameData, permanent);
            case AMOUNT, DIED, COLORS, STILL_EXILED, FROM_HAND, IN_GRAVEYARD, MOST_BY_A_PLAYER, NOT_PAID_FOR -> 0;
        };
    }

    /**
     * What an exile step exiled that is {@code playerId}'s: a permanent they controlled as it left (CR 608.2h), a card
     * exiled from another zone that they own ("the card you own exiled this way").
     */
    private List<UUID> controlledBy(GameData gameData, StepOutcome exiled, UUID playerId) {
        if (playerId == null) {
            return List.of();
        }
        return exiled.objectIds().stream()
                .filter(id -> exiled.lastKnownPermanent(id)
                        .map(known -> playerId.equals(known.controllerId()))
                        .orElseGet(() -> {
                            Card card = gameQueryService.findCardById(gameData, id);
                            UUID ownerId = card == null ? null : gameData.ownerOf(card);
                            if (card != null && ownerId == null) {
                                // A card the game didn't stamp with an owner is owned by the player whose zone holds it.
                                ownerId = gameQueryService.findExileOwnerById(gameData, id);
                                if (ownerId == null) {
                                    ownerId = gameQueryService.findGraveyardOwnerById(gameData, id);
                                }
                            }
                            return playerId.equals(ownerId);
                        }))
                .toList();
    }

    /**
     * Evaluates a death-trigger amount with the object that died, as it last existed, as its source. This is used for
     * a graveyard target's dynamic mana value limit, fixed as the target is chosen while the ability goes on the stack,
     * such as Kodama of the Center Tree's soulshift value (which counts the Kodama itself).
     */
    public int evaluateAtDeath(GameData gameData, DynamicAmount amount, UUID controllerId,
                               Permanent dyingPermanent) {
        return evaluateAtDeath(gameData, amount, controllerId, dyingPermanent, null);
    }

    /**
     * {@link #evaluateAtDeath(GameData, DynamicAmount, UUID, Permanent)} with {@code record}, the triggered ability's
     * record of the event, as the context's stack entry: an amount about the event ("that creature's mana value",
     * {@code TriggeringPermanentManaValue}) reads it.
     */
    public int evaluateAtDeath(GameData gameData, DynamicAmount amount, UUID controllerId,
                               Permanent dyingPermanent, StackEntry record) {
        AmountContext context = record == null ? new AmountContext(controllerId, dyingPermanent, null, 0, 0)
                : new AmountContext(controllerId, dyingPermanent, null, record.getXValue(), record.getEventValue(),
                false, null, List.of(), null, record, null, null, 0, 0, List.of());
        if (amount instanceof PermanentCount count) {
            return countPermanents(gameData, count, context, true);
        }
        return evaluate(gameData, amount, context);
    }

    /**
     * Projects the amount context onto a condition context so {@code FixedIfCondition} can reuse
     * the condition hierarchy. Only the values both contexts carry are transferred; cast-time flags
     * Most cast-time flags are not part of an amount context and read as false; madness is carried
     * because some divided amounts differ when a spell is cast using it, and the zone the stack
     * entry was cast from is carried so "if this spell was cast from a graveyard" amounts work.
     */
    private ConditionContext conditionContext(GameData gameData, AmountContext ctx) {
        UUID triggeringPermanentId = ctx.stackEntry() == null
                ? null : ctx.stackEntry().getTriggeringPermanentId();
        Card triggeringCard = ctx.stackEntry() == null
                ? null : gameQueryService.findCardById(gameData, ctx.stackEntry().getTriggeringCardId());
        if (triggeringCard == null && ctx.stackEntry() != null) {
            // As ConditionContext.forStackEntry: the card discarded or exiled to pay the ability's cost.
            triggeringCard = ctx.stackEntry().getDiscardedCardSnapshot() != null
                    ? ctx.stackEntry().getDiscardedCardSnapshot() : ctx.stackEntry().getExiledCostCardSnapshot();
        }
        return new ConditionContext(ctx.controllerId(),
                ctx.sourcePermanent() == null ? null : ctx.sourcePermanent().getId(),
                ctx.sourcePermanent(), ctx.sourceCard(), kickedInContext(ctx), false, false, ctx.madness(), false,
                ctx.stackEntry() == null ? null : ctx.stackEntry().getSourceZone(), ctx.xValue(), ctx.targetPermanentId(), triggeringCard, ctx.staticEvaluation(), false,
                triggeringPermanentId, null, null).withEventValue(ctx.eventValue())
                .withResolutionResults(ctx.stackEntry() == null
                        ? ResolutionResults.EMPTY : ctx.stackEntry().getResolutionResults());
    }

    private static boolean kickedInContext(AmountContext ctx) {
        return (ctx.stackEntry() != null && ctx.stackEntry().isKicked())
                || (ctx.sourcePermanent() != null && ctx.sourcePermanent().isKicked());
    }

    private int chosenPermanentEffectivePower(GameData gameData, AmountContext ctx) {
        if (ctx.chosenPermanentId() == null) return 0;
        Permanent chosen = gameQueryService.findPermanentById(gameData, ctx.chosenPermanentId());
        if (chosen == null) {
            StackEntry entry = ctx.stackEntry();
            Integer power = ctx.chosenPermanentPowerAtTrigger();
            Integer toughness = entry == null ? null : entry.getChosenPermanentToughnessAtLastKnown();
            if (usesToughnessForStationing(gameData, ctx)
                    && toughness != null && power != null && toughness > power) {
                return Math.max(0, toughness);
            }
            return power == null ? 0 : Math.max(0, power);
        }
        int power = gameQueryService.getEffectivePower(gameData, chosen);
        if (ctx.sourcePermanent() != null && ctx.sourcePermanent().getCard().hasKeyword(Keyword.STATION)) {
            power += stationPowerBonus(gameData, chosen);
        }
        if (usesToughnessForStationing(gameData, ctx)) {
            int toughness = gameQueryService.getEffectiveToughness(gameData, chosen);
            if (toughness > power) {
                return Math.max(0, toughness);
            }
        }
        return Math.max(0, power);
    }

    /**
     * The "stations as though its power were N greater" bonus: its own abilities unless it lost them, plus the
     * layered granted effects, which keep another permanent's rule (Stoic Star-Captain) through a loss (CR 613.1f).
     */
    private int stationPowerBonus(GameData gameData, Permanent permanent) {
        GameQueryService.StaticBonus layered = gameQueryService.computeStaticBonus(gameData, permanent);
        int bonus = layered.losesAllAbilities() ? 0 : permanent.getCard().getStaticEffects().stream()
                .mapToInt(AmountEvaluationService::stationPowerBonus)
                .sum();
        return bonus + layered.grantedEffects().stream()
                .mapToInt(AmountEvaluationService::stationPowerBonus)
                .sum();
    }

    private static int stationPowerBonus(CardEffect effect) {
        return effect instanceof CrewAndSaddlePowerModifierEffect modifier
                && modifier.appliesTo(CrewAndSaddlePowerModifierEffect.Action.STATION)
                ? modifier.powerBonus() : 0;
    }

    private boolean usesToughnessForStationing(GameData gameData, AmountContext ctx) {
        if (ctx.sourcePermanent() == null
                || !ctx.sourcePermanent().getCard().hasKeyword(Keyword.STATION)
                || ctx.controllerId() == null) {
            return false;
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;
        return battlefield.stream().anyMatch(permanent ->
                !permanent.isFaceDown()
                        && !gameData.losesAllAbilitiesByEffect(permanent)
                        && !gameQueryService.computeStaticBonus(gameData, permanent).losesAllAbilities()
                        && permanent.getCard().getStaticEffects().stream()
                        .anyMatch(UseToughnessForStationEffect.class::isInstance));
    }

    private int chosenCreatureOrWarpedCardPower(GameData gameData, AmountContext ctx) {
        StackEntry entry = ctx.stackEntry();
        if (entry == null) return 0;
        if (entry.getChosenPermanentId() != null) {
            Permanent chosen = gameQueryService.findPermanentById(gameData, entry.getChosenPermanentId());
            if (chosen != null) {
                return Math.max(0, gameQueryService.getEffectivePower(gameData, chosen));
            }
            return entry.getChosenPermanentPowerAtLastKnown() == null
                    ? 0 : Math.max(0, entry.getChosenPermanentPowerAtLastKnown());
        }
        Card chosenCard = entry.getChosenObjectCard();
        return chosenCard == null ? 0 : cardPowerFor(gameData, chosenCard, null);
    }

    private int revealedCostCardPower(GameData gameData, AmountContext ctx) {
        StackEntry entry = ctx.stackEntry();
        if (entry == null || entry.getRevealedPowerCostCard() == null) return Math.max(0, ctx.xValue());
        Card revealed = entry.getRevealedPowerCostCard();
        boolean remainsInHand = gameData.playerHands.values().stream()
                .anyMatch(hand -> hand.stream().anyMatch(card -> card.getId().equals(revealed.getId())));
        if (remainsInHand) {
            Integer power = gameQueryService.getEffectiveCardPower(gameData, revealed);
            return power == null ? 0 : Math.max(0, power);
        }
        return entry.getRevealedPowerCostCardLastKnownPower();
    }

    private int beheldPower(GameData gameData, AmountContext ctx) {
        StackEntry entry = ctx.stackEntry();
        if (entry == null) return 0;
        if (entry.getBeholdPermanentId() != null) {
            Permanent chosen = gameQueryService.findPermanentById(gameData, entry.getBeholdPermanentId());
            if (chosen != null) {
                return Math.max(0, gameQueryService.getEffectivePower(gameData, chosen));
            }
        }
        return Math.max(0, entry.getBeholdPower());
    }

    private int countOtherAttackersSharingCreatureTypeWithTarget(GameData gameData, AmountContext ctx) {
        if (ctx.targetPermanentId() == null) return 0;
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetPermanentId());
        if (target == null) return 0;
        // Each other attacking creature that shares a creature type with the target counts once,
        // regardless of how many types it shares (CR 700.x, Shared Animosity ruling: counted as the
        // ability resolves). Changeling handling lives in GameQueryService.shareCreatureType.
        final int[] count = {0};
        gameData.forEachPermanent((playerId, permanent) -> {
            if (permanent.isAttacking() && !permanent.getId().equals(target.getId())
                    && gameQueryService.shareCreatureType(gameData, target, permanent)) {
                count[0]++;
            }
        });
        return count[0];
    }

    private int countOtherControlledCreaturesSharingCreatureTypeWithTarget(
            GameData gameData, AmountContext ctx) {
        if (ctx.targetPermanentId() == null) return 0;
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetPermanentId());
        if (target == null) return 0;
        UUID controllerId = gameQueryService.findPermanentController(gameData, target.getId());
        if (controllerId == null) return 0;

        return (int) gameData.playerBattlefields.getOrDefault(controllerId, List.of()).stream()
                .filter(permanent -> !permanent.getId().equals(target.getId()))
                .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                .filter(permanent -> gameQueryService.shareCreatureType(gameData, target, permanent))
                .count();
    }

    private int targetEffectiveToughness(GameData gameData, AmountContext ctx, boolean allowNegative) {
        if (ctx.targetPermanentId() == null) return 0;
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetPermanentId());
        if (target != null) {
            return floor(gameQueryService.getEffectiveToughness(gameData, target), allowNegative);
        }
        Integer lastKnownToughness = ctx.stackEntry() == null ? null
                : ctx.stackEntry().getLastKnownPermanentToughnesses().get(ctx.targetPermanentId());
        return lastKnownToughness == null ? 0 : floor(lastKnownToughness, allowNegative);
    }

    private int triggeringPermanentToughness(GameData gameData, AmountContext ctx, boolean allowNegative) {
        StackEntry entry = ctx.stackEntry();
        if (entry == null) {
            return 0;
        }
        // "That creature's toughness" as the ability resolves: the triggering permanent's current toughness, else its
        // toughness as it last existed on the battlefield (CR 608.2h), which the collector may have recorded.
        UUID triggeringId = entry.getTriggeringPermanentId();
        Permanent triggering = triggeringId == null ? null : gameQueryService.findPermanentById(gameData, triggeringId);
        if (triggering != null) {
            return gameQueryService.isCreature(gameData, triggering)
                    ? floor(gameQueryService.getEffectiveToughness(gameData, triggering), allowNegative) : 0;
        }
        if (entry.getTriggeringPermanentToughnessAtTrigger() != null) {
            return floor(entry.getTriggeringPermanentToughnessAtTrigger(), allowNegative);
        }
        if (triggeringId == null) {
            return 0;
        }
        for (Permanent departed : gameData.departedPermanentSnapshots.values()) {
            if (departed.getId().equals(triggeringId) && departed.getLastKnownToughness() != null) {
                return floor(departed.getLastKnownToughness(), allowNegative);
            }
        }
        Permanent snapshot = entry.getTriggeringPermanentSnapshot();
        return snapshot != null && snapshot.getId().equals(triggeringId) && snapshot.getLastKnownToughness() != null
                ? floor(snapshot.getLastKnownToughness(), allowNegative) : 0;
    }

    /**
     * "That creature's power" as the ability resolves: the triggering permanent's current power, else its power as it
     * last existed on the battlefield (CR 608.2h), which the trigger's matcher recorded on the entry as the ability
     * triggered (a dying creature's last-known power) or the departure recorded since.
     */
    /**
     * {@link NthChosenPower}: the power of the {@code position}th permanent the amount's player chose in the entry's
     * most recent CHOOSE step, as it is, else as it last existed on the battlefield (CR 608.2h), at least 0
     * (CR 107.1b); 0 for a permanent that isn't a creature, and when that player chose fewer.
     */
    private int nthChosenPower(GameData gameData, AmountContext ctx, int position) {
        StackEntry entry = ctx.stackEntry();
        UUID chosenId = entry.getResolutionResults().outcome(StepKind.CHOOSE)
                .nthChoices(position, entry.getControllerId()).stream()
                .filter(choice -> choice.chooserId().equals(ctx.controllerId()))
                .map(StepOutcome.Choice::objectId)
                .findFirst()
                .orElse(null);
        if (chosenId == null) {
            return 0;
        }
        Permanent chosen = gameQueryService.findPermanentById(gameData, chosenId);
        if (chosen != null) {
            return gameQueryService.isCreature(gameData, chosen)
                    ? Math.max(0, gameQueryService.getEffectivePower(gameData, chosen)) : 0;
        }
        for (Permanent departed : gameData.departedPermanentSnapshots.values()) {
            if (departed.getId().equals(chosenId) && departed.getLastKnownPower() != null) {
                return Math.max(0, departed.getLastKnownPower());
            }
        }
        return 0;
    }

    private int triggeringPermanentPower(GameData gameData, AmountContext ctx, boolean allowNegative) {
        StackEntry entry = ctx.stackEntry();
        if (entry == null) {
            return 0;
        }
        UUID triggeringId = entry.getTriggeringPermanentId();
        Permanent triggering = triggeringId == null ? null : gameQueryService.findPermanentById(gameData, triggeringId);
        if (triggering != null) {
            return gameQueryService.isCreature(gameData, triggering)
                    ? floor(gameQueryService.getEffectivePower(gameData, triggering), allowNegative) : 0;
        }
        if (entry.getTriggeringPermanentPowerAtTrigger() != null) {
            return floor(entry.getTriggeringPermanentPowerAtTrigger(), allowNegative);
        }
        if (triggeringId == null) {
            return 0;
        }
        for (Permanent departed : gameData.departedPermanentSnapshots.values()) {
            if (departed.getId().equals(triggeringId) && departed.getLastKnownPower() != null) {
                return floor(departed.getLastKnownPower(), allowNegative);
            }
        }
        Permanent snapshot = entry.getTriggeringPermanentSnapshot();
        return snapshot != null && snapshot.getId().equals(triggeringId) && snapshot.getLastKnownPower() != null
                ? floor(snapshot.getLastKnownPower(), allowNegative) : 0;
    }

    private static int floor(int power, boolean allowNegative) {
        return allowNegative ? power : Math.max(0, power);
    }

    private int attachedPermanentColorCount(GameData gameData, AmountContext ctx) {
        Permanent source = ctx.sourcePermanent();
        if (source == null || source.getAttachedTo() == null) {
            return 0;
        }
        var layered = LayerSystemService.activeStateFor(source.getAttachedTo());
        if (layered != null) {
            return layered.getColors().size();
        }
        Permanent attached = gameQueryService.findPermanentById(gameData, source.getAttachedTo());
        return attached == null ? 0 : gameQueryService.getEffectiveColors(gameData, attached).size();
    }

    private int targetPermanentColorCount(GameData gameData, AmountContext ctx) {
        if (ctx.targetPermanentId() == null) return 0;
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetPermanentId());
        return target == null ? 0 : gameQueryService.getEffectiveColors(gameData, target).size();
    }

    private int targetEffectivePower(GameData gameData, AmountContext ctx) {
        return targetEffectivePower(gameData, ctx, false);
    }

    private int targetEffectivePower(GameData gameData, AmountContext ctx, boolean allowNegative) {
        if (ctx.targetPermanentId() == null) return 0;
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetPermanentId());
        // No legal target at resolution -> 0, matching the fizzle behaviour of the handlers this replaces.
        if (target != null) {
            int power = gameQueryService.getEffectivePower(gameData, target);
            return allowNegative ? power : Math.max(0, power);
        }
        Integer lastKnownPower = ctx.stackEntry() == null ? null
                : ctx.stackEntry().getLastKnownPermanentPowers().get(ctx.targetPermanentId());
        if (lastKnownPower != null) {
            return allowNegative ? lastKnownPower : Math.max(0, lastKnownPower);
        }
        if (ctx.stackEntry() != null && ctx.stackEntry().isNonTargeting()
                && ctx.targetPermanentId().equals(ctx.stackEntry().getTriggeringPermanentId())
                && ctx.triggeringPermanentPowerAtTrigger() != null) {
            return allowNegative ? ctx.triggeringPermanentPowerAtTrigger()
                    : Math.max(0, ctx.triggeringPermanentPowerAtTrigger());
        }
        // Last known information: a permanent that has left the battlefield still has the power it
        // had as it last existed there.
        Permanent departed = gameData.departedPermanentSnapshots.values().stream()
                .filter(snapshot -> ctx.targetPermanentId().equals(snapshot.getId()))
                .findFirst().orElse(null);
        if (departed != null && departed.getLastKnownPower() != null) {
            return allowNegative ? departed.getLastKnownPower() : Math.max(0, departed.getLastKnownPower());
        }
        return 0;
    }

    private int targetEffectivePowerPlusToughness(GameData gameData, AmountContext ctx) {
        if (ctx.targetPermanentId() == null) return 0;
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetPermanentId());
        if (target == null) {
            StackEntry entry = ctx.stackEntry();
            if (entry == null) return 0;
            return entry.getLastKnownPermanentPowers().getOrDefault(ctx.targetPermanentId(), 0)
                    + entry.getLastKnownPermanentToughnesses().getOrDefault(ctx.targetPermanentId(), 0);
        }
        return gameQueryService.getEffectivePower(gameData, target)
                + gameQueryService.getEffectiveToughness(gameData, target);
    }

    private int targetManaValue(GameData gameData, AmountContext ctx) {
        if (ctx.targetPermanentId() == null) return 0;
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetPermanentId());
        if (target != null) return gameQueryService.getPermanentManaValue(gameData, target);
        // A target an earlier step removed has the mana value it had as it last existed on the battlefield
        // (CR 608.2h): face down 0, a transformed permanent its front face's.
        Permanent departed = gameData.departedPermanentSnapshots.values().stream()
                .filter(snapshot -> ctx.targetPermanentId().equals(snapshot.getId()))
                .findFirst().orElse(null);
        if (departed != null) return gameQueryService.getPermanentManaValue(gameData, departed);
        Card card = ctx.stackEntry() != null
                ? ctx.stackEntry().lastKnownPermanentCard(ctx.targetPermanentId()) : null;
        return card == null ? 0 : gameData.manaValueOf(card);
    }

    private int topCardOfLibraryManaValue(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        List<Card> library = gameData.playerDecks.get(ctx.controllerId());
        return library == null || library.isEmpty() ? 0 : gameData.manaValueOf(library.getFirst());
    }

    /** Mana value of the permanent the source Aura enchants (Soul Tithe); 0 if there is none. */
    private int enchantedPermanentManaValue(GameData gameData, AmountContext ctx) {
        // A triggered ability's "its mana value" is the mana value of the permanent it enchanted as the ability
        // triggered, though the Aura has moved since (Soul Tithe's "that player sacrifices it ... where X is its mana
        // value"); a face-down permanent's mana value is 0 (CR 708.2a).
        StackEntry entry = ctx.stackEntry();
        UUID enchantedId = entry != null && entry.getAttachedPermanentSnapshot() != null
                ? entry.getAttachedPermanentSnapshot().getId() : null;
        if (enchantedId == null) {
            Permanent source = ctx.sourcePermanent();
            enchantedId = source == null ? null : source.getAttachedTo();
        }
        if (enchantedId == null) return 0;
        Permanent enchanted = gameQueryService.findPermanentById(gameData, enchantedId);
        return enchanted == null ? 0 : gameQueryService.getPermanentManaValue(gameData, enchanted);
    }

    /** Effective power of the permanent the source Aura enchants; 0 if there is none. */
    private int enchantedPermanentPower(GameData gameData, AmountContext ctx, boolean allowNegative) {
        Permanent source = ctx.sourcePermanent();
        UUID enchantedId = source == null ? null : source.getAttachedTo();
        if (enchantedId == null && ctx.stackEntry() != null) {
            // The Aura has left or been detached (it fell off with its creature): the host it had when the
            // ability went on the stack, or the Aura's own last known attachment, is still its enchanted creature.
            StackEntry entry = ctx.stackEntry();
            if (entry.getAttachedPermanentSnapshot() != null) {
                enchantedId = entry.getAttachedPermanentSnapshot().getId();
            } else if (entry.getSourcePermanentId() != null) {
                UUID auraId = entry.getSourcePermanentId();
                Permanent departedAura = gameData.departedPermanentSnapshots.values().stream()
                        .filter(snapshot -> auraId.equals(snapshot.getId()))
                        .findFirst().orElse(null);
                enchantedId = departedAura == null ? null : departedAura.getAttachedTo();
            }
        }
        if (enchantedId != null) {
            Permanent enchanted = gameQueryService.findPermanentById(gameData, enchantedId);
            if (enchanted != null) {
                int power = gameQueryService.getEffectivePower(gameData, enchanted);
                return allowNegative ? power : Math.max(0, power);
            }
            // Last known information (CR 608.2h): the enchanted creature's power just before it left.
            UUID departedId = enchantedId;
            Permanent departed = gameData.departedPermanentSnapshots.values().stream()
                    .filter(snapshot -> departedId.equals(snapshot.getId()))
                    .findFirst().orElse(null);
            if (departed != null && departed.getLastKnownPower() != null) {
                int power = departed.getLastKnownPower();
                return allowNegative ? power : Math.max(0, power);
            }
        }
        Integer lastKnownPower = ctx.triggeringPermanentPowerAtTrigger();
        if (lastKnownPower == null) {
            return 0;
        }
        return allowNegative ? lastKnownPower : Math.max(0, lastKnownPower);
    }

    /**
     * The mana value of {@code entry}'s triggering card: the card as it was in the event (its triggering cards), else
     * the card where it is now; 0 without one.
     */
    /**
     * "That permanent's mana value" as the ability resolves: the triggering permanent's current mana value, else its
     * mana value as it last existed on the battlefield (CR 608.2h): its departure snapshot, the entry's triggering
     * permanent snapshot, or the card the entry remembered for it or recorded as it entered.
     */
    private int triggeringPermanentManaValue(GameData gameData, StackEntry entry) {
        if (entry == null || entry.getTriggeringPermanentId() == null) {
            return 0;
        }
        UUID triggeringId = entry.getTriggeringPermanentId();
        Permanent triggering = gameQueryService.findPermanentById(gameData, triggeringId);
        if (triggering != null) {
            return gameQueryService.getPermanentManaValue(gameData, triggering);
        }
        for (Permanent departed : gameData.departedPermanentSnapshots.values()) {
            if (departed.getId().equals(triggeringId)) {
                return gameQueryService.getPermanentManaValue(gameData, departed);
            }
        }
        Permanent snapshot = entry.getTriggeringPermanentSnapshot();
        if (snapshot != null && snapshot.getId().equals(triggeringId)) {
            return gameQueryService.getPermanentManaValue(gameData, snapshot);
        }
        Card lastKnown = entry.lastKnownPermanentCard(triggeringId);
        if (lastKnown == null) {
            lastKnown = entry.getTriggeringCardSnapshot();
        }
        return lastKnown == null ? 0 : gameData.manaValueOf(lastKnown);
    }

    private int triggeringCardManaValue(GameData gameData, StackEntry entry) {
        if (entry == null || entry.getTriggeringCardId() == null) {
            return 0;
        }
        Card card = entry.getTriggeringCards().stream()
                .filter(eventCard -> eventCard.getId().equals(entry.getTriggeringCardId()))
                .findFirst()
                .orElseGet(() -> gameQueryService.findCardById(gameData, entry.getTriggeringCardId()));
        return card == null ? 0 : gameData.manaValueOf(card);
    }

    /** Mana value of the targeted or spell-cast-triggering spell on the stack; 0 if it has left. */
    private int targetSpellManaValue(GameData gameData, AmountContext ctx) {
        UUID triggeringCardId = ctx.stackEntry() == null ? null : ctx.stackEntry().getTriggeringCardId();
        for (StackEntry se : gameData.stack) {
            boolean isTargetedSpell = ctx.targetPermanentId() != null
                    && se.isIdentifiedBy(ctx.targetPermanentId());
            boolean isTriggeringSpell = triggeringCardId != null
                    && se.isIdentifiedBy(triggeringCardId);
            if (isTargetedSpell || isTriggeringSpell) {
                return spellManaValue(gameData, se);
            }
        }
        if (ctx.stackEntry() == null) {
            return 0;
        }
        // The triggering spell left the stack: its mana value as it last existed there (CR 608.2h).
        StackEntry triggeringSpell = ctx.stackEntry().getTriggeringSpellSnapshot();
        return triggeringSpell != null ? spellManaValue(gameData, triggeringSpell) : ctx.stackEntry().getEventValue();
    }

    /** The mana spent to cast the targeted spell, still on the stack; 0 once it has left, or for a copy that wasn't cast. */
    private static int targetSpellManaSpent(GameData gameData, AmountContext ctx) {
        if (ctx.targetPermanentId() == null) {
            return 0;
        }
        for (StackEntry se : gameData.stack) {
            if (se.isIdentifiedBy(ctx.targetPermanentId())) {
                return Math.max(0, se.manaSpentToCastThisSpell());
            }
        }
        return 0;
    }

    /** The mana value of {@code spell} on the stack ({@link GameData#spellManaValueOf(StackEntry)}). */
    private static int spellManaValue(GameData gameData, StackEntry spell) {
        return gameData.spellManaValueOf(spell);
    }

    /**
     * Power of the targeted creature spell (Essence Backlash). While the spell is on the stack its
     * power is read from it as effects see it (a face-down spell is only its face-down 2/2, CR 708.4);
     * once this resolution has countered it, the last-known copy remembered
     * on the resolving entry is read as the spell last existed on the stack (CR 608.2h), with the
     * countered spell's controller as the CDA's controller and no effect of the zone it went to.
     * Returns 0 when neither is available.
     */
    private int targetSpellPower(GameData gameData, AmountContext ctx) {
        if (ctx.targetPermanentId() == null) return 0;
        Card spellCard = null;
        UUID controllerId = null;
        for (StackEntry se : gameData.stack) {
            if (se.isIdentifiedBy(ctx.targetPermanentId())) {
                spellCard = CastingPermissionService.spellAsEffectsSeeIt(se).getCard();
                controllerId = se.getControllerId();
                break;
            }
        }
        StackEntry resolving = ctx.stackEntry();
        if (spellCard == null && resolving != null) {
            spellCard = resolving.lastKnownPermanentCard(ctx.targetPermanentId());
            controllerId = resolving.getCounteredSpellControllerId();
        }
        if (spellCard == null) return 0;
        Integer power = gameQueryService.getCardPowerAsSpell(gameData, spellCard, controllerId);
        return power == null ? 0 : Math.max(0, power);
    }

    /**
     * A card's current power off the battlefield, clamped at 0: its characteristic-defining power evaluated for
     * {@code holderId} (CR 604.3) and its perpetual changes, which stay with the card in every zone.
     */
    private int cardPowerFor(GameData gameData, Card card, UUID holderId) {
        Integer power = gameQueryService.getEffectiveCardPower(gameData, card, holderId);
        return power == null ? 0 : Math.max(0, power);
    }

    /**
     * Whether the amount (recursively) reads the stack entry's snapshotted x value —
     * used by the AI to tell amounts that scale with the X chosen for a spell.
     */
    public boolean referencesXValue(DynamicAmount amount) {
        return switch (amount) {
            case XValue ignored -> true;
            case TriggeringSpellXValue ignored -> false;
            case ManaSpentToCast ignored -> true;
            case ChosenCreatureOrRevealedCardPower ignored -> true;
            case SnowManaSpentToCast ignored -> false;
            case TreasureManaSpentToCast ignored -> false;
            case TreasureManaSpentToActivate ignored -> false;
            case CardsDrawnThisResolution ignored -> false;
            case Scaled s -> referencesXValue(s.amount());
            case OfTargetGroup o -> referencesXValue(o.amount());
            case Divided d -> referencesXValue(d.amount());
            case HalvedRoundedUp h -> referencesXValue(h.amount());
            case Sum s -> s.amounts().stream().anyMatch(this::referencesXValue);
            case Min m -> m.amounts().stream().anyMatch(this::referencesXValue);
            case Max m -> m.amounts().stream().anyMatch(this::referencesXValue);
            default -> false;
        };
    }

    /**
     * Whether the amount (recursively) reads the stack entry's snapshotted event value — used by
     * trigger collectors (and the excess-damage producer) to decide if an entry needs its
     * {@code eventValue} populated. The event-value analogue of {@link #referencesXValue}.
     */
    public boolean referencesEventValue(DynamicAmount amount) {
        return switch (amount) {
            case null -> false;
            case EventValue ignored -> true;
            case SnowManaSpentToCast ignored -> false;
            case TreasureManaSpentToCast ignored -> false;
            case TreasureManaSpentToActivate ignored -> false;
            case CardsDrawnThisResolution ignored -> false;
            case Scaled s -> referencesEventValue(s.amount());
            case OfTargetGroup o -> referencesEventValue(o.amount());
            case Divided d -> referencesEventValue(d.amount());
            case HalvedRoundedUp h -> referencesEventValue(h.amount());
            case Sum s -> s.amounts().stream().anyMatch(this::referencesEventValue);
            case Min m -> m.amounts().stream().anyMatch(this::referencesEventValue);
            case Max m -> m.amounts().stream().anyMatch(this::referencesEventValue);
            default -> false;
        };
    }

    /** Whether the amount reads the mana value of the spell that caused a trigger. */
    public boolean referencesTargetSpellManaValue(DynamicAmount amount) {
        return switch (amount) {
            case null -> false;
            case TargetSpellManaValue ignored -> true;
            case Scaled scaled -> referencesTargetSpellManaValue(scaled.amount());
            case Divided divided -> referencesTargetSpellManaValue(divided.amount());
            case HalvedRoundedUp halved -> referencesTargetSpellManaValue(halved.amount());
            case Sum sum -> sum.amounts().stream().anyMatch(this::referencesTargetSpellManaValue);
            case Min min -> min.amounts().stream().anyMatch(this::referencesTargetSpellManaValue);
            case Max max -> max.amounts().stream().anyMatch(this::referencesTargetSpellManaValue);
            default -> false;
        };
    }

    private int countPermanents(GameData gameData, PermanentCount count, AmountContext ctx) {
        if (count.declaredAttackersOnly()) {
            return ctx.stackEntry() == null ? 0 : (int) ctx.stackEntry().getAttackingPermanentSnapshots().stream()
                    .filter(attacker -> count.filter() == null || predicateEvaluationService.matchesPermanentPredicate(
                            attacker, count.filter(), FilterContext.empty().withSourceControllerId(ctx.controllerId())))
                    .count();
        }
        return countPermanents(gameData, count, ctx, false);
    }

    private int countUnlockedRoomDoors(GameData gameData, UnlockedRoomDoorsCount amount,
                                       AmountContext ctx) {
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) {
                continue;
            }
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                if (!gameQueryService.isEnchantment(gameData, permanent)
                        || !gameQueryService.hasEffectiveSubtype(gameData, permanent, CardSubtype.ROOM)) {
                    continue;
                }
                if (permanent.isRoomDoorUnlocked(0)) {
                    count++;
                }
                if (permanent.isRoomDoorUnlocked(1)) {
                    count++;
                }
            }
        }
        return count;
    }

    private int targetCardsManaValueSum(GameData gameData, AmountContext ctx, boolean graveyardOnly) {
        List<java.util.UUID> targetCardIds = ctx.targetCardIds();
        if (targetCardIds == null || targetCardIds.isEmpty()) {
            targetCardIds = ctx.targetPermanentId() == null ? List.of() : List.of(ctx.targetPermanentId());
        }
        if (targetCardIds.isEmpty()) {
            return 0;
        }
        return targetCardIds.stream()
                .map(id -> {
                    Card card = gameQueryService.findCardInGraveyardById(gameData, id);
                    if (card == null && !graveyardOnly) {
                        var exiledCard = gameData.findExiledCard(id);
                        card = exiledCard == null ? null : exiledCard.card();
                    }
                    if (card == null && !graveyardOnly) {
                        card = gameData.playerHands.values().stream()
                                .flatMap(List::stream)
                                .filter(handCard -> handCard.getId().equals(id))
                                .findFirst()
                                .orElse(null);
                    }
                    return card;
                })
                .filter(java.util.Objects::nonNull)
                .mapToInt(gameData::manaValueOf)
                .sum();
    }

    private int countDistinctPermanentNames(GameData gameData, DistinctPermanentNamesCount count,
                                            AmountContext ctx) {
        FilterContext filterContext = GameQueryService.isStaticEvaluationActive()
                ? FilterContext.empty()
                : FilterContext.of(gameData);
        filterContext = filterContext.withSourceControllerId(ctx.controllerId());
        if (ctx.sourcePermanent() != null) {
            filterContext = filterContext
                    .withSourceCardId(ctx.sourcePermanent().getCard().getId())
                    .withSourcePermanentSnapshot(ctx.sourcePermanent());
        }
        java.util.Set<String> names = new java.util.HashSet<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (predicateEvaluationService.matchesPermanentPredicate(permanent, count.filter(), filterContext)) {
                    names.add(permanent.getCard().getName());
                }
            }
        }
        return names.size();
    }

    private int sumPermanentManaValues(GameData gameData, PermanentManaValueSum amount, AmountContext ctx) {
        FilterContext filterContext = GameQueryService.isStaticEvaluationActive()
                ? FilterContext.empty()
                : FilterContext.of(gameData);
        filterContext = filterContext.withSourceControllerId(ctx.controllerId());
        if (ctx.sourcePermanent() != null) {
            filterContext = filterContext
                    .withSourceCardId(ctx.sourcePermanent().getCard().getId())
                    .withSourcePermanentSnapshot(ctx.sourcePermanent());
        }

        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (amount.filter() == null
                        || predicateEvaluationService.matchesPermanentPredicate(permanent, amount.filter(), filterContext)) {
                    total += gameQueryService.getPermanentManaValue(gameData, permanent);
                }
            }
        }
        return total;
    }

    private int sumPermanentCounters(GameData gameData, PermanentCounterSum amount, AmountContext ctx) {
        boolean staticEvaluation = GameQueryService.isStaticEvaluationActive();
        boolean ownershipNeedsBoard = staticEvaluation
                && predicateEvaluationService.requiresGameDataForStaticFilter(amount.filter());
        FilterContext filterContext = staticEvaluation && !ownershipNeedsBoard
                ? FilterContext.empty()
                : FilterContext.of(gameData);
        filterContext = filterContext.withSourceControllerId(ctx.controllerId());
        if (ctx.sourcePermanent() != null) {
            filterContext = filterContext
                    .withSourceCardId(ctx.sourcePermanent().getCard().getId())
                    .withSourcePermanentSnapshot(ctx.sourcePermanent());
        }

        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                // Static evaluation reads layered types, so March of the Machines' artifacts are creatures.
                boolean matchesFilter = amount.filter() == null || (staticEvaluation
                        ? predicateEvaluationService.matchesStaticFilter(permanent, amount.filter(), filterContext)
                        : predicateEvaluationService.matchesPermanentPredicate(permanent, amount.filter(), filterContext));
                if (matchesFilter) {
                    total += amount.counterType() == null
                            ? permanent.getTotalCounterCount()
                            : permanent.getCounterCount(amount.counterType());
                }
            }
        }
        return total;
    }

    private int totalCountersAmongPlayersAndPermanents(GameData gameData) {
        int playerCounters = gameData.orderedPlayerIds.stream()
                .mapToInt(playerId -> gameData.playerPoisonCounters.getOrDefault(playerId, 0)
                        + gameData.playerRadCounters.getOrDefault(playerId, 0)
                        + gameData.playerEnergyCounters.getOrDefault(playerId, 0)
                        + gameData.playerSparkCounters.getOrDefault(playerId, 0)
                        + gameData.playerExperienceCounters.getOrDefault(playerId, 0))
                .sum();
        int permanentCounters = gameData.playerBattlefields.values().stream()
                .filter(java.util.Objects::nonNull)
                .flatMap(List::stream)
                .mapToInt(Permanent::getTotalCounterCount)
                .sum();
        return playerCounters + permanentCounters;
    }

    private int countPermanents(GameData gameData, PermanentCount count, AmountContext ctx,
                                boolean includeSourceIfAbsent) {
        // In static evaluation ordinary filters use a null GameData: type and keyword checks then
        // use intrinsic values, so counting never calls computeStaticBonus on other permanents
        // (which could recurse back into the count being computed). Ownership-sensitive filters
        // retain live board context because ownership is not intrinsic to a Permanent. The P/T
        // leaves are exempt — they route through GameQueryService's recursion-safe accessors. The
        // source identity is supplied either way: it costs no query, and without it source-relative
        // predicates silently match nothing.
        boolean staticEvaluation = GameQueryService.isStaticEvaluationActive();
        boolean ownershipNeedsBoard = staticEvaluation
                && predicateEvaluationService.requiresGameDataForStaticFilter(count.filter());
        FilterContext filterContext = staticEvaluation && !ownershipNeedsBoard
                ? FilterContext.empty()
                : FilterContext.of(gameData);
        filterContext = filterContext.withSourceControllerId(ctx.controllerId());
        if (ctx.stackEntry() != null) {
            UUID defendingPlayerId = defendingPlayerId(gameData, ctx);
            if (defendingPlayerId != null) {
                filterContext = filterContext.withDefendingPlayerId(defendingPlayerId);
            }
        }
        // Source-relative predicates (e.g. PermanentHasSameNameAsSourcePredicate on
        // Powerstone Shard's "for each artifact you control named ~") need the source card.
        // PermanentIsHostOfSourceAuraPredicate also needs the live source permanent when
        // staticEvaluation nulls GameData (Vampirism: "+1/+1 for each other creature you control").
        if (ctx.sourcePermanent() != null) {
            filterContext = filterContext
                    .withSourceCardId(ctx.sourcePermanent().getCard().getId())
                    .withSourcePermanentSnapshot(ctx.sourcePermanent());
        }
        int matches = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (count.excludeSource() && ctx.sourcePermanent() != null
                        && permanent.getId().equals(ctx.sourcePermanent().getId())) {
                    continue;
                }
                boolean matchesFilter = staticEvaluation
                        ? predicateEvaluationService.matchesStaticFilter(permanent, count.filter(), filterContext)
                        : predicateEvaluationService.matchesPermanentPredicate(permanent, count.filter(), filterContext);
                if (matchesFilter) {
                    matches += CreatureCountSupport.countsCreatures(count.filter())
                            ? CreatureCountSupport.creatureCount(gameData, permanent, gameQueryService) : 1;
                }
            }
        }
        if (includeSourceIfAbsent) {
            // Look-back (CR 603.10a): permanents that died in the same event were still on the battlefield
            // immediately before it, so they count too. The source itself is handled below.
            for (Map.Entry<UUID, Permanent> dying : gameData.simultaneousDyingPermanents.entrySet()) {
                Permanent permanent = dying.getValue();
                UUID dyingControllerId = gameData.simultaneousDyingPermanentControllers.get(dying.getKey());
                if (dyingControllerId == null
                        || (ctx.sourcePermanent() != null && permanent.getId().equals(ctx.sourcePermanent().getId()))
                        || !isPlayerInScope(gameData, dyingControllerId, count.scope(), ctx)) {
                    continue;
                }
                if (predicateEvaluationService.matchesPermanentPredicate(permanent, count.filter(), filterContext)) {
                    matches += CreatureCountSupport.countsCreatures(count.filter())
                            ? CreatureCountSupport.creatureCount(gameData, permanent, gameQueryService) : 1;
                }
            }
        }
        if (includeSourceIfAbsent && !count.excludeSource() && ctx.sourcePermanent() != null
                && isPlayerInScope(gameData, ctx.controllerId(), count.scope(), ctx)
                && gameQueryService.findPermanentById(gameData, ctx.sourcePermanent().getId()) == null
                && predicateEvaluationService.matchesPermanentPredicate(ctx.sourcePermanent(), count.filter(), filterContext)) {
            matches += CreatureCountSupport.countsCreatures(count.filter())
                    ? CreatureCountSupport.creatureCount(gameData, ctx.sourcePermanent(), gameQueryService) : 1;
        }
        return matches;
    }

    /**
     * Domain (an ability word, CR 207.2c): the number of distinct basic land types among lands
     * the controller controls. CR 305.7 land-type overrides (Blood Moon, Urborg, Prismatic Omen)
     * count in both branches; static evaluation reads them through the recursion-safe accessor,
     * which falls back to printed types only for a land whose own static bonus is being assembled.
     */
    private int countBasicLandTypesAmongControlledLands(
            GameData gameData, BasicLandTypesAmongControlledLands amount, AmountContext ctx) {
        java.util.Set<CardSubtype> found = java.util.EnumSet.noneOf(CardSubtype.class);
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                boolean isLand = GameQueryService.isStaticEvaluationActive()
                        ? permanent.getCard().hasType(CardType.LAND)
                        : gameQueryService.isLand(gameData, permanent);
                if (!isLand) continue;
                found.addAll(GameQueryService.isStaticEvaluationActive()
                        ? gameQueryService.basicLandTypesForStaticEvaluation(gameData, permanent)
                        : gameQueryService.effectiveBasicLandTypes(gameData, permanent));
            }
        }
        return found.size();
    }

    /**
     * Distinct card types among non-token cards in the scoped graveyard(s). Multi-type cards
     * contribute each printed type (artifact creature → Artifact + Creature).
     */
    private int countCardTypesAmongCardsInGraveyard(
            GameData gameData, CardTypesAmongCardsInGraveyard amount, AmountContext ctx) {
        java.util.Set<CardType> found = java.util.EnumSet.noneOf(CardType.class);
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            for (Card card : graveyard) {
                if (card.isToken()) continue;
                if (card.getType() != null) {
                    found.add(card.getType());
                }
                found.addAll(card.getAdditionalTypes());
            }
        }
        return found.size();
    }

    /** Distinct card types among {@code cards}; a multi-type card contributes each of its types. */
    public static int countCardTypesAmongCards(List<Card> cards) {
        Set<CardType> found = EnumSet.noneOf(CardType.class);
        for (Card card : cards) {
            for (CardType cardType : CardType.values()) {
                if (card.hasType(cardType)) {
                    found.add(cardType);
                }
            }
        }
        return found.size();
    }

    private int countPermanentTypesAmongCardsInGraveyard(GameData gameData, AmountContext ctx) {
        Set<CardType> found = EnumSet.noneOf(CardType.class);
        if (ctx.controllerId() == null) return 0;
        for (Card card : gameData.playerGraveyards.getOrDefault(ctx.controllerId(), List.of())) {
            if (card.isToken()) continue;
            if (card.getType() != null && card.getType().isPermanentType()) {
                found.add(card.getType());
            }
            card.getAdditionalTypes().stream()
                    .filter(CardType::isPermanentType)
                    .forEach(found::add);
        }
        return found.size();
    }

    private int countCardTypesAmongPermanentsSacrificedThisTurn(
            GameData gameData, AmountContext ctx) {
        Set<CardType> found = EnumSet.noneOf(CardType.class);
        if (ctx.controllerId() == null) return 0;
        for (Card card : SacrificeHistory.cardsSacrificedBy(gameData.turnHistory(), ctx.controllerId()).toList()) {
            if (card.getType() != null && card.getType().isPermanentType()) {
                found.add(card.getType());
            }
            card.getAdditionalTypes().stream()
                    .filter(CardType::isPermanentType)
                    .forEach(found::add);
        }
        return found.size();
    }

    /**
     * Distinct noncreature subtypes among non-token cards in the scoped graveyard(s). A card can
     * contribute multiple subtypes, and creature subtypes such as Human or Lhurgoyf are excluded.
     */
    private int countNonCreatureSubtypesAmongCardsInGraveyard(
            GameData gameData, NonCreatureSubtypesAmongCardsInGraveyard amount, AmountContext ctx) {
        Set<CardSubtype> found = EnumSet.noneOf(CardSubtype.class);
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            for (Card card : graveyard) {
                if (card.isToken()) continue;
                found.addAll(gameQueryService.getCardSubtypes(card, gameData, playerId).stream()
                        .filter(subtype -> !gameQueryService.isCreatureSubtype(subtype))
                        .toList());
            }
        }
        return found.size();
    }

    private int countCardTypesAmongControlledPermanents(
            GameData gameData, CardTypesAmongControlledPermanents amount, AmountContext ctx) {
        boolean staticEvaluation = GameQueryService.isStaticEvaluationActive();
        boolean ownershipNeedsBoard = staticEvaluation
                && predicateEvaluationService.requiresGameDataForStaticFilter(amount.filter());
        FilterContext filterContext = staticEvaluation && !ownershipNeedsBoard
                ? FilterContext.empty() : FilterContext.of(gameData);
        filterContext = filterContext.withSourceControllerId(ctx.controllerId());
        if (ctx.sourcePermanent() != null) {
            filterContext = filterContext
                    .withSourceCardId(ctx.sourcePermanent().getCard().getId())
                    .withSourcePermanentSnapshot(ctx.sourcePermanent());
        }

        java.util.Set<CardType> found = java.util.EnumSet.noneOf(CardType.class);
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (amount.excludeSource() && ctx.sourcePermanent() != null
                        && permanent.getId().equals(ctx.sourcePermanent().getId())) {
                    continue;
                }
                boolean matches = ownershipNeedsBoard
                        ? predicateEvaluationService.matchesStaticFilter(permanent, amount.filter(), filterContext)
                        : predicateEvaluationService.matchesPermanentPredicate(permanent, amount.filter(), filterContext);
                if (!matches) continue;

                if (staticEvaluation) {
                    var state = LayerSystemService.activeStateFor(permanent.getId());
                    if (state != null) {
                        found.addAll(state.getCardTypes());
                        continue;
                    }
                }
                found.addAll(gameQueryService.getEffectiveCardTypes(gameData, permanent));
            }
        }
        return found.size();
    }

    private int countCardTypesAmongSpellsCastThisTurn(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) {
            return 0;
        }
        Set<CardType> found = EnumSet.noneOf(CardType.class);
        for (Card spell : gameData.getSpellsCastThisTurn(ctx.controllerId())) {
            if (spell.getType() != null) {
                found.add(spell.getType());
            }
            found.addAll(spell.getAdditionalTypes());
        }
        return found.size();
    }

    private int countDistinctManaCostsAmongCardsInGraveyard(
            GameData gameData, DistinctManaCostsAmongCardsInGraveyard amount, AmountContext ctx) {
        java.util.Set<String> found = new java.util.HashSet<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            for (Card card : graveyard) {
                String manaCost = gameData.manaCostStringOf(card);
                if (card.isToken() || card.hasType(CardType.LAND) || manaCost == null) continue;
                found.add(manaCost);
            }
        }
        // A creature that returns from its owner's graveyard counts its own mana cost: it was still
        // in that graveyard as it entered (Embodiment of Agonies' "counts itself" ruling).
        Permanent source = ctx.sourcePermanent();
        Card sourceCard = ctx.sourceCard();
        if (source != null && sourceCard != null && source.getEnteredFromGraveyardOwnerId() != null
                && !sourceCard.isToken() && !sourceCard.hasType(CardType.LAND)
                && gameData.manaCostStringOf(sourceCard) != null
                && isPlayerInScope(gameData, source.getEnteredFromGraveyardOwnerId(), amount.scope(), ctx)) {
            found.add(gameData.manaCostStringOf(sourceCard));
        }
        return found.size();
    }

    private int countDistinctPermanentNamesAmongControlled(
            GameData gameData, DistinctPermanentNamesAmongControlled amount, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        FilterContext filterContext = GameQueryService.isStaticEvaluationActive()
                ? FilterContext.empty()
                : FilterContext.of(gameData);
        filterContext = filterContext.withSourceControllerId(ctx.controllerId());
        if (ctx.sourcePermanent() != null) {
            filterContext = filterContext
                    .withSourceCardId(ctx.sourcePermanent().getCard().getId())
                    .withSourcePermanentSnapshot(ctx.sourcePermanent());
        }
        java.util.Set<String> found = new java.util.HashSet<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent permanent : battlefield) {
                if (predicateEvaluationService.matchesPermanentPredicate(
                        permanent, amount.filter(), filterContext)) {
                    found.add(permanent.getCard().getName());
                }
            }
        }
        return found.size();
    }

    private int countDistinctManaValuesAmongCardsInGraveyard(
            GameData gameData, DistinctManaValuesAmongCardsInGraveyard amount, AmountContext ctx) {
        Set<Integer> found = new HashSet<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            for (Card card : graveyard) {
                if (!card.isToken()
                        && (!amount.nonlandOnly() || !card.hasType(CardType.LAND))
                        && predicateEvaluationService.matchesCardPredicate(
                        card, amount.filter(), null, gameData, playerId)) {
                    found.add(gameData.manaValueOf(card));
                }
            }
        }
        return found.size();
    }

    private int countDistinctManaValuesAmongControlledPermanents(GameData gameData, AmountContext ctx) {
        if (gameData == null || ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;
        return (int) battlefield.stream()
                .filter(permanent -> GameQueryService.isStaticEvaluationActive()
                        ? !permanent.getCard().hasType(CardType.LAND)
                        : !gameQueryService.isLand(gameData, permanent))
                .mapToInt(p -> gameQueryService.getPermanentManaValue(gameData, p))
                .distinct()
                .count();
    }

    private int countDistinctCounterKindsAmongControlledPermanents(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;

        Set<CounterType> found = EnumSet.noneOf(CounterType.class);
        for (Permanent permanent : battlefield) {
            for (CounterType counterType : CounterType.values()) {
                if (counterType != CounterType.ANY && counterType != CounterType.SILVER
                        && permanent.getCounterCount(counterType) > 0) {
                    found.add(counterType);
                }
            }
        }
        return found.size();
    }

    private int countDistinctKeywordAbilitiesAmongControlledCreatures(
            GameData gameData, DistinctKeywordAbilitiesAmongControlledCreatures amount, AmountContext ctx) {
        if (ctx.controllerId() == null || amount.abilities().isEmpty()) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;

        java.util.Set<Keyword> found = java.util.EnumSet.noneOf(Keyword.class);
        for (Permanent permanent : battlefield) {
            if (!gameQueryService.isCreature(gameData, permanent)) continue;
            for (Keyword ability : amount.abilities()) {
                boolean has = ability == Keyword.HEXPROOF
                        ? gameQueryService.hasAnyHexproofVariant(gameData, permanent)
                        : gameQueryService.hasKeyword(gameData, permanent, ability);
                if (has) {
                    found.add(ability);
                }
            }
        }
        return found.size();
    }

    private int countCreatureTypesAmongControlledCreatures(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;

        Set<CardSubtype> found = EnumSet.noneOf(CardSubtype.class);
        for (Permanent permanent : battlefield) {
            if (!gameQueryService.isCreature(gameData, permanent)) continue;
            found.addAll(gameQueryService.effectiveCreatureSubtypes(gameData, permanent));
        }
        return found.size();
    }

    private int countPlaneswalkerTypesAmongControlledPlaneswalkers(GameData gameData, AmountContext ctx) {
        if (gameData == null || ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;

        Set<CardSubtype> found = EnumSet.noneOf(CardSubtype.class);
        for (Permanent permanent : battlefield) {
            if (!gameQueryService.isPlaneswalker(gameData, permanent)) continue;
            for (CardSubtype subtype : gameQueryService.getEffectiveSubtypes(gameData, permanent)) {
                if (CardSubtype.planeswalkerTypes().contains(subtype)) {
                    found.add(subtype);
                }
            }
        }
        return found.size();
    }

    private int countDistinctColorPairsAmongControlledPermanents(GameData gameData, AmountContext ctx) {
        if (gameData == null || ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;
        Set<Set<CardColor>> pairs = new HashSet<>();
        for (Permanent permanent : battlefield) {
            Set<CardColor> colors = GameQueryService.isStaticEvaluationActive()
                    ? gameQueryService.colorsForStaticEvaluation(gameData, permanent)
                    : gameQueryService.getEffectiveColors(gameData, permanent);
            if (colors.size() == 2) {
                pairs.add(Set.copyOf(colors));
            }
        }
        return pairs.size();
    }

    private int countColorManaSymbolsAmongControlledPermanents(
            GameData gameData, ColorManaSymbolsAmongControlledPermanents amount, AmountContext ctx) {
        if (amount.devotion()) {
            return gameQueryService.getDevotionToColor(gameData, ctx.controllerId(), amount.color());
        }
        return gameQueryService.countColorManaSymbolsAmongPermanents(gameData, ctx.controllerId(), amount.color());
    }

    /**
     * The card id the payment for {@code ctx}'s source card is recorded under: an entering permanent's physical card's,
     * which its spell kept whichever face it shows (CR 712.8c).
     */
    private static UUID spellPaymentCardId(AmountContext ctx) {
        return ctx.sourcePermanent() != null
                ? ctx.sourcePermanent().spellPaymentCardId(ctx.sourceCard()) : ctx.sourceCard().getId();
    }

    /**
     * The pairs of {@code amount}'s color of mana spent to cast the source: what the permanent the spell became recorded
     * as it resolved (read by each of its own enters abilities as it resolves, Bladecoil Serpent; its last-known
     * information once it has left, CR 608.2h), else the payment the spell still has on the stack (an "enters with"
     * replacement as it enters).
     */
    private int colorManaPairsSpentToCast(
            GameData gameData, ColorManaPairsSpentToCast amount, AmountContext ctx) {
        if (ctx.sourcePermanent() != null && ctx.sourcePermanent().hasManaSpentByColorToCast()) {
            return ctx.sourcePermanent().getManaSpentByColorToCast(amount.color()) / 2;
        }
        if (ctx.sourceCard() == null) return 0;
        return gameData.getSpellCastManaSpentByColor(spellPaymentCardId(ctx), amount.color()) / 2;
    }

    private int countColorManaSymbolsInGraveyard(
            GameData gameData, ColorManaSymbolsInGraveyard amount, AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            for (Card card : graveyard) {
                if (card.isToken()) continue;
                ManaCost cost = gameData.manaCostOf(card);
                if (cost != null) {
                    total += cost.countColorSymbols(amount.color());
                }
            }
        }
        return total;
    }

    private int countGraveyardCards(GameData gameData, CardsInGraveyard count, AmountContext ctx) {
        StackEntry entry = ctx.stackEntry();
        String spellName = entry == null ? null : switch (entry.getEntryType()) {
            case TRIGGERED_ABILITY, ACTIVATED_ABILITY -> null;
            case CREATURE_SPELL, ENCHANTMENT_SPELL, SORCERY_SPELL, INSTANT_SPELL,
                    ARTIFACT_SPELL, PLANESWALKER_SPELL, BATTLE_SPELL -> entry.getCard().getName();
        };
        CardPredicate filter = bindTriggeringSpellName(gameData, count.filter(), entry);
        int matches = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            for (Card card : graveyard) {
                if (card.isToken()) continue;
                Card sourceCard = ctx.sourceCard() != null ? ctx.sourceCard()
                        : ctx.sourcePermanent() != null ? ctx.sourcePermanent().getCard() : null;
                if (count.excludeSourceCard() && sourceCard != null
                        && sourceCard.getId().equals(card.getId())) continue;
                if (matchesGraveyardCountFilter(gameData, card, filter, playerId, spellName)) {
                    matches++;
                }
            }
        }
        return matches;
    }

    /**
     * {@code filter} with "the same name" as the triggering permanent ({@link
     * CardSharesNameWithTriggeringPermanentPredicate}) read from {@code entry} as the ability resolves: the permanent as
     * it is, else as it last existed on the battlefield (CR 608.2h): its departure snapshot or the entry's triggering
     * permanent snapshot. A face-down permanent, or none, has no name, which no card has. A filter without the
     * predicate is returned as it is.
     */
    public static CardPredicate bindTriggeringPermanentName(GameData gameData, CardPredicate filter, StackEntry entry) {
        return switch (filter) {
            case null -> null;
            case CardSharesNameWithTriggeringPermanentPredicate ignored -> {
                String name = triggeringPermanentName(gameData, entry);
                yield name == null ? new CardNotPredicate(new CardTruePredicate()) : new CardNamedPredicate(name);
            }
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindTriggeringPermanentName(gameData, part, entry)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindTriggeringPermanentName(gameData, part, entry)).toList());
            case CardNotPredicate not -> new CardNotPredicate(bindTriggeringPermanentName(gameData, not.predicate(),
                    entry));
            default -> filter;
        };
    }

    /** The name of {@code entry}'s triggering permanent as it is or last existed, or {@code null} for none. */
    private static String triggeringPermanentName(GameData gameData, StackEntry entry) {
        if (entry == null || entry.getTriggeringPermanentId() == null) {
            return null;
        }
        UUID triggeringId = entry.getTriggeringPermanentId();
        Permanent permanent = gameData.playerBattlefields.values().stream().flatMap(List::stream)
                .filter(onBattlefield -> onBattlefield.getId().equals(triggeringId)).findFirst().orElse(null);
        if (permanent == null) {
            permanent = gameData.departedPermanentSnapshots.values().stream()
                    .filter(departed -> departed.getId().equals(triggeringId)).findFirst().orElse(null);
        }
        if (permanent == null && entry.getTriggeringPermanentSnapshot() != null
                && entry.getTriggeringPermanentSnapshot().getId().equals(triggeringId)) {
            permanent = entry.getTriggeringPermanentSnapshot();
        }
        if (permanent == null) {
            Card lastKnown = entry.lastKnownPermanentCard(triggeringId);
            return lastKnown == null ? null : lastKnown.getName();
        }
        return permanent.isFaceDown() ? null : permanent.getCard().getName();
    }

    /**
     * {@code filter} with "the same name as that spell" ({@link CardSharesNameWithTriggeringSpellPredicate}) read
     * from {@code entry}'s triggering spell as the ability resolves: the live spell while it is on the stack, else the
     * entry's snapshot of it (CR 608.2h). A face-down spell, or no triggering spell, has no name, which no card has.
     * Also read by the effects that filter cards by it ("returns all cards with the same name as that spell"). A filter
     * without the predicate is returned as it is.
     */
    public static CardPredicate bindTriggeringSpellName(GameData gameData, CardPredicate filter, StackEntry entry) {
        return entry == null ? bindTriggeringSpellName(gameData, filter, null, null)
                : bindTriggeringSpellName(gameData, filter, entry.getTriggeringCardId(),
                entry.getTriggeringSpellSnapshot());
    }

    /**
     * {@link #bindTriggeringSpellName(GameData, CardPredicate, StackEntry)} for a triggering spell that isn't on a
     * stack entry yet: the spell whose card is {@code triggeringCardId} while it is on the stack, else
     * {@code triggeringSpellSnapshot} (its card's id when {@code triggeringCardId} is {@code null}). A target chosen as
     * a spell-cast ability goes on the stack (Harness the Storm's) reads it this way.
     */
    public static CardPredicate bindTriggeringSpellName(GameData gameData, CardPredicate filter, UUID triggeringCardId,
                                                        StackEntry triggeringSpellSnapshot) {
        return switch (filter) {
            case null -> null;
            case CardSharesNameWithTriggeringSpellPredicate ignored -> {
                String name = triggeringSpellName(gameData, triggeringCardId, triggeringSpellSnapshot);
                yield name == null ? new CardNotPredicate(new CardTruePredicate()) : new CardNamedPredicate(name);
            }
            case CardAllOfPredicate all -> {
                List<CardPredicate> parts = bindTriggeringSpellNames(gameData, all.predicates(), triggeringCardId,
                        triggeringSpellSnapshot);
                yield parts == null ? filter : new CardAllOfPredicate(parts);
            }
            case CardAnyOfPredicate any -> {
                List<CardPredicate> parts = bindTriggeringSpellNames(gameData, any.predicates(), triggeringCardId,
                        triggeringSpellSnapshot);
                yield parts == null ? filter : new CardAnyOfPredicate(parts);
            }
            case CardNotPredicate not -> {
                CardPredicate bound = bindTriggeringSpellName(gameData, not.predicate(), triggeringCardId,
                        triggeringSpellSnapshot);
                yield bound == not.predicate() ? filter : new CardNotPredicate(bound);
            }
            default -> filter;
        };
    }

    /**
     * {@code filter} with "shares a card type with it" ({@link CardSharesCardTypeWithTriggeringSpellPredicate}) read
     * from {@code entry}'s triggering spell as the ability resolves: the live spell while it is on the stack, else the
     * entry's snapshot of it (CR 608.2h), as effects see it ({@code CastingPermissionService.spellAsEffectsSeeIt}). No
     * triggering spell matches no card. A filter without the predicate is returned as it is. Baral and Kari Zev's
     * "a spell with lesser mana value that shares a card type with it".
     */
    public static CardPredicate bindTriggeringSpellCardTypes(GameData gameData, CardPredicate filter,
                                                             StackEntry entry) {
        return bindTriggeringSpellCardTypes(gameData, filter, entry, null);
    }

    /**
     * {@link #bindTriggeringSpellCardTypes(GameData, CardPredicate, StackEntry)} with the spell's card types read by
     * {@code gameQueryService} for its controller ({@code GameQueryService.cardHasType}: perpetual types and "the same
     * is true for permanent spells you control", Encroaching Mycosynth), or its card's own types when {@code null}.
     */
    public static CardPredicate bindTriggeringSpellCardTypes(GameData gameData, CardPredicate filter,
                                                             StackEntry entry, GameQueryService gameQueryService) {
        return switch (filter) {
            case null -> null;
            case CardSharesCardTypeWithTriggeringSpellPredicate ignored -> {
                StackEntry spell = entry == null ? null : triggeringSpell(gameData, entry.getTriggeringCardId(),
                        entry.getTriggeringSpellSnapshot());
                Card seen = spell == null ? null : CastingPermissionService.spellAsEffectsSeeIt(spell).getCard();
                List<CardPredicate> types = seen == null ? List.of() : java.util.Arrays.stream(CardType.values())
                        .filter(type -> gameQueryService == null ? seen.hasType(type)
                                : gameQueryService.cardHasType(seen, type, gameData, spell.getControllerId()))
                        .<CardPredicate>map(CardTypePredicate::new)
                        .toList();
                yield types.isEmpty() ? new CardNotPredicate(new CardTruePredicate()) : new CardAnyOfPredicate(types);
            }
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindTriggeringSpellCardTypes(gameData, part, entry, gameQueryService)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindTriggeringSpellCardTypes(gameData, part, entry, gameQueryService)).toList());
            case CardNotPredicate not -> new CardNotPredicate(bindTriggeringSpellCardTypes(gameData, not.predicate(),
                    entry, gameQueryService));
            default -> filter;
        };
    }

    /** {@code parts} each bound by {@link #bindTriggeringSpellName}, or {@code null} when none changed. */
    private static List<CardPredicate> bindTriggeringSpellNames(GameData gameData, List<CardPredicate> parts,
                                                               UUID triggeringCardId,
                                                               StackEntry triggeringSpellSnapshot) {
        List<CardPredicate> bound = parts.stream()
                .map(part -> bindTriggeringSpellName(gameData, part, triggeringCardId, triggeringSpellSnapshot))
                .toList();
        for (int i = 0; i < parts.size(); i++) {
            if (bound.get(i) != parts.get(i)) {
                return bound;
            }
        }
        return null;
    }

    /**
     * The name of the card a "whenever you play a card" event was about, read as the ability resolves: the triggering
     * spell (live while it is on the stack, else as it last existed there, CR 608.2h; a face-down spell has none), else
     * the land played ({@code StackEntry.triggeringSpellOrCard()}); {@code null} when there is neither.
     */
    public static String triggeringCardName(GameData gameData, StackEntry entry) {
        if (entry.getTriggeringSpellSnapshot() != null) {
            return triggeringSpellName(gameData, entry.getTriggeringCardId(), entry.getTriggeringSpellSnapshot());
        }
        Card played = entry.triggeringSpellOrCard();
        return played == null ? null : played.getName();
    }

    private static String triggeringSpellName(GameData gameData, UUID triggeringCardId,
                                              StackEntry triggeringSpellSnapshot) {
        StackEntry spell = triggeringSpell(gameData, triggeringCardId, triggeringSpellSnapshot);
        return spell == null || spell.isCastFaceDown() ? null : spell.getCard().getName();
    }

    /**
     * The triggering spell: the one whose card is {@code triggeringCardId} while it is on the stack, else
     * {@code triggeringSpellSnapshot} (its card's id when {@code triggeringCardId} is {@code null}); {@code null} for
     * neither.
     */
    private static StackEntry triggeringSpell(GameData gameData, UUID triggeringCardId,
                                              StackEntry triggeringSpellSnapshot) {
        UUID spellCardId = triggeringCardId != null ? triggeringCardId
                : triggeringSpellSnapshot == null ? null : triggeringSpellSnapshot.getTargetableId();
        if (spellCardId == null) {
            return null;
        }
        return gameData.stack.stream()
                .filter(se -> se.isIdentifiedBy(spellCardId))
                .findFirst()
                .orElse(triggeringSpellSnapshot);
    }

    /**
     * {@code filter} with "it" ({@link CardIsTriggeringCardPredicate}) bound to {@code triggeringCardId}, the card the
     * ability's event was about: a target chosen as the ability goes on the stack ("up to one other target creature
     * card", CR 603.3d) is judged against it. With no triggering card it matches nothing. A filter without the predicate
     * is returned as it is.
     */
    public static CardPredicate bindTriggeringCard(CardPredicate filter, UUID triggeringCardId) {
        return switch (filter) {
            case null -> null;
            case CardIsTriggeringCardPredicate ignored -> triggeringCardId == null
                    ? new CardNotPredicate(new CardTruePredicate())
                    : new CardIdSetPredicate(java.util.Set.of(triggeringCardId));
            case CardAllOfPredicate all -> {
                List<CardPredicate> parts = all.predicates().stream()
                        .map(part -> bindTriggeringCard(part, triggeringCardId)).toList();
                yield parts.equals(all.predicates()) ? filter : new CardAllOfPredicate(parts);
            }
            case CardAnyOfPredicate any -> {
                List<CardPredicate> parts = any.predicates().stream()
                        .map(part -> bindTriggeringCard(part, triggeringCardId)).toList();
                yield parts.equals(any.predicates()) ? filter : new CardAnyOfPredicate(parts);
            }
            case CardNotPredicate not -> {
                CardPredicate bound = bindTriggeringCard(not.predicate(), triggeringCardId);
                yield bound.equals(not.predicate()) ? filter : new CardNotPredicate(bound);
            }
            default -> filter;
        };
    }

    /**
     * {@code filter} with each "mana value at most [amount]" ({@link CardManaValueAtMostAmountPredicate}) bound to its
     * amount, evaluated once now in {@code ctx} (CR 608.2h): "if the spell's mana value is less than or equal to the
     * amount of life you gained this turn" (Bre of Clan Stoutarm). A filter without the predicate is returned as it is.
     */
    public CardPredicate bindAmounts(GameData gameData, CardPredicate filter, AmountContext ctx) {
        return bindAmounts(gameData, filter, ctx, false);
    }

    /**
     * As {@link #bindAmounts(GameData, CardPredicate, AmountContext)}; with {@code asSpell} the bound mana value counts
     * the X chosen for the card as a spell (CR 202.3e), for a restriction judging a spell being cast ("can't cast
     * spells with mana value greater than the number of lands that player controls", Lavinia).
     */
    public CardPredicate bindAmounts(GameData gameData, CardPredicate filter, AmountContext ctx, boolean asSpell) {
        return switch (filter) {
            case null -> null;
            case CardManaValueAtMostAmountPredicate atMost ->
                    new CardMaxManaValuePredicate(evaluate(gameData, atMost.amount(), ctx), asSpell);
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindAmounts(gameData, part, ctx, asSpell)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindAmounts(gameData, part, ctx, asSpell)).toList());
            case CardNotPredicate not -> new CardNotPredicate(bindAmounts(gameData, not.predicate(), ctx, asSpell));
            default -> filter;
        };
    }

    /**
     * {@code filter} with each "power [toughness, mana value] compared with [amount]" ({@link PermanentStatAmountPredicate})
     * bound to its amount, evaluated once now in {@code ctx} (CR 608.2h): "power greater than target creature's power"
     * (Fell the Mighty), "toughness less than the exploited creature's toughness" (Profaner of the Dead), "power less
     * than the number of Islands you control" as blockers are declared (Kraken of the Straits). A filter without it is
     * returned as it is.
     */
    public PermanentPredicate bindAmounts(GameData gameData, PermanentPredicate filter, AmountContext ctx) {
        return switch (filter) {
            case null -> null;
            case PermanentStatAmountPredicate compared ->
                    boundStat(compared, evaluate(gameData, compared.amount(), ctx));
            case PermanentAllOfPredicate all -> new PermanentAllOfPredicate(all.predicates().stream()
                    .map(part -> bindAmounts(gameData, part, ctx)).toList());
            case PermanentAnyOfPredicate any -> new PermanentAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindAmounts(gameData, part, ctx)).toList());
            case PermanentNotPredicate not -> new PermanentNotPredicate(bindAmounts(gameData, not.predicate(), ctx));
            default -> filter;
        };
    }

    /** {@code compared} with its amount fixed at {@code value}: a strict bound is the inclusive one a step inside it. */
    private static PermanentPredicate boundStat(PermanentStatAmountPredicate compared, int value) {
        int atMost = switch (compared.comparison()) {
            case LESS_THAN -> SaturatingMath.add(value, -1);
            case AT_MOST -> value;
            case AT_LEAST, GREATER_THAN -> 0;
        };
        int atLeast = switch (compared.comparison()) {
            case GREATER_THAN -> SaturatingMath.add(value, 1);
            case AT_LEAST -> value;
            case LESS_THAN, AT_MOST -> 0;
        };
        boolean upper = compared.comparison() == PermanentStatAmountPredicate.Comparison.LESS_THAN
                || compared.comparison() == PermanentStatAmountPredicate.Comparison.AT_MOST;
        return switch (compared.stat()) {
            case POWER -> upper ? new PermanentPowerAtMostPredicate(atMost) : new PermanentPowerAtLeastPredicate(atLeast);
            case TOUGHNESS -> upper ? new PermanentToughnessAtMostPredicate(atMost)
                    : new PermanentToughnessAtLeastPredicate(atLeast);
            case MANA_VALUE -> upper ? new PermanentMaxManaValuePredicate(atMost)
                    : new PermanentMinManaValuePredicate(atLeast);
        };
    }

    /**
     * {@code filter} with "that spell's mana value" ({@link CardManaValueEqualsTriggeringSpellPredicate}) read from
     * {@code entry}'s triggering spell as the ability resolves: the live spell while it is on the stack, else the
     * entry's snapshot of it (CR 608.2h), with the X chosen for it. No triggering spell matches no card. A filter
     * without the predicate is returned as it is. Infernal Kirin's "discards all cards with that spell's mana value".
     */
    public static CardPredicate bindTriggeringSpellManaValue(GameData gameData, CardPredicate filter,
                                                             StackEntry entry) {
        return bindTriggeringSpellManaValue(gameData, filter, entry, false);
    }

    /**
     * As {@link #bindTriggeringSpellManaValue(GameData, CardPredicate, StackEntry)}; with {@code asSpell} the bound
     * mana value counts the X chosen for a card judged as a spell (CR 202.3e): "your opponents can't cast spells with
     * the same mana value as that spell" (Living Breakthrough).
     */
    public static CardPredicate bindTriggeringSpellManaValue(GameData gameData, CardPredicate filter,
                                                             StackEntry entry, boolean asSpell) {
        return switch (filter) {
            case null -> null;
            case CardManaValueEqualsTriggeringSpellPredicate ignored -> {
                Integer manaValue = triggeringSpellManaValue(gameData, entry);
                yield manaValue == null ? new CardNotPredicate(new CardTruePredicate())
                        : new CardAllOfPredicate(List.of(new CardMinManaValuePredicate(manaValue, asSpell),
                                new CardMaxManaValuePredicate(manaValue, asSpell)));
            }
            case CardAllOfPredicate all -> new CardAllOfPredicate(all.predicates().stream()
                    .map(part -> bindTriggeringSpellManaValue(gameData, part, entry, asSpell)).toList());
            case CardAnyOfPredicate any -> new CardAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindTriggeringSpellManaValue(gameData, part, entry, asSpell)).toList());
            case CardNotPredicate not -> new CardNotPredicate(bindTriggeringSpellManaValue(gameData, not.predicate(),
                    entry, asSpell));
            default -> filter;
        };
    }

    /**
     * {@code filter} with "that spell's mana value" ({@link PermanentManaValueEqualsTriggeringSpellPredicate}) read from
     * {@code entry}'s triggering spell as the ability resolves, as {@link #bindTriggeringSpellManaValue(GameData,
     * CardPredicate, StackEntry)} reads it; a permanent's mana value is its own (a face-down one's 0). Celestial Kirin's
     * "destroy all permanents with that spell's mana value".
     */
    public static PermanentPredicate bindTriggeringSpellManaValue(GameData gameData, PermanentPredicate filter,
                                                                  StackEntry entry) {
        return switch (filter) {
            case null -> null;
            case PermanentManaValueEqualsTriggeringSpellPredicate ignored -> {
                Integer manaValue = triggeringSpellManaValue(gameData, entry);
                yield manaValue == null ? new PermanentNotPredicate(new PermanentTruePredicate())
                        : new PermanentAllOfPredicate(List.of(new PermanentMinManaValuePredicate(manaValue),
                                new PermanentMaxManaValuePredicate(manaValue)));
            }
            case PermanentAllOfPredicate all -> new PermanentAllOfPredicate(all.predicates().stream()
                    .map(part -> bindTriggeringSpellManaValue(gameData, part, entry)).toList());
            case PermanentAnyOfPredicate any -> new PermanentAnyOfPredicate(any.predicates().stream()
                    .map(part -> bindTriggeringSpellManaValue(gameData, part, entry)).toList());
            case PermanentNotPredicate not -> new PermanentNotPredicate(bindTriggeringSpellManaValue(gameData,
                    not.predicate(), entry));
            default -> filter;
        };
    }

    /**
     * The mana value of {@code entry}'s triggering spell as the ability resolves: the live spell while it is on the
     * stack, else the entry's snapshot of it (CR 608.2h), with its chosen X (CR 202.3e); {@code null} with neither.
     */
    private static Integer triggeringSpellManaValue(GameData gameData, StackEntry entry) {
        if (entry == null) {
            return null;
        }
        StackEntry snapshot = entry.getTriggeringSpellSnapshot();
        UUID spellCardId = entry.getTriggeringCardId() != null ? entry.getTriggeringCardId()
                : snapshot == null ? null : snapshot.getTargetableId();
        StackEntry spell = spellCardId == null ? snapshot : gameData.stack.stream()
                .filter(se -> se.getEntryType() != StackEntryType.TRIGGERED_ABILITY
                        && se.getEntryType() != StackEntryType.ACTIVATED_ABILITY
                        && se.isIdentifiedBy(spellCardId))
                .findFirst()
                .orElse(snapshot);
        return spell == null ? null : spellManaValue(gameData, spell);
    }

    private int countCreatureCardsInGraveyardFromBattlefieldThisTurn(GameData gameData,
                                                                      AmountContext ctx) {
        if (ctx.controllerId() == null) {
            return 0;
        }
        Set<UUID> tracked = DepartureHistory.creatureCardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory());
        if (tracked.isEmpty()) {
            return 0;
        }
        List<Card> graveyard = gameData.playerGraveyards.get(ctx.controllerId());
        if (graveyard == null) {
            return 0;
        }
        return (int) graveyard.stream()
                .filter(card -> !card.isToken() && tracked.contains(card.getId()))
                .count();
    }

    private int sourceCardPower(GameData gameData, AmountContext ctx) {
        Card sourceCard = ctx.sourceCard();
        if (sourceCard == null) {
            return 0;
        }
        return cardPowerFor(gameData, sourceCard, ctx.controllerId());
    }

    private boolean matchesGraveyardCountFilter(GameData gameData, Card card, CardPredicate filter,
                                                UUID ownerId, String spellName) {
        if (spellName == null || filter == null) {
            return predicateEvaluationService.matchesCardPredicate(card, filter, null, gameData, ownerId);
        }
        // Only name checks within this spell's graveyard count see the extra name. Other
        // characteristics and ordinary predicate evaluation continue to use the original card.
        return switch (filter) {
            case CardNamedPredicate named -> named.cardName().equals(card.getName())
                    || gameQueryService.getEffectiveGraveyardStaticEffects(gameData, card).stream()
                    .anyMatch(effect -> effect instanceof CountAsNamedCardForSpellEffect countAs
                            && countAs.spellName().equals(spellName)
                            && countAs.cardName().equals(named.cardName()));
            case CardAllOfPredicate all -> all.predicates().stream()
                    .allMatch(part -> matchesGraveyardCountFilter(gameData, card, part, ownerId, spellName));
            case CardAnyOfPredicate any -> any.predicates().stream()
                    .anyMatch(part -> matchesGraveyardCountFilter(gameData, card, part, ownerId, spellName));
            case CardNotPredicate not ->
                    !matchesGraveyardCountFilter(gameData, card, not.predicate(), ownerId, spellName);
            default -> predicateEvaluationService.matchesCardPredicate(card, filter, null, gameData, ownerId);
        };
    }

    private int countGraveyardsAtLeast(GameData gameData, GraveyardsAtLeast count) {
        int matches = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            long cardCount = graveyard.stream().filter(card -> !card.isToken()).count();
            if (cardCount >= count.threshold()) {
                matches++;
            }
        }
        return matches;
    }

    private int greatestPowerAmongCardsInGraveyard(
            GameData gameData, GreatestPowerAmongCardsInGraveyard amount, AmountContext ctx) {
        int greatestPower = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            for (Card card : graveyard) {
                Integer power = gameQueryService.getEffectiveCardPower(gameData, card);
                if (card.isToken()
                        || !predicateEvaluationService.matchesCardPredicate(card, amount.filter(), null, gameData, playerId)
                        || power == null) {
                    continue;
                }
                greatestPower = Math.max(greatestPower, power);
            }
        }
        return greatestPower;
    }

    private int greatestManaValueAmongCardsInGraveyard(
            GameData gameData, GreatestManaValueAmongCardsInGraveyard amount, AmountContext ctx) {
        int greatestManaValue = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            for (Card card : graveyard) {
                if (!card.isToken() && predicateEvaluationService.matchesCardPredicate(
                        card, amount.filter(), null, gameData, playerId)) {
                    greatestManaValue = Math.max(greatestManaValue, gameData.manaValueOf(card));
                }
            }
        }
        return greatestManaValue;
    }

    private int countExileCards(GameData gameData, CardsInExile count, AmountContext ctx) {
        int matches = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            for (Card card : gameData.getPlayerExiledCards(playerId)) {
                if (card.isToken()) continue;
                var exiledEntry = gameData.findExiledCard(card.getId());
                if (exiledEntry != null && exiledEntry.faceDown() && count.filter() != null) continue;
                if (predicateEvaluationService.matchesCardPredicate(card, count.filter(), null, gameData)) {
                    matches++;
                }
            }
        }
        return matches;
    }

    private int countSuspendedCards(GameData gameData, SuspendedCards count, AmountContext ctx) {
        int matches = 0;
        synchronized (gameData.exiledCards) {
            for (var exiled : gameData.exiledCards) {
                if (exiled.faceDown() || !isPlayerInScope(gameData, exiled.ownerId(), count.scope(), ctx)) {
                    continue;
                }
                if (gameData.isSuspended(exiled.card().getId())) {
                    matches++;
                }
            }
        }
        return matches;
    }

    private int countDelvedCards(GameData gameData, CardsDelved count, AmountContext ctx) {
        if (ctx.stackEntry() == null) {
            return 0;
        }
        int matches = 0;
        for (UUID cardId : ctx.stackEntry().getDelvedCardIds()) {
            var exiledCard = gameData.findExiledCard(cardId);
            if (exiledCard != null && !exiledCard.card().isToken()
                    && predicateEvaluationService.matchesCardPredicate(exiledCard.card(), count.filter(), null, gameData)) {
                matches++;
            }
        }
        return matches;
    }

    private int countForetoldCardsInExile(GameData gameData, ForetoldCardsInExile count,
                                          AmountContext ctx) {
        int matches = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            for (Card card : gameData.getPlayerExiledCards(playerId)) {
                if (!card.isToken() && gameData.foretoldCardIds.contains(card.getId())) {
                    matches++;
                }
            }
        }
        return matches;
    }

    private int countCountersOnLinkedPermanent(GameData gameData, CountersOnLinkedPermanent count) {
        Permanent linked = gameQueryService.findPermanentById(gameData, count.linkedPermanentId());
        return linked == null ? 0 : linked.getCounterCount(count.counterType());
    }

    private int countersOnSource(GameData gameData, CountersOnSource count, AmountContext ctx) {
        if (ctx.sourcePermanent() != null) {
            return count.counterType() == CounterType.ANY
                    ? ctx.sourcePermanent().getTotalCounterCount()
                    : ctx.sourcePermanent().getCounterCount(count.counterType());
        }

        PlanarObject source = sourcePlanarObject(gameData, ctx);
        if (source == null) {
            return 0;
        }
        return count.counterType() == CounterType.ANY
                ? source.getCounters().values().stream().mapToInt(Integer::intValue).sum()
                : source.getCounters().getOrDefault(count.counterType(), 0);
    }

    private PlanarObject sourcePlanarObject(GameData gameData, AmountContext ctx) {
        if (ctx.stackEntry() == null || ctx.stackEntry().getSourcePlanarObject() == null) {
            return null;
        }

        PlanarObject snapshot = ctx.stackEntry().getSourcePlanarObject();
        if (gameData.planechase == null) {
            return snapshot;
        }
        return gameData.planechase.faceUp.stream()
                .filter(object -> object.getId().equals(snapshot.getId()))
                .findFirst()
                .orElse(snapshot);
    }

    private int countCountersOnTargetPermanent(GameData gameData, CountersOnTargetPermanent count,
                                               AmountContext ctx) {
        if (ctx.targetPermanentId() == null) {
            return 0;
        }
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetPermanentId());
        if (target == null && ctx.stackEntry() != null
                && ctx.stackEntry().getResolutionResults().removedThisResolution(ctx.targetPermanentId())) {
            // A target an earlier step removed had the counters it had as it last existed on the battlefield
            // (CR 608.2h; Flay Essence's ruling).
            target = ConditionEvaluationService.lastKnownPermanent(gameData, ctx.targetPermanentId());
        }
        if (target == null) {
            return 0;
        }
        if (count.counterType() == null) {
            return target.getCounters().values().stream().mapToInt(Integer::intValue).filter(n -> n > 0).sum();
        }
        return target.getCounterCount(count.counterType());
    }

    private int distinctCountersOnSource(AmountContext ctx) {
        Permanent source = ctx.sourcePermanent();
        if (source == null && ctx.stackEntry() != null) {
            source = ctx.stackEntry().getSourcePermanentSnapshot();
        }
        return source == null
                ? 0
                : (int) source.getCounters().values().stream().filter(count -> count > 0).count();
    }

    private int countCountersOnStackEntryCard(GameData gameData, CountersOnStackEntryCard amount,
                                              AmountContext ctx) {
        if (ctx.stackEntry() != null) {
            return ctx.stackEntry().getCounterCount(amount.counterType());
        }
        if (ctx.sourceCard() == null) {
            return 0;
        }
        return gameData.stack.stream()
                .filter(entry -> entry.getCard() != null)
                .filter(entry -> entry.isIdentifiedBy(ctx.sourceCard().getId()))
                .findFirst()
                .map(entry -> entry.getCounterCount(amount.counterType()))
                .orElse(0);
    }

    private int triggeringSpellColorCount(GameData gameData, AmountContext ctx) {
        Card triggeringSpell = findTriggeringSpell(gameData, ctx);
        return triggeringSpell == null
                ? 0
                : gameQueryService.getEffectiveCardColors(gameData, triggeringSpell).size();
    }

    /**
     * What the context's source chose for the abilities the resolving entry came from: its own, or those gained with
     * the entry's ability (CR 607.5a); its own when no entry resolves (a characteristic-defining ability).
     */
    /** The number chosen for the source's abilities; 0 when none was (CR 607.5a: the undefined number adds nothing). */
    private static int chosenNumberOnSource(AmountContext ctx) {
        Integer number = ctx.sourcePermanent() == null ? null : sourceChoices(ctx).number();
        return number == null ? 0 : number;
    }

    private static ScopedChoices sourceChoices(AmountContext ctx) {
        return ctx.sourcePermanent().choicesFor(ctx.stackEntry() == null ? null : ctx.stackEntry().getGainLink());
    }

    /**
     * The triggering spell's effective colors among the colors the source chose ({@link TriggeringSpellChosenColorCount}):
     * the context's source is the live permanent, else the entry's snapshot of it (CR 608.2h).
     */
    private int triggeringSpellChosenColorCount(GameData gameData, AmountContext ctx) {
        Card triggeringSpell = findTriggeringSpell(gameData, ctx);
        if (triggeringSpell == null || ctx.sourcePermanent() == null) {
            return 0;
        }
        Set<CardColor> chosenColors = sourceChoices(ctx).colors();
        return (int) gameQueryService.getEffectiveCardColors(gameData, triggeringSpell).stream()
                .filter(chosenColors::contains)
                .count();
    }

    private int triggeringSpellColorManaSymbols(GameData gameData, AmountContext ctx,
                                                TriggeringSpellColorManaSymbols amount) {
        Card triggeringSpell = findTriggeringSpell(gameData, ctx);
        ManaCost manaCost = triggeringSpell == null ? null : gameData.manaCostOf(triggeringSpell);
        return manaCost == null ? 0 : manaCost.countColorSymbols(amount.color());
    }

    /**
     * "That many" for the triggering spell's targets (Voracious Bibliophile), or for those of its targets a filter
     * admits (Arcee, Acrobatic Coupe), counted as the ability resolves: the spell's targets while it is on the stack,
     * else the targets it had as it last existed there (the entry's triggering spell, CR 608.2h). A filtered target
     * that has left the battlefield is judged as it last existed on it.
     */
    private int triggeringSpellTargetCount(GameData gameData, AmountContext ctx,
                                           TriggeringSpellTargetCount amount) {
        if (gameData == null || ctx.stackEntry() == null) {
            return 0;
        }
        UUID triggeringCardId = ctx.stackEntry().getTriggeringCardId();
        StackEntry spellEntry = triggeringCardId == null ? null : gameData.stack.stream()
                .filter(entry -> entry.getCard() != null)
                .filter(entry -> triggeringCardId.equals(entry.getCard().getId()))
                .findFirst()
                .orElse(null);
        if (spellEntry == null) {
            spellEntry = ctx.stackEntry().getTriggeringSpellSnapshot();
        }
        if (spellEntry == null) {
            return 0;
        }
        List<UUID> targetIds = new ArrayList<>(spellEntry.getDeclaredTargetIds());
        if (amount.filter() == null) {
            return (spellEntry.getTargetId() != null ? 1 : 0)
                    + targetIds.size() + spellEntry.getTargetCardIds().size();
        }
        if (spellEntry.getTargetId() != null && spellEntry.getTargetZone() == null
                && (targetIds.isEmpty() || spellEntry.isPrimaryTargetStoredSeparately())) {
            targetIds.add(spellEntry.getTargetId());
        }
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceControllerId(ctx.controllerId());
        int count = 0;
        for (UUID targetId : targetIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
            FilterContext targetContext = filterContext;
            if (permanent == null) {
                permanent = gameData.departedPermanentSnapshots.values().stream()
                        .filter(departed -> targetId.equals(departed.getId()))
                        .findFirst()
                        .orElse(null);
                if (permanent == null) {
                    continue;
                }
                // Its controller as it last existed on the battlefield.
                targetContext = filterContext.withTriggeringPermanentId(targetId)
                        .withTriggeringPermanentControllerId(
                                gameData.departedPermanentControllerIds.get(permanent.getCard().getId()));
            }
            if (predicateEvaluationService.matchesPermanentPredicate(permanent, amount.filter(), targetContext)) {
                count++;
            }
        }
        return count;
    }

    /**
     * The number of colors of mana spent to cast the spell {@code entry}, a cast trigger, was about: the spell on the
     * stack, else the entry's snapshot of it once it has left, as it last existed there (CR 608.2h); 0 when the entry
     * records neither.
     */
    private static int triggeringSpellColorsSpent(GameData gameData, StackEntry entry) {
        StackEntry spell = triggeringSpell(gameData, entry);
        return spell == null ? 0 : spell.getColorsSpentToCast().size();
    }

    /**
     * The spell {@code entry}'s trigger event was about, by its triggering card id: the spell on the stack, else the
     * entry's snapshot of it as it last existed there (CR 608.2h); {@code null} when neither is found.
     */
    private static StackEntry triggeringSpell(GameData gameData, StackEntry entry) {
        UUID triggeringCardId = entry.getTriggeringCardId();
        return gameData.stack.stream()
                .filter(stackEntry -> stackEntry.getEntryType() != StackEntryType.TRIGGERED_ABILITY
                        && stackEntry.getEntryType() != StackEntryType.ACTIVATED_ABILITY)
                .filter(stackEntry -> stackEntry.isIdentifiedBy(triggeringCardId))
                .findFirst()
                .orElse(entry.getTriggeringSpellSnapshot());
    }

    /**
     * The triggering spell's card as effects see it: the spell while it is on the stack (a face-down spell only its
     * face-down characteristics, colorless with no mana cost, CR 708.4), else as its caster's spells cast this turn
     * recorded it, which records a face-down spell by those same characteristics; {@code null} when neither is found.
     */
    private Card findTriggeringSpell(GameData gameData, AmountContext ctx) {
        if (gameData == null || ctx.stackEntry() == null || ctx.stackEntry().getTriggeringCardId() == null) {
            return null;
        }
        UUID triggeringCardId = ctx.stackEntry().getTriggeringCardId();
        return gameData.stack.stream()
                .filter(entry -> entry.getCard() != null)
                .filter(entry -> triggeringCardId.equals(entry.getCard().getId()))
                .findFirst()
                .map(entry -> CastingPermissionService.spellAsEffectsSeeIt(entry).getCard())
                .orElseGet(() -> gameData.orderedPlayerIds.stream()
                        .flatMap(playerId -> gameData.getSpellsCastThisTurn(playerId).stream())
                        .filter(card -> triggeringCardId.equals(card.getId()))
                        .findFirst()
                        .orElse(null));
    }

    private int countColorManaSymbolsInRevealedCards(
            GameData gameData, ColorManaSymbolsInRevealedCards amount, AmountContext ctx) {
        if (ctx.stackEntry() == null) return 0;
        int symbols = 0;
        for (MovedCard shown : ctx.stackEntry().getResolutionResults().outcome(StepKind.REVEAL).movedCards()) {
            Card card = gameQueryService.findCardById(gameData, shown.cardId());
            ManaCost cost = card == null ? null : gameData.manaCostOf(card);
            if (cost != null) {
                symbols += cost.countColorSymbols(amount.color());
            }
        }
        return symbols;
    }

    private int countHandCards(GameData gameData, CardsInHand count, AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            List<Card> hand = gameData.playerHands.get(playerId);
            if (hand != null) {
                total += hand.size();
            }
        }
        return total;
    }

    private int countPlayersWithCardsInHandAtMost(GameData gameData,
            PlayersWithCardsInHandAtMost count, AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (isPlayerInScope(gameData, playerId, count.scope(), ctx)
                    && gameData.playerHands.getOrDefault(playerId, List.of()).size() <= count.threshold()) {
                total++;
            }
        }
        return total;
    }

    private int countMatchingHandCards(GameData gameData, MatchingCardsInHand count, AmountContext ctx) {
        UUID sourceCardId = ctx.sourcePermanent() != null ? ctx.sourcePermanent().getCard().getId() : null;
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            List<Card> hand = gameData.playerHands.get(playerId);
            if (hand == null) continue;
            for (Card card : hand) {
                if (predicateEvaluationService.matchesCardPredicate(card, count.predicate(), sourceCardId, gameData, playerId)) {
                    total++;
                }
            }
        }
        return total;
    }

    private int countLibraryCards(GameData gameData, CardsInLibrary count, AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            List<Card> deck = gameData.playerDecks.get(playerId);
            if (deck != null) {
                total += deck.size();
            }
        }
        return total;
    }

    private int countMatchingLibraryCards(GameData gameData, MatchingCardsInLibrary count, AmountContext ctx) {
        UUID sourceCardId = ctx.sourcePermanent() != null ? ctx.sourcePermanent().getCard().getId() : null;
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            List<Card> deck = gameData.playerDecks.get(playerId);
            if (deck == null) continue;
            for (Card card : deck) {
                if (predicateEvaluationService.matchesCardPredicate(card, count.predicate(), sourceCardId, gameData, playerId)) {
                    total++;
                }
            }
        }
        return total;
    }

    private boolean controlsAllNamed(GameData gameData, FixedIfControlsAllNamed amount, AmountContext ctx) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return false;
        for (String requiredName : amount.requiredNames()) {
            boolean found = battlefield.stream()
                    .anyMatch(permanent -> requiredName.equals(permanent.getCard().getName()));
            if (!found) return false;
        }
        return true;
    }

    private boolean targetMatches(GameData gameData, FixedIfTargetMatches amount, AmountContext ctx) {
        if (ctx.targetPermanentId() == null) return false;
        Permanent target = gameQueryService.findPermanentById(gameData, ctx.targetPermanentId());
        return target != null
                && predicateEvaluationService.matchesPermanentPredicate(gameData, target, amount.filter());
    }

    private boolean allTargetsControlledByController(GameData gameData,
                                                      FixedIfAllTargetsControlledByController amount,
                                                      AmountContext ctx) {
        if (ctx.targetIds() == null || ctx.targetIds().size() != 2) return false;
        for (UUID targetId : ctx.targetIds()) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null || !gameQueryService.isCreature(gameData, target)
                    || !ctx.controllerId().equals(gameQueryService.findPermanentController(gameData, targetId))) {
                return false;
            }
        }
        return true;
    }

    private boolean controlsMoreCreaturesThanEachOtherPlayer(GameData gameData, AmountContext ctx) {
        int controllerCreatures = countCreaturesControlledBy(gameData, ctx.controllerId());
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            if (countCreaturesControlledBy(gameData, playerId) >= controllerCreatures) {
                return false;
            }
        }
        return true;
    }

    private boolean targetPlayerControlsMoreLands(GameData gameData, AmountContext ctx) {
        UUID targetId = targetPlayerId(gameData, ctx);
        if (targetId == null || ctx.controllerId() == null) {
            return false;
        }
        return countLandsControlledBy(gameData, targetId) > countLandsControlledBy(gameData, ctx.controllerId());
    }

    private int countLandsControlledBy(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return 0;
        int count = 0;
        for (Permanent permanent : battlefield) {
            if (gameQueryService.isLand(gameData, permanent)) {
                count++;
            }
        }
        return count;
    }

    private int countCreaturesControlledBy(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) return 0;
        int count = 0;
            for (Permanent permanent : battlefield) {
                if (gameQueryService.isCreature(gameData, permanent)) {
                    count += CreatureCountSupport.creatureCount(gameData, permanent, gameQueryService);
            }
        }
        return count;
    }

    private int totalToughnessOfControlledCreatures(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;
        int total = 0;
        for (Permanent permanent : battlefield) {
            if (gameQueryService.isCreature(gameData, permanent)) {
                // Anthems count in both branches. Static evaluation goes through the
                // recursion-safe accessor, which reads the layered toughness except for a
                // creature whose own static bonus is currently being assembled — the one case
                // where the amount would recurse back into the number it is computing.
                total += GameQueryService.isStaticEvaluationActive()
                        ? gameQueryService.toughnessForStaticFilter(permanent)
                        : gameQueryService.getEffectiveToughness(gameData, permanent);
            }
        }
        return total;
    }

    private int totalPowerOfControlledCreatures(
            GameData gameData, TotalPowerOfControlledCreatures amount, AmountContext ctx) {
        if (amount.declaredAttackersOnly()) {
            if (ctx.stackEntry() == null) return 0;
            return ctx.stackEntry().getAttackingPermanentSnapshots().stream()
                    .filter(attacker -> amount.filter() == null
                            || predicateEvaluationService.matchesPermanentPredicate(attacker, amount.filter(),
                            FilterContext.empty().withSourceControllerId(ctx.controllerId())))
                    .mapToInt(attacker -> {
                        Permanent current = gameQueryService.findPermanentById(gameData, attacker.getId());
                        return current == null ? attacker.getLastKnownPower()
                                : gameQueryService.getEffectivePower(gameData, current);
                    }).sum();
        }
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;
        FilterContext filterContext = null;
        if (amount.filter() != null) {
            filterContext = (GameQueryService.isStaticEvaluationActive()
                    ? FilterContext.empty()
                    : FilterContext.of(gameData))
                    .withSourceControllerId(ctx.controllerId())
                    .withSourceCardId(ctx.sourceCard() == null ? null : ctx.sourceCard().getId())
                    .withSourcePermanentSnapshot(ctx.sourcePermanent())
                    .withSourcePermanentId(ctx.sourcePermanent() == null
                            ? null : ctx.sourcePermanent().getId());
        }
        int total = 0;
        for (Permanent permanent : battlefield) {
            if (gameQueryService.isCreature(gameData, permanent)
                    && (amount.filter() == null
                    || predicateEvaluationService.matchesPermanentPredicate(
                    permanent, amount.filter(), filterContext))) {
                total += GameQueryService.isStaticEvaluationActive()
                        ? gameQueryService.powerForStaticFilter(permanent)
                        : gameQueryService.getEffectivePower(gameData, permanent);
            }
        }
        return total;
    }

    private int greatestPowerAmongControlled(
            GameData gameData, GreatestPowerAmongControlled amount, AmountContext ctx) {
        if (amount.declaredAttackersOnly()) {
            if (ctx.stackEntry() == null) return 0;
            java.util.OptionalInt greatest = ctx.stackEntry().getAttackingPermanentSnapshots().stream()
                    .filter(attacker -> amount.filter() == null || predicateEvaluationService.matchesPermanentPredicate(
                            attacker, amount.filter(), FilterContext.empty().withSourceControllerId(ctx.controllerId())))
                    .mapToInt(attacker -> {
                        Permanent current = gameQueryService.findPermanentById(gameData, attacker.getId());
                        return current == null ? attacker.getLastKnownPower()
                                : gameQueryService.getEffectivePower(gameData, current);
                    }).max();
            return greatest.isEmpty() ? 0 : amount.floorAtZero() ? Math.max(0, greatest.getAsInt()) : greatest.getAsInt();
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        FilterContext filterContext = null;
        if (amount.filter() != null) {
            filterContext = (GameQueryService.isStaticEvaluationActive()
                    ? FilterContext.empty()
                    : FilterContext.of(gameData))
                    .withSourceControllerId(ctx.controllerId())
                    .withSourceCardId(ctx.sourceCard() == null ? null : ctx.sourceCard().getId())
                    .withSourcePermanentSnapshot(ctx.sourcePermanent())
                    .withSourcePermanentId(ctx.sourcePermanent() == null
                            ? null : ctx.sourcePermanent().getId());
        }
        int greatestPower = amount.floorAtZero() ? 0 : Integer.MIN_VALUE;
        boolean foundCreature = false;
        if (battlefield != null) {
            for (Permanent permanent : battlefield) {
                if (!gameQueryService.isCreature(gameData, permanent)
                        || (amount.filter() != null
                        && !predicateEvaluationService.matchesPermanentPredicate(
                        permanent, amount.filter(), filterContext))) {
                    continue;
                }
                foundCreature = true;
                int power = gameQueryService.getEffectivePower(gameData, permanent);
                if (power > greatestPower) {
                    greatestPower = power;
                }
            }
        }
        return foundCreature ? greatestPower : 0;
    }

    private int greatestToughnessAmongControlled(
            GameData gameData, GreatestToughnessAmongControlled amount, AmountContext ctx) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        FilterContext filterContext = null;
        if (amount.filter() != null) {
            filterContext = (GameQueryService.isStaticEvaluationActive()
                    ? FilterContext.empty()
                    : FilterContext.of(gameData))
                    .withSourceControllerId(ctx.controllerId())
                    .withSourceCardId(ctx.sourceCard() == null ? null : ctx.sourceCard().getId())
                    .withSourcePermanentSnapshot(ctx.sourcePermanent())
                    .withSourcePermanentId(ctx.sourcePermanent() == null
                            ? null : ctx.sourcePermanent().getId());
        }
        int greatestToughness = 0;
        if (battlefield != null) {
            for (Permanent permanent : battlefield) {
                if (!gameQueryService.isCreature(gameData, permanent)
                        || (amount.filter() != null
                        && !predicateEvaluationService.matchesPermanentPredicate(
                        permanent, amount.filter(), filterContext))) {
                    continue;
                }
                int toughness = gameQueryService.getEffectiveToughness(gameData, permanent);
                if (toughness > greatestToughness) {
                    greatestToughness = toughness;
                }
            }
        }
        return greatestToughness;
    }

    private int greatestCreatureCountAmongPlayers(GameData gameData) {
        int greatest = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;

            int creatureCount = 0;
            for (Permanent permanent : battlefield) {
                if (gameQueryService.isCreature(gameData, permanent)) {
                    creatureCount += CreatureCountSupport.creatureCount(gameData, permanent, gameQueryService);
                }
            }
            greatest = Math.max(greatest, creatureCount);
        }
        return greatest;
    }

    private int greatestPermanentCountAmongOpponents(
            GameData gameData, GreatestPermanentCountAmongOpponents amount, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;

        boolean staticEvaluation = GameQueryService.isStaticEvaluationActive();
        FilterContext filterContext = (staticEvaluation
                ? FilterContext.empty()
                : FilterContext.of(gameData))
                .withSourceControllerId(ctx.controllerId())
                .withSourceCardId(ctx.sourceCard() == null ? null : ctx.sourceCard().getId())
                .withSourcePermanentSnapshot(ctx.sourcePermanent())
                .withSourcePermanentId(ctx.sourcePermanent() == null ? null : ctx.sourcePermanent().getId());

        int greatest = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            int count = 0;
            for (Permanent permanent : gameData.playerBattlefields.getOrDefault(playerId, List.of())) {
                boolean matches = staticEvaluation
                        ? predicateEvaluationService.matchesStaticFilter(
                        permanent, amount.filter(), filterContext)
                        : predicateEvaluationService.matchesPermanentPredicate(
                        permanent, amount.filter(), filterContext);
                if (matches) count++;
            }
            greatest = Math.max(greatest, count);
        }
        return greatest;
    }

    private int greatestCreatureTypeCountAmongControlled(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;

        Map<CardSubtype, Integer> counts = new EnumMap<>(CardSubtype.class);
        int greatest = 0;
        for (Permanent permanent : battlefield) {
            if (!gameQueryService.isCreature(gameData, permanent)) {
                continue;
            }

            if (gameQueryService.hasKeyword(gameData, permanent, Keyword.CHANGELING)) {
                for (CardSubtype subtype : CardSubtype.values()) {
                    if (gameQueryService.isCreatureSubtype(subtype)) {
                        greatest = Math.max(greatest, counts.merge(subtype, 1, Integer::sum));
                    }
                }
            } else {
                for (CardSubtype subtype : gameQueryService.effectiveCreatureSubtypes(gameData, permanent)) {
                    greatest = Math.max(greatest, counts.merge(subtype, 1, Integer::sum));
                }
            }
        }
        return greatest;
    }

    private int partySize(GameData gameData, AmountContext ctx) {
        return partySize(gameData, ctx.controllerId(), gameQueryService);
    }

    static int partySize(GameData gameData, UUID controllerId, GameQueryService gameQueryService) {
        if (controllerId == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
        if (battlefield == null) return 0;

        List<Set<CardSubtype>> creatureTypes = new ArrayList<>();
        for (Permanent permanent : battlefield) {
            // Party can define power in layer 7. Read the already applied type and
            // ability layers instead of recursively assembling that power again.
            var state = LayerSystemService.activeStateFor(permanent.getId());
            if (!(state != null ? state.getCardTypes().contains(CardType.CREATURE)
                    : gameQueryService.isCreature(gameData, permanent))) {
                continue;
            }
            Set<CardSubtype> types = new HashSet<>(state != null ? state.getSubtypes()
                    : gameQueryService.effectiveCreatureSubtypes(gameData, permanent));
            if (state != null ? state.getKeywords().contains(Keyword.CHANGELING)
                    : gameQueryService.hasKeyword(gameData, permanent, Keyword.CHANGELING)) {
                types.addAll(PARTY_ROLES);
            }
            creatureTypes.add(types);
        }
        boolean partyIsEveryCreature = battlefield.stream()
                .anyMatch(permanent -> permanent.getCard().getStaticEffects().stream()
                        .anyMatch(PartyAlwaysFullEffect.class::isInstance));
        if (partyIsEveryCreature) {
            return creatureTypes.size();
        }
        return maximumPartySize(creatureTypes, 0, new HashSet<>());
    }

    private static int maximumPartySize(List<Set<CardSubtype>> creatureTypes, int roleIndex,
                                        Set<Integer> usedCreatureIndices) {
        if (roleIndex == PARTY_ROLES.size()) {
            return 0;
        }

        int maximum = maximumPartySize(creatureTypes, roleIndex + 1, usedCreatureIndices);
        CardSubtype role = PARTY_ROLES.get(roleIndex);
        for (int creatureIndex = 0; creatureIndex < creatureTypes.size(); creatureIndex++) {
            if (usedCreatureIndices.contains(creatureIndex)
                    || !creatureTypes.get(creatureIndex).contains(role)) {
                continue;
            }
            usedCreatureIndices.add(creatureIndex);
            maximum = Math.max(maximum,
                    1 + maximumPartySize(creatureTypes, roleIndex + 1, usedCreatureIndices));
            usedCreatureIndices.remove(creatureIndex);
        }
        return maximum;
    }

    private int greatestManaValueAmongControlled(
            GameData gameData, GreatestManaValueAmongControlled amount, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return 0;
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceControllerId(ctx.controllerId());
        int greatest = 0;
        for (Permanent permanent : battlefield) {
            if (amount.excludeSource() && ctx.sourcePermanent() != null
                    && permanent.getId().equals(ctx.sourcePermanent().getId())) {
                continue;
            }
            boolean matches = GameQueryService.isStaticEvaluationActive()
                    ? predicateEvaluationService.matchesStaticFilter(permanent, amount.filter(), filterContext)
                    : predicateEvaluationService.matchesPermanentPredicate(permanent, amount.filter(), filterContext);
            if (!matches) {
                continue;
            }
            // A face-down permanent's is 0 (CR 708.2), a transformed one's its front face's (CR 712.6d), a melded one's
            // its front faces' combined (CR 202.3c).
            greatest = Math.max(greatest, gameQueryService.getPermanentManaValue(gameData, permanent));
        }
        return greatest;
    }

    private int greatestManaValueAmongAttachedEquipment(GameData gameData, AmountContext ctx) {
        if (ctx.sourcePermanent() == null) return 0;

        UUID sourcePermanentId = ctx.sourcePermanent().getId();
        int greatest = 0;
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent permanent : battlefield) {
                if (!sourcePermanentId.equals(permanent.getAttachedTo())
                        || permanent.isFaceDown()
                        || !gameQueryService.hasEffectiveSubtype(gameData, permanent, CardSubtype.EQUIPMENT)) {
                    continue;
                }
                greatest = Math.max(greatest, gameQueryService.getPermanentManaValue(gameData, permanent));
            }
        }
        return greatest;
    }

    private int greatestManaValueAmongOwnedCommanders(GameData gameData, AmountContext ctx, boolean anyZone) {
        if (ctx.controllerId() == null) return 0;

        Set<UUID> commanderIds = gameData.playerCommanders
                .getOrDefault(ctx.controllerId(), List.of())
                .stream()
                .map(Card::getId)
                .collect(Collectors.toSet());
        if (commanderIds.isEmpty()) return 0;

        int greatest = 0;
        for (Card card : gameData.playerCommandZones.values().stream()
                .flatMap(List::stream)
                .filter(card -> commanderIds.contains(card.getId()))
                .toList()) {
            greatest = Math.max(greatest, gameData.manaValueOf(card));
        }
        if (anyZone) {
            for (Map<UUID, List<Card>> zone : List.of(gameData.playerHands, gameData.playerDecks,
                    gameData.playerGraveyards)) {
                for (List<Card> cards : zone.values()) {
                    for (Card card : cards) {
                        if (commanderIds.contains(card.getId())) {
                            greatest = Math.max(greatest, gameData.manaValueOf(card));
                        }
                    }
                }
            }
            for (UUID playerId : gameData.orderedPlayerIds) {
                for (Card card : gameData.getPlayerExiledCards(playerId)) {
                    if (commanderIds.contains(card.getId())) {
                        greatest = Math.max(greatest, gameData.manaValueOf(card));
                    }
                }
            }
        }
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent permanent : battlefield) {
                if (commanderIds.contains(permanent.getOriginalCard().getId())) {
                    greatest = Math.max(greatest, gameQueryService.getPermanentManaValue(gameData, permanent));
                }
            }
        }
        return greatest;
    }

    private int countAttachmentsOnSource(GameData gameData, AttachmentsOnSource amount, AmountContext ctx) {
        if (ctx.sourcePermanent() == null) return 0;
        UUID sourceId = ctx.sourcePermanent().getId();
        if (gameQueryService.findPermanentById(gameData, sourceId) == null
                && ctx.sourcePermanent().getLastKnownAuraCount() != null) {
            return (amount.countAuras() ? ctx.sourcePermanent().getLastKnownAuraCount() : 0)
                    + (amount.countEquipment() ? ctx.sourcePermanent().getLastKnownEquipmentCount() : 0);
        }
        final int[] count = {0};
        gameData.forEachPermanent((playerId, permanent) -> {
            if (permanent.isAttached() && permanent.getAttachedTo().equals(sourceId)) {
                boolean isAura = permanent.getCard().getSubtypes().contains(CardSubtype.AURA);
                boolean isEquipment = permanent.getCard().getSubtypes().contains(CardSubtype.EQUIPMENT);
                if ((amount.countAuras() && isAura) || (amount.countEquipment() && isEquipment)) {
                    count[0]++;
                }
            }
        });
        return count[0];
    }

    private int countCreaturesBlockingSource(GameData gameData, AmountContext ctx, boolean useTarget) {
        UUID watchedId = useTarget ? ctx.targetPermanentId()
                : ctx.sourcePermanent() == null ? null : ctx.sourcePermanent().getId();
        if (watchedId == null) return 0;
        final int[] count = {0};
        gameData.forEachPermanent((playerId, permanent) -> {
            if (permanent.isBlocking() && permanent.getBlockingTargetIds().contains(watchedId)) {
                count[0]++;
            }
        });
        return count[0];
    }

    private int countCreaturesBlockedBySource(GameData gameData, AmountContext ctx) {
        Permanent source = ctx.sourcePermanent();
        if (source == null) return 0;
        return (int) source.getBlockingTargetIds().stream()
                .map(attackerId -> gameQueryService.findPermanentById(gameData, attackerId))
                .filter(attacker -> attacker != null && attacker.isAttacking())
                .count();
    }

    private int countCreatureDeathsThisTurn(GameData gameData, CreatureDeathsThisTurn count, AmountContext ctx) {
        TurnHistory history = gameData.turnHistory();
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += DepartureHistory.countCreatureDeathsUnder(history, playerId, card -> true);
        }
        return total;
    }

    /**
     * How many creatures were put into the graveyard of the ability's controller from the battlefield this turn,
     * whoever controlled them: those they own (CR 404.2), counted by the departures that put them there.
     */
    private int countCreaturesPutIntoOwnGraveyardThisTurn(GameData gameData, AmountContext ctx, boolean nontokenOnly) {
        if (ctx.controllerId() == null) {
            return 0;
        }
        return (int) DepartureHistory.creatureDeaths(gameData.turnHistory())
                .filter(death -> ctx.controllerId().equals(death.ownerId()))
                .filter(death -> !nontokenOnly || !DepartureHistory.wasToken(death))
                .count();
    }

    private int countCreaturesAttackedThisTurn(GameData gameData,
                                                CreaturesAttackedThisTurn count,
                                                AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            // Counts distinct creatures: one that attacked twice this turn is still one creature attacked with.
            total += AttackHistory.creaturesAttackedWith(gameData.turnHistory(), playerId).size();
        }
        return total;
    }

    private int countNontokenCreatureDeathsThisTurn(GameData gameData,
                                                     NontokenCreatureDeathsThisTurn count,
                                                     AmountContext ctx) {
        TurnHistory history = gameData.turnHistory();
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += DepartureHistory.countNontokenCreatureDeathsUnder(history, playerId);
        }
        return total;
    }

    private int countCreatureSubtypeDeathsThisTurn(GameData gameData,
                                                    CreatureSubtypeDeathsThisTurn count,
                                                    AmountContext ctx) {
        TurnHistory history = gameData.turnHistory();
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += DepartureHistory.countCreatureDeathsUnder(history, playerId,
                    card -> card.getSubtypes().contains(count.subtype()));
        }
        return total;
    }

    private int sumCreatureSubtypeDeathPowerThisTurn(GameData gameData,
                                                     CreatureSubtypeDeathPowerThisTurn sum,
                                                     AmountContext ctx) {
        TurnHistory history = gameData.turnHistory();
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, sum.scope(), ctx)) continue;
            for (var death : DepartureHistory.creatureDeathsUnder(history, playerId).toList()) {
                if (DepartureHistory.lastKnownCard(death).getSubtypes().contains(sum.subtype())) {
                    total = SaturatingMath.add(total, DepartureHistory.lastKnownPower(death));
                }
            }
        }
        return total;
    }

    private int countCreaturesExiledThisTurn(GameData gameData,
                                             CreaturesExiledThisTurn count,
                                             AmountContext ctx) {
        TurnHistory history = gameData.turnHistory();
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += DepartureHistory.countCreaturesExiledUnder(history, playerId);
        }
        return total;
    }

    private int countColorsAmongControlledPermanents(
            GameData gameData, ColorsAmongControlledPermanents count, AmountContext ctx) {
        return colorsAmongControlledPermanents(gameData, count, ctx).size();
    }

    private int countColorsAmongControlledPermanentsAndSpellsCastThisTurn(
            GameData gameData, AmountContext ctx) {
        Set<CardColor> colors = colorsAmongControlledPermanents(
                gameData, new ColorsAmongControlledPermanents(), ctx);
        if (gameData == null || ctx.controllerId() == null) return colors.size();
        for (Card spell : gameData.getSpellsCastThisTurn(ctx.controllerId())) {
            colors.addAll(gameQueryService.getEffectiveCardColors(gameData, spell));
        }
        return colors.size();
    }

    private Set<CardColor> colorsAmongControlledPermanents(
            GameData gameData, ColorsAmongControlledPermanents count, AmountContext ctx) {
        if (gameData == null || ctx.controllerId() == null) return EnumSet.noneOf(CardColor.class);
        List<Permanent> battlefield = gameData.playerBattlefields.get(ctx.controllerId());
        if (battlefield == null) return EnumSet.noneOf(CardColor.class);

        boolean staticEvaluation = GameQueryService.isStaticEvaluationActive();
        boolean filterNeedsBoard = staticEvaluation
                && count.filter() != null
                && predicateEvaluationService.requiresGameDataForStaticFilter(count.filter());
        FilterContext filterContext = staticEvaluation && !filterNeedsBoard
                ? FilterContext.empty()
                : FilterContext.of(gameData);
        filterContext = filterContext.withSourceControllerId(ctx.controllerId());
        if (ctx.sourcePermanent() != null) {
            filterContext = filterContext
                    .withSourceCardId(ctx.sourcePermanent().getCard().getId())
                    .withSourcePermanentSnapshot(ctx.sourcePermanent());
        }

        Set<CardColor> colors = EnumSet.noneOf(CardColor.class);
        for (Permanent permanent : battlefield) {
            if (count.filter() != null) {
                boolean matches = filterNeedsBoard
                        ? predicateEvaluationService.matchesStaticFilter(permanent, count.filter(), filterContext)
                        : predicateEvaluationService.matchesPermanentPredicate(permanent, count.filter(), filterContext);
                if (!matches) continue;
            }
            colors.addAll(staticEvaluation
                    ? gameQueryService.colorsForStaticEvaluation(gameData, permanent)
                    : gameQueryService.getEffectiveColors(gameData, permanent));
        }
        return colors;
    }

    private int countCreaturesEnteredBattlefieldThisTurn(
            GameData gameData, CreaturesEnteredBattlefieldThisTurn count, AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += EntryHistory.cardsEnteredUnder(gameData.turnHistory(), playerId)
                    .stream()
                    .filter(card -> card.hasType(CardType.CREATURE))
                    .mapToInt(ignored -> 1)
                    .sum();
        }
        return total;
    }

    private int countCreaturesLeftBattlefieldThisTurn(
            GameData gameData, CreaturesLeftBattlefieldThisTurn count, AmountContext ctx) {
        TurnHistory history = gameData.turnHistory();
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += (int) DepartureHistory.departuresUnder(history, playerId)
                    .filter(DepartureHistory::wasCreature).count();
        }
        return total;
    }

    private int countPermanentsEnteredBattlefieldThisTurn(
            GameData gameData, PermanentsEnteredBattlefieldThisTurn count, AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += (int) EntryHistory.cardsEnteredUnder(gameData.turnHistory(), playerId)
                    .stream()
                    .filter(card -> !count.stillOnBattlefield()
                            || gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                            .anyMatch(permanent -> permanent.getCard().getId().equals(card.getId())))
                    .filter(card -> predicateEvaluationService.matchesCardPredicate(card, count.filter(), null, gameData))
                    .count();
        }
        return total;
    }

    private int countPermanentsSacrificedThisTurn(
            GameData gameData, PermanentsSacrificedThisTurn count, AmountContext ctx) {
        TurnHistory history = gameData.turnHistory();
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += (int) SacrificeHistory.sacrificesBy(history, playerId)
                    .filter(departure -> !count.excludeCurrentCastSacrifices()
                            || !gameData.currentCastSacrificedPermanentIds().contains(departure.card().getId())
                            && !gameData.currentCastSacrificedPermanentIds().contains(
                                    SacrificeHistory.lastKnownCard(departure).getId()))
                    .map(SacrificeHistory::lastKnownCard)
                    .filter(card -> count.filter() == null
                            || predicateEvaluationService.matchesCardPredicate(card, count.filter(), null, gameData))
                    .count();
        }
        return total;
    }

    private int countLifeLostThisTurn(GameData gameData, LifeLostThisTurn count, AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += LifeHistory.lifeLost(gameData.turnHistory(), playerId);
        }
        return total;
    }

    private int countSpellsCastThisTurn(GameData gameData, SpellsCastThisTurn count, AmountContext ctx) {
        int total = 0;
        UUID sourceCardId = ctx.sourcePermanent() != null ? ctx.sourcePermanent().getCard().getId()
                : ctx.stackEntry() != null ? ctx.stackEntry().getCard().getId() : null;
        UUID resolvingCardId = ctx.stackEntry() != null && ctx.stackEntry().getCard() != null
                ? ctx.stackEntry().getCard().getId() : null;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            List<Card> spells = new ArrayList<>(gameData.getSpellsCastThisTurn(playerId));
            // A card cast, returned to hand and cast again is a different spell each time, so only the
            // latest casting is the spell the source came from ("another spell" still counts the earlier one).
            int sourceSpellIndex = sourceCardId == null ? -1
                    : lastIndexOfCard(spells, sourceCardId);
            for (int i = 0; i < spells.size(); i++) {
                Card spell = spells.get(i);
                if (count.excludeResolvingSpell() && resolvingCardId != null
                        && resolvingCardId.equals(spell.getId())) {
                    continue;
                }
                if (count.filter() == null
                        || predicateEvaluationService.matchesCardPredicate(
                        spell, count.filter(), i == sourceSpellIndex ? sourceCardId : null, gameData, playerId)) {
                    total++;
                }
            }
        }
        return total;
    }

    /**
     * The matching spells cast this turn before the triggering spell: those ahead of the place the stack entry kept for
     * it as the ability triggered, among its caster's spells this turn, or with {@code anyPlayer} among every player's.
     */
    private int countSpellsCastBeforeTriggeringSpell(GameData gameData, SpellsCastBeforeTriggeringSpellThisTurn count,
                                                     AmountContext ctx) {
        StackEntry entry = ctx.stackEntry();
        StackEntry spell = entry == null ? null : entry.getTriggeringSpellSnapshot();
        if (count.anyPlayer()) {
            return spell == null ? 0 : countSpellsCastByAnyPlayerBefore(gameData, count.filter(),
                    entry.getTriggeringSpellTurnCastIndex());
        }
        if (spell == null || spell.getControllerId() == null || entry.getTriggeringSpellCastIndex() < 0) {
            return 0;
        }
        UUID casterId = spell.getControllerId();
        List<Card> spells = new ArrayList<>(gameData.getSpellsCastThisTurn(casterId));
        int before = Math.min(entry.getTriggeringSpellCastIndex(), spells.size());
        int total = 0;
        for (Card earlier : spells.subList(0, before)) {
            if (count.filter() == null
                    || predicateEvaluationService.matchesCardPredicate(earlier, count.filter(), null, gameData,
                    casterId)) {
                total++;
            }
        }
        return total;
    }

    /**
     * The different mana values among the controller's other spells cast (with the X they had on the stack) and lands
     * played this turn; "other" is the entry's triggering spell, else the resolving entry's card.
     */
    private int countDistinctManaValuesAmongOtherSpellsAndLandsPlayed(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) {
            return 0;
        }
        StackEntry entry = ctx.stackEntry();
        UUID excludedId = entry == null ? null
                : entry.getTriggeringCardId() != null ? entry.getTriggeringCardId()
                : entry.getCard() == null ? null : entry.getCard().getId();
        Set<Integer> manaValues = new HashSet<>();
        for (Card spell : gameData.getSpellsCastThisTurn(ctx.controllerId())) {
            if (!spell.getId().equals(excludedId)) {
                manaValues.add(gameData.getSpellCastStackManaValue(spell));
            }
        }
        for (Card land : gameData.landCardsPlayedThisTurn(ctx.controllerId())) {
            manaValues.add(gameData.manaValueOf(land));
        }
        return manaValues.size();
    }

    /** The matching spells ahead of {@code turnCastIndex} in the turn's cast order across every player. */
    private int countSpellsCastByAnyPlayerBefore(GameData gameData, CardPredicate filter, int turnCastIndex) {
        List<UUID> order = gameData.getSpellCastOrderThisTurn();
        int before = Math.min(turnCastIndex, order.size());
        if (before <= 0) {
            return 0;
        }
        if (filter == null) {
            return before;
        }
        Map<UUID, Card> spellsById = new HashMap<>();
        Map<UUID, UUID> castersById = new HashMap<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            for (Card cast : gameData.getSpellsCastThisTurn(playerId)) {
                spellsById.put(cast.getId(), cast);
                castersById.put(cast.getId(), playerId);
            }
        }
        int total = 0;
        for (UUID cardId : order.subList(0, before)) {
            Card earlier = spellsById.get(cardId);
            if (earlier != null && predicateEvaluationService.matchesCardPredicate(
                    earlier, filter, null, gameData, castersById.get(cardId))) {
                total++;
            }
        }
        return total;
    }

    private static int lastIndexOfCard(List<Card> spells, UUID cardId) {
        for (int i = spells.size() - 1; i >= 0; i--) {
            if (cardId.equals(spells.get(i).getId())) {
                return i;
            }
        }
        return -1;
    }

    private int countSpellsCastSinceBeginningOfLastTurn(
            GameData gameData, SpellsCastSinceBeginningOfLastTurn count, AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += (int) gameData.getSpellsCastLastTurn(playerId).stream()
                    .filter(spell -> count.filter() == null
                            || predicateEvaluationService.matchesCardPredicate(
                            spell, count.filter(), null, gameData, playerId))
                    .count();
            total += (int) gameData.getSpellsCastThisTurn(playerId).stream()
                    .filter(spell -> count.filter() == null
                            || predicateEvaluationService.matchesCardPredicate(
                            spell, count.filter(), null, gameData, playerId))
                    .count();
        }
        return total;
    }

    private int countSpellsCastFromOutsideHandThisTurn(GameData gameData,
                                                       SpellsCastFromOutsideHandThisTurn count,
                                                       AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (isPlayerInScope(gameData, playerId, count.scope(), ctx)) {
                total += gameData.getSpellsCastFromOutsideHandThisTurnCount(playerId);
            }
        }
        return total;
    }

    private int totalManaValueOfOtherSpellsCastThisTurn(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) {
            return 0;
        }

        int total = gameData.getSpellsCastThisTurn(ctx.controllerId()).stream()
                .mapToInt(gameData::getSpellCastStackManaValue)
                .sum();
        StackEntry resolvingEntry = ctx.stackEntry();
        if (resolvingEntry != null && resolvingEntry.getCard() != null) {
            UUID resolvingCardId = resolvingEntry.getCard().getId();
            boolean resolvingSpellWasCast = gameData.getSpellsCastThisTurn(ctx.controllerId()).stream()
                    .anyMatch(spell -> resolvingCardId.equals(spell.getId()));
            if (resolvingSpellWasCast) {
                total -= gameData.manaValueOf(resolvingEntry.getCard());
            }
        }
        return Math.max(0, total);
    }

    private int countCreaturesThatCrewedSourceThisTurn(GameData gameData, AmountContext ctx) {
        if (gameData == null || ctx.sourcePermanent() == null) {
            return 0;
        }
        return CrewHistory.creaturesThatCrewed(gameData.turnHistory(), ctx.sourcePermanent().getId()).size();
    }

    private int countLifeGainedThisTurn(GameData gameData, LifeGainedThisTurn count, AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += gameData.getLifeGainedThisTurn(playerId);
        }
        return total;
    }

    private int countCardsDrawnThisTurn(GameData gameData, CardsDrawnThisTurn count, AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += LibraryHistory.cardsDrawn(gameData.turnHistory(), playerId);
        }
        return total;
    }

    private int opponentsControllingReturnedPermanents(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null || ctx.stackEntry() == null) return 0;
        Set<UUID> returnedPermanentIds = ctx.stackEntry().getReturnedPermanentIds();
        Map<UUID, UUID> removedPermanentControllers = ctx.stackEntry().getRemovedPermanentControllers();
        if (returnedPermanentIds.isEmpty() && removedPermanentControllers.isEmpty()) return 0;
        int qualifyingOpponents = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(ctx.controllerId())
                    && (gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                            .anyMatch(permanent -> returnedPermanentIds.contains(permanent.getId()))
                    || removedPermanentControllers.containsValue(playerId))) {
                qualifyingOpponents++;
            }
        }
        return qualifyingOpponents;
    }

    private int opponentsWithAtLeastCardsDrawnThisTurn(
            GameData gameData, OpponentsWithAtLeastCardsDrawnThisTurn count, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int qualifyingOpponents = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(ctx.controllerId())
                    && LibraryHistory.cardsDrawn(gameData.turnHistory(), playerId) >= count.minimum()) {
                qualifyingOpponents++;
            }
        }
        return qualifyingOpponents;
    }

    private int opponentsWithAtLeastLandsEnteredBattlefieldThisTurn(
            GameData gameData, OpponentsWithAtLeastLandsEnteredBattlefieldThisTurn count,
            AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int qualifyingOpponents = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            long landsEntered = EntryHistory.cardsEnteredUnder(gameData.turnHistory(), playerId).stream()
                    .filter(card -> card.hasType(CardType.LAND))
                    .count();
            if (landsEntered >= count.minimum()) {
                qualifyingOpponents++;
            }
        }
        return qualifyingOpponents;
    }
    private int greatestManaValueAmongSpellsCastThisTurn(
            GameData gameData, GreatestManaValueAmongSpellsCastThisTurn amount, AmountContext ctx) {
        int greatestManaValue = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            for (Card spell : gameData.getSpellsCastThisTurn(playerId)) {
                if (predicateEvaluationService.matchesCardPredicate(
                        spell, amount.filter(), spell.getId(), gameData, playerId)) {
                    greatestManaValue = Math.max(greatestManaValue, gameData.getSpellManaValueWhenCast(spell));
                }
            }
        }
        return greatestManaValue;
    }

    private int countCommanderCastsFromCommandZoneThisGame(GameData gameData,
                                                            CommanderCastsFromCommandZoneThisGame count,
                                                            AmountContext ctx) {
        if (count.triggeringCommanderOnly()) {
            UUID commanderId = ctx.stackEntry() == null ? null : ctx.stackEntry().getTriggeringCardId();
            return commanderId == null ? 0 : gameData.commanderTaxByCardId.getOrDefault(commanderId, 0) / 2;
        }
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, count.scope(), ctx)) continue;
            total += gameData.commanderCastsFromCommandZoneThisGame.getOrDefault(playerId, 0);
        }
        return total;
    }

    /**
     * Highest life total among the controller's opponents (Malignus). Returns 0 while the controller
     * is unknown — that happens transiently for a CDA evaluated while the source is still entering
     * the battlefield.
     */
    private int highestOpponentLifeTotal(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        Integer highest = null;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            int life = gameData.playerLifeTotals.getOrDefault(playerId, 0);
            highest = highest == null ? life : Math.max(highest, life);
        }
        return highest == null ? 0 : highest;
    }

    private int greatestOpponentHandSize(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int greatest = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            greatest = Math.max(greatest, gameData.playerHands.getOrDefault(playerId, List.of()).size());
        }
        return greatest;
    }

    private int greatestOpponentCardsDrawnThisTurn(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int greatest = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            greatest = Math.max(greatest, LibraryHistory.cardsDrawn(gameData.turnHistory(), playerId));
        }
        return greatest;
    }

    private int targetGroupCount(TargetGroupCount amount, AmountContext ctx) {
        return ctx.stackEntry() == null
                ? 0
                : ctx.stackEntry().targetsForGroup(amount.groupIndex()).size();
    }

    private int totalPowerOfTargetGroup(GameData gameData, TotalPowerOfTargetGroup amount,
                                        AmountContext ctx) {
        if (ctx.stackEntry() == null) {
            return 0;
        }
        int total = 0;
        for (UUID targetId : ctx.stackEntry().targetsForGroup(amount.groupIndex())) {
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target != null && gameQueryService.isCreature(gameData, target)) {
                total += gameQueryService.getEffectivePower(gameData, target);
            }
        }
        return total;
    }

    private int opponentsWithMoreCardsInHandThanController(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int controllerHandSize = gameData.playerHands.getOrDefault(ctx.controllerId(), List.of()).size();
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            if (gameData.playerHands.getOrDefault(playerId, List.of()).size() > controllerHandSize) {
                count++;
            }
        }
        return count;
    }

    private int opponentsWithAtLeastTwoMoreLandsThanController(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int controllerLandCount = countLandsControlledBy(gameData, ctx.controllerId());
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(ctx.controllerId())
                    && countLandsControlledBy(gameData, playerId) >= controllerLandCount + 2) {
                count++;
            }
        }
        return count;
    }

    private int opponentsWithLifeAtMost(GameData gameData, OpponentsWithLifeAtMost amount,
                                        AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(ctx.controllerId())
                    && gameData.getLife(playerId) <= (amount.belowHalfStartingLife()
                    ? (gameData.startingLife() - 1) / 2 : amount.threshold())) {
                count++;
            }
        }
        return count;
    }

    private int opponentsWithLessLifeThanController(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int controllerLife = gameData.getLife(ctx.controllerId());
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(ctx.controllerId()) && gameData.getLife(playerId) < controllerLife) {
                count++;
            }
        }
        return count;
    }

    private int opponentsWithMoreLandsThanController(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int controllerLandCount = countLandsControlledBy(gameData, ctx.controllerId());
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(ctx.controllerId())
                    && countLandsControlledBy(gameData, playerId) > controllerLandCount) {
                count++;
            }
        }
        return count;
    }

    private int opponentsWithCreaturePowerAtLeast(GameData gameData,
                                                   OpponentsWithCreaturePowerAtLeast amount,
                                                   AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            boolean qualifies = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                    .anyMatch(permanent -> gameQueryService.isCreature(gameData, permanent)
                            && gameQueryService.getEffectivePower(gameData, permanent) >= amount.minPower());
            if (qualifies) count++;
        }
        return count;
    }

    private int opponentsWithMoreCreaturesThanController(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int controllerCreatureCount = countCreaturesControlledBy(gameData, ctx.controllerId());
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(ctx.controllerId())
                    && countCreaturesControlledBy(gameData, playerId) > controllerCreatureCount) {
                count++;
            }
        }
        return count;
    }

    private int opponentsWithFewerCreaturesThanController(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int controllerCreatureCount = countCreaturesControlledBy(gameData, ctx.controllerId());
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(ctx.controllerId())
                    && countCreaturesControlledBy(gameData, playerId) < controllerCreatureCount) {
                count++;
            }
        }
        return count;
    }

    private int opponentsWhoLostLifeThisTurn(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int count = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(ctx.controllerId())
                    && LifeHistory.lifeLost(gameData.turnHistory(), playerId) > 0) {
                count++;
            }
        }
        return count;
    }

    private int opponentsDealtCombatDamageThisTurn(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        Set<UUID> damagedPlayers = DamageHistory.playersDealtDamage(gameData.turnHistory(), DamageHistory.combat()
                .and(DamageHistory.byPermanent()));
        return (int) damagedPlayers.stream()
                .filter(gameData.orderedPlayerIds::contains)
                .filter(playerId -> !playerId.equals(ctx.controllerId()))
                .count();
    }

    private int opponentsDealtCombatDamageBySourceNameOrSubtypeThisTurn(
            GameData gameData, OpponentsDealtCombatDamageBySourceNameOrSubtypeThisTurn amount,
            AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        UUID abilitySourceId = ctx.sourcePermanent() == null ? null : ctx.sourcePermanent().getId();
        // The named source must be the ability's own object: a creature that was blinked and returned is a new
        // object, so its earlier combat damage is not dealt by it. Changelings have every creature type, so they
        // match any subtype.
        Set<UUID> damagedPlayers = DamageHistory.playersDealtDamage(gameData.turnHistory(), DamageHistory.combat()
                .and(DamageHistory.byPermanent())
                .and(damage -> amount.sourceName() != null && amount.sourceName().equals(damage.source().name())
                        && damage.dealtBy(abilitySourceId)
                        || amount.sourceSubtype() != null
                        && DamageHistory.bySubtype(amount.sourceSubtype()).test(damage)));
        return (int) damagedPlayers.stream()
                .filter(gameData.orderedPlayerIds::contains)
                .filter(playerId -> !playerId.equals(ctx.controllerId()))
                .count();
    }

    private int opponentsAttackedThisTurn(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        Set<UUID> attackedPlayers = AttackHistory.attacksBy(gameData.turnHistory(), ctx.controllerId())
                .filter(AttackHistory.Attack::attackedPlayer)
                .map(AttackHistory.Attack::targetId)
                .collect(java.util.stream.Collectors.toSet());
        return (int) attackedPlayers.stream()
                .filter(gameData.orderedPlayerIds::contains)
                .filter(playerId -> !playerId.equals(ctx.controllerId()))
                .count();
    }

    private int countPoisonCounters(GameData gameData, PoisonCounters poison, AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (isPlayerInScope(gameData, playerId, poison.scope(), ctx)) {
                total += gameData.playerPoisonCounters.getOrDefault(playerId, 0);
            }
        }
        return total;
    }

    /**
     * A count read off the permanent the amount is read against, as it is now (see {@link SourceCharacteristicCount}):
     * its layered state while a layer pass is assembling it (a static boost reading the creature it boosts), else its
     * effective characteristics.
     */
    private int sourceCharacteristicCount(GameData gameData, SourceCharacteristicCount count, AmountContext ctx) {
        Permanent source = ctx.sourcePermanent();
        if (source == null && ctx.stackEntry() != null) {
            source = ctx.stackEntry().getSourcePermanentSnapshot();
        }
        if (source == null) {
            return 0;
        }
        CharacteristicState layered = LayerSystemService.activeStateFor(source.getId());
        return switch (count.characteristic()) {
            case COLORS -> layered != null ? layered.getColors().size()
                    : gameQueryService.getEffectiveColors(gameData, source).size();
            case CREATURE_TYPES -> creatureTypeCount(gameData, source, layered);
            case MANA_SYMBOLS -> {
                // A face-down permanent has no mana cost (CR 708.2a).
                ManaCost cost = source.isFaceDown() ? null
                        : gameData.manaCostOf(source.getCard(), source.getOriginalCard().getId());
                yield cost == null ? 0 : cost.countColorSymbols(count.manaColor());
            }
            case BUSHIDO -> bushidoValue(gameData, source, ctx);
        };
    }

    private int creatureTypeCount(GameData gameData, Permanent permanent, CharacteristicState layered) {
        boolean changeling = layered != null ? layered.hasKeyword(Keyword.CHANGELING)
                : gameQueryService.hasKeyword(gameData, permanent, Keyword.CHANGELING);
        Set<CardSubtype> subtypes = changeling ? EnumSet.allOf(CardSubtype.class)
                : layered != null ? Set.copyOf(layered.getSubtypes()) : gameQueryService.getEffectiveSubtypes(gameData, permanent);
        return (int) subtypes.stream().filter(gameQueryService::isCreatureSubtype).count();
    }

    /**
     * The total N of the permanent's bushido abilities (CR 702.45a), printed or granted; a permanent that lost its
     * printed abilities has none to count.
     */
    private int bushidoValue(GameData gameData, Permanent permanent, AmountContext ctx) {
        if (gameQueryService.hasLostPrintedAbilities(gameData, permanent)) {
            return 0;
        }
        List<CardEffect> effects = new ArrayList<>(WatchedAbilities.rawEffects(
                WatchedAbilities.printed(permanent.getCard(), Triggers.blocks(), Zone.BATTLEFIELD)));
        effects.addAll(WatchedAbilities.rawEffects(
                WatchedAbilities.grantedByEffects(gameData, permanent, Triggers.blocks())));
        AmountContext bushidoContext = AmountContext.forStaticEffect(permanent, gameData.findControllerOf(permanent));
        return effects.stream()
                .filter(BushidoEffect.class::isInstance)
                .map(BushidoEffect.class::cast)
                .mapToInt(e -> evaluate(gameData, e.amount(), bushidoContext))
                .sum();
    }

    private int opponentsControllingPermanentMatching(GameData gameData,
                                                      OpponentsControllingPermanentMatching amount,
                                                      AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int qualifyingOpponents = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            boolean controlsMatch = gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                    .anyMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                            permanent, amount.filter(), FilterContext.empty().withSourceControllerId(playerId)));
            if (controlsMatch) {
                qualifyingOpponents++;
            }
        }
        return qualifyingOpponents;
    }

    private int opponentsWithAtLeastPoisonCounters(
            GameData gameData, OpponentsWithAtLeastPoisonCounters count, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int qualifyingOpponents = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!playerId.equals(ctx.controllerId())
                    && gameData.playerPoisonCounters.getOrDefault(playerId, 0) >= count.minimum()) {
                qualifyingOpponents++;
            }
        }
        return qualifyingOpponents;
    }

    /**
     * Number of creatures the source devoured (CR 702.82) that had the given subtype. A devoured
     * Changeling counts as every creature type, so it matches any subtype. Reads the intrinsic card
     * subtypes/keywords snapshotted at devour time (see {@code Permanent.recordDevouredCreature}).
     */
    private int countDevouredCreaturesOfSubtype(AmountContext ctx, CardSubtype subtype) {
        if (ctx.sourcePermanent() == null) return 0;
        return (int) ctx.sourcePermanent().getDevouredCreatures().stream()
                .filter(card -> card.getSubtypes().contains(subtype)
                        || card.hasKeyword(Keyword.CHANGELING))
                .count();
    }

    private int countLandsMatchingImprintedName(GameData gameData, AmountContext ctx) {
        if (ctx.sourcePermanent() == null) return 0;
        Card imprinted = gameData.getImprintedCard(ctx.sourcePermanent().getCard());
        if (imprinted == null || gameData.findExiledCard(imprinted.getId()) == null) return 0;
        String imprintedName = imprinted.getName();
        final int[] count = {0};
        gameData.forEachPermanent((playerId, permanent) -> {
            if (permanent.getCard().hasType(CardType.LAND)
                    && imprintedName.equals(permanent.getCard().getName())) {
                count[0]++;
            }
        });
        return count[0];
    }

    /**
     * The card whose abilities read "cards exiled with this" for {@code ctx}: the resolving entry's card (an ability
     * keeps its source's abilities from when it was put on the stack, CR 113.7a), else the source permanent's current
     * card (a static or mana ability), else the source card. Only cards exiled under its copy effect count
     * (CR 607.1, 707.7).
     */
    private static Card exileReadingCard(AmountContext ctx) {
        if (ctx.stackEntry() != null && ctx.stackEntry().getCard() != null) {
            return ctx.stackEntry().getCard();
        }
        return ctx.sourcePermanent() != null ? ctx.sourcePermanent().getCard() : ctx.sourceCard();
    }

    private int totalPTOfCardsExiledWithSource(GameData gameData, AmountContext ctx, boolean power) {
        if (ctx.sourcePermanent() == null) return 0;
        int total = 0;
        for (Card exiled : gameData.getCardsExiledWith(ctx.sourcePermanent().getId(), exileReadingCard(ctx))) {
            Integer value = power ? gameQueryService.getEffectiveCardPower(gameData, exiled)
                    : gameQueryService.getEffectiveCardToughness(gameData, exiled);
            if (value != null) {
                total += value;
            }
        }
        return total;
    }

    private int totalManaValueOfCardsExiledWithSource(GameData gameData, AmountContext ctx) {
        if (ctx.sourcePermanent() == null) return 0;
        return gameData.getCardsExiledWith(ctx.sourcePermanent().getId(), exileReadingCard(ctx)).stream()
                .mapToInt(gameData::manaValueOf)
                .sum();
    }

    private int totalManaValueOfCardsOwnedInExile(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        return gameData.exiledCards.stream()
                .filter(entry -> ctx.controllerId().equals(entry.ownerId()))
                .filter(entry -> !entry.faceDown() && !entry.card().isToken())
                .mapToInt(entry -> gameData.manaValueOf(entry.card()))
                .sum();
    }

    private int totalManaValueOfCardsInGraveyard(GameData gameData,
                                                  TotalManaValueOfCardsInGraveyard amount,
                                                  AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (!isPlayerInScope(gameData, playerId, amount.scope(), ctx)) continue;
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard == null) continue;
            for (Card card : graveyard) {
                if (!card.isToken() && predicateEvaluationService.matchesCardPredicate(
                        card, amount.filter(), null, gameData, playerId)) {
                    total += gameData.manaValueOf(card);
                }
            }
        }
        return total;
    }

    private int colorsAmongCardsExiledWithSource(GameData gameData, AmountContext ctx) {
        if (ctx.sourcePermanent() == null) return 0;
        return (int) gameData.getCardsExiledWith(ctx.sourcePermanent().getId(), exileReadingCard(ctx)).stream()
                .flatMap(card -> gameQueryService.getEffectiveCardColors(gameData, card).stream())
                .distinct()
                .count();
    }

    private int countCreatureCardsExiledWithSource(GameData gameData, AmountContext ctx) {
        if (ctx.sourcePermanent() == null) return 0;
        return (int) gameData.getCardsExiledWith(ctx.sourcePermanent().getId(), exileReadingCard(ctx)).stream()
                .filter(card -> !card.isToken())
                .filter(card -> card.hasType(CardType.CREATURE))
                .count();
    }

    private int countCardsExiledWithSource(GameData gameData, CardsExiledWithSource count,
                                           AmountContext ctx) {
        UUID sourceId = ctx.sourcePermanent() != null
                ? ctx.sourcePermanent().getId()
                : ctx.sourceCard() == null ? null : ctx.sourceCard().getId();
        if (sourceId == null) return 0;

        List<Card> exiledCards = gameData.getCardsExiledWith(sourceId, exileReadingCard(ctx));
        // Delve cards are tracked by the physical card ID until the creature spell resolves into
        // a permanent. Entry replacement effects evaluate before that link is transferred.
        if (exiledCards.isEmpty() && ctx.sourcePermanent() != null && ctx.sourceCard() != null
                && !ctx.sourcePermanent().getId().equals(ctx.sourceCard().getId())) {
            exiledCards = gameData.getCardsExiledByPermanent(ctx.sourceCard().getId());
        }
        if (count.filter() == null) return exiledCards.size();
        return (int) exiledCards.stream()
                .filter(card -> predicateEvaluationService.matchesCardPredicate(
                        card, count.filter(), null, gameData, ctx.controllerId()))
                .count();
    }

    private int greatestManaValueAmongCardsExiledWithSource(GameData gameData, AmountContext ctx) {
        if (ctx.sourcePermanent() == null) return 0;
        List<java.util.UUID> thisWayCardIds = ctx.targetCardIds();
        return gameData.getCardsExiledWith(ctx.sourcePermanent().getId(), exileReadingCard(ctx)).stream()
                .filter(card -> thisWayCardIds == null || thisWayCardIds.isEmpty()
                        || thisWayCardIds.contains(card.getId()))
                .mapToInt(gameData::manaValueOf)
                .max()
                .orElse(0);
    }

    private int imprintedCardManaValue(GameData gameData, AmountContext ctx) {
        if (ctx.sourcePermanent() == null) return 0;
        if (ctx.stackEntry() != null && ctx.stackEntry().getExiledCostCardSnapshot() != null) {
            return gameData.manaValueOf(ctx.stackEntry().getExiledCostCardSnapshot());
        }
        Card imprinted = gameData.getImprintedCard(ctx.sourcePermanent().getCard());
        if (imprinted == null || gameData.findExiledCard(imprinted.getId()) == null) return 0;
        return gameData.manaValueOf(imprinted);
    }

    /**
     * Sums the characteristic over every exiled creature card linked to the source (CR 607.3): several imprint
     * triggers (Panharmonicon) can each exile one.
     */
    private int imprintedCreaturePT(GameData gameData, AmountContext ctx, boolean power) {
        if (ctx.sourcePermanent() == null) return 0;
        List<Card> imprintedCards = new ArrayList<>(gameData.getCardsExiledWith(ctx.sourcePermanent().getId(), exileReadingCard(ctx)));
        Card imprinted = gameData.getImprintedCard(ctx.sourcePermanent().getCard());
        if (imprinted != null && imprintedCards.stream().noneMatch(card -> card.getId().equals(imprinted.getId()))) {
            imprintedCards.add(imprinted);
        }
        int total = 0;
        for (Card card : imprintedCards) {
            if (gameData.findExiledCard(card.getId()) == null || !card.hasType(CardType.CREATURE)) {
                continue;
            }
            Integer value = power ? gameQueryService.getEffectiveCardPower(gameData, card)
                    : gameQueryService.getEffectiveCardToughness(gameData, card);
            total += value == null ? 0 : value;
        }
        return total;
    }

    private int damageDealtToOpponentsThisTurn(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            total += DamageHistory.sum(gameData.turnHistory(), DamageHistory.toPlayer(playerId));
        }
        return total;
    }

    private int countPlayersWithCardsInHandAtLeast(GameData gameData,
            PlayersWithCardsInHandAtLeast count, AmountContext ctx) {
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (isPlayerInScope(gameData, playerId, count.scope(), ctx)
                    && gameData.playerHands.getOrDefault(playerId, List.of()).size() >= count.threshold()) {
                total++;
            }
        }
        return total;
    }

    private int greatestDamageDealtBySourceThisTurn(GameData gameData, UUID controllerId) {
        // A source counts unless it dealt its damage only under other players' control.
        Set<UUID> controlledByController = controllerId == null ? Set.of()
                : DamageHistory.sources(gameData.turnHistory(), DamageHistory.byController(controllerId));
        Set<UUID> controlledByOthers = controllerId == null ? Set.of()
                : DamageHistory.sources(gameData.turnHistory(), damage -> damage.source().controllerId() != null
                        && !controllerId.equals(damage.source().controllerId()));
        return DamageHistory.greatestDamageBySourceToOneRecipient(gameData.turnHistory(),
                damage -> !controlledByOthers.contains(damage.source().id())
                        || controlledByController.contains(damage.source().id()));
    }

    private int damageDealtToSourcePermanentBySourceNameThisTurn(GameData gameData, AmountContext ctx,
                                                                  String sourceName) {
        Permanent source = ctx.sourcePermanent();
        if (source == null || sourceName == null) return 0;
        return DamageHistory.sum(gameData.turnHistory(), DamageHistory.toPermanent(source.getId())
                .and(damage -> !damage.dealtBy(source.getId()) && sourceName.equals(damage.source().name())));
    }

    private int damageDealtByTargetPlayerSorceryThisTurn(GameData gameData, AmountContext ctx) {
        UUID targetPlayerId = ctx.targetPermanentId();
        if (targetPlayerId == null || !gameData.playerIds.contains(targetPlayerId)) {
            return 0;
        }
        UUID sorceryId = ctx.chosenPermanentId();
        return sorceryId == null ? 0 : DamageHistory.sum(gameData.turnHistory(), DamageHistory.by(sorceryId)
                .and(damage -> damage.source().permanentId() == null && !damage.source().spellCopy()
                        && damage.source().entryType() == StackEntryType.SORCERY_SPELL));
    }

    private int noncombatDamageDealtToOpponentsThisTurn(GameData gameData, AmountContext ctx) {
        if (ctx.controllerId() == null) return 0;
        int total = 0;
        for (UUID playerId : gameData.orderedPlayerIds) {
            if (playerId.equals(ctx.controllerId())) continue;
            total += DamageHistory.sum(gameData.turnHistory(), DamageHistory.noncombat()
                    .and(DamageHistory.toPlayer(playerId)));
        }
        return total;
    }

    private boolean isPlayerInScope(GameData gameData, UUID playerId, CountScope scope, AmountContext ctx) {
        return switch (scope) {
            case CONTROLLER -> playerId.equals(ctx.controllerId());
            case OPPONENTS -> !playerId.equals(ctx.controllerId());
            case ANY_PLAYER -> true;
            case CHOSEN_PLAYER -> ctx.sourcePermanent() != null
                    && playerId.equals(sourceChoices(ctx).player());
            // The target channel carries the target player's id for player-targeting effects.
            case TARGET_PLAYER -> playerId.equals(targetPlayerId(gameData, ctx));
            case TARGET_PLAYERS -> targetPlayerIds(ctx).contains(playerId);
            case DEFENDING_PLAYER -> playerId.equals(defendingPlayerId(gameData, ctx));
            case ATTACHED_CONTROLLER -> playerId.equals(attachedControllerId(gameData, ctx));
            case ACTIVE_PLAYER -> playerId.equals(gameData.activePlayerId);
            case SOURCE_CONTROLLER -> ctx.sourcePermanent() != null
                    && playerId.equals(gameData.findControllerOf(ctx.sourcePermanent()));
            case FACING_PLAYER -> ctx.stackEntry() != null
                    && playerId.equals(ctx.stackEntry().getFacingPlayerId());
        };
    }

    /**
     * The controller of the permanent the source Aura/Equipment is attached to, or {@code null}
     * when the source is missing or unattached. See {@link CountScope#ATTACHED_CONTROLLER}.
     */
    private UUID attachedControllerId(GameData gameData, AmountContext ctx) {
        Permanent source = ctx.sourcePermanent();
        if (source != null && !source.isAttached() && ctx.stackEntry() != null
                && ctx.stackEntry().getTriggeringPermanentControllerId() != null
                && source.getLastAttachedTo() != null
                && source.getLastAttachedTo().equals(ctx.stackEntry().getTriggeringPermanentId())) {
            // The Aura already fell off its creature (the creature left in response to the Aura's own
            // trigger): use the creature's controller as last known when the trigger was put on the stack.
            return ctx.stackEntry().getTriggeringPermanentControllerId();
        }
        if (source == null || !source.isAttached()) {
            return null;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, source.getAttachedTo());
        if (controllerId == null && ctx.stackEntry() != null
                && source.getAttachedTo().equals(ctx.stackEntry().getTriggeringPermanentId())) {
            // The attached permanent left the battlefield: use its controller as last known when the
            // trigger was put on the stack (CR 608.2h).
            return ctx.stackEntry().getTriggeringPermanentControllerId();
        }
        return controllerId;
    }

    /** The players among the entry's targets (its single target when it has no target list). See {@link CountScope#TARGET_PLAYERS}. */
    private static List<UUID> targetPlayerIds(AmountContext ctx) {
        if (ctx.targetIds() != null && !ctx.targetIds().isEmpty()) {
            return ctx.targetIds();
        }
        return ctx.targetPermanentId() == null ? List.of() : List.of(ctx.targetPermanentId());
    }

    /**
     * The player named by the target channel: the targeted player itself, or, when the target is a permanent (a
     * targeted planeswalker), that permanent's controller; a targeted permanent an earlier step of the resolution
     * removed is read as it last existed, its last-known controller (CR 608.2h: "you gain 1 life for each creature card
     * in its controller's hand" after "destroy target creature"). Models the "that player or that planeswalker's
     * controller" wordings (Goblin Lyre) with the same scope that plain "target player" effects use.
     */
    private UUID targetPlayerId(GameData gameData, AmountContext ctx) {
        UUID targetId = ctx.targetPermanentId();
        if (targetId == null || gameData.playerIds.contains(targetId)) {
            return targetId;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, targetId);
        if (controllerId == null && ctx.stackEntry() != null) {
            return ctx.stackEntry().getRemovedPermanentControllers().get(targetId);
        }
        return controllerId;
    }

    /**
     * The player the source permanent is attacking (its attack target when that is a player,
     * otherwise the controller of the attacked planeswalker), or {@code null} when the source is
     * not attacking or has no attack target. See {@link CountScope#DEFENDING_PLAYER}. The defender a stack entry
     * captured is that of the attack it is about; an amount read against another attacking permanent (each creature a
     * boost names, "for each creature that player controls") reads the player that permanent attacks.
     */
    private UUID defendingPlayerId(GameData gameData, AmountContext ctx) {
        Permanent readAgainst = ctx.sourcePermanent();
        if (readAgainst != null && ctx.stackEntry() != null
                && !readAgainst.getId().equals(ctx.stackEntry().getSourcePermanentId())
                && readAgainst.isAttacking() && readAgainst.getAttackTarget() != null) {
            UUID attackTarget = readAgainst.getAttackTarget();
            return gameData.orderedPlayerIds.contains(attackTarget) ? attackTarget
                    : gameQueryService.findPermanentController(gameData, attackTarget);
        }
        if (ctx.stackEntry() != null && ctx.stackEntry().getDefendingPlayerId() != null) {
            return ctx.stackEntry().getDefendingPlayerId();
        }
        if (ctx.stackEntry() != null && ctx.stackEntry().getAttackedTargetId() != null) {
            UUID attackedTarget = ctx.stackEntry().getAttackedTargetId();
            return gameData.playerIds.contains(attackedTarget) ? attackedTarget
                    : gameQueryService.findPermanentController(gameData, attackedTarget);
        }
        Permanent source = ctx.sourcePermanent();
        if (source != null) {
            if (!source.isAttacking() || source.getAttackTarget() == null) {
                return null;
            }
            UUID attackTarget = source.getAttackTarget();
            if (gameData.orderedPlayerIds.contains(attackTarget)) {
                return attackTarget;
            }
            // Attacking a planeswalker: the defending player is that planeswalker's controller.
            return gameQueryService.findPermanentController(gameData, attackTarget);
        }

        // A resolving spell has no source permanent. In the two-player combat model, the
        // defending player is the opponent of the active (attacking) player.
        if (gameData.currentStep == null || !gameData.currentStep.isCombatPhase()
                || gameData.activePlayerId == null || gameData.orderedPlayerIds.size() != 2) {
            return null;
        }
        return gameQueryService.getOpponentId(gameData, gameData.activePlayerId);
    }
    /**
     * "This creature's toughness": a source still on the battlefield that is not a creature has no toughness
     * (Phenax, God of Deception stopped being a creature), so it reads as 0. A source that has left the
     * battlefield uses its last-known toughness.
     */
    private int sourceToughness(GameData gameData, AmountContext ctx, boolean allowNegative) {
        Permanent source = ctx.sourcePermanent();
        if (source == null) {
            return 0;
        }
        if (gameQueryService.findPermanentById(gameData, source.getId()) == null) {
            return floor(source.getLastKnownToughness() != null
                    ? source.getLastKnownToughness()
                    : gameQueryService.getEffectiveToughness(gameData, source), allowNegative);
        }
        if (!gameQueryService.isCreature(gameData, source)) {
            return 0;
        }
        return floor(gameQueryService.getEffectiveToughness(gameData, source), allowNegative);
    }
}
