package com.tambapps.pokemon.champions.engine

import com.tambapps.pokemon.AbilityName
import com.tambapps.pokemon.ItemName
import com.tambapps.pokemon.MoveName
import com.tambapps.pokemon.Nature
import com.tambapps.pokemon.PokeStats
import com.tambapps.pokemon.PokemonName
import com.tambapps.pokemon.champions.data.ChampionsDex
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The items of the natdex data that aren't in Champions yet (e.g. Choice Band), cross-validated like
 * [DamageCalculatorCrossValidationTest]: every expected value was produced by tools/oracle.js running the real
 * NCP-VGC-Damage-Calculator, for the scenario of the same name in tools/scenarios.json.
 */
class ItemsCrossValidationTest {

  // stat points in the source's order: HP, Atk, Def, SpA, SpD, Spe
  private fun spread(hp: Int, attack: Int, defense: Int, specialAttack: Int, specialDefense: Int, speed: Int) =
    PokeStats(hp = hp, attack = attack, defense = defense, specialAttack = specialAttack, specialDefense = specialDefense, speed = speed)

  private fun pokemon(species: String, ability: String, nature: Nature, stats: PokeStats, item: String? = null) = BattlePokemon(
    species = ChampionsDex.species(PokemonName(species)),
    ability = AbilityName(ability),
    nature = nature,
    statPoints = stats,
    item = item?.let(::ItemName),
  )

  // the spreads the scenarios share
  private fun garchomp(item: String? = null) = pokemon("Garchomp", "Rough Skin", Nature.ADAMANT, PHYSICAL, item)
  private fun toxapex() = pokemon("Toxapex", "Merciless", Nature.BOLD, bulkySpread(), null)
  private fun bulky(species: String, ability: String, item: String) = pokemon(species, ability, Nature.BOLD, bulkySpread(), item)
  private fun special(species: String, ability: String, item: String? = null) =
    pokemon(species, ability, Nature.MODEST, spread(20, 0, 6, 20, 8, 12), item)
  private fun slowToxapex(ability: String, item: String) = pokemon("Toxapex", ability, Nature.RELAXED, spread(20, 0, 20, 0, 16, 0), item)
  private fun fastGarchomp() = pokemon("Garchomp", "Rough Skin", Nature.JOLLY, spread(20, 20, 6, 0, 6, 14))
  private fun bulkySpread() = spread(20, 0, 20, 0, 16, 6)
  private val PHYSICAL get() = spread(20, 20, 8, 0, 8, 10)

  private fun assertCalc(
    expectedRolls: List<Int>,
    expectedDescription: String,
    expectedKoChance: String,
    attacker: BattlePokemon,
    defender: BattlePokemon,
    move: String,
  ) {
    val moveUse = MoveUse(ChampionsDex.move(MoveName(move)))
    val result = DamageCalculator.calculateSingleHit(attacker, defender, moveUse, Battlefield())
    assertEquals(expectedRolls, result.rolls)
    assertEquals(expectedDescription, result.description)
    assertEquals(expectedKoChance, DamageCalculator.calculateMove(attacker, defender, moveUse, Battlefield()).koChance.text)
  }

  @Test
  fun choiceBand() = assertCalc(
    listOf(114, 114, 116, 116, 120, 120, 120, 122, 122, 126, 126, 128, 128, 132, 132, 134),
    "20+ Atk Choice Band Garchomp Earthquake vs. 20 HP  / 20+ Def Toxapex",
    "guaranteed 2HKO",
    garchomp("Choice Band"), toxapex(), "Earthquake",
  )

  @Test
  fun choiceBandDoesntBoostSpecialMoves() = assertCalc(
    listOf(37, 37, 39, 39, 39, 40, 40, 40, 40, 42, 42, 42, 43, 43, 43, 45),
    "0- SpA Garchomp Draco Meteor vs. 20 HP  / 16 SpD Toxapex",
    "guaranteed 4HKO",
    garchomp("Choice Band"), toxapex(), "Draco Meteor",
  )

  @Test
  fun choiceSpecs() = assertCalc(
    listOf(258, 260, 264, 266, 270, 272, 276, 278, 282, 284, 288, 290, 294, 296, 300, 306),
    "20+ SpA Choice Specs Gardevoir Moonblast vs. 20 HP  / 8 SpD Garchomp",
    "guaranteed OHKO",
    special("Gardevoir", "Telepathy", "Choice Specs"), garchomp(), "Moonblast",
  )

  @Test
  fun assaultVest() = assertCalc(
    listOf(116, 116, 120, 120, 120, 122, 122, 126, 126, 128, 128, 132, 132, 134, 134, 138),
    "20+ SpA Gardevoir Moonblast vs. 20 HP  / 8 SpD Assault Vest Garchomp",
    "guaranteed 2HKO",
    special("Gardevoir", "Telepathy"), garchomp("Assault Vest"), "Moonblast",
  )

  @Test
  fun assaultVestDoesntBoostDefense() = assertCalc(
    listOf(74, 74, 78, 78, 78, 80, 80, 80, 80, 84, 84, 84, 86, 86, 86, 90),
    "20+ Atk Garchomp Earthquake vs. 20 HP  / 20+ Def Toxapex",
    "guaranteed 2HKO",
    garchomp(), bulky("Toxapex", "Merciless", "Assault Vest"), "Earthquake",
  )

  @Test
  fun eviolite() = assertCalc(
    listOf(37, 37, 39, 39, 39, 40, 40, 40, 40, 42, 42, 42, 43, 43, 43, 45),
    "20+ Atk Garchomp Earthquake vs. 20 HP  / 20+ Def Eviolite Porygon2",
    "<0.01% chance to 4HKO",
    garchomp(), bulky("Porygon2", "Analytic", "Eviolite"), "Earthquake",
  )

  @Test
  fun evioliteDoesNothingOnAFullyEvolvedPokemon() = assertCalc(
    listOf(74, 74, 78, 78, 78, 80, 80, 80, 80, 84, 84, 84, 86, 86, 86, 90),
    "20+ Atk Garchomp Earthquake vs. 20 HP  / 20+ Def Toxapex",
    "guaranteed 2HKO",
    garchomp(), bulky("Toxapex", "Merciless", "Eviolite"), "Earthquake",
  )

  @Test
  fun thickClub() = assertCalc(
    listOf(103, 105, 106, 108, 108, 109, 111, 112, 114, 115, 115, 117, 118, 120, 121, 123),
    "20+ Atk Thick Club Marowak-Alola Shadow Bone vs. 20 HP  / 8 Def Garchomp",
    "guaranteed 2HKO",
    pokemon("Marowak-Alola", "Rock Head", Nature.ADAMANT, PHYSICAL, "Thick Club"), garchomp(), "Shadow Bone",
  )

  @Test
  fun deepSeaTooth() = assertCalc(
    listOf(84, 85, 87, 87, 88, 90, 90, 91, 93, 93, 94, 96, 96, 97, 99, 100),
    "20+ SpA Deep Sea Tooth Clamperl Surf vs. 20 HP  / 8 SpD Garchomp",
    "guaranteed 3HKO",
    special("Clamperl", "Shell Armor", "Deep Sea Tooth"), garchomp(), "Surf",
  )

  @Test
  fun deepSeaScale() = assertCalc(
    listOf(54, 54, 55, 55, 57, 57, 58, 58, 58, 60, 60, 61, 61, 63, 63, 64),
    "20+ SpA Gardevoir Moonblast vs. 20 HP  / 16 SpD Deep Sea Scale Clamperl",
    "guaranteed 3HKO",
    special("Gardevoir", "Telepathy"), bulky("Clamperl", "Shell Armor", "Deep Sea Scale"), "Moonblast",
  )

  @Test
  fun metalPowder() = assertCalc(
    listOf(42, 42, 42, 43, 43, 43, 45, 45, 45, 46, 46, 46, 48, 48, 48, 49),
    "20+ Atk Garchomp Earthquake vs. 20 HP  / 20+ Def Metal Powder Ditto",
    "3.32% chance to 3HKO",
    garchomp(), bulky("Ditto", "Limber", "Metal Powder"), "Earthquake",
  )

  // a halved speed: Gyro Ball's power is 77 without it (see DamageCalculatorCrossValidationTest)
  @Test
  fun powerItemsHalveTheSpeed() = assertCalc(
    listOf(39, 40, 40, 41, 41, 42, 42, 43, 43, 44, 44, 45, 45, 46, 46, 47),
    "0 Atk Toxapex Gyro Ball (150 BP) vs. 20 HP  / 6 Def Garchomp",
    "possible 5HKO",
    slowToxapex("Merciless", "Power Weight"), fastGarchomp(), "Gyro Ball",
  )

  @Test
  fun klutzDoesntSuppressPowerItems() = assertCalc(
    listOf(39, 40, 40, 41, 41, 42, 42, 43, 43, 44, 44, 45, 45, 46, 46, 47),
    "0 Atk Toxapex Gyro Ball (150 BP) vs. 20 HP  / 6 Def Garchomp",
    "possible 5HKO",
    slowToxapex("Klutz", "Power Weight"), fastGarchomp(), "Gyro Ball",
  )

  @Test
  fun quickPowderDoublesDittosSpeed() = assertCalc(
    listOf(33, 33, 33, 34, 34, 35, 35, 35, 36, 36, 37, 37, 37, 38, 38, 39),
    "20+ SpA Gardevoir Electro Ball (40 BP) vs. 20 HP  / 16 SpD Ditto",
    "49.69% chance to 4HKO",
    special("Gardevoir", "Telepathy"), bulky("Ditto", "Limber", "Quick Powder"), "Electro Ball",
  )

  @Test
  fun platesBoostTheirType() = assertCalc(
    listOf(206, 210, 212, 216, 216, 218, 222, 224, 228, 230, 230, 234, 236, 240, 242, 246),
    "20+ SpA Pixie Plate Gardevoir Moonblast vs. 20 HP  / 8 SpD Garchomp",
    "guaranteed OHKO",
    special("Gardevoir", "Telepathy", "Pixie Plate"), garchomp(), "Moonblast",
  )

  @Test
  fun seaIncense() = assertCalc(
    listOf(49, 49, 50, 51, 51, 52, 52, 53, 53, 54, 55, 55, 56, 56, 57, 58),
    "20+ SpA Sea Incense Gardevoir Surf vs. 20 HP  / 8 SpD Garchomp",
    "97.23% chance to 4HKO",
    special("Gardevoir", "Telepathy", "Sea Incense"), garchomp(), "Surf",
  )

  @Test
  fun rockIncense() = assertCalc(
    listOf(23, 24, 24, 24, 24, 25, 25, 25, 26, 26, 26, 26, 27, 27, 27, 28),
    "20+ Atk Rock Incense Garchomp Rock Slide vs. 20 HP  / 20+ Def Toxapex",
    "possible 6HKO",
    garchomp("Rock Incense"), toxapex(), "Rock Slide",
  )

  @Test
  fun adamantOrb() = assertCalc(
    listOf(324, 330, 332, 336, 338, 344, 348, 350, 356, 360, 362, 366, 372, 374, 378, 384),
    "20+ SpA Adamant Orb Dialga Draco Meteor vs. 20 HP  / 8 SpD Garchomp",
    "guaranteed OHKO",
    special("Dialga", "Pressure", "Adamant Orb"), garchomp(), "Draco Meteor",
  )

  // the source's switch falls through: an Adamant Orb also boosts Palkia
  @Test
  fun adamantOrbAlsoBoostsPalkia() = assertCalc(
    listOf(252, 254, 258, 260, 264, 266, 270, 272, 276, 278, 282, 284, 288, 290, 294, 296),
    "20+ SpA Adamant Orb Palkia Spacial Rend vs. 20 HP  / 8 SpD Garchomp",
    "guaranteed OHKO",
    special("Palkia", "Pressure", "Adamant Orb"), garchomp(), "Spacial Rend",
  )

  // but not the other way around: a Lustrous Orb doesn't boost Dialga
  @Test
  fun lustrousOrbDoesntBoostDialga() = assertCalc(
    listOf(270, 276, 278, 282, 284, 288, 290, 294, 296, 300, 302, 306, 308, 312, 314, 320),
    "20+ SpA Dialga Draco Meteor vs. 20 HP  / 8 SpD Garchomp",
    "guaranteed OHKO",
    special("Dialga", "Pressure", "Lustrous Orb"), garchomp(), "Draco Meteor",
  )

  @Test
  fun griseousOrb() = assertCalc(
    listOf(75, 75, 76, 76, 78, 79, 79, 81, 81, 82, 84, 84, 85, 85, 87, 88),
    "20+ SpA Griseous Orb Giratina Shadow Ball vs. 20 HP  / 8 SpD Garchomp",
    "guaranteed 3HKO",
    special("Giratina", "Pressure", "Griseous Orb"), garchomp(), "Shadow Ball",
  )

  @Test
  fun griseousCore() = assertCalc(
    listOf(272, 276, 278, 284, 288, 290, 294, 296, 300, 302, 306, 308, 312, 314, 318, 324),
    "20+ SpA Griseous Core Giratina-Origin Draco Meteor vs. 20 HP  / 8 SpD Garchomp",
    "guaranteed OHKO",
    special("Giratina-Origin", "Levitate", "Griseous Core"), garchomp(), "Draco Meteor",
  )

  // since Gen 7, a 1.2x boost of Dragon and Psychic moves instead of a stat boost
  @Test
  fun soulDew() = assertCalc(
    listOf(290, 294, 300, 302, 306, 308, 312, 314, 318, 324, 326, 330, 332, 336, 338, 344),
    "20+ SpA Soul Dew Latios Draco Meteor vs. 20 HP  / 8 SpD Garchomp",
    "guaranteed OHKO",
    special("Latios", "Levitate", "Soul Dew"), garchomp(), "Draco Meteor",
  )

}
