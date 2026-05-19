package ru.mobile.mob5lab

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class FlightRepository(private val context: Context) {

    private val mockAirports: List<Airport> = loadAirportsFromResources()

    private val _favoriteRoutes = MutableStateFlow<Set<String>>(emptySet())
    val favoriteRoutes = _favoriteRoutes.asStateFlow()

    private fun loadAirportsFromResources(): List<Airport> {
        val airportStrings = context.resources.getStringArray(R.array.demo_airports)
        return airportStrings.mapIndexed { index, data ->
            val parts = data.split("|")
            Airport(
                id = index + 1,
                iataCode = parts[0],
                name = parts[1],
                passengers = parts[2].toIntOrNull() ?: 0
            )
        }.sortedByDescending { it.passengers }
    }

    fun searchAirports(query: String): List<Airport> {
        if (query.isBlank()) return emptyList()
        return mockAirports.filter {
            it.iataCode.contains(query, ignoreCase = true) ||
                    it.name.contains(query, ignoreCase = true)
        }
    }

    fun getFlightsFrom(departureIata: String): List<Flight> {
        val departure = mockAirports.find { it.iataCode.equals(departureIata, ignoreCase = true) }
            ?: return emptyList()

        return mockAirports.filter { it.id != departure.id }.map { arrival ->
            val routeKey = "${departure.iataCode}-${arrival.iataCode}"
            Flight(departure, arrival, _favoriteRoutes.value.contains(routeKey))
        }
    }

    fun getFavoriteFlights(): List<Flight> {
        val favorites = mutableListOf<Flight>()
        _favoriteRoutes.value.forEach { routeKey ->
            val (depIata, arrIata) = routeKey.split("-")
            val dep = mockAirports.find { it.iataCode == depIata }
            val arr = mockAirports.find { it.iataCode == arrIata }
            if (dep != null && arr != null) {
                favorites.add(Flight(dep, arr, true))
            }
        }
        return favorites
    }

    fun toggleFavorite(flight: Flight) {
        val key = flight.getRouteKey()
        _favoriteRoutes.update { current ->
            if (current.contains(key)) current - key else current + key
        }
    }
}