package com.tambapps.pokemon.champions.data

import com.tambapps.pokemon.AbilityName
import com.tambapps.pokemon.ItemName
import com.tambapps.pokemon.MoveName
import com.tambapps.pokemon.PokeStats
import com.tambapps.pokemon.PokeType
import com.tambapps.pokemon.PokemonName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ChampionsDexTest {

  @Test
  fun loadsTheFullChampionsDex() {
    assertTrue(ChampionsDex.allSpecies.size > 300)
    assertTrue(ChampionsDex.allMoves.size > 400)
  }

  @Test
  fun parsesADualTypeSpeciesWithBaseStatsAndWeight() {
    val charizard = ChampionsDex.species(PokemonName("Charizard"))
    assertEquals(PokeType.FIRE, charizard.primaryType)
    assertEquals(PokeType.FLYING, charizard.secondaryType)
    assertEquals(PokeStats(hp = 78, attack = 84, defense = 78, specialAttack = 109, specialDefense = 85, speed = 100), charizard.baseStats)
    assertEquals(90.5, charizard.weightKg)
  }

  @Test
  fun speciesLookupIsCaseAndSpacingInsensitive() {
    val bySpaces = ChampionsDex.species(PokemonName("charizard"))
    val byHyphenatedId = ChampionsDex.species(PokemonName("CHARIZARD"))
    assertEquals(bySpaces, byHyphenatedId)
  }

  @Test
  fun parsesAMonoTypeSpecies() {
    val pikachu = ChampionsDex.species(PokemonName("Pikachu"))
    assertEquals(PokeType.ELECTRIC, pikachu.primaryType)
    assertNull(pikachu.secondaryType)
  }

  @Test
  fun parsesMoveFlags() {
    val bodyPress = ChampionsDex.move(MoveName("Body Press"))
    assertEquals(80, bodyPress.basePower)
    assertEquals(PokeType.FIGHTING, bodyPress.type)
    assertEquals(MoveCategory.PHYSICAL, bodyPress.category)
    assertTrue(bodyPress.makesContact)
  }

  @Test
  fun moveLookupIsCaseAndSpacingInsensitive() {
    assertEquals(ChampionsDex.move(MoveName("earthquake")), ChampionsDex.move(MoveName("Earthquake")))
  }

  @Test
  fun parsesVariableHitCount() {
    val bulletSeed = ChampionsDex.move(MoveName("Bullet Seed"))
    assertEquals(HitCount.Variable(2, 5), bulletSeed.hitCount)
  }

  @Test
  fun parsesFixedHitCount() {
    val dualWingbeat = ChampionsDex.move(MoveName("Dual Wingbeat"))
    assertEquals(HitCount.Fixed(2), dualWingbeat.hitCount)
  }

  @Test
  fun typeChartMatchesKnownMatchups() {
    val chart = ChampionsDex.typeChart
    assertEquals(0.0, chart.effectivenessOf(PokeType.NORMAL, PokeType.GHOST))
    assertEquals(2.0, chart.effectivenessOf(PokeType.WATER, PokeType.FIRE))
    assertEquals(0.5, chart.effectivenessOf(PokeType.FIRE, PokeType.WATER))
  }

  @Test
  fun resolvesAbilityFromNormalizedAbilityName() {
    assertEquals(Ability.ROUGH_SKIN, Ability.from(AbilityName("rough skin")))
    assertEquals(Ability.ROUGH_SKIN, Ability.from(AbilityName("Rough Skin")))
    // Every Pokemon has some ability, so an unrecognized name resolves to a sentinel, not null.
    assertEquals(Ability.NO_ABILITY, Ability.from(AbilityName("not-a-real-ability")))
  }

  @Test
  fun parsesTheDefaultAbilityOfEverySpecies() {
    assertEquals(AbilityName("Intimidate"), ChampionsDex.species(PokemonName("Incineroar")).defaultAbility)
    assertEquals(AbilityName("Stance Change"), ChampionsDex.species(PokemonName("Aegislash-Shield")).defaultAbility)
    // the Megas whose ability isn't known yet have their base species' one
    assertEquals(AbilityName("Bad Dreams"), ChampionsDex.species(PokemonName("Mega Darkrai")).defaultAbility)
    // every species has one, though not always one the engine recognizes: the dex has the species not legal in
    // Champions yet, the engine only the abilities legal in it
    assertTrue(ChampionsDex.allSpecies.all { it.defaultAbility.value.isNotBlank() })
    assertEquals(Ability.INTIMIDATE, Ability.from(ChampionsDex.species(PokemonName("Incineroar")).defaultAbility))
  }

  @Test
  fun nullableLookupsReturnNullForUnknownNames() {
    assertNull(ChampionsDex.speciesOrNull(PokemonName("not-a-real-pokemon")))
    assertNull(ChampionsDex.moveOrNull(MoveName("not-a-real-move")))
    assertEquals(ChampionsDex.species(PokemonName("Incineroar")), ChampionsDex.speciesOrNull(PokemonName("incineroar")))
    assertEquals(ChampionsDex.move(MoveName("Moonblast")), ChampionsDex.moveOrNull(MoveName("moonblast")))
  }

  @Test
  fun listsTheFormsOfASpeciesInOrder() {
    val charizard = ChampionsDex.species(PokemonName("Charizard"))
    assertEquals(
      listOf("Charizard", "Mega Charizard X", "Mega Charizard Y"),
      ChampionsDex.formsOf(charizard).map { it.name.value },
    )
    val aegislash = ChampionsDex.species(PokemonName("Aegislash"))
    assertEquals(listOf("Aegislash-Shield", "Aegislash-Blade"), ChampionsDex.formsOf(aegislash).map { it.name.value })
  }

  @Test
  fun aSpeciesWithASingleFormIsItsOnlyForm() {
    val incineroar = ChampionsDex.species(PokemonName("Incineroar"))
    assertEquals(listOf(incineroar), ChampionsDex.formsOf(incineroar))
  }

  @Test
  fun pickableSpeciesExcludeAlternateFormsButKeepSeparateSpecies() {
    val pickable = ChampionsDex.pickableSpecies.map { it.name.value }.toSet()
    assertTrue("Charizard" in pickable)
    assertTrue("Aegislash" in pickable)
    // regional forms and Rotom appliances are their own species, not forms
    assertTrue("Raichu-Alola" in pickable)
    assertTrue("Rotom-Wash" in pickable)
    assertTrue("Mega Charizard X" !in pickable)
    assertTrue("Aegislash-Shield" !in pickable)
  }

  @Test
  fun everyMegaHasItsMegaStone() {
    assertEquals(ItemName("Charizardite X"), ChampionsDex.species(PokemonName("Mega Charizard X")).megaStone)
    assertEquals(ItemName("Charizardite Y"), ChampionsDex.species(PokemonName("Mega Charizard Y")).megaStone)
    assertEquals(ItemName("Absolite Z"), ChampionsDex.species(PokemonName("Mega Absol Z")).megaStone)
    assertNull(ChampionsDex.species(PokemonName("Charizard")).megaStone)
    // the Megas not legal in Champions yet too
    assertEquals(ItemName("Darkranite"), ChampionsDex.species(PokemonName("Mega Darkrai")).megaStone)
    // every Mega has its stone, except Rayquaza's, evolving with Dragon Ascent
    val megas = ChampionsDex.allSpecies.filter { it.name.value.startsWith("Mega ") }
    assertEquals(listOf("Mega Rayquaza"), megas.filter { it.megaStone == null }.map { it.name.value })
    // the stones of the Megas legal in Champions are Champions items
    assertNotNull(Item.from(ChampionsDex.species(PokemonName("Mega Charizard X")).megaStone!!))
  }

  @Test
  fun lastRespectsAndRageFistHaveStackingPower() {
    assertTrue(ChampionsDex.move(MoveName("Last Respects")).hasStackingPower)
    assertTrue(ChampionsDex.move(MoveName("Rage Fist")).hasStackingPower)
    assertTrue(!ChampionsDex.move(MoveName("Payback")).hasStackingPower)
    assertTrue(ChampionsDex.allMoves.filter { it.hasStackingPower }.map { it.name.value }.toSet() == setOf("Last Respects", "Rage Fist"))
  }

  @Test
  fun lookupsThrowCalcExceptionForUnknownNames() {
    assertFailsWith<ChampionsCalcException> { ChampionsDex.species(PokemonName("not-a-real-pokemon")) }
    assertFailsWith<ChampionsCalcException> { ChampionsDex.move(MoveName("not-a-real-move")) }
  }

  @Test
  fun tatsugiriFormsHaveShowdownNames() {
    // the source's Tatsugiri-Curly is Showdown's plain Tatsugiri
    assertNull(ChampionsDex.speciesOrNull(PokemonName("Tatsugiri-Curly")))
    for (name in listOf("Tatsugiri", "Tatsugiri-Droopy", "Tatsugiri-Stretchy")) {
      val tatsugiri = ChampionsDex.species(PokemonName(name))
      assertEquals(listOf(name, "Mega Tatsugiri"), ChampionsDex.formsOf(tatsugiri).map { it.name.value })
      assertEquals(listOf(ItemName("Tatsugirinite")), tatsugiri.lockedItems)
    }
  }

  @Test
  fun greninjaBondIsGreninjaWithBattleBond() {
    val greninja = ChampionsDex.species(PokemonName("Greninja"))
    val bond = ChampionsDex.species(PokemonName("Greninja-Bond"))
    assertEquals(greninja.baseStats, bond.baseStats)
    assertEquals(AbilityName("Battle Bond"), bond.defaultAbility)
    // it Mega Evolves into Greninja's Mega (Showdown, since Reg M-D)
    assertEquals(listOf("Greninja-Bond", "Mega Greninja"), ChampionsDex.formsOf(bond).map { it.name.value })
    assertEquals(listOf(ItemName("Greninjite")), bond.lockedItems)
    assertEquals(listOf("Greninja", "Mega Greninja"), ChampionsDex.formsOf(greninja).map { it.name.value })
  }

  @Test
  fun lockedItems() {
    assertEquals(listOf(ItemName("Charizardite X"), ItemName("Charizardite Y")), ChampionsDex.species(PokemonName("Charizard")).lockedItems)
    assertEquals(listOf(ItemName("Charizardite X")), ChampionsDex.species(PokemonName("Mega Charizard X")).lockedItems)
    assertEquals(listOf(ItemName("Griseous Orb")), ChampionsDex.species(PokemonName("Giratina-Origin")).lockedItems)
    assertTrue(ChampionsDex.species(PokemonName("Toxapex")).lockedItems.isEmpty())
  }

  @Test
  fun resolvesItemFromNormalizedItemName() {
    assertEquals(Item.LIFE_ORB, Item.from(ItemName("life orb")))
    assertEquals(Item.LIFE_ORB, Item.from(ItemName("Life Orb")))
    assertNull(Item.from(ItemName("not-a-real-item")))
  }
}
