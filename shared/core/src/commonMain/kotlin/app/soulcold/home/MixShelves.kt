package app.soulcold.home

import app.soulcold.lists.SoulColdListGroup

// The group of SoulCold's lists a Home shelf of mixes shows, for those shelves.
val HomeSection.mixGroup: SoulColdListGroup?
    get() = when (this) {
        HomeSection.YearMixes -> SoulColdListGroup.Years
        HomeSection.GenreMixes -> SoulColdListGroup.Genres
        HomeSection.ArtistMixes -> SoulColdListGroup.Artists
        HomeSection.CountryMixes -> SoulColdListGroup.Countries
        else -> null
    }

// The shelves of mixes, in Home's default order.
val MixShelves: List<HomeSection> = HomeSection.entries.filter { it.mixGroup != null }
