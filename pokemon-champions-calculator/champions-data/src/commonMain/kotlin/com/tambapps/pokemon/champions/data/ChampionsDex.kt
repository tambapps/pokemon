package com.tambapps.pokemon.champions.data

import com.tambapps.pokemon.MoveName
import com.tambapps.pokemon.PokemonName
import com.tambapps.pokemon.PokemonNormalizer
import com.tambapps.pokemon.champions.data.generated.ALL_MOVES
import com.tambapps.pokemon.champions.data.generated.ALL_SPECIES
import com.tambapps.pokemon.champions.data.generated.CHAMPIONS_TYPE_CHART

/**
 * Entry point for every Pokemon/move/type fact the Champions format defines. Species and move
 * data are keyed by [PokemonNormalizer]-normalized name, so lookups are case/spacing-insensitive
 * without every call site having to normalize by hand.
 */
object ChampionsDex {
  val typeChart: TypeChart get() = CHAMPIONS_TYPE_CHART

  val allSpecies: Collection<PokemonSpecies> get() = ALL_SPECIES.values
  val allMoves: Collection<Move> get() = ALL_MOVES.values

  /** Every species that isn't only another species' form: what a user picks before choosing its form (see [formsOf]). */
  val pickableSpecies: List<PokemonSpecies> by lazy { ALL_SPECIES.values.filterNot { it.isAlternateForm } }

  /** The forms [species] can be in, in the source calculator's order (base form first); just [species] if it has a single form. */
  fun formsOf(species: PokemonSpecies): List<PokemonSpecies> =
    species.forms.map(::species).ifEmpty { listOf(species) }

  fun species(name: PokemonName): PokemonSpecies =
    speciesOrNull(name) ?: throw ChampionsCalcException("Unknown Champions species: ${name.value}")

  /** Like [species], but null instead of throwing when [name] isn't a Champions species (e.g. free user input). */
  fun speciesOrNull(name: PokemonName): PokemonSpecies? = ALL_SPECIES[PokemonNormalizer.normalize(name.value)]

  fun move(name: MoveName): Move =
    moveOrNull(name) ?: throw ChampionsCalcException("Unknown Champions move: ${name.value}")

  /** Like [move], but null instead of throwing when [name] isn't a Champions move (e.g. free user input). */
  fun moveOrNull(name: MoveName): Move? = ALL_MOVES[PokemonNormalizer.normalize(name.value)]
}
