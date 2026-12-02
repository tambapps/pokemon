package com.tambapps.pokemon.champions.engine

import com.tambapps.pokemon.AbilityName
import com.tambapps.pokemon.ItemName
import com.tambapps.pokemon.MoveName
import com.tambapps.pokemon.Nature
import com.tambapps.pokemon.PokeStats
import com.tambapps.pokemon.PokemonName
import com.tambapps.pokemon.champions.data.ChampionsDex
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The abilities of the natdex data that aren't in Champions yet (e.g. Gorilla Tactics), cross-validated like
 * [DamageCalculatorCrossValidationTest]: every expected value was produced by tools/oracle.js running the real
 * NCP-VGC-Damage-Calculator, for the scenario of the same name in tools/scenarios.json.
 */
class AbilitiesCrossValidationTest {

  // stat points in the source's order: HP, Atk, Def, SpA, SpD, Spe
  private fun sp(hp: Int, attack: Int, defense: Int, specialAttack: Int, specialDefense: Int, speed: Int) =
    PokeStats(hp = hp, attack = attack, defense = defense, specialAttack = specialAttack, specialDefense = specialDefense, speed = speed)

  /** [hpFraction]: its current HP, a fraction of its max HP rounded like the oracle's curHpFraction */
  private fun mon(
    species: String,
    ability: String,
    nature: Nature,
    statPoints: PokeStats,
    item: String? = null,
    status: Status = Status.HEALTHY,
    abilityIsActive: Boolean = false,
    hpFraction: Double? = null,
  ): BattlePokemon {
    val pokemon = BattlePokemon(
      species = ChampionsDex.species(PokemonName(species)),
      ability = AbilityName(ability),
      nature = nature,
      statPoints = statPoints,
      item = item?.let(::ItemName),
      status = status,
      abilityIsActive = abilityIsActive,
    )
    return if (hpFraction == null) pokemon else pokemon.copy(currentHp = (pokemon.maxHp * hpFraction).roundToInt())
  }

  private fun assertCalc(
    expectedRolls: List<Int>,
    expectedDescription: String,
    expectedKoChance: String,
    attacker: BattlePokemon,
    defender: BattlePokemon,
    move: String,
    field: Battlefield = Battlefield(),
  ) {
    val moveUse = MoveUse(ChampionsDex.move(MoveName(move)))
    val result = DamageCalculator.calculateSingleHit(attacker, defender, moveUse, field)
    assertEquals(expectedRolls, result.rolls)
    assertEquals(expectedDescription, result.description)
    assertEquals(expectedKoChance, DamageCalculator.calculateMove(attacker, defender, moveUse, field).koChance.text)
  }

  @Test
  fun slowStart() = assertCalc(
    listOf(25, 27, 27, 27, 27, 27, 28, 28, 28, 28, 28, 30, 30, 30, 30, 31),
    "20+ Atk Slow Start Regigigas Body Slam vs. 20 HP  / 20+ Def Toxapex",
    "possible 5HKO",
    mon("Regigigas", "Slow Start", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10), abilityIsActive = true),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Body Slam",
  )

  @Test
  fun slowStartOff() = assertCalc(
    listOf(51, 51, 51, 52, 52, 54, 54, 54, 55, 55, 57, 57, 57, 58, 58, 60),
    "20+ Atk Regigigas Body Slam vs. 20 HP  / 20+ Def Toxapex",
    "guaranteed 3HKO",
    mon("Regigigas", "Slow Start", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Body Slam",
  )

  @Test
  fun slowStartDefender() = assertCalc(
    listOf(102, 104, 106, 106, 108, 108, 110, 112, 112, 114, 114, 116, 118, 118, 120, 122),
    "20+ Atk Garchomp Close Combat vs. 20 HP  / 20+ Def Regigigas",
    "99.61% chance to 2HKO",
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Regigigas", "Slow Start", Nature.BOLD, sp(20, 0, 20, 0, 16, 6), abilityIsActive = true),
    "Close Combat",
  )

  @Test
  fun defeatist() = assertCalc(
    listOf(27, 27, 28, 28, 28, 28, 30, 30, 30, 30, 30, 31, 31, 31, 31, 33),
    "20+ Atk Defeatist Archeops Stone Edge vs. 20 HP  / 20+ Def Toxapex",
    "possible 5HKO",
    mon("Archeops", "Defeatist", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10), hpFraction = 0.5),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Stone Edge",
  )

  @Test
  fun flowerGift() = assertCalc(
    listOf(30, 30, 30, 31, 31, 31, 31, 33, 33, 33, 33, 34, 34, 34, 34, 36),
    "20+ Atk Flower Gift Cherrim Petal Blizzard vs. 20 HP  / 20+ Def Toxapex in Sun",
    "guaranteed 5HKO",
    mon("Cherrim", "Flower Gift", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Petal Blizzard",
    Battlefield(weather = Weather.SUN),
  )

  @Test
  fun flowerGiftDefender() = assertCalc(
    listOf(58, 58, 60, 60, 60, 61, 61, 63, 63, 64, 64, 66, 66, 67, 67, 69),
    "20+ SpA Gardevoir Moonblast vs. 20 HP  / 16 SpD Flower Gift Cherrim in Sun",
    "guaranteed 3HKO",
    mon("Gardevoir", "Telepathy", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Cherrim", "Flower Gift", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Moonblast",
    Battlefield(weather = Weather.SUN),
  )

  @Test
  fun dragonsMaw() = assertCalc(
    listOf(51, 51, 51, 52, 52, 54, 54, 54, 55, 55, 57, 57, 57, 58, 58, 60),
    "20+ Atk Dragon's Maw Regidrago Dragon Claw vs. 20 HP  / 20+ Def Toxapex",
    "guaranteed 3HKO",
    mon("Regidrago", "Dragon's Maw", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Dragon Claw",
  )

  @Test
  fun steelworker() = assertCalc(
    listOf(69, 70, 71, 72, 72, 73, 74, 75, 76, 77, 77, 78, 79, 80, 81, 82),
    "20+ Atk Steelworker Dhelmise Iron Head vs. 20 HP  / 8 Def Garchomp",
    "guaranteed 3HKO",
    mon("Dhelmise", "Steelworker", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    "Iron Head",
  )

  @Test
  fun gorillaTactics() = assertCalc(
    listOf(468, 472, 480, 480, 484, 492, 496, 504, 508, 516, 520, 528, 532, 540, 544, 552),
    "20+ Atk Gorilla Tactics Darmanitan-Galar Icicle Crash vs. 20 HP  / 8 Def Garchomp",
    "guaranteed OHKO",
    mon("Darmanitan-Galar", "Gorilla Tactics", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    "Icicle Crash",
  )

  @Test
  fun rockyPayload() = assertCalc(
    listOf(23, 24, 24, 24, 24, 25, 25, 25, 26, 26, 26, 26, 27, 27, 27, 28),
    "20+ Atk Rocky Payload Bombirdier Rock Slide vs. 20 HP  / 20+ Def Toxapex",
    "possible 6HKO",
    mon("Bombirdier", "Rocky Payload", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Rock Slide",
  )

  @Test
  fun transistor() = assertCalc(
    listOf(116, 116, 120, 120, 120, 122, 122, 126, 126, 128, 128, 132, 132, 134, 134, 138),
    "20+ SpA Transistor Regieleki Thunderbolt vs. 20 HP  / 16 SpD Toxapex",
    "guaranteed 2HKO",
    mon("Regieleki", "Transistor", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Thunderbolt",
  )

  @Test
  fun orichalcumPulse() = assertCalc(
    listOf(42, 42, 42, 43, 43, 44, 45, 45, 45, 46, 46, 47, 48, 48, 48, 49),
    "20+ Atk Orichalcum Pulse Koraidon Close Combat vs. 20 HP  / 20+ Def Toxapex",
    "0.98% chance to 3HKO",
    mon("Koraidon", "Orichalcum Pulse", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Close Combat",
    Battlefield(weather = Weather.SUN),
  )

  @Test
  fun hadronEngine() = assertCalc(
    listOf(192, 194, 198, 198, 200, 204, 206, 206, 210, 212, 216, 216, 218, 222, 224, 228),
    "20+ SpA Hadron Engine Miraidon Thunderbolt vs. 20 HP  / 16 SpD Toxapex in Electric Terrain",
    "guaranteed OHKO",
    mon("Miraidon", "Hadron Engine", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Thunderbolt",
    Battlefield(terrain = Terrain.ELECTRIC),
  )

  @Test
  fun protosynthesis() = assertCalc(
    listOf(236, 240, 242, 246, 248, 252, 254, 258, 260, 264, 266, 270, 272, 276, 278, 282),
    "20+ SpA Protosynthesis Flutter Mane Moonblast vs. 20 HP  / 8 SpD Garchomp",
    "guaranteed OHKO",
    mon("Flutter Mane", "Protosynthesis", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    "Moonblast",
    Battlefield(weather = Weather.SUN),
  )

  @Test
  fun protosynthesisInactive() = assertCalc(
    listOf(186, 186, 188, 192, 192, 194, 198, 200, 200, 204, 206, 210, 210, 212, 216, 218),
    "20+ SpA Flutter Mane Moonblast vs. 20 HP  / 8 SpD Garchomp",
    "43.75% chance to OHKO",
    mon("Flutter Mane", "Protosynthesis", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    "Moonblast",
  )

  @Test
  fun quarkDriveBoosterEnergy() = assertCalc(
    listOf(88, 90, 90, 91, 93, 94, 94, 96, 97, 97, 99, 100, 100, 102, 103, 105),
    "20+ Atk Quark Drive Iron Hands Drain Punch vs. 20 HP  / 8 Def Garchomp",
    "7.42% chance to 2HKO",
    mon("Iron Hands", "Quark Drive", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10), item = "Booster Energy"),
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    "Drain Punch",
  )

  @Test
  fun quarkDriveDefender() = assertCalc(
    listOf(68, 72, 72, 72, 72, 74, 74, 74, 78, 78, 78, 78, 80, 80, 80, 84),
    "20+ Atk Garchomp Earthquake vs. 20 HP  / 20+ Def Quark Drive Iron Treads",
    "guaranteed 3HKO",
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Iron Treads", "Quark Drive", Nature.IMPISH, sp(20, 0, 20, 0, 16, 6)),
    "Earthquake",
    Battlefield(terrain = Terrain.ELECTRIC),
  )

  @Test
  fun quarkDriveSpeed() = assertCalc(
    listOf(82, 84, 84, 86, 86, 88, 88, 90, 90, 92, 92, 94, 94, 96, 96, 98),
    "20+ SpA Gardevoir Electro Ball (40 BP) vs. 20 HP  / 8 SpD Iron Bundle in Electric Terrain",
    "guaranteed 2HKO",
    mon("Gardevoir", "Telepathy", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Iron Bundle", "Quark Drive", Nature.TIMID, sp(20, 0, 6, 12, 8, 20)),
    "Electro Ball",
    Battlefield(terrain = Terrain.ELECTRIC),
  )

  @Test
  fun intrepidSword() = assertCalc(
    listOf(218, 218, 222, 224, 228, 230, 234, 236, 236, 240, 242, 246, 248, 252, 254, 258),
    "+1 20+ Atk Zacian Play Rough vs. 20 HP  / 8 Def Garchomp",
    "guaranteed OHKO",
    mon("Zacian", "Intrepid Sword", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    "Play Rough",
  )

  @Test
  fun dauntlessShield() = assertCalc(
    listOf(31, 31, 31, 33, 33, 33, 33, 34, 34, 34, 34, 36, 36, 36, 36, 37),
    "20+ Atk Garchomp Earthquake vs. +1 20 HP  / 20+ Def Zamazenta",
    "possible 6HKO",
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Zamazenta", "Dauntless Shield", Nature.IMPISH, sp(20, 0, 20, 0, 16, 6)),
    "Earthquake",
  )

  @Test
  fun windRider() = assertCalc(
    listOf(82, 82, 84, 85, 85, 87, 88, 88, 90, 91, 91, 93, 94, 94, 96, 97),
    "+1 20+ Atk Brambleghast Power Whip vs. 20 HP  / 20+ Def Toxapex",
    "guaranteed 2HKO",
    mon("Brambleghast", "Wind Rider", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Power Whip",
    Battlefield(attackerSide = SideConditions(hasTailwind = true)),
  )

  @Test
  fun download() = assertCalc(
    listOf(73, 73, 75, 76, 76, 78, 78, 79, 79, 81, 82, 82, 84, 84, 85, 87),
    "+1 20+ SpA Porygon-Z Tri Attack vs. 20 HP  / 16 SpD Toxapex",
    "guaranteed 2HKO",
    mon("Porygon-Z", "Download", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Tri Attack",
  )

  @Test
  fun embodyAspect() = assertCalc(
    listOf(11, 11, 11, 11, 12, 12, 12, 12, 12, 12, 12, 12, 13, 13, 13, 13),
    "20+ SpA Gardevoir Electro Ball (40 BP) vs. 20 HP  / 8 SpD Ogerpon",
    "possibly the worst move ever",
    mon("Gardevoir", "Telepathy", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Ogerpon", "Embody Aspect", Nature.JOLLY, sp(20, 0, 6, 12, 8, 20)),
    "Electro Ball",
  )

  @Test
  fun airLock() = assertCalc(
    listOf(24, 24, 25, 25, 25, 26, 26, 26, 26, 27, 27, 27, 28, 28, 28, 29),
    "20+ SpA Gardevoir Flamethrower vs. 20 HP  / 16 SpD Rayquaza",
    "possible 7HKO",
    mon("Gardevoir", "Telepathy", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Rayquaza", "Air Lock", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Flamethrower",
    Battlefield(weather = Weather.SUN),
  )

  @Test
  fun intimidateFullMetalBody() = assertCalc(
    listOf(33, 34, 34, 35, 36, 36, 36, 36, 37, 37, 38, 38, 39, 39, 39, 40),
    "20+ Atk Solgaleo Iron Head vs. 20 HP  / 20 Def Incineroar",
    "possible 5HKO",
    mon("Solgaleo", "Full Metal Body", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Incineroar", "Intimidate", Nature.CAREFUL, sp(20, 0, 20, 0, 16, 6), abilityIsActive = true),
    "Iron Head",
  )

  @Test
  fun intimidateClearAmulet() = assertCalc(
    listOf(122, 126, 126, 128, 128, 132, 132, 134, 134, 138, 138, 140, 140, 144, 144, 146),
    "20+ Atk Garchomp Earthquake vs. 20 HP  / 20 Def Incineroar",
    "guaranteed 2HKO",
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10), item = "Clear Amulet"),
    mon("Incineroar", "Intimidate", Nature.CAREFUL, sp(20, 0, 20, 0, 16, 6), abilityIsActive = true),
    "Earthquake",
  )

  @Test
  fun intimidateAdrenalineOrb() = assertCalc(
    listOf(2, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3),
    "-1 0 Atk Toxapex Gyro Ball (30 BP) vs. 20 HP  / 20 Def Incineroar",
    "possibly the worst move ever",
    mon("Toxapex", "Merciless", Nature.RELAXED, sp(20, 0, 20, 0, 16, 0), item = "Adrenaline Orb"),
    mon("Incineroar", "Intimidate", Nature.CAREFUL, sp(20, 0, 20, 0, 16, 6), abilityIsActive = true),
    "Gyro Ball",
  )

  @Test
  fun teravolt() = assertCalc(
    listOf(74, 74, 76, 76, 78, 78, 80, 80, 80, 82, 82, 84, 84, 86, 86, 88),
    "20+ Atk Teravolt Zekrom Earthquake vs. 20 HP  / 20+ Def Rotom-Wash",
    "guaranteed 2HKO",
    mon("Zekrom", "Teravolt", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Rotom-Wash", "Levitate", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Earthquake",
  )

  // Shadow Shield can't be ignored
  @Test
  fun turboblazeShadowShield() = assertCalc(
    listOf(54, 54, 54, 55, 56, 57, 57, 58, 59, 59, 60, 60, 61, 62, 63, 63),
    "20+ SpA Reshiram Blue Flare vs. 20 HP  / 16 SpD Shadow Shield Lunala",
    "59.21% chance to 4HKO",
    mon("Reshiram", "Turboblaze", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Lunala", "Shadow Shield", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Blue Flare",
  )

  // like Mold Breaker, it ignores the ally's Friend Guard
  @Test
  fun sunsteelStrikeIgnoresAbilities() = assertCalc(
    listOf(192, 194, 198, 198, 200, 204, 206, 206, 210, 212, 216, 216, 218, 222, 224, 228),
    "20+ Atk Solgaleo Sunsteel Strike vs. 20 HP  / 20+ Def Gardevoir",
    "guaranteed OHKO",
    mon("Solgaleo", "Full Metal Body", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Gardevoir", "Telepathy", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Sunsteel Strike",
    Battlefield(defenderSide = SideConditions(hasFriendGuard = true)),
  )

  @Test
  fun moldBreakerAbilityShield() = assertCalc(
    listOf(0),
    "Excadrill Earthquake vs. Levitate Rotom-Wash",
    "No damage for you",
    mon("Excadrill", "Mold Breaker", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Rotom-Wash", "Levitate", Nature.BOLD, sp(20, 0, 20, 0, 16, 6), item = "Ability Shield"),
    "Earthquake",
  )

  @Test
  fun galvanize() = assertCalc(
    listOf(134, 138, 138, 140, 144, 144, 146, 146, 150, 150, 152, 152, 156, 156, 158, 162),
    "20+ Atk Galvanize Golem-Alola Double-Edge vs. 20 HP  / 20+ Def Toxapex",
    "62.5% chance to OHKO",
    mon("Golem-Alola", "Galvanize", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Double-Edge",
  )

  @Test
  fun normalize() = assertCalc(
    listOf(36, 36, 37, 37, 37, 39, 39, 39, 39, 40, 40, 40, 42, 42, 42, 43),
    "20+ SpA Normalize Delcatty Thunderbolt vs. 20 HP  / 16 SpD Toxapex",
    "99.98% chance to 4HKO",
    mon("Delcatty", "Normalize", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Thunderbolt",
  )

  @Test
  fun wonderGuard() = assertCalc(
    listOf(0),
    "Garchomp Earthquake vs. Wonder Guard Shedinja",
    "No damage for you",
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Shedinja", "Wonder Guard", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Earthquake",
  )

  @Test
  fun wonderGuardSuperEffective() = assertCalc(
    listOf(86, 86, 88, 88, 90, 90, 92, 92, 94, 94, 96, 96, 98, 98, 100, 102),
    "20+ Atk Garchomp Rock Slide vs. 20 HP  / 20+ Def Shedinja",
    "guaranteed OHKO",
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Shedinja", "Wonder Guard", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Rock Slide",
  )

  @Test
  fun wellBakedBody() = assertCalc(
    listOf(0),
    "Gardevoir Flamethrower vs. Well-Baked Body Dachsbun",
    "No damage for you",
    mon("Gardevoir", "Telepathy", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Dachsbun", "Well-Baked Body", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Flamethrower",
  )

  @Test
  fun stormDrain() = assertCalc(
    listOf(0),
    "Gardevoir Surf vs. Storm Drain Gastrodon",
    "No damage for you",
    mon("Gardevoir", "Telepathy", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Gastrodon", "Storm Drain", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Surf",
  )

  @Test
  fun windRiderImmunity() = assertCalc(
    listOf(0),
    "Gardevoir Blizzard vs. Wind Rider Brambleghast",
    "No damage for you",
    mon("Gardevoir", "Telepathy", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Brambleghast", "Wind Rider", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Blizzard",
  )

  @Test
  fun dazzling() = assertCalc(
    listOf(0),
    "Garchomp Aqua Jet vs. Dazzling Bruxish",
    "No damage for you",
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Bruxish", "Dazzling", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Aqua Jet",
  )

  // Triage gives Draining Kiss priority, which Psychic Terrain blocks
  @Test
  fun triagePsychicTerrain() = assertCalc(
    listOf(0),
    "Comfey Draining Kiss vs. Toxapex in Psychic Terrain",
    "No damage for you",
    mon("Comfey", "Triage", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Draining Kiss",
    Battlefield(terrain = Terrain.PSYCHIC),
  )

  @Test
  fun comatoseDreamEater() = assertCalc(
    listOf(78, 79, 79, 81, 82, 82, 84, 85, 85, 87, 87, 88, 90, 90, 91, 93),
    "20+ SpA Gardevoir Dream Eater vs. 20 HP  / 16 SpD Komala",
    "95.7% chance to 2HKO",
    mon("Gardevoir", "Telepathy", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Komala", "Comatose", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Dream Eater",
  )

  @Test
  fun flareBoost() = assertCalc(
    listOf(85, 87, 88, 88, 90, 91, 91, 93, 94, 94, 96, 97, 97, 99, 100, 102),
    "20+ SpA Flare Boost Drifblim Shadow Ball vs. 20 HP  / 8 SpD Garchomp",
    "0.39% chance to 2HKO",
    mon("Drifblim", "Flare Boost", Nature.MODEST, sp(20, 0, 6, 20, 8, 12), status = Status.BURNED),
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    "Shadow Ball",
  )

  // doubling the power in Champions (1.5x before)
  @Test
  fun toxicBoost() = assertCalc(
    listOf(36, 37, 37, 38, 38, 39, 39, 40, 40, 40, 41, 41, 42, 42, 43, 43),
    "20+ Atk Toxic Boost Zangoose Close Combat vs. 20 HP  / 20+ Def Toxapex",
    ">99.99% chance to 4HKO",
    mon("Zangoose", "Toxic Boost", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10), status = Status.POISONED),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Close Combat",
  )

  @Test
  fun windPower() = assertCalc(
    listOf(182, 182, 186, 188, 192, 192, 194, 198, 198, 200, 204, 206, 206, 210, 212, 216),
    "20+ SpA Kilowattrel Charged Thunderbolt vs. 20 HP  / 16 SpD Toxapex",
    "guaranteed OHKO",
    mon("Kilowattrel", "Wind Power", Nature.MODEST, sp(20, 0, 6, 20, 8, 12), abilityIsActive = true),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Thunderbolt",
  )

  @Test
  fun mindSEye() = assertCalc(
    listOf(66, 66, 67, 67, 69, 69, 70, 70, 72, 72, 73, 73, 75, 75, 76, 78),
    "20+ SpA Mind's Eye Ursaluna-Bloodmoon Hyper Voice vs. 20 HP  / 16 SpD Gengar",
    "0.39% chance to 2HKO",
    mon("Ursaluna-Bloodmoon", "Mind's Eye", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Gengar", "Cursed Body", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Hyper Voice",
  )

  // the source writes Tera Shell as the attacker's ability
  @Test
  fun teraShell() = assertCalc(
    listOf(25, 26, 26, 26, 27, 27, 27, 28, 28, 28, 28, 29, 29, 29, 30, 30),
    "20+ Atk Tera Shell Garchomp Close Combat vs. 20 HP  / 20+ Def Terapagos-Terastal",
    "possible 7HKO",
    mon("Garchomp", "Rough Skin", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Terapagos-Terastal", "Tera Shell", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Close Combat",
  )

  @Test
  fun neuroforce() = assertCalc(
    listOf(165, 165, 167, 167, 172, 172, 175, 175, 180, 180, 182, 182, 187, 187, 190, 195),
    "20+ SpA Neuroforce Ultra Necrozma Psychic vs. 20 HP  / 16 SpD Toxapex",
    "guaranteed OHKO",
    mon("Ultra Necrozma", "Neuroforce", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Psychic",
  )

  @Test
  fun tintedLens() = assertCalc(
    listOf(50, 50, 50, 52, 52, 54, 54, 54, 54, 54, 56, 56, 56, 58, 58, 60),
    "20+ SpA Tinted Lens Yanmega Bug Buzz vs. 20 HP  / 16 SpD Toxapex",
    "guaranteed 3HKO",
    mon("Yanmega", "Tinted Lens", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Bug Buzz",
  )

  @Test
  fun shadowShield() = assertCalc(
    listOf(33, 34, 34, 35, 36, 36, 36, 36, 37, 37, 38, 38, 39, 39, 39, 40),
    "20+ SpA Gardevoir Moonblast vs. 20 HP  / 16 SpD Shadow Shield Lunala",
    "possible 6HKO",
    mon("Gardevoir", "Telepathy", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Lunala", "Shadow Shield", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Moonblast",
  )

  @Test
  fun iceScales() = assertCalc(
    listOf(39, 39, 39, 40, 41, 41, 42, 42, 42, 43, 43, 44, 45, 45, 45, 46),
    "20+ SpA Gardevoir Moonblast vs. 20 HP  / 16 SpD Ice Scales Frosmoth",
    "83.63% chance to 4HKO",
    mon("Gardevoir", "Telepathy", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Frosmoth", "Ice Scales", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Moonblast",
  )

  @Test
  fun prismArmor() = assertCalc(
    listOf(66, 66, 67, 67, 69, 69, 70, 70, 72, 72, 73, 73, 75, 75, 76, 78),
    "20+ SpA Gardevoir Shadow Ball vs. 20 HP  / 16 SpD Prism Armor Necrozma",
    "guaranteed 3HKO",
    mon("Gardevoir", "Telepathy", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Necrozma", "Prism Armor", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Shadow Ball",
  )

  // like Unnerve, the resist berry isn't eaten
  @Test
  fun asOneResistBerry() = assertCalc(
    listOf(134, 138, 138, 140, 144, 144, 146, 146, 150, 150, 152, 152, 156, 156, 158, 162),
    "20+ SpA Calyrex-Shadow Rider Shadow Ball vs. 20 HP  / 16 SpD Gardevoir",
    "guaranteed 2HKO",
    mon("Calyrex-Shadow Rider", "As One", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Gardevoir", "Telepathy", Nature.BOLD, sp(20, 0, 20, 0, 16, 6), item = "Kasib Berry"),
    "Shadow Ball",
  )

  @Test
  fun electroDrift() = assertCalc(
    listOf(163, 168, 168, 171, 171, 176, 176, 179, 179, 184, 184, 187, 187, 192, 192, 195),
    "20+ SpA Miraidon Electro Drift (Super Effective) vs. 20 HP  / 16 SpD Toxapex",
    "guaranteed OHKO",
    mon("Miraidon", "Hadron Engine", Nature.MODEST, sp(20, 0, 6, 20, 8, 12)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Electro Drift",
  )

  @Test
  fun thousandArrows() = assertCalc(
    listOf(37, 37, 39, 39, 39, 40, 40, 40, 40, 42, 42, 42, 43, 43, 43, 45),
    "20+ Atk Zygarde Thousand Arrows vs. 20 HP  / 20+ Def Corviknight",
    "possible 5HKO",
    mon("Zygarde", "Aura Break", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Corviknight", "Pressure", Nature.IMPISH, sp(20, 0, 20, 0, 16, 6)),
    "Thousand Arrows",
  )

  // --- Reg M-D ---

  // Champions' new ability, Mega Tatsugiri's: +1 Sp. Atk on switch-in
  @Test
  fun specialOrderRaisesSpAtk() = assertCalc(
    listOf(118, 120, 121, 123, 124, 126, 127, 129, 130, 132, 133, 135, 136, 138, 139, 141),
    "+1 20+ SpA Mega Tatsugiri Draco Meteor vs. 20 HP  / 16 SpD Toxapex",
    "guaranteed 2HKO",
    mon("Mega Tatsugiri", "Special Order", Nature.MODEST, sp(20, 0, 6, 20, 8, 12), item = "Tatsugirinite"),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Draco Meteor",
  )

  @Test
  fun dragonEnergyUserHp() = assertCalc(
    listOf(42, 42, 42, 43, 43, 43, 45, 45, 45, 46, 46, 46, 48, 48, 48, 49),
    "20+ SpA Dragon's Maw Regidrago Dragon Energy (75 BP) vs. 20 HP  / 16 SpD Toxapex",
    "0.9% chance to 3HKO",
    mon("Regidrago", "Dragon's Maw", Nature.MODEST, sp(20, 0, 6, 20, 8, 12), hpFraction = 0.5),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6)),
    "Dragon Energy",
  )

  @Test
  fun crushGripTargetHp() = assertCalc(
    listOf(42, 43, 43, 43, 45, 45, 45, 46, 46, 46, 48, 48, 48, 49, 49, 51),
    "20+ Atk Regigigas Crush Grip (71 BP) vs. 20 HP  / 20+ Def Toxapex",
    "93.75% chance to 2HKO",
    mon("Regigigas", "Slow Start", Nature.ADAMANT, sp(20, 20, 8, 0, 8, 10)),
    mon("Toxapex", "Merciless", Nature.BOLD, sp(20, 0, 20, 0, 16, 6), hpFraction = 0.6),
    "Crush Grip",
  )

  // Champions' Flash Fire boost, kept once Mega Evolved (the source's isflashFireChamps, no checkbox in its UI yet)
  @Test
  fun flashFireChampionsBoostAfterMega() = assertCalc(
    listOf(80, 81, 81, 82, 84, 84, 85, 86, 87, 88, 89, 90, 91, 92, 93, 94),
    "20+ SpA Mega Heatran Flash Fire Boost Flamethrower vs. 20 HP  / 8 SpD Garchomp",
    "guaranteed 3HKO",
    mon("Mega Heatran", "Water Compaction", Nature.MODEST, sp(20, 0, 6, 20, 8, 12), item = "Heatranite"),
    mon("Garchomp", "Rough Skin", Nature.JOLLY, sp(20, 20, 8, 0, 8, 10)),
    "Flamethrower",
    Battlefield(attackerSide = SideConditions(hasFlashFireBoost = true)),
  )

  @Test
  fun flashFireChampionsBoostNotTwice() = assertCalc(
    listOf(63, 64, 65, 66, 66, 67, 68, 69, 69, 70, 71, 72, 72, 73, 74, 75),
    "20+ SpA Flash Fire Heatran Flamethrower vs. 20 HP  / 8 SpD Garchomp",
    "75.98% chance to 3HKO",
    mon("Heatran", "Flash Fire", Nature.MODEST, sp(20, 0, 6, 20, 8, 12), abilityIsActive = true),
    mon("Garchomp", "Rough Skin", Nature.JOLLY, sp(20, 20, 8, 0, 8, 10)),
    "Flamethrower",
    Battlefield(attackerSide = SideConditions(hasFlashFireBoost = true)),
  )
}
